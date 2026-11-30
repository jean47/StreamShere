package com.streamshere.app.auth

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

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

    /** Traduction d'une réponse complète : jamais le message brut d'une exception. */
    fun errorMessage(response: AuthResponse): String = when {
        response.status == 429 -> "Trop de tentatives. Réessaie dans un instant."
        response.transient -> "Connexion au service impossible. Vérifie ta connexion."
        else -> errorMessage(response.body)
    }
}

/**
 * Client GoTrue (authentification Supabase) en HTTP direct, sans dépendance ajoutée.
 * Quatre appels suffisent : inscription, connexion, rafraîchissement, déconnexion.
 *
 * Toutes les méthodes qui parlent au réseau sont `suspend` : l'I/O se fait sur IO dans le
 * transport, l'interface reste sur le thread principal.
 */
class SupabaseAuth(
    context: Context,
    private val transport: AuthTransport = HttpAuthTransport(),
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

    /** Sérialise les rafraîchissements : un seul appel réseau par expiration. */
    private val refreshMutex = Mutex()

    /** Message à afficher quand la session ne peut pas survivre au redémarrage. */
    val storageWarning: String?
        get() = when {
            !tokens.isEncrypted || storageDegraded -> "Ta session ne sera pas conservée sur cet appareil."
            tokens.needsReauthentication -> "Reconnecte-toi : ta session a expiré sur cet appareil."
            else -> null
        }

    suspend fun signUp(email: String, password: String, name: String): SignUpResult {
        val body = JSONObject()
            .put("email", email)
            .put("password", password)
            .put("data", JSONObject().put("name", name))
        val response = transport.post("/signup", body)
        if (!response.ok) return SignUpResult.Failed(SupabaseTokens.errorMessage(response))

        val session = SupabaseTokens.parseSession(response.body, System.currentTimeMillis())
            ?: return SignUpResult.ConfirmationRequired
        store(session)
        return SignUpResult.Signed(session)
    }

    suspend fun signIn(email: String, password: String): Result<SupabaseSession> {
        val body = JSONObject().put("email", email).put("password", password)
        val response = transport.post("/token?grant_type=password", body)
        if (!response.ok) return Result.failure(IllegalStateException(SupabaseTokens.errorMessage(response)))

        val session = SupabaseTokens.parseSession(response.body, System.currentTimeMillis())
            ?: return Result.failure(IllegalStateException("Réponse d'authentification illisible."))
        store(session)
        return Result.success(session)
    }

    /** Renvoie vrai quand le service a accepté la demande. */
    suspend fun resendConfirmation(email: String): Boolean =
        transport.post("/resend", JSONObject().put("type", "signup").put("email", email)).ok

    /** Session valide, rafraîchie si elle expire dans la minute. `null` si aucune ou si expirée. */
    suspend fun currentSession(): SupabaseSession? {
        val stored = stored() ?: return null
        if (!SupabaseTokens.isExpiring(stored.expiresAtMs, System.currentTimeMillis())) return stored
        val refresh = stored.refreshToken ?: return null

        return refreshMutex.withLock {
            // Un autre appel a pu rafraîchir pendant l'attente du verrou.
            val current = stored() ?: return@withLock null
            if (!SupabaseTokens.isExpiring(current.expiresAtMs, System.currentTimeMillis())) {
                return@withLock current
            }
            val response = transport.post(
                "/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", refresh)
            )
            when {
                response.ok -> SupabaseTokens.parseSession(response.body, System.currentTimeMillis())
                    ?.also { store(it) }
                // Panne passagère : on garde les jetons, un nouvel essai reste possible.
                response.transient -> null
                // Refus définitif du service : la session n'a plus de sens.
                else -> { clear(); null }
            }
        }
    }

    suspend fun accessToken(): String? = currentSession()?.accessToken

    /** Efface localement et rend le jeton à révoquer : l'interface n'attend pas le réseau. */
    fun clearLocalSession(): String? = stored()?.accessToken.also { clear() }

    /** Révocation distante, au mieux : un échec réseau ne doit rien casser côté application. */
    suspend fun revokeSession(token: String) {
        transport.post("/logout", JSONObject(), bearer = token)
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
}
