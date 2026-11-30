package com.streamshere.app.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Copie une image choisie dans la galerie vers le stockage privé de l'application.
 * L'URI d'origine n'est pas garantie dans le temps ; un chemin interne, oui.
 */
object LocalImages {

    fun import(context: Context, uri: Uri, prefix: String): String? = runCatching {
        val dir = File(context.filesDir, "identity").apply { mkdirs() }
        val target = File(dir, "$prefix-${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        if (target.length() == 0L) {
            target.delete()
            null
        } else {
            target.absolutePath
        }
    }.getOrNull()

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}
