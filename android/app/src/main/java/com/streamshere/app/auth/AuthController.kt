package com.streamshere.app.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Toute l'authentification passe par le réseau : chaque action lance une coroutine et expose
 * `busy` pendant l'appel. L'interface lit `signedIn` pour naviguer, jamais la valeur de retour.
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

    fun register(name: String, email: String, password: String, confirm: String) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            when (val outcome = repository.register(name, email, password, confirm)) {
                is AuthOutcome.SignedIn -> apply(outcome.account)
                AuthOutcome.ConfirmationRequired -> {
                    confirmationEmail = email.trim().lowercase()
                    error = "Compte créé. Ouvre le lien reçu par e-mail, puis connecte-toi."
                }
                is AuthOutcome.Failed -> error = outcome.message
            }
            busy = false
        }
    }

    fun login(email: String, password: String) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            when (val outcome = repository.login(email, password)) {
                is AuthOutcome.SignedIn -> apply(outcome.account)
                AuthOutcome.ConfirmationRequired -> error = "Confirme ton adresse e-mail avant de te connecter."
                is AuthOutcome.Failed -> error = outcome.message
            }
            busy = false
        }
    }

    fun guest() {
        repository.signInGuest()
        account = repository.session()
        signedIn = true
        error = null
    }

    fun signOut() {
        repository.signOut()
        account = null
        signedIn = false
        confirmationEmail = ""
        error = null
    }

    fun accessToken(): String? = repository.accessToken()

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
