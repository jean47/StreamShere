package com.streamshere.app.auth

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

sealed class AuthOutcome {
    data class SignedIn(val account: AuthRepository.Account) : AuthOutcome()
    object ConfirmationRequired : AuthOutcome()
    data class Failed(val message: String) : AuthOutcome()
}

/**
 * Authentification déléguée à Supabase. Les comptes ne sont plus locaux : le mot de passe ne
 * quitte jamais l'appareil en clair vers nous, il part directement chez GoTrue, qui renvoie un
 * jeton. C'est ce jeton que la boutique envoie au serveur de paiement.
 *
 * Le mode invité reste local : un invité n'a pas de compte, donc pas de jeton, donc pas d'achat.
 */
class AuthRepository(context: Context) {

    data class Account(val email: String, val name: String, val handle: String)

    private val prefs: SharedPreferences =
        context.getSharedPreferences("streamshere_auth", Context.MODE_PRIVATE)
    private val supabase = SupabaseAuth(context)

    suspend fun register(name: String, email: String, password: String, confirm: String): AuthOutcome {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        validationError(cleanName, cleanEmail, password, confirm)?.let { return AuthOutcome.Failed(it) }

        return when (val result = supabase.signUp(cleanEmail, password, cleanName)) {
            is SupabaseAuth.SignUpResult.Signed -> {
                val account = Account(cleanEmail, cleanName, handleFor(cleanName))
                persist(account)
                AuthOutcome.SignedIn(account)
            }
            SupabaseAuth.SignUpResult.ConfirmationRequired -> AuthOutcome.ConfirmationRequired
            is SupabaseAuth.SignUpResult.Failed -> AuthOutcome.Failed(result.message)
        }
    }

    suspend fun login(email: String, password: String): AuthOutcome {
        val cleanEmail = email.trim().lowercase()
        if (!isEmail(cleanEmail)) return AuthOutcome.Failed("Cette adresse e-mail n'est pas valide.")
        if (password.isBlank()) return AuthOutcome.Failed("Saisis ton mot de passe.")

        val session = supabase.signIn(cleanEmail, password).getOrElse { error ->
            return AuthOutcome.Failed(error.message ?: "Connexion impossible.")
        }
        val name = session.name.ifBlank { cleanEmail.substringBefore('@') }
        val account = Account(cleanEmail, name, handleFor(name))
        persist(account)
        return AuthOutcome.SignedIn(account)
    }

    fun session(): Account? {
        val email = prefs.getString("email", null) ?: return null
        return Account(
            email = email,
            name = prefs.getString("name", "").orEmpty(),
            handle = prefs.getString("handle", "").orEmpty()
        )
    }

    /** Jeton à envoyer au serveur de paiement. `null` pour un invité ou une session expirée. */
    suspend fun accessToken(): String? = supabase.accessToken()

    fun signInGuest() {
        persist(Account(GUEST, "Invité", "@invite"))
    }

    /** Efface la session locale sans attendre le réseau et rend le jeton à révoquer. */
    fun clearLocalSession(): String? {
        val token = supabase.clearLocalSession()
        prefs.edit().clear().apply()
        return token
    }

    suspend fun revokeSession(token: String) = supabase.revokeSession(token)

    /** Message à afficher quand la session ne peut pas survivre au redémarrage. */
    val storageWarning: String? get() = supabase.storageWarning

    private fun persist(account: Account) {
        prefs.edit()
            .putString("email", account.email)
            .putString("name", account.name)
            .putString("handle", account.handle)
            .apply()
    }

    private fun validationError(name: String, email: String, password: String, confirm: String): String? = when {
        name.length < 2 -> "Le nom doit contenir au moins 2 caractères."
        !isEmail(email) -> "Cette adresse e-mail n'est pas valide."
        password.length < 8 -> "Le mot de passe doit contenir au moins 8 caractères."
        !password.any { it.isUpperCase() } -> "Ajoute au moins une majuscule au mot de passe."
        !password.any { it.isDigit() } -> "Ajoute au moins un chiffre au mot de passe."
        password != confirm -> "Les deux mots de passe ne correspondent pas."
        else -> null
    }

    companion object {
        const val GUEST = "invite@streamshere.app"

        fun isEmail(value: String): Boolean =
            Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$").matches(value)

        fun handleFor(name: String): String {
            val slug = name.lowercase()
                .map { if (it.isLetterOrDigit()) it else '.' }
                .joinToString("")
                .replace(Regex("\\.+"), ".")
                .trim('.')
            return "@" + slug.ifBlank { "streamer" }
        }
    }
}
