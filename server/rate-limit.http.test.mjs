import { test, before, after } from 'node:test'
import assert from 'node:assert/strict'
import { createPaymentsServer } from './payments.mjs'
import { createRateLimiter } from './rate-limit.mjs'

const SECRET = 'secret-de-test-0123456789abcdef'
const TOKEN = 'utilisateur-limite'

let instance
let base

before(async () => {
  instance = createPaymentsServer({
    webhookSecret: SECRET,
    rateLimiter: createRateLimiter({ limit: 2, windowMs: 60_000 })
  })
  await new Promise((resolve) => instance.server.listen(0, resolve))
  base = `http://127.0.0.1:${instance.server.address().port}`
})

after(() => new Promise((resolve) => instance.server.close(resolve)))

function session() {
  return fetch(`${base}/v1/shop/session`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: `Bearer ${TOKEN}` },
    body: JSON.stringify({ planId: 'premium', period: 'monthly' })
  })
}

test('la troisième demande de paiement est refusée en 429', async () => {
  const premiere = await session()
  const deuxieme = await session()
  const troisieme = await session()

  assert.equal(premiere.status, 201)
  assert.equal(deuxieme.status, 201)
  assert.equal(troisieme.status, 429)

  const corps = await troisieme.json()
  assert.equal(corps.error.code, 'rate_limited')
  assert.ok(Number(troisieme.headers.get('retry-after')) > 0)
})

test('les autres utilisateurs ne sont pas pénalisés', async () => {
  const res = await fetch(`${base}/v1/shop/session`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer autre-utilisateur' },
    body: JSON.stringify({ planId: 'creator', period: 'yearly' })
  })
  assert.equal(res.status, 201)
})
