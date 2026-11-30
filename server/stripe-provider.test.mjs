import { test, before, after } from 'node:test'
import assert from 'node:assert/strict'
import { createServer } from 'node:http'
import { createHmac } from 'node:crypto'
import {
  createStripeProvider,
  encodeForm,
  translateStripeEvent,
  verifyStripeSignature
} from './stripe-provider.mjs'
import { createPaymentsServer } from './payments.mjs'

const STRIPE_SECRET = 'stripe-test-key'
const WEBHOOK_SECRET = 'whsec-test-0123456789'
const API_KEY = 'utilisateur-stripe'

/** Faux guichet Stripe : enregistre la requête, renvoie une session. */
let fakeStripe
let fakeStripeBase
let lastRequest = null

before(async () => {
  fakeStripe = createServer(async (req, res) => {
    const chunks = []
    for await (const chunk of req) chunks.push(chunk)
    lastRequest = {
      url: req.url,
      authorization: req.headers.authorization,
      idempotencyKey: req.headers['idempotency-key'],
      body: Buffer.concat(chunks).toString('utf8')
    }
    res.writeHead(200, { 'content-type': 'application/json' })
    res.end(JSON.stringify({ id: 'cs_test_123', url: 'https://checkout.stripe.com/c/pay/cs_test_123' }))
  })
  await new Promise((resolve) => fakeStripe.listen(0, resolve))
  fakeStripeBase = `http://127.0.0.1:${fakeStripe.address().port}`
})

after(() => new Promise((resolve) => fakeStripe.close(resolve)))

function sign(body, secret = WEBHOOK_SECRET, timestamp = Math.floor(Date.now() / 1000)) {
  const signature = createHmac('sha256', secret).update(`${timestamp}.${body}`).digest('hex')
  return { header: `t=${timestamp},v1=${signature}`, timestamp, signature }
}

test('le formulaire Stripe imbrique les clés comme attendu', () => {
  const encoded = encodeForm({
    mode: 'subscription',
    'line_items[0][quantity]': 1,
    nested: { deep: { value: 42 } },
    ignored: undefined
  })
  assert.ok(encoded.includes('mode=subscription'))
  assert.ok(encoded.includes('line_items%5B0%5D%5Bquantity%5D=1'))
  assert.ok(encoded.includes('nested%5Bdeep%5D%5Bvalue%5D=42'))
  assert.ok(!encoded.includes('ignored'))
})

test('une signature Stripe valide est acceptée', () => {
  const body = '{"id":"evt_1"}'
  const { header } = sign(body)
  assert.doesNotThrow(() => verifyStripeSignature(body, header, WEBHOOK_SECRET))
})

test('un corps modifié après signature est refusé', () => {
  const { header } = sign('{"id":"evt_1","montant":599}')
  assert.throws(
    () => verifyStripeSignature('{"id":"evt_1","montant":1}', header, WEBHOOK_SECRET),
    /invalide/
  )
})

test('une signature Stripe expirée est refusée', () => {
  const body = '{"id":"evt_1"}'
  const old = Math.floor(Date.now() / 1000) - 3600
  const { header } = sign(body, WEBHOOK_SECRET, old)
  assert.throws(() => verifyStripeSignature(body, header, WEBHOOK_SECRET), /expirée/)
})

test('plusieurs signatures v1 : une seule doit correspondre', () => {
  const body = '{"id":"evt_2"}'
  const timestamp = Math.floor(Date.now() / 1000)
  const good = sign(body, WEBHOOK_SECRET, timestamp).signature
  const header = `t=${timestamp},v1=${'0'.repeat(64)},v1=${good}`
  assert.doesNotThrow(() => verifyStripeSignature(body, header, WEBHOOK_SECRET))
})

test('un évènement Stripe de paiement est traduit en évènement interne', () => {
  const translated = translateStripeEvent({
    id: 'evt_paid',
    type: 'checkout.session.completed',
    data: {
      object: {
        client_reference_id: 'cs_abc',
        amount_total: 599,
        currency: 'eur',
        payment_status: 'paid',
        customer: 'cus_1',
        subscription: 'sub_1'
      }
    }
  })
  assert.equal(translated.type, 'checkout.completed')
  assert.equal(translated.data.sessionId, 'cs_abc')
  assert.equal(translated.data.amount, 599)
  assert.equal(translated.data.currency, 'EUR')
  assert.equal(translated.data.status, 'paid')
  assert.equal(translated.data.subscriptionId, 'sub_1')
})

test('un évènement Stripe sans paiement n active rien', () => {
  const translated = translateStripeEvent({
    id: 'evt_open',
    type: 'checkout.session.completed',
    data: { object: { client_reference_id: 'cs_abc', payment_status: 'unpaid' } }
  })
  assert.equal(translated.data.status, 'failed')
})

test('les évènements de renouvellement et de résiliation sont reconnus', () => {
  const renewal = translateStripeEvent({
    id: 'evt_inv',
    type: 'invoice.paid',
    data: { object: { subscription: 'sub_1', amount_paid: 599, currency: 'eur', period_end: 1800000000 } }
  })
  assert.equal(renewal.type, 'subscription.renewed')
  assert.equal(renewal.data.renewsAt, 1800000000000)

  const cancelled = translateStripeEvent({
    id: 'evt_del',
    type: 'customer.subscription.deleted',
    data: { object: { id: 'sub_1', current_period_end: 1800000000 } }
  })
  assert.equal(cancelled.type, 'subscription.cancelled')
  assert.equal(cancelled.data.subscriptionId, 'sub_1')
})

