package com.streamshere.app

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.auth.AesGcmCipher
import com.streamshere.app.auth.AuthResponse
import com.streamshere.app.auth.AuthTransport
import com.streamshere.app.auth.HttpAuthTransport
import com.streamshere.app.auth.SecureTokenStore
import com.streamshere.app.auth.SupabaseAuth
import com.streamshere.app.auth.TokenCipherState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.concurrent.Executors
import javax.crypto.KeyGenerator
import kotlin.coroutines.CoroutineContext

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AuthThreadingTest {

    private lateinit var context: Context

    private class ScriptedTransport : AuthTransport {
        var handler: suspend (String, JSONObject) -> AuthResponse = { _, _ -> AuthResponse(0, "") }
        val paths = mutableListOf<String>()

        override suspend fun post(path: String, body: JSONObject, bearer: String?): AuthResponse {
            paths += path
            return handler(path, body)
        }
    }

    private fun cipher() = AesGcmCipher(KeyGenerator.getInstance("AES").apply { init(256) }.generateKey())

    private fun store() = SecureTokenStore(context, TokenCipherState.Ready(cipher()))

    private fun supabase(transport: AuthTransport, tokens: SecureTokenStore = store()) =
        SupabaseAuth(context, transport, tokens)

    private fun prefs() = context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)

    private fun sessionJson(token: String, expiresIn: Long = 3600) =
        """{"access_token":"$token","refresh_token":"refresh-$token","expires_in":$expiresIn,
            "user":{"id":"u-1","email":"jean@exemple.fr","user_metadata":{"name":"Jean"}}}""".trimIndent()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs().edit().clear().commit()
    }

    @Test
    fun lesAppelsReseauNeTournentPasSurLeThreadPrincipal() {
        val main = Looper.getMainLooper().thread
        val executor = Executors.newSingleThreadExecutor()
        val io = executor.asCoroutineDispatcher()
        val guarded = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                io.dispatch(context, Runnable {
                    assertNotSame("l'I/O ne doit jamais tourner sur le thread principal", main, Thread.currentThread())
                    block.run()
                })
            }
        }

        val response = runBlocking {
            HttpAuthTransport("http://127.0.0.1:1", "cle-de-test", guarded).post("/token", JSONObject())
        }

        assertEquals("un échec réseau est signalé sans exception", 0, response.status)
        assertEquals("aucun message technique ne doit remonter", "", response.body)
        executor.shutdown()
    }

    @Test
    fun unePanneReseauNeDetruitPasLaSession() = runTest {
        val transport = ScriptedTransport()
        val auth = supabase(transport)
        transport.handler = { _, _ -> AuthResponse(200, sessionJson("jeton", expiresIn = 0)) }
        assertTrue(auth.signIn("jean@exemple.fr", "MotDePasse1").isSuccess)

        transport.handler = { _, _ -> AuthResponse(0, "") }
        assertNull("la session expirée n'est pas rendue", auth.currentSession())

        val stored = prefs().getString("access_token", null)
        assertNotNull("les jetons doivent survivre à une panne réseau", stored)
        assertTrue(stored!!.startsWith(SecureTokenStore.PREFIX))
    }

    @Test
    fun unRefusDefinitifEffaceLaSession() = runTest {
        val transport = ScriptedTransport()
        val auth = supabase(transport)
        transport.handler = { _, _ -> AuthResponse(200, sessionJson("jeton", expiresIn = 0)) }
        auth.signIn("jean@exemple.fr", "MotDePasse1")

        transport.handler = { _, _ -> AuthResponse(401, """{"msg":"Invalid Refresh Token"}""") }
        assertNull(auth.currentSession())
        assertNull("un refus définitif efface la session", prefs().getString("access_token", null))
    }

    @Test
    fun unSeulRafraichissementConcurrent() = runTest {
        val transport = ScriptedTransport()
        var refreshes = 0
        transport.handler = { path, _ ->
            if (path.contains("grant_type=password")) {
                AuthResponse(200, sessionJson("jeton-initial", expiresIn = 0))
            } else {
                refreshes += 1
                delay(50)
                AuthResponse(200, sessionJson("jeton-rafraichi"))
            }
        }
        val auth = supabase(transport)
        auth.signIn("jean@exemple.fr", "MotDePasse1").getOrThrow()

        coroutineScope { repeat(10) { launch { auth.accessToken() } } }

        assertEquals("un seul appel de rafraîchissement pour dix demandes", 1, refreshes)
    }

    @Test
    fun aucunMessageTechniqueNEstAffiche() = runTest {
        val transport = ScriptedTransport()
        val auth = supabase(transport)
        transport.handler = { _, _ -> AuthResponse(0, "") }

        val message = auth.signIn("jean@exemple.fr", "MotDePasse1").exceptionOrNull()?.message.orEmpty()

        assertEquals("Connexion au service impossible. Vérifie ta connexion.", message)
        assertFalse(message.contains("Exception"))
        assertFalse(message.contains("NetworkOnMainThread"))
    }

    @Test
    fun uneConnexionReussieStockeLaSession() = runTest {
        val transport = ScriptedTransport()
        val auth = supabase(transport)
        transport.handler = { _, _ -> AuthResponse(200, sessionJson("jeton-initial")) }

        assertTrue(auth.signIn("jean@exemple.fr", "MotDePasse1").isSuccess)

        assertTrue(prefs().getString("access_token", null)!!.startsWith(SecureTokenStore.PREFIX))
        assertEquals("jeton-initial", auth.accessToken())
    }

    @Test
    fun laDeconnexionEffaceLocalementSansReseau() = runTest {
        val transport = ScriptedTransport()
        val auth = supabase(transport)
        transport.handler = { _, _ -> AuthResponse(200, sessionJson("jeton-initial")) }
        auth.signIn("jean@exemple.fr", "MotDePasse1")
        val appelsAvant = transport.paths.size

        val token = auth.clearLocalSession()

        assertEquals("jeton-initial", token)
        assertNull(prefs().getString("access_token", null))
        assertEquals("aucun appel réseau pendant la déconnexion locale", appelsAvant, transport.paths.size)
    }

    @Test
    fun uneErreurDeStockageGardeLaSessionEnMemoire() = runTest {
        val transport = ScriptedTransport()
        val sansKeystore = SecureTokenStore(context, TokenCipherState.Unavailable("test"))
        val auth = supabase(transport, sansKeystore)
        transport.handler = { _, _ -> AuthResponse(200, sessionJson("jeton-initial")) }

        assertTrue(auth.signIn("jean@exemple.fr", "MotDePasse1").isSuccess)

        assertEquals("la session reste utilisable en mémoire", "jeton-initial", auth.accessToken())
        assertNull("rien n'est écrit sur le disque", prefs().getString("access_token", null))
        assertNotNull("l'interface doit pouvoir prévenir", auth.storageWarning)
    }
}
