/**
 * Limitation de débit à fenêtre fixe, par clé (identifiant utilisateur, adresse IP…).
 * Volontairement en mémoire : le serveur tourne en un seul processus derrière nginx,
 * qui applique sa propre limite en amont. Un compteur partagé demanderait Redis, donc
 * une dépendance, pour un gain nul à cette échelle.
 */
export function createRateLimiter({ limit, windowMs, now = Date.now, maxKeys = 10_000 }) {
  if (!Number.isInteger(limit) || limit < 1) throw new Error('limit doit être un entier positif')
  if (!Number.isFinite(windowMs) || windowMs < 1) throw new Error('windowMs doit être positif')

  const windows = new Map()

  function prune(current) {
    for (const [key, entry] of windows) {
      if (current >= entry.resetAt) windows.delete(key)
    }
  }

  function check(key) {
    const current = now()
    const entry = windows.get(key)

    if (!entry || current >= entry.resetAt) {
      if (windows.size >= maxKeys) prune(current)
      windows.set(key, { count: 1, resetAt: current + windowMs })
      return { allowed: true, remaining: limit - 1, retryAfterSeconds: 0 }
    }

    if (entry.count >= limit) {
      return {
        allowed: false,
        remaining: 0,
        retryAfterSeconds: Math.max(1, Math.ceil((entry.resetAt - current) / 1000))
      }
    }

    entry.count += 1
    return { allowed: true, remaining: limit - entry.count, retryAfterSeconds: 0 }
  }

  return {
    check,
    reset: () => windows.clear(),
    get size() {
      return windows.size
    }
  }
}
