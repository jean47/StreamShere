package com.streamshere.app.auth

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface TokenCipher {
    fun encrypt(plain: String): String
    fun decrypt(blob: String): String
}

/**
 * Échec du chiffrement. N'est jamais contourné par une écriture en clair : l'appelant
 * décide de garder la session en mémoire ou de la laisser expirer.
 */
class TokenStorageException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** État du chiffrement, résolu une fois au démarrage. */
sealed interface TokenCipherState {
    data class Ready(val cipher: TokenCipher) : TokenCipherState
    data class Unavailable(val cause: String) : TokenCipherState
}

/**
 * AES-GCM. La clé vit dans le Keystore matériel quand la puce en propose un : elle ne sort
 * jamais de l'appareil, n'est pas sauvegardée, et un fichier de préférences volé ne livre
 * qu'un bloc chiffré. GCM authentifie le chiffré : une valeur modifiée lève une exception
 * au lieu de rendre un jeton falsifié.
 */
class AesGcmCipher(private val key: SecretKey) : TokenCipher {

    override fun encrypt(plain: String): String = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(cipher.iv + body, Base64.NO_WRAP)
    } catch (error: Exception) {
        throw TokenStorageException("chiffrement impossible", error)
    }

    override fun decrypt(blob: String): String {
        val raw = try {
            Base64.decode(blob, Base64.NO_WRAP)
        } catch (error: Exception) {
            throw TokenStorageException("bloc chiffré illisible", error)
        }
        if (raw.size <= IV_BYTES) throw TokenStorageException("bloc chiffré trop court")
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, raw, 0, IV_BYTES))
            String(cipher.doFinal(raw, IV_BYTES, raw.size - IV_BYTES), Charsets.UTF_8)
        } catch (error: AEADBadTagException) {
            throw TokenStorageException("bloc chiffré altéré", error)
        } catch (error: Exception) {
            throw TokenStorageException("déchiffrement impossible", error)
        }
    }

    companion object {
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
    }
}

/** Clé AES générée une fois dans l'AndroidKeyStore, sous l'alias donné. */
class KeystoreKeyProvider(private val alias: String = "streamshere_tokens") {

    fun key(): SecretKey {
        val store = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (store.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val PROVIDER = "AndroidKeyStore"
    }
}

/** Résout l'état du Keystore sans lever : le repli est décidé par l'appelant. */
object KeystoreTokenCipher {

    fun state(alias: String = "streamshere_tokens"): TokenCipherState = try {
        TokenCipherState.Ready(AesGcmCipher(KeystoreKeyProvider(alias).key()))
    } catch (error: Exception) {
        TokenCipherState.Unavailable(error.javaClass.simpleName)
    }
}
