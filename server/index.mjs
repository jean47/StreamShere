import { createPaymentsServer } from './payments.mjs'
import { createStripeProvider } from './stripe-provider.mjs'
import { createJsonStore } from './storage.mjs'

const port = Number(process.env.PORT ?? 8787)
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

if (!devMode) {
  console.error(
    'DEV_MODE=0 demandé, mais la vérification des jetons utilisateur n\'est pas encore branchée.\n' +
      'Branchez le service d\'authentification dans authenticate() avant d\'exposer ce serveur.'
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

const { server } = createPaymentsServer({
  webhookSecret: devWebhookSecret ?? stripeWebhookSecret,
  provider,
  store,
  devMode: true
})

server.listen(port, () => {
  console.log(`Paiements StreamShere — http://localhost:${port} (mode développement)`)
  console.log(
    provider
      ? `Prestataire : Stripe — ${Object.keys(priceIdsFromEnv()).length} prix préenregistrés, ` +
          `${Object.keys(priceIdsFromEnv()).length === 0 ? 'repli sur price_data (TVA non gérée par Stripe)' : 'TTC via Stripe Tax'}`
      : 'Prestataire : aucun — les URL de paiement pointent vers checkout.invalid'
  )
  console.log(`État persisté dans ${dataFile}`)
  console.log('Routes : GET /v1/shop/plans · POST /v1/shop/session · POST /v1/webhooks/payments · GET /v1/subscriptions/me')
})
