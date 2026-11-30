import { test, before, after } from 'node:test'
import assert from 'node:assert/strict'
import { createServer } from 'node:http'
import { createSign, generateKeyPairSync, sign as signPayload } from 'node:crypto'
import { createJwtVerifier } from './auth.mjs'
import { createPaymentsServer } from './payments.mjs'

const ISSUER = 'https://exemple.supabase.co/auth/v1'
const AUDIENCE = 'streamshere-shop'

const { privateKey, publicKey } = generateKeyPairSync('rsa', { modulusLength: 2048 })
const { privateKey: autreCle } = generateKeyPairSync('rsa', { modulusLength: 2048 })

const jwk = { ...publicKey.export({ format: 'jwk' }), kid: 'cle-1', use: 'sig', alg: 'RS256' }

let jwksServer
let jwksUrl

before(async () => {
  jwksServer = createServer((req, res) => {
    res.writeHead(200, { 'content-type': 'application/json' })
    res.end(JSON.stringify({ keys: [jwk] }))
  })
  await new Promise((resolve) => jwksServer.listen(0, resolve))
  jwksUrl = `http://127.0.0.1:${jwksServer.address().port}/jwks.json`
})

after(() => new Promise((resolve) => jwksServer.close(resolve)))

function base64url(value) {
  return Buffer.from(JSON.stringify(value)).toString('base64url')
}

function signToken(claims, { key = privateKey, header = { alg: 'RS256', kid: 'cle-1', typ: 'JWT' } } = {}) {
  const head = base64url(header)
  const body = base64url(claims)
  const signature = createSign('RSA-SHA256').update(`${head}.${body}`).sign(key).toString('base64url')
  return `${head}.${body}.${signature}`
}

function claims(overrides = {}) {
  const now = Math.floor(Date.now() / 1000)
  return { sub: 'utilisateur-42', iss: ISSUER, aud: AUDIENCE, exp: now + 600, iat: now, ...overrides }
}

function verifier() {
  return createJwtVerifier({ jwksUrl, issuer: ISSUER, audience: AUDIENCE })
}

test('un jeton valide identifie l utilisateur', async () => {
  const result = await verifier().verify(signToken(claims()))
  assert.equal(result.userId, 'utilisateur-42')
})

test('un jeton signé par une autre clé est refusé', async () => {
  await assert.rejects(verifier().verify(signToken(claims(), { key: autreCle })), /Signature invalide/)
})

test('un jeton expiré est refusé', async () => {
  const expire = Math.floor(Date.now() / 1000) - 3600
  await assert.rejects(verifier().verify(signToken(claims({ exp: expire }))), /expiré/)
})

test('un jeton sans expiration est refusé', async () => {
  const sansExp = claims()
  delete sansExp.exp
  await assert.rejects(verifier().verify(signToken(sansExp)), /sans expiration/)
})

test('un jeton destiné à un autre service est refusé', async () => {
  await assert.rejects(verifier().verify(signToken(claims({ aud: 'autre-app' }))), /Public/)
})

test('un jeton d un autre émetteur est refusé', async () => {
  await assert.rejects(verifier().verify(signToken(claims({ iss: 'https://pirate.example' }))), /Émetteur/)
})

test('alg none est refusé', async () => {
  const head = base64url({ alg: 'none', kid: 'cle-1', typ: 'JWT' })
  const body = base64url(claims())
  await assert.rejects(verifier().verify(`${head}.${body}.`), /Algorithme refusé/)
})

test('une confusion HS256 est refusée', async () => {
  await assert.rejects(
    verifier().verify(signToken(claims(), { header: { alg: 'HS256', kid: 'cle-1' } })),
    /Algorithme refusé/
  )
})

test('un jeton sans identifiant de clé est refusé', async () => {
  await assert.rejects(
    verifier().verify(signToken(claims(), { header: { alg: 'RS256' } })),
    /identifiant de clé/
  )
})

test('une clé inconnue est refusée même après rechargement', async () => {
  await assert.rejects(
    verifier().verify(signToken(claims(), { header: { alg: 'RS256', kid: 'cle-disparue' } })),
    /inconnue/
  )
})

