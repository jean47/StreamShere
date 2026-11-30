package com.streamshere.app.data

import java.security.SecureRandom
import java.util.Base64

/**
 * Clés de diffusion : format, génération, masquage. Logique pure, sans Android.
 *
 * Une clé fait 32 octets d'entropie, encodés en base64url sans remplissage (43 caractères).
 */
object BroadcastKeys {

    const val LENGTH_BYTES = 32
    const val VISIBLE_SUFFIX = 4

    fun generate(random: SecureRandom = SecureRandom()): String {
        val bytes = ByteArray(LENGTH_BYTES)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun isValidFormat(key: String): Boolean {
        if (key.length != 43) return false
        return key.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }

    /** Affichage par défaut : tout masqué sauf les quatre derniers caractères. */
    fun mask(key: String): String {
        if (key.length <= VISIBLE_SUFFIX) return "•".repeat(12)
        return "•".repeat(12) + key.takeLast(VISIBLE_SUFFIX)
    }
}
