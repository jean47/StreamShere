package com.streamshere.app.auth

import android.content.Context
import android.content.SharedPreferences

/**
 * Stocke les jetons chiffrés. Compatible avec les installations 0.9.6 : les valeurs en clair
 * déjà présentes sont relues, puis réécrites chiffrées, sans déconnecter l'utilisateur.
 *
 * Si le Keystore est indisponible (appareil ancien, émulateur), `cipher` vaut `null` et les
 * valeurs restent en clair : mieux vaut une session qui survit qu'une déconnexion forcée.
 * `isEncrypted` expose ce choix pour la journalisation.
 */
class SecureTokenStore(
    context: Context,
    private val cipher: TokenCipher? = runCatching {
        AesGcmCipher(KeystoreKeyProvider().key())
    }.getOrNull()
) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)

    val isEncrypted: Boolean get() = cipher != null

    fun put(name: String, value: String?) {
        if (value == null) {
            prefs.edit().remove(name).apply()
            return
        }
        val stored = cipher?.let { runCatching { PREFIX + it.encrypt(value) }.getOrNull() } ?: value
        prefs.edit().putString(name, stored).apply()
    }

    /** Relit une valeur ; une valeur 0.9.6 en clair est migrée au passage. */
    fun get(name: String): String? {
        val stored = prefs.getString(name, null) ?: return null
        if (!stored.startsWith(PREFIX)) {
            if (cipher != null) put(name, stored)
            return stored
        }
        val decrypted = cipher?.let { runCatching { it.decrypt(stored.removePrefix(PREFIX)) }.getOrNull() }
        if (decrypted == null) {
            // Bloc illisible : clé perdue, sauvegarde restaurée sur un autre appareil…
            // On efface plutôt que de laisser une session fantôme.
            prefs.edit().remove(name).apply()
        }
        return decrypted
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        const val PREFIX = "v1:"
    }
}
