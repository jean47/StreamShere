import test from 'node:test'
import assert from 'node:assert/strict'
import { createRateLimiter } from './rate-limit.mjs'

function horloge(depart = 0) {
  let temps = depart
  return { now: () => temps, avance: (ms) => { temps += ms } }
}

test('autorise exactement la limite puis refuse', () => {
  const limiter = createRateLimiter({ limit: 3, windowMs: 60_000 })
  assert.equal(limiter.check('jean').allowed, true)
  assert.equal(limiter.check('jean').allowed, true)
  assert.equal(limiter.check('jean').allowed, true)
  const refus = limiter.check('jean')
  assert.equal(refus.allowed, false)
  assert.equal(refus.remaining, 0)
  assert.ok(refus.retryAfterSeconds >= 1)
})

test('le compteur repart après la fenêtre', () => {
  const temps = horloge()
  const limiter = createRateLimiter({ limit: 1, windowMs: 1000, now: temps.now })
  assert.equal(limiter.check('jean').allowed, true)
  assert.equal(limiter.check('jean').allowed, false)
  temps.avance(1001)
  assert.equal(limiter.check('jean').allowed, true)
})

test('les clés sont indépendantes', () => {
  const limiter = createRateLimiter({ limit: 1, windowMs: 60_000 })
  assert.equal(limiter.check('jean').allowed, true)
  assert.equal(limiter.check('marie').allowed, true)
  assert.equal(limiter.check('jean').allowed, false)
})

test('le délai annoncé décroît avec le temps', () => {
  const temps = horloge()
  const limiter = createRateLimiter({ limit: 1, windowMs: 60_000, now: temps.now })
  limiter.check('jean')
  const premier = limiter.check('jean').retryAfterSeconds
  temps.avance(30_000)
  const second = limiter.check('jean').retryAfterSeconds
  assert.equal(premier, 60)
  assert.equal(second, 30)
})

test('les fenêtres expirées sont évincées pour borner la mémoire', () => {
  const temps = horloge()
  const limiter = createRateLimiter({ limit: 5, windowMs: 1000, now: temps.now, maxKeys: 2 })
  limiter.check('a')
  limiter.check('b')
  temps.avance(2000)
  limiter.check('c')
  assert.ok(limiter.size <= 2, `taille ${limiter.size}`)
})

test('les paramètres invalides sont refusés', () => {
  assert.throws(() => createRateLimiter({ limit: 0, windowMs: 1000 }))
  assert.throws(() => createRateLimiter({ limit: 1, windowMs: 0 }))
})
