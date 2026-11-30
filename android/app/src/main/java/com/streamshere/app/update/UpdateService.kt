package com.streamshere.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.streamshere.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val versionCode: Int,
    val apkUrl: String,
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
     * Ouvre la page de téléchargement dans le navigateur : c'est lui qui récupère l'APK
     * et Android qui l'installe. L'application n'installe plus rien elle-même, ce qui lui
     * évite la permission REQUEST_INSTALL_PACKAGES et le blocage « appli dangereuse ».
     */
    fun openDownloadPage(info: UpdateInfo): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.apkUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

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
            "https://raw.githubusercontent.com/jean47/StreamShere/android-app/android/updates/latest.json"

        const val MANIFEST_API_URL =
            "https://api.github.com/repos/jean47/StreamShere/contents/android/updates/latest.json?ref=android-app"

        fun isNewer(remoteVersionCode: Int, localVersionCode: Int): Boolean =
            remoteVersionCode > localVersionCode
    }
}