test('un jeton mal formé est refusé', async () => {
  await assert.rejects(verifier().verify('n-importe-quoi'), /mal formé/)
})

test('une audience vide empêche la construction du vérificateur', () => {
  assert.throws(() => createJwtVerifier({ jwksUrl }), /audience/)
})

test('bout en bout : le serveur refuse un jeton invalide et accepte un jeton signé', async () => {
  const instance = createPaymentsServer({
    webhookSecret: 'peu-importe',
    verifier: verifier(),
    devMode: false
  })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  const base = `http://127.0.0.1:${instance.server.address().port}`

  try {
    const refuse = await fetch(`${base}/v1/shop/session`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', authorization: 'Bearer un-faux-jeton' },
      body: JSON.stringify({ planId: 'premium', period: 'monthly' })
    })
    assert.equal(refuse.status, 401)

    const accepte = await fetch(`${base}/v1/shop/session`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', authorization: `Bearer ${signToken(claims())}` },
      body: JSON.stringify({ planId: 'premium', period: 'monthly' })
    })
    assert.equal(accepte.status, 201)
    const session = await accepte.json()
    assert.equal(session.amount, 599)

    const sansJeton = await fetch(`${base}/v1/subscriptions/me`)
    assert.equal(sansJeton.status, 401)
  } finally {
    await new Promise((resolve) => instance.server.close(resolve))
  }
})

test('sans vérificateur et hors développement, aucune requête ne passe', async () => {
  const instance = createPaymentsServer({ webhookSecret: 'peu-importe', devMode: false })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  const base = `http://127.0.0.1:${instance.server.address().port}`

  try {
    const response = await fetch(`${base}/v1/subscriptions/me`, {
      headers: { authorization: 'Bearer je-suis-qui-je-veux' }
    })
    assert.equal(response.status, 401)
  } finally {
    await new Promise((resolve) => instance.server.close(resolve))
  }
})

// --- ES256 : l'algorithme utilisé par les projets Supabase récents ---

const paireEc = generateKeyPairSync('ec', { namedCurve: 'P-256' })
const jwkEc = { ...paireEc.publicKey.export({ format: 'jwk' }), kid: 'cle-es256', use: 'sig', alg: 'ES256' }

function signTokenEs256(claims, { key = paireEc.privateKey, kid = 'cle-es256' } = {}) {
  const head = base64url({ alg: 'ES256', kid, typ: 'JWT' })
  const body = base64url(claims)
  const signature = signPayload('sha256', Buffer.from(`${head}.${body}`), {
    key,
    dsaEncoding: 'ieee-p1363'
  }).toString('base64url')
  return `${head}.${body}.${signature}`
}

let jwksEcServer
let jwksEcUrl

before(async () => {
  jwksEcServer = createServer((req, res) => {
    res.writeHead(200, { 'content-type': 'application/json' })
    res.end(JSON.stringify({ keys: [jwkEc] }))
  })
  await new Promise((resolve) => jwksEcServer.listen(0, resolve))
  jwksEcUrl = `http://127.0.0.1:${jwksEcServer.address().port}/jwks.json`
})

after(() => new Promise((resolve) => jwksEcServer.close(resolve)))

function verifierEc() {
  return createJwtVerifier({ jwksUrl: jwksEcUrl, issuer: ISSUER, audience: AUDIENCE })
}

test('un jeton ES256 valide est accepté', async () => {
  const result = await verifierEc().verify(signTokenEs256(claims()))
  assert.equal(result.userId, 'utilisateur-42')
})

test('un jeton ES256 signé par une autre clé est refusé', async () => {
  const autre = generateKeyPairSync('ec', { namedCurve: 'P-256' }).privateKey
  await assert.rejects(verifierEc().verify(signTokenEs256(claims(), { key: autre })), /Signature invalide/)
})

test('une signature ES256 au format DER est refusée', async () => {
  const head = base64url({ alg: 'ES256', kid: 'cle-es256', typ: 'JWT' })
  const body = base64url(claims())
  const der = signPayload('sha256', Buffer.from(`${head}.${body}`), paireEc.privateKey).toString('base64url')
  await assert.rejects(verifierEc().verify(`${head}.${body}.${der}`), /Signature invalide/)
})
