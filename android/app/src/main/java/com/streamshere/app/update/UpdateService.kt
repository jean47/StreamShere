package com.streamshere.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.streamshere.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val versionCode: Int,
    val apkUrl: String,
    val sha256: String,
    val notes: String
)

class UpdateService(private val context: Context) {

    suspend fun check(): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject(fetchManifest())
            val info = UpdateInfo(
                version = json.optString("version"),
                versionCode = json.optInt("versionCode"),
                apkUrl = json.optString("apkUrl"),
                sha256 = json.optString("sha256"),
                notes = json.optString("notes")
            )
            if (info.apkUrl.isNotBlank() && isNewer(info.versionCode, BuildConfig.VERSION_CODE)) {
                info
            } else {
                null
            }
        }.getOrNull()
    }

    /**
     * Télécharge l'APK puis vérifie son empreinte SHA-256 contre celle du manifeste.
     * Sans empreinte dans le manifeste, on refuse : installer un binaire non vérifié
     * serait pire que ne pas se mettre à jour. Android vérifie en plus la signature de
     * l'APK à l'installation ; l'empreinte garantit, elle, l'intégrité du transfert.
     */
    suspend fun downloadAndVerify(info: UpdateInfo): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(info.sha256.trim().length == 64) {
                "Le manifeste de mise à jour ne fournit pas d'empreinte : installation refusée."
            }
            val target = File(cacheDir(), "StreamShere-${info.version}.apk")
            if (target.exists()) target.delete()

            val connection = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                instanceFollowRedirects = true
            }
            connection.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
            connection.disconnect()

            val actual = Sha256.of(target)
            if (!Sha256.matches(info.sha256, actual)) {
                target.delete()
                throw IllegalStateException(
                    "L'APK téléchargé ne correspond pas à l'empreinte annoncée. Installation annulée."
                )
            }
            target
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

    /** Ouvre la page de téléchargement : secours quand aucune empreinte n'est publiée. */
    fun openDownloadPage(info: UpdateInfo): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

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
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        return connection.inputStream.bufferedReader().use { it.readText() }
    }

    companion object {
        const val MANIFEST_URL =
            "https://raw.githubusercontent.com/jean47/StreamShere/main/android/updates/latest.json"

        const val MANIFEST_API_URL =
            "https://api.github.com/repos/jean47/StreamShere/contents/android/updates/latest.json?ref=main"

        fun isNewer(remoteVersionCode: Int, localVersionCode: Int): Boolean =
            remoteVersionCode > localVersionCode
    }
}
