package com.streamshere.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import com.streamshere.app.auth.AuthOutcome
import com.streamshere.app.auth.AuthRepository
import com.streamshere.app.auth.SupabaseTokens
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AuthRepositoryTest {

    private fun repository() = AuthRepository(ApplicationProvider.getApplicationContext())

    @Test
    fun lesChampsInvalidesSontRefusesAvantToutAppelReseau() = runBlocking {
        val repo = repository()

        val nomTropCourt = repo.register("J", "jean@exemple.fr", "MotDePasse1", "MotDePasse1")
        assertTrue(nomTropCourt is AuthOutcome.Failed)
        assertTrue((nomTropCourt as AuthOutcome.Failed).message.contains("nom"))

        val emailInvalide = repo.register("Jean", "pas-un-email", "MotDePasse1", "MotDePasse1")
        assertTrue((emailInvalide as AuthOutcome.Failed).message.contains("adresse"))

        val tropCourt = repo.register("Jean", "jean@exemple.fr", "Mot1", "Mot1")
        assertTrue((tropCourt as AuthOutcome.Failed).message.contains("8 caractères"))

        val sansMajuscule = repo.register("Jean", "jean@exemple.fr", "motdepasse1", "motdepasse1")
        assertTrue((sansMajuscule as AuthOutcome.Failed).message.contains("majuscule"))

        val sansChiffre = repo.register("Jean", "jean@exemple.fr", "MotDePasse", "MotDePasse")
        assertTrue((sansChiffre as AuthOutcome.Failed).message.contains("chiffre"))

        val different = repo.register("Jean", "jean@exemple.fr", "MotDePasse1", "MotDePasse2")
        assertTrue((different as AuthOutcome.Failed).message.contains("correspondent"))
    }

    @Test
    fun laSessionInviteEstReconnueEtNExposeAucunJeton() = runBlocking {
        val repo = repository()
        repo.signInGuest()

        val session = repo.session()
        assertEquals(AuthRepository.GUEST, session?.email)
        assertNull("un invité ne doit jamais obtenir de jeton de paiement", repo.accessToken())

        repo.clearLocalSession()
        assertNull(repo.session())
    }

    @Test
    fun unJetonIllisibleNeDonnePasDeSession() {
        assertNull(SupabaseTokens.parseSession("{}", 0L))
        assertNull(SupabaseTokens.parseSession("pas du json", 0L))
    }

    @Test
    fun uneSessionValideEstDecodee() {
        val payload = """
            {"access_token":"jeton-abc","refresh_token":"refresh-abc","expires_in":3600,
             "user":{"id":"u-1","email":"jean@exemple.fr","user_metadata":{"name":"Jean"}}}
        """.trimIndent()

        val session = SupabaseTokens.parseSession(payload, 1_000_000L)
        assertEquals("jeton-abc", session?.accessToken)
        assertEquals("refresh-abc", session?.refreshToken)
        assertEquals("u-1", session?.userId)
        assertEquals("jean@exemple.fr", session?.email)
        assertEquals("Jean", session?.name)
        assertEquals(1_000_000L + 3_600_000L, session?.expiresAtMs)
    }

    @Test
    fun unJetonProcheDeLExpirationDoitEtreRafraichi() {
        assertTrue(SupabaseTokens.isExpiring(expiresAtMs = 1_000_000L, nowMs = 950_000L))
        assertFalse(SupabaseTokens.isExpiring(expiresAtMs = 1_000_000L, nowMs = 500_000L))
    }

    @Test
    fun lesMessagesDErreurSupabaseSontTraduits() {
        assertEquals(
            "Adresse ou mot de passe incorrect.",
            SupabaseTokens.errorMessage("""{"msg":"Invalid login credentials"}""")
        )
        assertEquals(
            "Un compte existe déjà avec cette adresse.",
            SupabaseTokens.errorMessage("""{"msg":"User already registered"}""")
        )
        assertEquals(
            "Confirme ton adresse e-mail avant de te connecter.",
            SupabaseTokens.errorMessage("""{"msg":"Email not confirmed"}""")
        )
        assertEquals(
            "Connexion au service impossible. Vérifie ta connexion.",
            SupabaseTokens.errorMessage("reseau indisponible")
        )
    }

    @Test
    fun lesPseudoSontDeduitsDuNom() {
        assertEquals("@jean", AuthRepository.handleFor("Jean"))
        assertEquals("@jean.dupont", AuthRepository.handleFor("Jean Dupont"))
        assertEquals("@streamer", AuthRepository.handleFor("   "))
    }
}
