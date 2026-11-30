package com.streamshere.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Conservation locale de la clé de diffusion.
 *
 * La clé n'est jamais écrite en clair : elle est chiffrée en AES-GCM avec une clé symétrique
 * générée dans l'Android Keystore, qui n'en sort pas et n'est pas exportable. Une copie du fichier
 * de préférences ne suffit donc pas à récupérer la clé.
 */
class BroadcastKeyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("broadcast", Context.MODE_PRIVATE)

    fun isRevoked(): Boolean = prefs.getBoolean(KEY_REVOKED, false)

    fun createdAt(): Long = prefs.getLong(KEY_CREATED, 0L)

    fun hasKey(): Boolean = prefs.contains(KEY_CIPHER)

    /** Renvoie la clé en clair, pour un usage immédiat (copie dans le presse-papiers, connexion). */
    fun key(): String? = prefs.getString(KEY_CIPHER, null)?.let { cipherText ->
        runCatching { decrypt(cipherText) }.getOrNull()
    }

    fun maskedKey(): String = key()?.let { BroadcastKeys.mask(it) } ?: "—"

    fun ensureKey(): String = key() ?: regenerate()

    fun regenerate(): String {
        val fresh = BroadcastKeys.generate()
        prefs.edit()
            .putString(KEY_CIPHER, encrypt(fresh))
            .putLong(KEY_CREATED, System.currentTimeMillis())
            .putBoolean(KEY_REVOKED, false)
            .apply()
        return fresh
    }

    fun revoke() {
        prefs.edit()
            .remove(KEY_CIPHER)
            .putBoolean(KEY_REVOKED, true)
            .apply()
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val payload = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val (ivPart, payloadPart) = stored.split(":", limit = 2)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey(),
            GCMParameterSpec(128, Base64.decode(ivPart, Base64.NO_WRAP))
        )
        val plain = cipher.doFinal(Base64.decode(payloadPart, Base64.NO_WRAP))
        return String(plain, Charsets.UTF_8)
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "streamshere.broadcast.streamkey"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_CIPHER = "key_cipher"
        const val KEY_CREATED = "key_created_at"
        const val KEY_REVOKED = "key_revoked"
    }
}
