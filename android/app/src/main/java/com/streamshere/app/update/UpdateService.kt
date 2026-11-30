package com.streamshere.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.streamshere.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI

data class UpdateInfo(
    val version: String,
    val versionCode: Int,
    val apkUrl: String,
    val notes: String
)

/** Règles d'adresse : HTTPS uniquement, hôtes de confiance, boucle locale pour les tests. */
internal object UpdateUrlPolicy {

    val HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        // GitHub redirige les assets de release vers cet hôte : sans lui, chaque
        // téléchargement d'APK est refusé au premier saut.
        "release-assets.githubusercontent.com",
        "raw.githubusercontent.com",
        "api.github.com"
    )

    fun allows(uri: URI, allowInsecureLoopback: Boolean = false): Boolean {
        val host = uri.host?.lowercase() ?: return false
        if (allowInsecureLoopback && host == "127.0.0.1") {
            return uri.scheme == "http" || uri.scheme == "https"
        }
        if (uri.scheme != "https") return false
        if (uri.port != -1 && uri.port != 443) return false
        return host in HOSTS
    }

    /** Résout une redirection et refuse la cible avant tout appel réseau. */
    fun redirect(current: URI, location: String, allowInsecureLoopback: Boolean = false): URI {
        val next = current.resolve(location)
        require(allows(next, allowInsecureLoopback)) {
            "Téléchargement refusé : adresse non autorisée."
        }
        return next
    }
}

class UpdateService(
    private val context: Context,
    private val allowInsecureLoopback: Boolean = false,
    private val maxApkBytes: Long = MAX_APK_BYTES
) {

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject(fetchManifest())
            val version = json.optString("version")
            val apkUrl = json.optString("apkUrl")
            val info = UpdateInfo(
                version = version,
                versionCode = json.optInt("versionCode"),
                apkUrl = apkUrl,
                notes = json.optString("notes")
            )
            val usable = VERSION.matches(version) &&
                info.versionCode > 0 &&
                runCatching { UpdateUrlPolicy.allows(URI(apkUrl), allowInsecureLoopback) }.getOrDefault(false)
            if (usable && isNewer(info.versionCode, BuildConfig.VERSION_CODE)) info else null
        }.getOrNull()
    }

    /**
     * Télécharge l'APK puis vérifie son empreinte contre le `SHA256SUMS.txt` publié avec la
     * même release. Sans empreinte exploitable, on refuse : installer un binaire non vérifié
     * serait pire que ne pas se mettre à jour. Android vérifie en plus la signature de l'APK.
     */
    suspend fun downloadAndVerify(info: UpdateInfo): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val version = requireVersion(info.version)
            val target = File(cacheDir(), "StreamShere-$version.apk")
            if (target.exists()) target.delete()
            try {
                download(info.apkUrl, target)
                val expected = expectedSha256(info, version)
                require(Sha256.matches(expected, Sha256.of(target))) {
                    "L'APK téléchargé ne correspond pas à l'empreinte publiée. Installation annulée."
                }
                target
            } catch (failure: Throwable) {
                target.delete()
                throw failure
            }
        }
    }

    /** Lance l'installateur système sur le fichier déjà vérifié. */
    fun install(file: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    /** Ouvre la page de téléchargement : secours quand l'installation vérifiée échoue. */
    fun openDownloadPage(info: UpdateInfo): Boolean = runCatching {
        require(UpdateUrlPolicy.allows(URI(info.apkUrl), allowInsecureLoopback)) {
            "Adresse de téléchargement refusée."
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private suspend fun download(url: String, target: File) {
        val connection = openVerified(url)
        try {
            var total = 0L
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        require(total <= maxApkBytes) { "APK trop volumineux : téléchargement interrompu." }
                        currentCoroutineContext().ensureActive()
                        output.write(buffer, 0, read)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Empreinte publiée dans le SHA256SUMS.txt de la même release que l'APK. */
    private fun expectedSha256(info: UpdateInfo, version: String): String {
        val sumsUrl = info.apkUrl.substringBeforeLast('/') + "/SHA256SUMS.txt"
        val name = "StreamShere-$version.apk"
        val hash = fetch(sumsUrl).lineSequence().mapNotNull { line ->
            val parts = line.trim().split(Regex("\\s+"), limit = 2)
            if (parts.size == 2 && parts[1].removePrefix("*") == name) parts[0] else null
        }.firstOrNull()
        require(hash != null && Sha256.isValid(hash)) {
            "Aucune empreinte publiée pour cet APK : installation refusée."
        }
        return hash
    }

    private fun requireVersion(value: String): String {
        require(VERSION.matches(value)) { "Version annoncée invalide : installation refusée." }
        return value
    }

    /** Suit les redirections à la main : HTTPS et hôte de confiance à chaque saut. */
    private fun openVerified(url: String): HttpURLConnection {
        var current = URI(url)
        repeat(MAX_REDIRECTS + 1) {
            require(UpdateUrlPolicy.allows(current, allowInsecureLoopback)) {
                "Téléchargement refusé : adresse non autorisée."
            }
            val connection = current.toURL().openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            val status = connection.responseCode
            if (status in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                require(location != null) { "Redirection sans destination." }
                current = UpdateUrlPolicy.redirect(current, location, allowInsecureLoopback)
            } else {
                return connection
            }
        }
        throw IllegalStateException("Trop de redirections : téléchargement refusé.")
    }

    private fun cacheDir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

    /**
     * raw.githubusercontent.com sert le fichier depuis un cache de plusieurs minutes,
     * ce qui retarde les mises à jour. L'API GitHub renvoie toujours la dernière version ;
     * l'URL brute reste utilisée en secours.
     */
    private fun fetchManifest(): String {
        val viaApi = runCatching {
            val payload = fetch(MANIFEST_API_URL)
            val encoded = JSONObject(payload).optString("content").replace("\n", "")
            require(encoded.isNotBlank())
            String(Base64.decode(encoded, Base64.DEFAULT))
        }.getOrNull()
        return viaApi ?: fetch(MANIFEST_URL)
    }

    private fun fetch(url: String): String {
        val connection = openVerified(url)
        try {
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val MANIFEST_URL =
            "https://raw.githubusercontent.com/jean47/StreamShere/android-app-v2/android/updates/latest.json"

        const val MANIFEST_API_URL =
            "https://api.github.com/repos/jean47/StreamShere/contents/android/updates/latest.json?ref=android-app-v2"

        private const val MAX_REDIRECTS = 3
        private const val MAX_APK_BYTES = 200L * 1024 * 1024
        private val VERSION = Regex("""^\d+(\.\d+){1,3}$""")

        fun isNewer(remoteVersionCode: Int, localVersionCode: Int): Boolean =
            remoteVersionCode > localVersionCode
    }
}