test('un évènement inconnu est ignoré, pas rejeté', () => {
  assert.equal(translateStripeEvent({ id: 'evt_x', type: 'charge.refunded' }).type, 'ignored')
})

test('bout en bout : session Stripe, webhook signé, abonnement actif puis résilié', async () => {
  const provider = createStripeProvider({
    secretKey: STRIPE_SECRET,
    webhookSecret: WEBHOOK_SECRET,
    apiBase: fakeStripeBase,
    priceIds: { premium_monthly: 'price_premium_mensuel' },
    successUrl: 'https://exemple.fr/merci',
    cancelUrl: 'https://exemple.fr/annule'
  })

  const instance = createPaymentsServer({ webhookSecret: 'peu-importe', provider })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  const base = `http://127.0.0.1:${instance.server.address().port}`

  try {
    const created = await fetch(`${base}/v1/shop/session`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', authorization: `Bearer ${API_KEY}` },
      body: JSON.stringify({ planId: 'premium', period: 'monthly' })
    }).then((r) => r.json())

    assert.equal(created.checkoutUrl, 'https://checkout.stripe.com/c/pay/cs_test_123')
    assert.equal(lastRequest.url, '/v1/checkout/sessions')
    assert.equal(lastRequest.authorization, `Bearer ${STRIPE_SECRET}`)
    assert.equal(lastRequest.idempotencyKey, `checkout-${created.sessionId}`)
    assert.ok(lastRequest.body.includes('mode=subscription'))
    assert.ok(lastRequest.body.includes('line_items%5B0%5D%5Bprice%5D=price_premium_mensuel'))
    assert.ok(lastRequest.body.includes(`client_reference_id=${created.sessionId}`))

    const paid = JSON.stringify({
      id: 'evt_checkout_1',
      type: 'checkout.session.completed',
      data: {
        object: {
          client_reference_id: created.sessionId,
          amount_total: created.amount,
          currency: 'eur',
          payment_status: 'paid',
          customer: 'cus_42',
          subscription: 'sub_42'
        }
      }
    })

    const delivered = await fetch(`${base}/v1/webhooks/payments`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'stripe-signature': sign(paid).header },
      body: paid
    }).then((r) => r.json())
    assert.equal(delivered.activated, true)

    const active = await fetch(`${base}/v1/subscriptions/me`, {
      headers: { authorization: `Bearer ${API_KEY}` }
    }).then((r) => r.json())
    assert.equal(active.status, 'active')
    assert.equal(active.subscriptionId, 'sub_42')
    assert.equal(active.customerId, 'cus_42')

    const renewal = JSON.stringify({
      id: 'evt_invoice_1',
      type: 'invoice.paid',
      data: { object: { subscription: 'sub_42', amount_paid: 599, currency: 'eur', period_end: 1900000000 } }
    })
    const renewed = await fetch(`${base}/v1/webhooks/payments`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'stripe-signature': sign(renewal).header },
      body: renewal
    }).then((r) => r.json())
    assert.equal(renewed.renewed, true)

    const afterRenewal = await fetch(`${base}/v1/subscriptions/me`, {
      headers: { authorization: `Bearer ${API_KEY}` }
    }).then((r) => r.json())
    assert.equal(afterRenewal.renewsAt, 1900000000000)

    const cancelled = JSON.stringify({
      id: 'evt_deleted_1',
      type: 'customer.subscription.deleted',
      data: { object: { id: 'sub_42', current_period_end: 1900000000 } }
    })
    const cancelResult = await fetch(`${base}/v1/webhooks/payments`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'stripe-signature': sign(cancelled).header },
      body: cancelled
    }).then((r) => r.json())
    assert.equal(cancelResult.cancelled, true)

    const afterCancel = await fetch(`${base}/v1/subscriptions/me`, {
      headers: { authorization: `Bearer ${API_KEY}` }
    }).then((r) => r.json())
    assert.equal(afterCancel.status, 'cancelled')
  } finally {
    await new Promise((resolve) => instance.server.close(resolve))
  }
})

test('un webhook Stripe mal signé est refusé avant tout traitement', async () => {
  const provider = createStripeProvider({
    secretKey: STRIPE_SECRET,
    webhookSecret: WEBHOOK_SECRET,
    apiBase: fakeStripeBase
  })
  const instance = createPaymentsServer({ webhookSecret: 'peu-importe', provider })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  const base = `http://127.0.0.1:${instance.server.address().port}`

  try {
    const body = JSON.stringify({ id: 'evt_faux', type: 'checkout.session.completed', data: { object: {} } })
    const response = await fetch(`${base}/v1/webhooks/payments`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'stripe-signature': 't=1,v1=deadbeef' },
      body
    })
    assert.equal(response.status, 401)
    assert.equal(instance.state.subscriptions.size, 0)
  } finally {
    await new Promise((resolve) => instance.server.close(resolve))
  }
})

test('un prestataire en échec remonte une erreur 502 sans laisser de session', async () => {
  const provider = {
    async createCheckout() {
      throw new Error('Stripe 401 : clé refusée')
    }
  }
  const instance = createPaymentsServer({ webhookSecret: 'peu-importe', provider })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  const base = `http://127.0.0.1:${instance.server.address().port}`

  try {
    const response = await fetch(`${base}/v1/shop/session`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', authorization: 'Bearer qui' },
      body: JSON.stringify({ planId: 'premium', period: 'monthly' })
    })
    assert.equal(response.status, 502)
    const payload = await response.json()
    assert.equal(payload.error.code, 'provider_error')
    assert.equal(instance.state.sessions.size, 0)
  } finally {
    await new Promise((resolve) => instance.server.close(resolve))
  }
})
