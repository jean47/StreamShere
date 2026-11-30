package com.streamshere.app.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Réponse d'authentification. Le corps d'une panne réseau reste vide : aucun message
 * technique ne peut remonter jusqu'à l'interface.
 */
data class AuthResponse(val status: Int, val body: String) {

    val ok: Boolean get() = status in 200..299

    /** Panne réseau, délai ou erreur serveur : une session ne doit jamais en mourir. */
    val transient: Boolean get() = status == 0 || status == 408 || status == 429 || status >= 500
}

interface AuthTransport {
    suspend fun post(path: String, body: JSONObject, bearer: String? = null): AuthResponse
}

/** Transport réel : tout l'I/O se fait sur IO, jamais sur le thread principal. */
class HttpAuthTransport(
    private val baseUrl: String = SupabaseConfig.AUTH_BASE,
    private val apiKey: String = SupabaseConfig.PUBLISHABLE_KEY,
    private val io: CoroutineDispatcher = Dispatchers.IO
) : AuthTransport {

    override suspend fun post(path: String, body: JSONObject, bearer: String?): AuthResponse =
        withContext(io) {
            var connection: HttpURLConnection? = null
            try {
                connection = (URL(baseUrl + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 15_000
                    doOutput = true
                    setRequestProperty("apikey", apiKey)
                    setRequestProperty("Content-Type", "application/json")
                    bearer?.let { setRequestProperty("Authorization", "Bearer $it") }
                }
                connection.outputStream.use { it.write(body.toString().toByteArray()) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                AuthResponse(status, stream?.bufferedReader()?.use { it.readText() }.orEmpty())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: IOException) {
                AuthResponse(0, "")
            } finally {
                connection?.disconnect()
            }
        }
}
