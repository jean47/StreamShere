import { test } from 'node:test'
import assert from 'node:assert/strict'
import { mkdtempSync, readFileSync, writeFileSync, statSync, readdirSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { createJsonStore } from './storage.mjs'
import { createPaymentsServer } from './payments.mjs'

const silent = { error: () => {}, warn: () => {}, log: () => {} }

function dossier() {
  return mkdtempSync(join(tmpdir(), 'streamshere-'))
}

async function demarrer(options) {
  const instance = createPaymentsServer(options)
  await new Promise((resolve) => instance.server.listen(0, resolve))
  return { instance, base: `http://127.0.0.1:${instance.server.address().port}` }
}

function evenement(id, session) {
  return {
    id,
    type: 'checkout.completed',
    data: { sessionId: session.sessionId, amount: session.amount, currency: session.currency, status: 'paid' }
  }
}

test('un stockage vide renvoie une structure vide', () => {
  const store = createJsonStore({ path: join(dossier(), 'etat.json'), logger: silent })
  assert.deepEqual(store.load(), { sessions: [], subscriptions: [], handledEvents: [] })
})

test('l état écrit se relit à l identique', () => {
  const store = createJsonStore({ path: join(dossier(), 'etat.json'), logger: silent })
  const state = {
    sessions: [{ id: 'cs_1', amount: 599 }],
    subscriptions: [{ userId: 'u1', planId: 'premium', status: 'active' }],
    handledEvents: ['evt_1']
  }
  store.save(state)
  assert.deepEqual(store.load(), state)
})

test('le fichier est privé et il ne reste pas de temporaire', () => {
  const path = join(dossier(), 'etat.json')
  const store = createJsonStore({ path, logger: silent })
  store.save({ sessions: [], subscriptions: [], handledEvents: [] })

  const mode = statSync(path).mode & 0o777
  assert.equal(mode, 0o600)
  assert.deepEqual(readdirSync(join(path, '..')).filter((f) => f.endsWith('.tmp')), [])
})

test('un fichier corrompu est mis de côté, pas écrasé', () => {
  const path = join(dossier(), 'etat.json')
  writeFileSync(path, '{ ceci n est pas du json')
  const store = createJsonStore({ path, logger: silent })

  assert.deepEqual(store.load(), { sessions: [], subscriptions: [], handledEvents: [] })
  const restes = readdirSync(join(path, '..')).filter((f) => f.includes('.corrompu-'))
  assert.equal(restes.length, 1)
})

test('un abonnement payé survit à un redémarrage du serveur', async () => {
  const path = join(dossier(), 'etat.json')

  const premier = await demarrer({ webhookSecret: 'secret-de-test-0123456789', store: createJsonStore({ path, logger: silent }) })
  const session = await fetch(`${premier.base}/v1/shop/session`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer client' },
    body: JSON.stringify({ planId: 'premium', period: 'monthly' })
  }).then((r) => r.json())

  const { body, signature } = premier.instance.signEvent(evenement('evt_persiste', session))
  await fetch(`${premier.base}/v1/webhooks/payments`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'x-streamshere-signature': signature },
    body
  })
  await new Promise((resolve) => premier.instance.server.close(resolve))

  const second = await demarrer({ webhookSecret: 'secret-de-test-0123456789', store: createJsonStore({ path, logger: silent }) })
  try {
    const abonnement = await fetch(`${second.base}/v1/subscriptions/me`, {
      headers: { authorization: 'Bearer client' }
    }).then((r) => r.json())

    assert.equal(abonnement.status, 'active')
    assert.equal(abonnement.planId, 'premium')
  } finally {
    await new Promise((resolve) => second.instance.server.close(resolve))
  }
})

test('un évènement déjà traité reste ignoré après redémarrage', async () => {
  const path = join(dossier(), 'etat.json')
  const options = () => ({ webhookSecret: 'secret-de-test-0123456789', store: createJsonStore({ path, logger: silent }) })

  const premier = await demarrer(options())
  const session = await fetch(`${premier.base}/v1/shop/session`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', authorization: 'Bearer client' },
    body: JSON.stringify({ planId: 'creator', period: 'monthly' })
  }).then((r) => r.json())

  const { body, signature } = premier.instance.signEvent(evenement('evt_rejoue', session))
  const premiere = await fetch(`${premier.base}/v1/webhooks/payments`, {
    method: 'POST',
    headers: { 'content-type': 'application/json', 'x-streamshere-signature': signature },
    body
  }).then((r) => r.json())
  assert.equal(premiere.activated, true)
  await new Promise((resolve) => premier.instance.server.close(resolve))

  const second = await demarrer(options())
  try {
    const { body: corps, signature: sig } = second.instance.signEvent(evenement('evt_rejoue', session))
    const rejoue = await fetch(`${second.base}/v1/webhooks/payments`, {
      method: 'POST',
      headers: { 'content-type': 'application/json', 'x-streamshere-signature': sig },
      body: corps
    }).then((r) => r.json())

    assert.equal(rejoue.duplicate, true)
    assert.equal(rejoue.activated, undefined)
  } finally {
    await new Promise((resolve) => second.instance.server.close(resolve))
  }
})

test('la liste des évènements traités est bornée', () => {
  const path = join(dossier(), 'etat.json')
  const store = createJsonStore({ path, maxEvents: 3, logger: silent })
  store.save({ sessions: [], subscriptions: [], handledEvents: ['a', 'b', 'c', 'd', 'e'] })

  const relu = store.load()
  assert.equal(relu.handledEvents.length, 3)
  assert.deepEqual(relu.handledEvents, ['c', 'd', 'e'])
})

test('le fichier écrit est du JSON lisible', () => {
  const path = join(dossier(), 'etat.json')
  const store = createJsonStore({ path, logger: silent })
  store.save({ sessions: [{ id: 'cs_1' }], subscriptions: [], handledEvents: [] })

  const parsed = JSON.parse(readFileSync(path, 'utf8'))
  assert.equal(parsed.sessions[0].id, 'cs_1')
})
