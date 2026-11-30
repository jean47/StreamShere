package com.streamshere.app.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Toute l'authentification passe par le réseau : chaque action lance une coroutine et expose
 * `busy` pendant l'appel. L'interface lit `signedIn` pour naviguer, jamais la valeur de retour.
 * L'I/O est déléguée au transport : le thread principal ne fait que mettre à jour l'état.
 */
class AuthController(
    private val repository: AuthRepository,
    private val scope: CoroutineScope
) {

    var error by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    var account by mutableStateOf(repository.session())
    var signedIn by mutableStateOf(repository.session() != null)
    var confirmationEmail by mutableStateOf("")
    var storageWarning by mutableStateOf<String?>(null)

    fun register(name: String, email: String, password: String, confirm: String) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                when (val outcome = repository.register(name, email, password, confirm)) {
                    is AuthOutcome.SignedIn -> apply(outcome.account)
                    AuthOutcome.ConfirmationRequired -> {
                        confirmationEmail = email.trim().lowercase()
                        error = "Compte créé. Ouvre le lien reçu par e-mail, puis connecte-toi."
                    }
                    is AuthOutcome.Failed -> error = outcome.message
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Inscription impossible. Vérifie ta connexion et réessaie."
            } finally {
                storageWarning = repository.storageWarning
                busy = false
            }
        }
    }

    fun login(email: String, password: String) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                when (val outcome = repository.login(email, password)) {
                    is AuthOutcome.SignedIn -> apply(outcome.account)
                    AuthOutcome.ConfirmationRequired -> error = "Confirme ton adresse e-mail avant de te connecter."
                    is AuthOutcome.Failed -> error = outcome.message
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "Connexion impossible. Vérifie ta connexion et réessaie."
            } finally {
                storageWarning = repository.storageWarning
                busy = false
            }
        }
    }

    fun guest() {
        repository.signInGuest()
        account = repository.session()
        signedIn = true
        error = null
    }

    /** L'état local est effacé tout de suite ; la révocation distante est au mieux. */
    fun signOut() {
        val token = repository.clearLocalSession()
        account = null
        signedIn = false
        confirmationEmail = ""
        error = null
        storageWarning = null
        if (token != null) {
            scope.launch {
                try {
                    repository.revokeSession(token)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Révocation impossible hors ligne : la session locale est déjà effacée.
                }
            }
        }
    }

    fun clearError() {
        error = null
    }

    private fun apply(session: AuthRepository.Account) {
        account = session
        signedIn = true
        confirmationEmail = ""
        error = null
    }
}
