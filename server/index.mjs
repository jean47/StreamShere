import { createPaymentsServer } from './payments.mjs'

const port = Number(process.env.PORT ?? 8787)
const webhookSecret = process.env.PAYMENTS_WEBHOOK_SECRET
const devMode = process.env.DEV_MODE === '1'

if (!webhookSecret || webhookSecret.length < 16) {
  console.error(
    'PAYMENTS_WEBHOOK_SECRET manquant (16 caractères minimum).\n' +
      'Générez-le avec : node -e "console.log(require(\'crypto\').randomBytes(32).toString(\'hex\'))"'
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

const { server } = createPaymentsServer({ webhookSecret, devMode: true })
server.listen(port, () => {
  console.log(`Paiements StreamShere — http://localhost:${port} (mode développement)`)
  console.log('Routes : GET /v1/shop/plans · POST /v1/shop/session · POST /v1/webhooks/payments · GET /v1/subscriptions/me')
})
