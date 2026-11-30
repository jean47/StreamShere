package com.streamshere.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.update.Sha256
import com.streamshere.app.update.UpdateInfo
import com.streamshere.app.update.UpdateService
import com.streamshere.app.update.UpdateUrlPolicy
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URI

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class UpdateServiceDownloadTest {

    private lateinit var context: Context
    private lateinit var server: MiniHttpServer
    private lateinit var base: String

    private val apk = "contenu-de-l-apk-de-test".toByteArray()
    private val apkSha = Sha256.of(apk)
    private val version = "0.9.7"
    private val releaseAssets = "release-assets.githubusercontent.com"

    private var sumsBody: String? = null
    private var apkStatus = 200
    private var apkLocation: String? = null
    private var hop1Target = "/hop2"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        server = MiniHttpServer { path ->
            when {
                path == "/download/$version/SHA256SUMS.txt" -> {
                    val body = sumsBody
                    if (body == null) MiniHttpServer.Response(404)
                    else MiniHttpServer.Response(200, body.toByteArray())
                }
                path == "/download/$version/StreamShere-$version.apk" -> {
                    val location = apkLocation
                    when {
                        location != null -> MiniHttpServer.Response(302, location = location)
                        apkStatus != 200 -> MiniHttpServer.Response(apkStatus)
                        else -> MiniHttpServer.Response(200, apk)
                    }
                }
                path == "/mirror/apk" -> MiniHttpServer.Response(200, apk)
                path == "/hop1" -> MiniHttpServer.Response(302, location = hop1Target)
                path == "/hop2" -> MiniHttpServer.Response(302, location = "/mirror/apk")
                path == "/hop3" -> MiniHttpServer.Response(302, location = "/hop4")
                path == "/hop4" -> MiniHttpServer.Response(302, location = "/hop1")
                else -> MiniHttpServer.Response(404)
            }
        }
        server.start()
        base = "http://127.0.0.1:${server.port}"
    }

    @After
    fun tearDown() {
        server.stop()
    }

    private fun info(url: String = "$base/download/$version/StreamShere-$version.apk", declared: String = version) =
        UpdateInfo(version = declared, versionCode = 20, apkUrl = url, notes = "")

    private fun service(maxBytes: Long = 200L * 1024 * 1024) =
        UpdateService(context, allowInsecureLoopback = true, maxApkBytes = maxBytes)

    private fun cacheFiles() = File(context.cacheDir, "updates").listFiles()?.toList().orEmpty()

    @Test
    fun unTelechargementVerifieReussit() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isSuccess)
        val file = result.getOrThrow()
        assertTrue(file.exists())
        assertTrue("le fichier doit vivre dans le cache des mises a jour", file.parentFile!!.name == "updates")
    }

    @Test
    fun uneEmpreinteFausseEstRefuseeEtLeFichierSupprime() {
        sumsBody = "${"0".repeat(64)}  StreamShere-$version.apk\n"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun unManifesteSansEmpreinteEstRefuse() {
        sumsBody = null

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun uneVersionMalveillanteNEstJamaisUtiliseeDansLeChemin() {
        val result = runBlocking { service().downloadAndVerify(info(declared = "../../evil")) }

        assertTrue(result.isFailure)
        assertFalse(File(context.cacheDir.parentFile, "evil.apk").exists())
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun unTelechargementTropVolumineuxEstRefuse() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"

        val result = runBlocking { service(maxBytes = 4).downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun uneRedirectionVersUnHoteInconnuEstRefusee() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"
        apkLocation = "http://example.com/StreamShere.apk"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun uneRedirectionVersLaBoucleLocaleEstSuivie() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"
        apkLocation = "$base/mirror/apk"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isSuccess)
    }

    @Test
    fun unAssetAbsentEstRefuse() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"
        apkStatus = 404

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun laPolitiqueDAdresseRefuseLeClairEtLesHotesInconnus() {
        assertTrue(UpdateUrlPolicy.allows(URI("https://github.com/x/y.apk")))
        assertTrue(UpdateUrlPolicy.allows(URI("https://objects.githubusercontent.com/x")))
        assertFalse("le HTTP en clair est refuse", UpdateUrlPolicy.allows(URI("http://github.com/x/y.apk")))
        assertFalse("un hote inconnu est refuse", UpdateUrlPolicy.allows(URI("https://example.com/y.apk")))
        assertFalse(UpdateUrlPolicy.allows(URI("http://127.0.0.1:8080/y.apk")))
        assertTrue(UpdateUrlPolicy.allows(URI("http://127.0.0.1:8080/y.apk"), allowInsecureLoopback = true))
    }

    @Test
    fun laPolitiqueDAdresseRefuseUneUrlSansHote() {
        assertFalse(UpdateUrlPolicy.allows(URI("file:///data/local/tmp/x.apk")))
    }

    @Test
    fun lesEmpreintesSontValideesAvantUsage() {
        assertTrue(Sha256.isValid(apkSha))
        assertFalse(Sha256.isValid(apkSha.dropLast(1)))
        assertFalse(Sha256.isValid(""))
        assertFalse(Sha256.matches("pas-une-empreinte", apkSha))
    }

    @Test
    fun laRedirectionVersReleaseAssetsEstAutorisee() {
        val depuis = URI("https://github.com/jean47/StreamShere/releases/download/android-v0.9.7/StreamShere-0.9.7.apk")
        val cible = "https://$releaseAssets/github-production-release-asset/1/2?sp=r&sig=abc"

        assertTrue("l'hote de redirection des assets doit etre autorise", UpdateUrlPolicy.allows(URI(cible)))
        assertEquals(releaseAssets, UpdateUrlPolicy.redirect(depuis, cible).host)
    }

    @Test
    fun laRedirectionVersObjectsEstAutorisee() {
        val depuis = URI("https://github.com/jean47/StreamShere/releases/download/android-v0.9.7/StreamShere-0.9.7.apk")

        assertEquals(
            "objects.githubusercontent.com",
            UpdateUrlPolicy.redirect(depuis, "https://objects.githubusercontent.com/x").host
        )
    }

    @Test
    fun uneRedirectionVersUnHoteExterneEstRefuseeParLaPolitique() {
        val depuis = URI("https://github.com/jean47/StreamShere/releases/download/android-v0.9.7/StreamShere-0.9.7.apk")

        assertTrue(runCatching { UpdateUrlPolicy.redirect(depuis, "https://example.com/x.apk") }.isFailure)
    }

    @Test
    fun uneRedirectionQuiRetombeEnClairEstRefusee() {
        val depuis = URI("https://github.com/jean47/StreamShere/releases/download/android-v0.9.7/StreamShere-0.9.7.apk")

        assertTrue(runCatching { UpdateUrlPolicy.redirect(depuis, "http://$releaseAssets/x") }.isFailure)
        assertTrue(runCatching { UpdateUrlPolicy.redirect(depuis, "http://github.com/x") }.isFailure)
        assertTrue("le meme hote en HTTPS reste autorise", UpdateUrlPolicy.allows(URI("https://$releaseAssets/x")))
    }

    @Test
    fun uneRedirectionRelativeResteEnHttps() {
        val depuis = URI("https://github.com/a/b/StreamShere-0.9.7.apk")

        val suivant = UpdateUrlPolicy.redirect(depuis, "/assets/StreamShere-0.9.7.apk")

        assertEquals("https", suivant.scheme)
        assertEquals("github.com", suivant.host)
    }

    @Test
    fun unPortInattenduEstRefuse() {
        assertTrue(UpdateUrlPolicy.allows(URI("https://github.com:443/x")))
        assertFalse(UpdateUrlPolicy.allows(URI("https://github.com:8443/x")))
    }

    @Test
    fun laCasseDeLHoteNEstPasSignificative() {
        assertTrue(UpdateUrlPolicy.allows(URI("https://GitHub.com/x")))
        assertTrue(UpdateUrlPolicy.allows(URI("https://Release-Assets.GitHubUserContent.com/x")))
    }

    @Test
    fun uneChaineDeRedirectionsEstSuivie() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"
        apkLocation = "$base/hop1"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isSuccess)
    }

    @Test
    fun uneChaineTropLongueEstRefusee() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"
        apkLocation = "$base/hop3"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }

    @Test
    fun uneRedirectionNonAutoriseeAuMilieuDUneChaineEstRefusee() {
        sumsBody = "$apkSha  StreamShere-$version.apk\n"
        apkLocation = "$base/hop1"
        hop1Target = "https://example.com/StreamShere.apk"

        val result = runBlocking { service().downloadAndVerify(info()) }

        assertTrue(result.isFailure)
        assertTrue(cacheFiles().isEmpty())
    }
}

/** Serveur HTTP minimal : com.sun.net.httpserver n'est pas sur le classpath des tests unitaires Android. */
private class MiniHttpServer(private val route: (String) -> Response) {

    data class Response(val status: Int, val body: ByteArray = ByteArray(0), val location: String? = null)

    private val socket = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val worker = Thread {
        while (!socket.isClosed) {
            val client = runCatching { socket.accept() }.getOrNull() ?: break
            handle(client)
        }
    }

    val port: Int get() = socket.localPort

    fun start() {
        worker.isDaemon = true
        worker.start()
    }

    fun stop() {
        runCatching { socket.close() }
    }

    private fun handle(client: Socket) {
        client.use {
            val reader = it.getInputStream().bufferedReader()
            val request = reader.readLine() ?: return
            val path = request.split(" ").getOrNull(1) ?: return
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
            }
            val response = route(path)
            val headers = buildString {
                append("HTTP/1.1 ${response.status} Reponse\r\n")
                append("Content-Length: ${response.body.size}\r\n")
                append("Connection: close\r\n")
                response.location?.let { append("Location: $it\r\n") }
                append("\r\n")
            }
            val out = it.getOutputStream()
            out.write(headers.toByteArray())
            out.write(response.body)
            out.flush()
        }
    }
}
