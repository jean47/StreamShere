package com.streamshere.app.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class AuthController(private val repository: AuthRepository) {

    var error by mutableStateOf<String?>(null)
    var pendingEmail by mutableStateOf("")
    var demoCode by mutableStateOf("")
    var secondsLeft by mutableStateOf(0)
    var account by mutableStateOf(repository.session())
    var signedIn by mutableStateOf(repository.session() != null)

    fun register(name: String, email: String, password: String, confirm: String): Boolean {
        val failure = repository.register(name, email, password, confirm)
        if (failure != null) {
            error = failure
            return false
        }
        return startVerification(email)
    }

    fun login(email: String, password: String): Boolean {
        val failure = repository.checkPassword(email, password)
        if (failure != null) {
            error = failure
            return false
        }
        return startVerification(email)
    }

    fun verify(code: String): Boolean {
        val failure = repository.verifyCode(pendingEmail, code)
        if (failure != null) {
            error = failure
            return false
        }
        repository.signIn(pendingEmail)
        account = repository.session()
        signedIn = true
        demoCode = ""
        secondsLeft = 0
        error = null
        return true
    }

    fun resend(): Boolean {
        if (secondsLeft > RESEND_DELAY_SECONDS) {
            error = "Attends ${secondsLeft - RESEND_DELAY_SECONDS} s avant de redemander un code."
            return false
        }
        demoCode = repository.startCode(pendingEmail)
        secondsLeft = CODE_SECONDS
        error = null
        return true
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
        pendingEmail = ""
        demoCode = ""
        secondsLeft = 0
        error = null
    }

    fun cancelVerification() {
        pendingEmail = ""
        demoCode = ""
        secondsLeft = 0
        error = null
    }

    fun tick() {
        if (secondsLeft > 0) secondsLeft--
    }

    fun clearError() {
        error = null
    }

    private fun startVerification(email: String): Boolean {
        pendingEmail = email.trim().lowercase()
        demoCode = repository.startCode(pendingEmail)
        secondsLeft = CODE_SECONDS
        error = null
        return true
    }

    companion object {
        const val CODE_SECONDS = 300
        const val RESEND_DELAY_SECONDS = 240
    }
}
