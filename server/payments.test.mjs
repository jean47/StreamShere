import { test, before, after } from 'node:test'
import assert from 'node:assert/strict'
import { createPaymentsServer, PLANS } from './payments.mjs'

const SECRET = 'secret-de-test-0123456789abcdef'
const TOKEN = 'utilisateur-1'

let instance
let base

before(async () => {
  instance = createPaymentsServer({ webhookSecret: SECRET })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  base = `http://127.0.0.1:${instance.server.address().port}`
})

after(() => new Promise((resolve) => instance.server.close(resolve)))

async function post(path, body, headers = {}) {
  const res = await fetch(base + path, {
    method: 'POST',
    headers: { 'content-type': 'application/json', ...headers },
    body: typeof body === 'string' ? body : JSON.stringify(body)
  })
  return { status: res.status, body: await res.json() }
}

async function get(path, headers = {}) {
  const res = await fetch(base + path, { headers })
  return { status: res.status, body: await res.json() }
}

const auth = { authorization: `Bearer ${TOKEN}` }

async function createSession(planId = 'premium', period = 'monthly') {
  const { body } = await post('/v1/shop/session', { planId, period }, auth)
  return body
}

function paidEvent(session, overrides = {}) {
  return {
    id: `evt_${Math.random().toString(36).slice(2)}`,
    type: 'checkout.completed',
    created: Math.floor(Date.now() / 1000),
    data: {
      sessionId: session.sessionId,
      amount: session.amount,
      currency: session.currency,
      status: 'paid',
      ...overrides
    }
  }
}

async function deliver(event) {
  const { body, signature } = instance.signEvent(event)
  return post('/v1/webhooks/payments', body, { 'x-streamshere-signature': signature })
}

test('le catalogue expose les formules payantes', async () => {
  const { status, body } = await get('/v1/shop/plans')
  assert.equal(status, 200)
  assert.deepEqual(body.plans.map((plan) => plan.id), ['premium', 'creator'])
  assert.equal(body.plans[0].monthly, 599)
})

test('une session sans jeton est refusée', async () => {
  const { status } = await post('/v1/shop/session', { planId: 'premium', period: 'monthly' })
  assert.equal(status, 401)
})

test('une formule inconnue est refusée', async () => {
  const { status, body } = await post('/v1/shop/session', { planId: 'gratuit-vip', period: 'monthly' }, auth)
  assert.equal(status, 404)
  assert.equal(body.error.code, 'unknown_plan')
})

test('un prix envoyé par le client est ignoré', async () => {
  const { status, body } = await post(
    '/v1/shop/session',
    { planId: 'premium', period: 'yearly', amount: 1, currency: 'EUR' },
    auth
  )
  assert.equal(status, 201)
  assert.equal(body.amount, PLANS[0].yearly)
})

test('un paiement confirmé active l abonnement', async () => {
  const session = await createSession()
  const delivery = await deliver(paidEvent(session))
  assert.equal(delivery.status, 200)
  assert.equal(delivery.body.activated, true)

  const { body } = await get('/v1/subscriptions/me', auth)
  assert.equal(body.status, 'active')
  assert.equal(body.planId, 'premium')
  assert.ok(body.renewsAt > Date.now())
})

test('une signature invalide n active rien', async () => {
  const session = await createSession('creator', 'yearly')
  const { body } = instance.signEvent(paidEvent(session))
  const { status } = await post('/v1/webhooks/payments', body, {
    'x-streamshere-signature': 't=1,v1=deadbeef'
  })
  assert.equal(status, 401)

  const after = await get('/v1/subscriptions/me', auth)
  assert.equal(after.body.planId, 'premium')
})

test('un évènement rejoué ne réactive pas deux fois', async () => {
  const session = await createSession()
  const event = paidEvent(session)
  const first = await deliver(event)
  const second = await deliver(event)

  assert.equal(first.body.activated, true)
  assert.equal(second.status, 200)
  assert.equal(second.body.duplicate, true)
})

test('un montant différent de la session est refusé', async () => {
  const session = await createSession()
  const { status, body } = await deliver(paidEvent(session, { amount: 1 }))
  assert.equal(status, 409)
  assert.equal(body.error.code, 'amount_mismatch')
})

test('un évènement non payé n active rien', async () => {
  const session = await createSession()
  const { status, body } = await deliver(paidEvent(session, { status: 'failed' }))
  assert.equal(status, 200)
  assert.equal(body.activated, false)
})

test('une session inconnue est refusée', async () => {
  const { status, body } = await deliver(paidEvent({ sessionId: 'cs_inconnue', amount: 599, currency: 'EUR' }))
  assert.equal(status, 404)
  assert.equal(body.error.code, 'unknown_session')
})

test('une signature expirée est refusée', async () => {
  const session = await createSession()
  const oldTimestamp = Math.floor(Date.now() / 1000) - 3600
  const { body, signature } = instance.signEvent(paidEvent(session), oldTimestamp)
  const { status } = await post('/v1/webhooks/payments', body, { 'x-streamshere-signature': signature })
  assert.equal(status, 401)
})

test('un utilisateur sans abonnement reçoit un état vide explicite', async () => {
  const { status, body } = await get('/v1/subscriptions/me', { authorization: 'Bearer inconnu' })
  assert.equal(status, 200)
  assert.equal(body.status, 'none')
  assert.equal(body.planId, null)
})
