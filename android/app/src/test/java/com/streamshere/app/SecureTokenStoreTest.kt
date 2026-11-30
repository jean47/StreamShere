package com.streamshere.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.auth.AesGcmCipher
import com.streamshere.app.auth.SecureTokenStore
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

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun unJetonChiffreSeRelit() {
        val store = SecureTokenStore(context, cipher())
        store.put("access_token", "jeton-secret")

        assertEquals("jeton-secret", store.get("access_token"))
        assertTrue(store.isEncrypted)
    }

    @Test
    fun leFichierDePreferencesNeContientPasLeJetonEnClair() {
        val store = SecureTokenStore(context, cipher())
        store.put("access_token", "jeton-secret")

        val raw = context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)
            .getString("access_token", null)
        assertNotEquals("jeton-secret", raw)
        assertTrue("la valeur stockée doit être marquée chiffrée", raw!!.startsWith(SecureTokenStore.PREFIX))
        assertFalse(raw.contains("jeton-secret"))
    }

    @Test
    fun unJetonDeLaVersionPrecedenteEstMigreSansDeconnexion() {
        val prefs = context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)
        prefs.edit().putString("access_token", "jeton-0.9.6").putString("refresh_token", "refresh-0.9.6").commit()

        val store = SecureTokenStore(context, cipher())
        assertEquals("jeton-0.9.6", store.get("access_token"))
        assertEquals("refresh-0.9.6", store.get("refresh_token"))

        val migre = prefs.getString("access_token", null)
        assertTrue("la valeur doit avoir été réécrite chiffrée", migre!!.startsWith(SecureTokenStore.PREFIX))
    }

    @Test
    fun unBlocAltereEstRefuseEtEfface() {
        val store = SecureTokenStore(context, cipher())
        store.put("access_token", "jeton-secret")

        val prefs = context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)
        val altere = prefs.getString("access_token", null)!!.dropLast(6) + "AAAAAA"
        prefs.edit().putString("access_token", altere).commit()

        assertNull("un chiffré modifié ne doit jamais rendre un jeton", store.get("access_token"))
        assertNull(prefs.getString("access_token", null))
    }

    @Test
    fun sansClesterLesJetonsRestentLisibles() {
        val store = SecureTokenStore(context, cipher = null)
        store.put("access_token", "jeton-en-clair")

        assertEquals("jeton-en-clair", store.get("access_token"))
        assertFalse(store.isEncrypted)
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
