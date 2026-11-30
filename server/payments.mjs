import { createServer } from 'node:http'
import { createHmac, randomUUID, timingSafeEqual } from 'node:crypto'

/** Catalogue serveur : seule source de vérité des montants. Le client ne propose jamais un prix. */
export const PLANS = [
  { id: 'premium', title: 'Premium', monthly: 599, yearly: 5999, currency: 'EUR' },
  { id: 'creator', title: 'Creator', monthly: 999, yearly: 9999, currency: 'EUR' }
]

const DAY = 86_400_000
const SESSION_TTL = 30 * 60_000
const SIGNATURE_TOLERANCE = 5 * 60_000

function planById(id) {
  return PLANS.find((plan) => plan.id === id)
}

function amountFor(plan, period) {
  return period === 'yearly' ? plan.yearly : plan.monthly
}

function sign(secret, timestamp, body) {
  return createHmac('sha256', secret).update(`${timestamp}.${body}`).digest('hex')
}

function signatureMatches(secret, header, body, now) {
  if (typeof header !== 'string') return false
  const parts = Object.fromEntries(
    header.split(',').map((chunk) => chunk.split('=').map((s) => s.trim()))
  )
  const timestamp = Number(parts.t)
  if (!Number.isFinite(timestamp) || !parts.v1) return false
  if (Math.abs(now - timestamp * 1000) > SIGNATURE_TOLERANCE) return false

  const expected = Buffer.from(sign(secret, parts.t, body), 'hex')
  const received = Buffer.from(parts.v1, 'hex')
  if (expected.length !== received.length) return false
  return timingSafeEqual(expected, received)
}

function send(res, status, payload, headers = {}) {
  const body = JSON.stringify(payload)
  res.writeHead(status, {
    'content-type': 'application/json; charset=utf-8',
    'content-length': Buffer.byteLength(body),
    ...headers
  })
  res.end(body)
}

function fail(res, status, code, message) {
  send(res, status, { error: { code, message } })
}

async function readBody(req) {
  const chunks = []
  let size = 0
  for await (const chunk of req) {
    size += chunk.length
    if (size > 64 * 1024) throw new Error('corps trop volumineux')
    chunks.push(chunk)
  }
  return Buffer.concat(chunks).toString('utf8')
}

/**
 * Serveur de paiement de référence. Aucune dépendance : la logique testable vit ici,
 * l'entrée HTTP dans index.mjs.
 *
 * Le prestataire de paiement n'est pas appelé : `checkoutUrl` pointe vers un faux guichet
 * tant que `provider.createCheckout` n'est pas fourni. Brancher Stripe revient à passer
 * cette fonction, sans toucher au reste.
 */
