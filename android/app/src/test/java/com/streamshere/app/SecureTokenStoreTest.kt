package com.streamshere.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.auth.AesGcmCipher
import com.streamshere.app.auth.SecureTokenStore
import com.streamshere.app.auth.TokenCipher
import com.streamshere.app.auth.TokenCipherState
import com.streamshere.app.auth.TokenStorageException
import com.streamshere.app.update.Sha256
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import javax.crypto.KeyGenerator

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SecureTokenStoreTest {

    private lateinit var context: Context

    private fun cipher() = AesGcmCipher(KeyGenerator.getInstance("AES").apply { init(256) }.generateKey())

    private fun prefs() =
        context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)

    private fun stored(name: String): String? = prefs().getString(name, null)

    private class FailingCipher(private val failEncrypt: Boolean = true, private val failDecrypt: Boolean = true) : TokenCipher {
        override fun encrypt(plain: String): String {
            if (failEncrypt) throw TokenStorageException("chiffrement de test")
            return "v1:pas-un-vrai-chiffre"
        }

        override fun decrypt(blob: String): String {
            if (failDecrypt) throw TokenStorageException("déchiffrement de test")
            return "jeton-secret"
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs().edit().clear().commit()
    }

    @Test
    fun unJetonChiffreSeRelit() {
        val store = SecureTokenStore(context, TokenCipherState.Ready(cipher()))
        assertTrue(store.put("access_token", "jeton-secret").isSuccess)

        assertEquals("jeton-secret", store.get("access_token"))
        assertTrue(store.isEncrypted)
    }

    @Test
    fun leFichierDePreferencesNeContientPasLeJetonEnClair() {
        val store = SecureTokenStore(context, TokenCipherState.Ready(cipher()))
        store.put("access_token", "jeton-secret")

        val raw = stored("access_token")
        assertNotEquals("jeton-secret", raw)
        assertTrue("la valeur stockée doit être marquée chiffrée", raw!!.startsWith(SecureTokenStore.PREFIX))
        assertFalse(raw.contains("jeton-secret"))
    }

    @Test
    fun unJetonDeLaVersionPrecedenteEstMigreSansDeconnexion() {
        prefs().edit().putString("access_token", "jeton-0.9.6").putString("refresh_token", "refresh-0.9.6").commit()

        val store = SecureTokenStore(context, TokenCipherState.Ready(cipher()))
        assertEquals("jeton-0.9.6", store.get("access_token"))
        assertEquals("refresh-0.9.6", store.get("refresh_token"))

        val migre = stored("access_token")
        assertTrue("la valeur doit avoir été réécrite chiffrée", migre!!.startsWith(SecureTokenStore.PREFIX))
    }

    @Test
    fun unBlocAltereEstRefuseEtEfface() {
        val store = SecureTokenStore(context, TokenCipherState.Ready(cipher()))
        store.put("access_token", "jeton-secret")

        val altere = stored("access_token")!!.dropLast(6) + "AAAAAA"
        prefs().edit().putString("access_token", altere).commit()

        assertNull("un chiffré modifié ne doit jamais rendre un jeton", store.get("access_token"))
        assertNull(stored("access_token"))
        assertTrue("l'interface doit savoir qu'une reconnexion est nécessaire", store.needsReauthentication)
    }

    @Test
    fun sansKeystoreRienNEstEcritEnClair() {
        val store = SecureTokenStore(context, TokenCipherState.Unavailable("test"))

        val result = store.put("access_token", "jeton-en-clair")

        assertTrue("l'écriture doit échouer explicitement", result.isFailure)
        assertNull("aucune valeur ne doit être persistée", stored("access_token"))
        assertTrue("les préférences doivent rester vides", prefs().all.isEmpty())
        assertFalse(store.isEncrypted)
        assertEquals("test", store.unavailableReason)
    }

    @Test
    fun uneErreurDeChiffrementNEcrasePasLaValeurPrecedente() {
        SecureTokenStore(context, TokenCipherState.Ready(cipher())).put("access_token", "jeton-initial")
        val avant = stored("access_token")

        val store = SecureTokenStore(context, TokenCipherState.Ready(FailingCipher()))
        val result = store.put("access_token", "jeton-nouveau")

        assertTrue(result.isFailure)
        assertEquals("le chiffré précédent doit rester intact", avant, stored("access_token"))
        assertFalse(stored("access_token")!!.contains("jeton-nouveau"))
    }

    @Test
    fun uneCleInvalideeEffaceLeBlocEtSignaleLaReconnexion() {
        SecureTokenStore(context, TokenCipherState.Ready(cipher())).put("access_token", "jeton-secret")
        assertTrue(stored("access_token")!!.startsWith(SecureTokenStore.PREFIX))

        val store = SecureTokenStore(context, TokenCipherState.Ready(FailingCipher(failEncrypt = false)))

        assertNull(store.get("access_token"))
        assertNull(stored("access_token"))
        assertTrue(store.needsReauthentication)
    }

    @Test
    fun uneValeurEnClairEstRetireeQuandLeChiffrementEstIndisponible() {
        prefs().edit().putString("access_token", "jeton-0.9.6").commit()

        val store = SecureTokenStore(context, TokenCipherState.Unavailable("test"))

        assertEquals("la session en cours reste utilisable", "jeton-0.9.6", store.get("access_token"))
        assertNull("plus aucun jeton en clair ne doit rester sur le disque", stored("access_token"))
    }

    @Test
    fun aucunJetonEnClairQuelleQueSoitLIssue() {
        val states = listOf(
            TokenCipherState.Ready(cipher()),
            TokenCipherState.Ready(FailingCipher()),
            TokenCipherState.Unavailable("test")
        )

        for (state in states) {
            prefs().edit().clear().commit()
            SecureTokenStore(context, state).put("access_token", "jeton-secret")
            assertFalse(
                "aucune valeur en clair ne doit être écrite (${state.javaClass.simpleName})",
                prefs().all.values.any { it == "jeton-secret" }
            )
        }
    }

    @Test
    fun lEmpreinteSha256CorrespondALaReference() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Sha256.of("abc".toByteArray())
        )
        assertTrue(Sha256.matches("BA7816BF8F01CFEA414140DE5DAE2223B00361A396177A9CB410FF61F20015AD",
            Sha256.of("abc".toByteArray())))
        assertFalse(Sha256.matches("", Sha256.of("abc".toByteArray())))
        assertFalse(Sha256.matches("ba7816bf", Sha256.of("abc".toByteArray())))
        assertFalse(Sha256.matches("0".repeat(64), Sha256.of("abc".toByteArray())))
    }
}
