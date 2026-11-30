import { createPaymentsServer } from './payments.mjs'
import { createStripeProvider } from './stripe-provider.mjs'
import { createJsonStore } from './storage.mjs'
import { createJwtVerifier } from './auth.mjs'
import { createRateLimiter } from './rate-limit.mjs'

const port = Number(process.env.PORT ?? 8787)
// 127.0.0.1 par défaut : le processus n'est joignable que par le reverse proxy de la même
// machine. En conteneur, le proxy est un autre conteneur : il faut HOST=0.0.0.0, mais alors
// le port n'est jamais publié sur l'hôte (voir docker-compose.yml, `expose` et non `ports`).
const host = process.env.HOST ?? '127.0.0.1'
const devMode = process.env.DEV_MODE === '1'
const stripeKey = process.env.STRIPE_SECRET_KEY
const stripeWebhookSecret = process.env.STRIPE_WEBHOOK_SECRET
const devWebhookSecret = process.env.PAYMENTS_WEBHOOK_SECRET

if (!stripeKey && (!devWebhookSecret || devWebhookSecret.length < 16)) {
  console.error(
    'Aucun moyen de vérifier un paiement.\n' +
      '  Production : STRIPE_SECRET_KEY + STRIPE_WEBHOOK_SECRET\n' +
      '  Développement : PAYMENTS_WEBHOOK_SECRET (16 caractères minimum)'
  )
  process.exit(1)
}

if (stripeKey && !stripeWebhookSecret) {
  console.error(
    'STRIPE_WEBHOOK_SECRET manquant : sans lui, aucune confirmation de paiement ne peut être vérifiée.\n' +
      'Il se trouve dans le tableau de bord Stripe, section Webhooks, après création du point d\'entrée.'
  )
  process.exit(1)
}

const authJwksUrl = process.env.AUTH_JWKS_URL
const authIssuer = process.env.AUTH_ISSUER
const authAudience = process.env.AUTH_AUDIENCE

let verifier = null
if (authJwksUrl) {
  if (!authAudience) {
    console.error(
      'AUTH_AUDIENCE manquante : sans elle, un jeton valable pour un autre service ouvrirait cette boutique.'
    )
    process.exit(1)
  }
  verifier = createJwtVerifier({ jwksUrl: authJwksUrl, issuer: authIssuer, audience: authAudience })
}

if (!verifier && !devMode) {
  console.error(
    'Aucune vérification de jeton : DEV_MODE=0 refuse de démarrer.\n' +
      'Renseignez AUTH_JWKS_URL et AUTH_AUDIENCE, ou restez en DEV_MODE=1 pour un banc d\'essai.'
  )
  process.exit(1)
}

function priceIdsFromEnv() {
  const mapping = {
    premium_monthly: process.env.STRIPE_PRICE_PREMIUM_MONTHLY,
    premium_yearly: process.env.STRIPE_PRICE_PREMIUM_YEARLY,
    creator_monthly: process.env.STRIPE_PRICE_CREATOR_MONTHLY,
    creator_yearly: process.env.STRIPE_PRICE_CREATOR_YEARLY
  }
  return Object.fromEntries(Object.entries(mapping).filter(([, value]) => Boolean(value)))
}

const provider = stripeKey
  ? createStripeProvider({
      secretKey: stripeKey,
      webhookSecret: stripeWebhookSecret,
      priceIds: priceIdsFromEnv(),
      successUrl: process.env.SHOP_SUCCESS_URL ?? 'https://streamshere.app/abonnement/merci',
      cancelUrl: process.env.SHOP_CANCEL_URL ?? 'https://streamshere.app/abonnement/annule'
    })
  : null

const dataFile = process.env.DATA_FILE ?? new URL('./payments.json', import.meta.url).pathname
const store = createJsonStore({ path: dataFile })

// Cinq créations de session par heure et par compte : large pour un humain qui se trompe
// de carte, dérisoire pour un script. nginx applique en plus sa propre limite par IP.
const sessionLimiter = createRateLimiter({
  limit: Number(process.env.SESSION_RATE_LIMIT ?? 5),
  windowMs: Number(process.env.SESSION_RATE_WINDOW_MS ?? 3_600_000)
})

const { server } = createPaymentsServer({
  webhookSecret: devWebhookSecret ?? stripeWebhookSecret,
  provider,
  store,
  verifier,
  rateLimiter: sessionLimiter,
  devMode: !verifier
})

server.listen(port, host, () => {
  console.log(`Paiements StreamShere — écoute sur ${host}:${port}${devMode ? ' (banc d\'essai)' : ''}`)
  console.log(
    provider
      ? `Prestataire : Stripe — ${Object.keys(priceIdsFromEnv()).length} prix préenregistrés, ` +
          `${Object.keys(priceIdsFromEnv()).length === 0 ? 'repli sur price_data (TVA non gérée par Stripe)' : 'TTC via Stripe Tax'}`
      : 'Prestataire : aucun — les URL de paiement pointent vers checkout.invalid'
  )
  console.log(
    verifier
      ? `Identité : jetons JWT vérifiés (${authJwksUrl})`
      : 'Identité : AUCUNE VÉRIFICATION — le jeton fait office d\'identité (banc d\'essai uniquement)'
  )
  console.log(`État persisté dans ${dataFile}`)
  console.log('Routes : GET /v1/shop/plans · POST /v1/shop/session · POST /v1/webhooks/payments · GET /v1/subscriptions/me')
})
