import { existsSync, readFileSync, renameSync, writeFileSync, mkdirSync } from 'node:fs'
import { dirname } from 'node:path'

const EMPTY = { sessions: [], subscriptions: [], handledEvents: [] }

/**
 * Persistance sur fichier JSON, sans dépendance : écriture dans un fichier temporaire puis
 * renommage atomique, permissions 600. Suffisant pour des milliers d'abonnements ; le jour où
 * il faudra des requêtes ou plusieurs instances, `createJsonStore` se remplace par SQLite sans
 * toucher au reste (mêmes `load`/`save`).
 */
export function createJsonStore({ path, maxEvents = 500, logger = console } = {}) {
  if (!path) throw new Error('Chemin de stockage manquant.')

  return {
    path,

    load() {
      if (!existsSync(path)) return structuredClone(EMPTY)

      let raw
      try {
        raw = readFileSync(path, 'utf8')
      } catch (error) {
        logger.error(`Stockage illisible (${path}) : ${error.message}`)
        return structuredClone(EMPTY)
      }

      try {
        const parsed = JSON.parse(raw)
        return {
          sessions: Array.isArray(parsed.sessions) ? parsed.sessions : [],
          subscriptions: Array.isArray(parsed.subscriptions) ? parsed.subscriptions : [],
          handledEvents: Array.isArray(parsed.handledEvents) ? parsed.handledEvents : []
        }
      } catch {
        // Fichier corrompu : on le met de côté plutôt que de l'écraser en silence.
        const backup = `${path}.corrompu-${Date.now()}`
        try {
          renameSync(path, backup)
          logger.error(`Stockage corrompu, copie conservée dans ${backup}`)
        } catch (error) {
          logger.error(`Stockage corrompu et non déplaçable : ${error.message}`)
        }
        return structuredClone(EMPTY)
      }
    },

    save(state) {
      const payload = JSON.stringify({
        sessions: state.sessions ?? [],
        subscriptions: state.subscriptions ?? [],
        handledEvents: (state.handledEvents ?? []).slice(-maxEvents)
      })

      mkdirSync(dirname(path), { recursive: true })
      const temporary = `${path}.tmp`
      writeFileSync(temporary, payload, { mode: 0o600 })
      renameSync(temporary, path)
    }
  }
}