export function createPaymentsServer({
  webhookSecret,
  provider = null,
  store = null,
  verifier = null,
  rateLimiter = null,
  now = () => Date.now(),
  devMode = true
} = {}) {
  const sessions = new Map()
  const subscriptions = new Map()
  const handledEvents = new Set()

  if (store) {
    const saved = store.load()
    saved.sessions.forEach((session) => sessions.set(session.id, session))
    saved.subscriptions.forEach((subscription) => subscriptions.set(subscription.userId, subscription))
    saved.handledEvents.forEach((id) => handledEvents.add(id))
  }

  /** Écrit l'état complet. Appelé après chaque changement, pas à chaque lecture. */
  function persist() {
    if (!store) return
    store.save({
      sessions: [...sessions.values()],
      subscriptions: [...subscriptions.values()],
      handledEvents: [...handledEvents]
    })
  }

  async function authenticate(req) {
    const header = req.headers.authorization ?? ''
    const token = header.startsWith('Bearer ') ? header.slice(7).trim() : ''
    if (!token) return null

    if (verifier) {
      try {
        return await verifier.verify(token)
      } catch {
        return null
      }
    }

    // Sans vérificateur : le jeton fait office d'identité. Accepté uniquement en développement,
    // et le serveur refuse de démarrer dans ce cas si DEV_MODE=0.
    if (devMode) return { userId: token }
    return null
  }

  async function handlePlans(req, res) {
    send(res, 200, { plans: PLANS })
  }

  async function handleSession(req, res) {
    const user = await authenticate(req)
    if (!user) return fail(res, 401, 'unauthorized', 'Jeton manquant ou invalide.')

    // Une session = un appel au prestataire = un objet créé chez lui. Sans limite, un script
    // authentifié peut en fabriquer des milliers. La clé est l'utilisateur, pas l'IP : un
    // utilisateur derrière un NAT partagé ne doit pas bloquer ses voisins.
    if (rateLimiter) {
      const verdict = rateLimiter.check(`session:${user.userId}`)
      if (!verdict.allowed) {
        return send(
          res,
          429,
          {
            error: {
              code: 'rate_limited',
              message: `Trop de tentatives de paiement. Réessaie dans ${verdict.retryAfterSeconds} s.`
            }
          },
          { 'retry-after': String(verdict.retryAfterSeconds) }
        )
      }
    }

    let body
    try {
      body = JSON.parse(await readBody(req))
    } catch {
      return fail(res, 400, 'bad_request', 'Corps JSON invalide.')
    }

    const plan = planById(body.planId)
    if (!plan) return fail(res, 404, 'unknown_plan', 'Formule inconnue.')
    if (body.period !== 'monthly' && body.period !== 'yearly') {
      return fail(res, 400, 'bad_period', 'La période doit valoir « monthly » ou « yearly ».')
    }

    // Le montant est recalculé ici : un prix envoyé par le client est ignoré, jamais comparé.
    const amount = amountFor(plan, body.period)
    const session = {
      id: `cs_${randomUUID()}`,
      userId: user.userId,
      planId: plan.id,
      period: body.period,
      amount,
      currency: plan.currency,
      status: 'pending',
      createdAt: now(),
      expiresAt: now() + SESSION_TTL
    }
    sessions.set(session.id, session)
    persist()

    let checkoutUrl
    try {
      checkoutUrl = provider
        ? await provider.createCheckout(session)
        : `https://checkout.invalid/${session.id}`
    } catch (error) {
      sessions.delete(session.id)
      return fail(res, 502, 'provider_error', error.message ?? 'Prestataire injoignable.')
    }

    send(res, 201, {
      sessionId: session.id,
      checkoutUrl,
      amount: session.amount,
      currency: session.currency,
      expiresAt: session.expiresAt
    })
  }

  function subscriptionByProviderId(id) {
    if (!id) return null
    for (const subscription of subscriptions.values()) {
      if (subscription.subscriptionId === id) return subscription
    }
    return null
  }

  function applyCheckoutCompleted(res, event) {
    const data = event.data ?? {}
    const session = sessions.get(data.sessionId)
    if (!session) return fail(res, 404, 'unknown_session', 'Session inconnue.')

    if (data.status !== 'paid') return send(res, 200, { ok: true, activated: false })

    if (data.amount !== session.amount || (data.currency && data.currency !== session.currency)) {
      // Un montant différent de celui du catalogue est un signal d'altération : on refuse
      // et on n'active rien, même si le prestataire dit « payé ».
      return fail(res, 409, 'amount_mismatch', 'Montant ou devise différents de la session.')
    }

    if (session.status === 'paid') return send(res, 200, { ok: true, duplicate: true })

    session.status = 'paid'
    const duration = session.period === 'yearly' ? 365 * DAY : 30 * DAY
    subscriptions.set(session.userId, {
      userId: session.userId,
      planId: session.planId,
      period: session.period,
      status: 'active',
      startedAt: now(),
      renewsAt: now() + duration,
      customerId: data.customerId ?? null,
      subscriptionId: data.subscriptionId ?? null
    })
    persist()
    return send(res, 200, { ok: true, activated: true })
  }

  function applyRenewal(res, event) {
    const data = event.data ?? {}
    const subscription = subscriptionByProviderId(data.subscriptionId)
    if (!subscription) return send(res, 200, { ok: true, ignored: true })

    subscription.status = 'active'
    subscription.renewsAt = data.renewsAt
      ?? now() + (subscription.period === 'yearly' ? 365 * DAY : 30 * DAY)
    persist()
    return send(res, 200, { ok: true, renewed: true })
  }

  function applyCancellation(res, event) {
    const data = event.data ?? {}
    const subscription = subscriptionByProviderId(data.subscriptionId)
    if (!subscription) return send(res, 200, { ok: true, ignored: true })

    subscription.status = 'cancelled'
    if (data.renewsAt) subscription.renewsAt = data.renewsAt
    persist()
    return send(res, 200, { ok: true, cancelled: true })
  }

  async function handleWebhook(req, res) {
    const raw = await readBody(req)

    let event
    try {
      if (provider?.verifyWebhook) {
        event = provider.verifyWebhook(raw, req.headers)
      } else if (signatureMatches(webhookSecret, req.headers['x-streamshere-signature'], raw, now())) {
        event = JSON.parse(raw)
      } else {
        return fail(res, 401, 'bad_signature', 'Signature absente, invalide ou expirée.')
      }
    } catch (error) {
      return fail(res, 401, 'bad_signature', error.message ?? 'Signature invalide.')
    }

    if (!event?.id) return fail(res, 400, 'bad_request', 'Évènement sans identifiant.')
    if (handledEvents.has(event.id)) return send(res, 200, { ok: true, duplicate: true })
    handledEvents.add(event.id)
    persist()

    switch (event.type) {
      case 'checkout.completed':
        return applyCheckoutCompleted(res, event)
      case 'subscription.renewed':
        return applyRenewal(res, event)
      case 'subscription.cancelled':
        return applyCancellation(res, event)
      default:
        return send(res, 200, { ok: true, ignored: true })
    }
  }

  async function handleSubscription(req, res) {
    const user = await authenticate(req)
    if (!user) return fail(res, 401, 'unauthorized', 'Jeton manquant ou invalide.')

    const subscription = subscriptions.get(user.userId)
    if (!subscription) {
      return send(res, 200, { status: 'none', planId: null, period: null, renewsAt: null })
    }
    send(res, 200, subscription)
  }

  const routes = [
    ['GET', '/v1/shop/plans', handlePlans],
    ['POST', '/v1/shop/session', handleSession],
    ['POST', '/v1/webhooks/payments', handleWebhook],
    ['GET', '/v1/subscriptions/me', handleSubscription]
  ]

  const server = createServer(async (req, res) => {
    const path = new URL(req.url, 'http://localhost').pathname
    const route = routes.find(([method, routePath]) => method === req.method && routePath === path)
    if (!route) return fail(res, 404, 'not_found', 'Route inconnue.')

    try {
      await route[2](req, res)
    } catch (error) {
      fail(res, 500, 'server_error', error.message ?? 'Erreur interne.')
    }
  })

  return {
    server,
    state: { sessions, subscriptions, handledEvents },
    signEvent(event, timestamp = Math.floor(now() / 1000)) {
      const body = JSON.stringify(event)
      return { body, signature: `t=${timestamp},v1=${sign(webhookSecret, timestamp, body)}` }
    }
  }
}
