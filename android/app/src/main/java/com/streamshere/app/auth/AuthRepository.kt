package com.streamshere.app.auth

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class AuthRepository(context: Context) {

    data class Account(val email: String, val name: String, val handle: String)

    private val prefs: SharedPreferences =
        context.getSharedPreferences("streamshere_auth", Context.MODE_PRIVATE)
    private val random = SecureRandom()

    fun register(name: String, email: String, password: String, confirm: String): String? {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        when {
            cleanName.length < 2 -> return "Le nom doit contenir au moins 2 caractères."
            !isEmail(cleanEmail) -> return "Cette adresse e-mail n'est pas valide."
            password.length < 8 -> return "Le mot de passe doit contenir au moins 8 caractères."
            password != confirm -> return "Les deux mots de passe ne correspondent pas."
        }
        val accounts = accounts()
        if (accounts.has(cleanEmail)) {
            return "Un compte existe déjà avec cette adresse."
        }
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val account = JSONObject()
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("hash", hash(password, salt))
            .put("name", cleanName)
            .put("handle", handleFor(cleanName))
        accounts.put(cleanEmail, account)
        prefs.edit().putString("accounts", accounts.toString()).apply()
        return null
    }

    fun checkPassword(email: String, password: String): String? {
        val cleanEmail = email.trim().lowercase()
        if (!isEmail(cleanEmail)) return "Cette adresse e-mail n'est pas valide."
        val account = accounts().optJSONObject(cleanEmail)
            ?: return "Aucun compte avec cette adresse. Crée un compte d'abord."
        val salt = Base64.decode(account.getString("salt"), Base64.NO_WRAP)
        if (hash(password, salt) != account.getString("hash")) {
            return "Mot de passe incorrect."
        }
        return null
    }

    fun startCode(email: String): String {
        val cleanEmail = email.trim().lowercase()
        val code = (100000 + random.nextInt(900000)).toString()
        val payload = JSONObject()
            .put("code", code)
            .put("expiresAt", System.currentTimeMillis() + CODE_LIFETIME_MS)
            .put("attempts", MAX_ATTEMPTS)
        prefs.edit().putString("code_$cleanEmail", payload.toString()).apply()
        return code
    }

    fun verifyCode(email: String, code: String): String? {
        val cleanEmail = email.trim().lowercase()
        val payload = prefs.getString("code_$cleanEmail", null)
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?: return "Aucun code en cours. Demande un nouveau code."
        if (System.currentTimeMillis() > payload.optLong("expiresAt")) {
            return "Code expiré. Demande un nouveau code."
        }
        val attempts = payload.optInt("attempts", MAX_ATTEMPTS)
        if (attempts <= 0) {
            return "Trop de tentatives. Demande un nouveau code."
        }
        if (payload.optString("code") != code.trim()) {
            val left = attempts - 1
            payload.put("attempts", left)
            prefs.edit().putString("code_$cleanEmail", payload.toString()).apply()
            return if (left > 0) {
                "Code incorrect. Il reste $left essai${if (left > 1) "s" else ""}."
            } else {
                "Trop de tentatives. Demande un nouveau code."
            }
        }
        prefs.edit().remove("code_$cleanEmail").apply()
        return null
    }

    fun signIn(email: String) {
        prefs.edit().putString("session", email.trim().lowercase()).apply()
    }

    fun signInGuest() {
        prefs.edit().putString("session", GUEST).apply()
    }

    fun signOut() {
        prefs.edit().remove("session").apply()
    }

    fun session(): Account? {
        val email = prefs.getString("session", null) ?: return null
        if (email == GUEST) return Account("invite@streamshere.app", "Invité", "@invite")
        val account = accounts().optJSONObject(email) ?: return null
        return Account(email, account.optString("name"), account.optString("handle"))
    }

    private fun accounts(): JSONObject =
        prefs.getString("accounts", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
            ?: JSONObject()

    private fun handleFor(name: String): String {
        val base = name.lowercase().filter { it.isLetterOrDigit() }
        val suffix = (10 + random.nextInt(90)).toString()
        return "@" + (base.ifBlank { "createur" } + suffix)
    }

    private fun hash(password: String, salt: ByteArray): String {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.encodeToString(key, Base64.NO_WRAP)
    }

    private fun isEmail(value: String): Boolean =
        Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(value)

    companion object {
        const val GUEST = "guest"
        const val MAX_ATTEMPTS = 3
        const val CODE_LIFETIME_MS = 5 * 60 * 1000L
        private const val ITERATIONS = 120_000
    }
}
