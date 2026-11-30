import { createHmac, timingSafeEqual } from 'node:crypto'

const SIGNATURE_TOLERANCE = 5 * 60_000

/** Encode un objet en formulaire à clés imbriquées, comme l'attend l'API Stripe. */
export function encodeForm(value, prefix = '') {
  const pairs = []
  for (const [key, item] of Object.entries(value)) {
    if (item === undefined || item === null) continue
    const name = prefix ? `${prefix}[${key}]` : key
    if (typeof item === 'object') {
      pairs.push(encodeForm(item, name))
    } else {
      pairs.push(`${encodeURIComponent(name)}=${encodeURIComponent(String(item))}`)
    }
  }
  return pairs.filter(Boolean).join('&')
}

/**
 * Vérifie l'en-tête `Stripe-Signature` : `t=<horodatage>,v1=<hmac>` sur `<t>.<corps brut>`.
 * Plusieurs `v1` peuvent coexister pendant une rotation de secret ; un seul doit correspondre.
 */
export function verifyStripeSignature(rawBody, header, secret, now = Date.now()) {
  if (typeof header !== 'string') throw new Error('Signature Stripe absente.')

  let timestamp = null
  const signatures = []
  for (const chunk of header.split(',')) {
    const [key, value] = chunk.split('=').map((part) => part?.trim())
    if (key === 't') timestamp = Number(value)
    if (key === 'v1' && value) signatures.push(value)
  }

  if (!Number.isFinite(timestamp) || signatures.length === 0) {
    throw new Error('Signature Stripe illisible.')
  }
  if (Math.abs(now - timestamp * 1000) > SIGNATURE_TOLERANCE) {
    throw new Error('Signature Stripe expirée.')
  }

  const expected = Buffer.from(
    createHmac('sha256', secret).update(`${timestamp}.${rawBody}`).digest('hex'),
    'hex'
  )
  const valid = signatures.some((candidate) => {
    const received = Buffer.from(candidate, 'hex')
    return received.length === expected.length && timingSafeEqual(received, expected)
  })

  if (!valid) throw new Error('Signature Stripe invalide.')
}

/**
 * Traduit un évènement Stripe en évènement interne. Ce qui compte pour nous tient en trois
 * lignes : quel abonnement, quel montant, payé ou non.
 */
export function translateStripeEvent(event) {
  const object = event?.data?.object ?? {}

  if (event?.type === 'checkout.session.completed') {
    return {
      id: event.id,
      type: 'checkout.completed',
      data: {
        sessionId: object.client_reference_id ?? object.metadata?.session_id ?? null,
        amount: object.amount_total,
        currency: (object.currency ?? '').toUpperCase(),
        status: ['paid', 'no_payment_required'].includes(object.payment_status) ? 'paid' : 'failed',
        customerId: object.customer ?? null,
        subscriptionId: object.subscription ?? null
      }
    }
  }

  if (event?.type === 'invoice.paid') {
    const line = object.lines?.data?.[0] ?? {}
    const periodEnd = line.period?.end ?? object.period_end ?? null
    return {
      id: event.id,
      type: 'subscription.renewed',
      data: {
        subscriptionId: object.subscription ?? null,
        amount: object.amount_paid,
        currency: (object.currency ?? '').toUpperCase(),
        renewsAt: periodEnd ? periodEnd * 1000 : null
      }
    }
  }

  if (event?.type === 'customer.subscription.deleted') {
    return {
      id: event.id,
      type: 'subscription.cancelled',
      data: { subscriptionId: object.id ?? null, renewsAt: object.current_period_end ? object.current_period_end * 1000 : null }
    }
  }

  return { id: event?.id ?? 'inconnu', type: 'ignored', data: {} }
}

/**
 * Adaptateur Stripe, sans SDK : deux appels HTTP, rien de plus.
 *
 * `priceIds` associe `premium_monthly`, `premium_yearly`, `creator_monthly`… à des identifiants
 * `price_…` créés dans le tableau de bord. C'est la voie recommandée : un prix Stripe porte
 * `tax_behavior: inclusive`, ce que `price_data` ne permet pas — et nos tarifs sont TTC.
 */
export function createStripeProvider({
  secretKey,
  webhookSecret,
  apiBase = 'https://api.stripe.com',
  priceIds = {},
  successUrl = 'https://streamshere.app/abonnement/merci',
  cancelUrl = 'https://streamshere.app/abonnement/annule',
  fetchImpl = globalThis.fetch,
  now = () => Date.now()
} = {}) {
  if (!secretKey) throw new Error('secretKey Stripe manquante.')
  if (!webhookSecret) throw new Error('webhookSecret Stripe manquant.')

  function lineItemsFor(session) {
    const priceId = priceIds[`${session.planId}_${session.period}`]
    if (priceId) return { 'line_items[0][price]': priceId, 'line_items[0][quantity]': 1 }

    // Repli sans prix préenregistré : le montant part du catalogue interne, jamais du client.
    const interval = session.period === 'yearly' ? 'year' : 'month'
    return {
      'line_items[0][quantity]': 1,
      'line_items[0][price_data][currency]': session.currency.toLowerCase(),
      'line_items[0][price_data][unit_amount]': session.amount,
      'line_items[0][price_data][product_data][name]': `StreamShere ${session.planId}`,
      'line_items[0][price_data][recurring][interval]': interval
    }
  }

  return {
    async createCheckout(session) {
      const body = encodeForm({
        mode: 'subscription',
        success_url: `${successUrl}?session_id={CHECKOUT_SESSION_ID}`,
        cancel_url: cancelUrl,
        client_reference_id: session.id,
        locale: 'fr',
        ...lineItemsFor(session),
        'metadata[session_id]': session.id,
        'metadata[user_id]': session.userId,
        'subscription_data[metadata][session_id]': session.id,
        'subscription_data[metadata][user_id]': session.userId
      })

      const response = await fetchImpl(`${apiBase}/v1/checkout/sessions`, {
        method: 'POST',
        headers: {
          authorization: `Bearer ${secretKey}`,
          'content-type': 'application/x-www-form-urlencoded',
          // Rejouer la même requête ne crée pas deux sessions.
          'idempotency-key': `checkout-${session.id}`
        },
        body
      })

      const payload = await response.json().catch(() => ({}))
      if (!response.ok) {
        throw new Error(`Stripe ${response.status} : ${payload?.error?.message ?? 'refus de la session'}`)
      }
      if (!payload.url) throw new Error('Stripe n’a pas renvoyé d’URL de paiement.')
      return payload.url
    },

    verifyWebhook(rawBody, headers) {
      const header = headers['stripe-signature'] ?? headers['Stripe-Signature']
      verifyStripeSignature(rawBody, header, webhookSecret, now())
      const event = JSON.parse(rawBody)
      return translateStripeEvent(event)
    }
  }
}
