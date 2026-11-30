package com.streamshere.app.auth

import android.content.Context
import android.content.SharedPreferences

/**
 * Stocke les jetons chiffrés, jamais en clair.
 *
 * Une valeur 0.9.6 en clair est relue puis réécrite chiffrée, sans déconnecter l'utilisateur.
 * Si le chiffrement est indisponible, la valeur reste utilisable pour la session en cours mais
 * quitte le disque : le repli n'est jamais une écriture en clair. `isEncrypted` expose l'état
 * pour l'interface.
 */
class SecureTokenStore(
    context: Context,
    state: TokenCipherState = KeystoreTokenCipher.state()
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)

    private val cipher: TokenCipher? = (state as? TokenCipherState.Ready)?.cipher

    val isEncrypted: Boolean get() = cipher != null

    val unavailableReason: String? = (state as? TokenCipherState.Unavailable)?.cause

    /** Vrai quand un bloc existant n'a pas pu être relu : la session doit être refaite. */
    var needsReauthentication: Boolean = false
        private set

    /** Écrit une valeur chiffrée. Échoue explicitement si le chiffrement est indisponible. */
    fun put(name: String, value: String?): Result<Unit> {
        if (value == null) {
            prefs.edit().remove(name).apply()
            return Result.success(Unit)
        }
        val blob = encrypt(value) ?: return Result.failure(unavailable())
        prefs.edit().putString(name, blob).apply()
        return Result.success(Unit)
    }

    /** Écrit plusieurs valeurs en une seule fois : rien n'est écrit si l'une échoue. */
    fun putAll(values: Map<String, String?>): Result<Unit> {
        val editor = prefs.edit()
        for ((name, value) in values) {
            if (value == null) {
                editor.remove(name)
                continue
            }
            val blob = encrypt(value) ?: return Result.failure(unavailable())
            editor.putString(name, blob)
        }
        editor.apply()
        return Result.success(Unit)
    }

    /** Relit une valeur ; une valeur 0.9.6 en clair est migrée au passage. */
    fun get(name: String): String? {
        val stored = prefs.getString(name, null) ?: return null
        if (!stored.startsWith(PREFIX)) {
            // Valeur 0.9.6 : relue pour ne pas déconnecter, puis réécrite chiffrée si possible.
            if (cipher != null && put(name, stored).isSuccess) return stored
            prefs.edit().remove(name).apply()
            return stored
        }
        val plain = runCatching { cipher?.decrypt(stored.removePrefix(PREFIX)) }.getOrNull()
        if (plain == null) {
            // Bloc illisible : clé perdue, bloc altéré… On efface plutôt que de laisser
            // une session fantôme, et on signale qu'une reconnexion est nécessaire.
            needsReauthentication = true
            prefs.edit().remove(name).apply()
        }
        return plain
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun encrypt(value: String): String? {
        val active = cipher ?: return null
        return runCatching { PREFIX + active.encrypt(value) }.getOrNull()
    }

    private fun unavailable(): TokenStorageException =
        TokenStorageException("Keystore indisponible (${unavailableReason ?: "inconnu"})")

    companion object {
        const val PREFIX = "v1:"
    }
}
