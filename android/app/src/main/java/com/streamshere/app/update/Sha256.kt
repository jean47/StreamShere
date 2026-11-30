package com.streamshere.app.update

import java.io.File
import java.security.MessageDigest

/** Empreinte d'un fichier, en hexadécimal minuscule. Logique pure, testable hors Android. */
object Sha256 {

    private val HEX = Regex("^[0-9a-fA-F]{64}$")

    fun of(file: File): String = file.inputStream().use { of(it) }

    fun of(bytes: ByteArray): String = of(bytes.inputStream())

    fun of(stream: java.io.InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Une empreinte exploitable fait exactement 64 caractères hexadécimaux. */
    fun isValid(value: String): Boolean = HEX.matches(value.trim())

    /** Comparaison insensible à la casse ; une empreinte invalide ne correspond à rien. */
    fun matches(expected: String, actual: String): Boolean =
        isValid(expected) && expected.trim().lowercase() == actual.trim().lowercase()
}
