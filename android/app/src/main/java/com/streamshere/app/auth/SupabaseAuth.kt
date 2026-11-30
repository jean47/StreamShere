package com.streamshere.app.auth

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class SupabaseSession(
    val accessToken: String,
    val refreshToken: String?,
    val userId: String,
    val email: String,
    val name: String,
    val expiresAtMs: Long
)

/** Décodage et fraîcheur des jetons : logique pure, testable sans réseau ni Android. */
object SupabaseTokens {

    fun isExpiring(expiresAtMs: Long, nowMs: Long, marginMs: Long = 60_000): Boolean =
        expiresAtMs - marginMs <= nowMs

    fun parseSession(payload: String, nowMs: Long): SupabaseSession? {
        val json = runCatching { JSONObject(payload) }.getOrNull() ?: return null
        val access = json.optString("access_token").takeIf { it.isNotBlank() } ?: return null
        val user = json.optJSONObject("user")
        val expiresIn = json.optLong("expires_in", 3600L).coerceAtLeast(0L)
        return SupabaseSession(
            accessToken = access,
            refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
            userId = user?.optString("id").orEmpty(),
            email = user?.optString("email").orEmpty(),
            name = user?.optJSONObject("user_metadata")?.optString("name").orEmpty(),
            expiresAtMs = nowMs + expiresIn * 1000L
        )
    }

    fun errorMessage(payload: String): String {
        val json = runCatching { JSONObject(payload) }.getOrNull()
        val raw = json?.optString("msg").orEmpty()
            .ifBlank { json?.optString("error_description").orEmpty() }
            .ifBlank { json?.optString("error").orEmpty() }
        return when {
            raw.contains("already registered", true) -> "Un compte existe déjà avec cette adresse."
            raw.contains("Invalid login credentials", true) -> "Adresse ou mot de passe incorrect."
            raw.contains("Email not confirmed", true) -> "Confirme ton adresse e-mail avant de te connecter."
            raw.contains("Password should be", true) -> "Mot de passe trop faible : 8 caractères minimum."
            raw.isBlank() -> "Connexion au service impossible. Vérifie ta connexion."
            else -> raw
        }
    }
}

/**
 * Client GoTrue (authentification Supabase) en HTTP direct, sans dépendance ajoutée.
 * Quatre appels suffisent : inscription, connexion, rafraîchissement, déconnexion.
 */
class SupabaseAuth(
    context: Context,
    private val tokens: SecureTokenStore = SecureTokenStore(context)
) {

    sealed class SignUpResult {
        data class Signed(val session: SupabaseSession) : SignUpResult()
        object ConfirmationRequired : SignUpResult()
        data class Failed(val message: String) : SignUpResult()
    }

    private val prefs: SharedPreferences =
        context.getSharedPreferences("streamshere_supabase", Context.MODE_PRIVATE)

    /** Session gardée en mémoire quand le chiffrement est indisponible : jamais écrite en clair. */
    private var memorySession: SupabaseSession? = null

    /** Vrai quand les jetons n'ont pas pu être persistés : l'interface peut le signaler. */
    var storageDegraded: Boolean = false
        private set

    fun signUp(email: String, password: String, name: String): SignUpResult {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", JSONObject().put("name", name))
        val (status, payload) = post("/signup", body)
        if (status !in 200..299) return SignUpResult.Failed(SupabaseTokens.errorMessage(payload))

        val session = SupabaseTokens.parseSession(payload, System.currentTimeMillis())
            ?: return SignUpResult.ConfirmationRequired
        store(session)
        return SignUpResult.Signed(session)
    }

    fun signIn(email: String, password: String): Result<SupabaseSession> {
        val body = JSONObject().put("email", email).put("password", password)
        val (status, payload) = post("/token?grant_type=password", body)
        if (status !in 200..299) return Result.failure(IllegalStateException(SupabaseTokens.errorMessage(payload)))

        val session = SupabaseTokens.parseSession(payload, System.currentTimeMillis())
            ?: return Result.failure(IllegalStateException("Réponse d'authentification illisible."))
        store(session)
        return Result.success(session)
    }

    fun resendConfirmation(email: String) {
        post("/resend", JSONObject().put("type", "signup").put("email", email))
    }

    /** Session valide, rafraîchie si elle expire dans la minute. `null` si aucune ou si expirée. */
    fun currentSession(): SupabaseSession? {
        val stored = stored() ?: return null
        if (!SupabaseTokens.isExpiring(stored.expiresAtMs, System.currentTimeMillis())) return stored

        val refresh = stored.refreshToken ?: return null
        val (status, payload) = post("/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh))
        if (status !in 200..299) {
            clear()
            return null
        }
        val refreshed = SupabaseTokens.parseSession(payload, System.currentTimeMillis()) ?: return null
        store(refreshed)
        return refreshed
    }

    fun accessToken(): String? = currentSession()?.accessToken

    fun signOut() {
        val token = stored()?.accessToken
        clear()
        if (token != null) post("/logout", JSONObject(), bearer = token)
    }

    private fun stored(): SupabaseSession? = memorySession ?: persisted()

    private fun persisted(): SupabaseSession? {
        val access = tokens.get("access_token") ?: return null
        return SupabaseSession(
            accessToken = access,
            refreshToken = tokens.get("refresh_token"),
            userId = prefs.getString("user_id", "").orEmpty(),
            email = prefs.getString("email", "").orEmpty(),
            name = prefs.getString("name", "").orEmpty(),
            expiresAtMs = prefs.getLong("expires_at", 0L)
        )
    }

    private fun store(session: SupabaseSession) {
        memorySession = session
        val written = tokens.putAll(
            mapOf("access_token" to session.accessToken, "refresh_token" to session.refreshToken)
        )
        storageDegraded = written.isFailure
        prefs.edit()
            .putString("user_id", session.userId)
            .putString("email", session.email)
            .putString("name", session.name)
            .putLong("expires_at", session.expiresAtMs)
            .apply()
    }

    private fun clear() {
        memorySession = null
        tokens.clear()
        prefs.edit().clear().apply()
    }

    private fun post(path: String, body: JSONObject, bearer: String? = null): Pair<Int, String> {
        return try {
            val connection = (URL(SupabaseConfig.AUTH_BASE + path).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                setRequestProperty("Content-Type", "application/json")
                bearer?.let { setRequestProperty("Authorization", "Bearer $it") }
            }
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            connection.disconnect()
            status to text
        } catch (error: Exception) {
            0 to (error.message ?: "reseau indisponible")
        }
    }
}
