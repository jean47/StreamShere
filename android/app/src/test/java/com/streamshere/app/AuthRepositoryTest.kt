package com.streamshere.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.auth.AuthRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AuthRepositoryTest {

    private fun repository() = AuthRepository(ApplicationProvider.getApplicationContext())

    @Test
    fun registrationRejectsInvalidFields() {
        val repo = repository()
        assertEquals(
            "Le nom doit contenir au moins 2 caractères.",
            repo.register("J", "jean@example.com", "motdepasse", "motdepasse")
        )
        assertEquals(
            "Cette adresse e-mail n'est pas valide.",
            repo.register("Jean", "jean", "motdepasse", "motdepasse")
        )
        assertEquals(
            "Le mot de passe doit contenir au moins 8 caractères.",
            repo.register("Jean", "jean@example.com", "court", "court")
        )
        assertEquals(
            "Les deux mots de passe ne correspondent pas.",
            repo.register("Jean", "jean@example.com", "motdepasse", "autrechose")
        )
    }

    @Test
    fun registrationThenCodeVerificationOpensTheSession() {
        val repo = repository()
        assertNull(repo.register("Jean", "jean@example.com", "motdepasse", "motdepasse"))
        assertEquals(
            "Un compte existe déjà avec cette adresse.",
            repo.register("Jean", "jean@example.com", "motdepasse", "motdepasse")
        )
        assertEquals("Mot de passe incorrect.", repo.checkPassword("jean@example.com", "faux"))
        assertNull(repo.checkPassword("jean@example.com", "motdepasse"))

        val code = repo.startCode("jean@example.com")
        assertEquals(6, code.length)
        assertNotNull(repo.verifyCode("jean@example.com", "000000"))
        assertNull(repo.verifyCode("jean@example.com", code))
        assertNotNull(repo.verifyCode("jean@example.com", code))

        repo.signIn("jean@example.com")
        assertEquals("Jean", repo.session()?.name)
        repo.signOut()
        assertNull(repo.session())
    }

    @Test
    fun guestSessionIsRecognised() {
        val repo = repository()
        repo.signInGuest()
        assertEquals("@invite", repo.session()?.handle)
    }
}
