import { createPublicKey, verify as verifySignature } from 'node:crypto'

const ALLOWED_ALGORITHMS = { RS256: 'RSA-SHA256', ES256: 'SHA256' }
const CLOCK_LEEWAY = 60

function decodeJson(segment) {
  try {
    return JSON.parse(Buffer.from(segment, 'base64url').toString('utf8'))
  } catch {
    return null
  }
}

function audienceMatches(claim, expected) {
  if (Array.isArray(claim)) return claim.includes(expected)
  return claim === expected
}

/**
 * Vérificateur de jetons JWT, sans dépendance, compatible avec n'importe quel fournisseur
 * d'identité qui publie un JWKS : Supabase, Auth0, Keycloak, un émetteur maison…
 *
 * On refuse tout ce qui n'est pas explicitement accepté : `alg: none`, HS256 (confusion
 * d'algorithme), signature invalide, jeton expiré, mauvais public ou mauvais émetteur.
 */
export function createJwtVerifier({
  jwksUrl,
  issuer,
  audience,
  fetchImpl = globalThis.fetch,
  now = () => Math.floor(Date.now() / 1000),
  cacheTtl = 300_000
} = {}) {
  if (!jwksUrl) throw new Error('jwksUrl manquant.')
  if (!audience) throw new Error('audience manquante : un jeton valable ailleurs ne doit pas ouvrir cette boutique.')

  let cachedKeys = new Map()
  let cacheExpiry = 0

  async function fetchKeys(force = false) {
    if (!force && cachedKeys.size > 0 && Date.now() < cacheExpiry) return cachedKeys

    const response = await fetchImpl(jwksUrl, { headers: { accept: 'application/json' } })
    if (!response.ok) throw new Error(`JWKS indisponible (${response.status}).`)

    const payload = await response.json()
    const keys = new Map()
    for (const jwk of payload.keys ?? []) {
      if (jwk.kid && jwk.kty) keys.set(jwk.kid, jwk)
    }
    if (keys.size === 0) throw new Error('JWKS sans clé exploitable.')

    cachedKeys = keys
    cacheExpiry = Date.now() + cacheTtl
    return keys
  }

  return {
    async verify(token) {
      if (typeof token !== 'string') throw new Error('Jeton absent.')
      const parts = token.split('.')
      if (parts.length !== 3) throw new Error('Jeton mal formé.')

      const [rawHeader, rawPayload, rawSignature] = parts
      const header = decodeJson(rawHeader)
      const payload = decodeJson(rawPayload)
      if (!header || !payload) throw new Error('Jeton illisible.')

      const algorithm = ALLOWED_ALGORITHMS[header.alg]
      if (!algorithm) throw new Error(`Algorithme refusé : ${header.alg ?? 'absent'}.`)
      if (!header.kid) throw new Error('Jeton sans identifiant de clé.')

      let jwk = (await fetchKeys()).get(header.kid)
      if (!jwk) jwk = (await fetchKeys(true)).get(header.kid) // rotation de clé côté fournisseur
      if (!jwk) throw new Error('Clé de signature inconnue.')

      let key
      try {
        key = createPublicKey({ key: jwk, format: 'jwk' })
      } catch {
        throw new Error('Clé de signature inexploitable.')
      }

      const signed = Buffer.from(`${rawHeader}.${rawPayload}`)
      const signature = Buffer.from(rawSignature, 'base64url')
      const valid = verifySignature(
        algorithm,
        signed,
        header.alg === 'ES256' ? { key, dsaEncoding: 'ieee-p1363' } : key,
        signature
      )
      if (!valid) throw new Error('Signature invalide.')

      const currentTime = now()
      if (typeof payload.exp !== 'number') throw new Error('Jeton sans expiration.')
      if (payload.exp + CLOCK_LEEWAY < currentTime) throw new Error('Jeton expiré.')
      if (typeof payload.nbf === 'number' && payload.nbf - CLOCK_LEEWAY > currentTime) {
        throw new Error('Jeton pas encore valable.')
      }
      if (issuer && payload.iss !== issuer) throw new Error('Émetteur inattendu.')
      if (!audienceMatches(payload.aud, audience)) throw new Error('Public destinataire inattendu.')

      const userId = payload.sub
      if (typeof userId !== 'string' || userId.length === 0) throw new Error('Jeton sans sujet.')

      return { userId, claims: payload }
    }
  }
}
