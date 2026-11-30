package com.streamshere.app.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume

/**
 * Éditeur local : durée de la source et découpe non destructive exportée sur l'appareil.
 * L'export passe par Media3 Transformer (transcodage matériel quand il est disponible).
 */
object PulseEditor {

    /** En dessous de ce seuil, on ne découpe pas : le gain serait invisible. */
    const val MIN_TRIM_MS = 300L

    fun durationMs(path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
        } catch (error: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun needsTrim(startMs: Long, endMs: Long, durationMs: Long): Boolean =
        startMs > MIN_TRIM_MS || (durationMs > 0 && endMs < durationMs - MIN_TRIM_MS)

    /**
     * Renvoie le chemin du fichier découpé, ou `null` si l'export échoue : l'appelant retombe
     * alors sur la source intacte plutôt que de bloquer la publication.
     */
    suspend fun exportTrimmed(
        context: Context,
        path: String,
        startMs: Long,
        endMs: Long
    ): String? = suspendCancellableCoroutine { continuation ->
        val dir = File(context.filesDir, "pulse").apply { mkdirs() }
        val output = File(dir, "pulse-${System.currentTimeMillis()}-cut.mp4")

        val mediaItem = MediaItem.Builder()
            .setUri(Uri.fromFile(File(path)))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0))
                    .setEndPositionMs(endMs.coerceAtLeast(startMs + MIN_TRIM_MS))
                    .build()
            )
            .build()

        val transformer = Transformer.Builder(context)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (continuation.isActive) continuation.resume(output.absolutePath)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    runCatching { output.delete() }
                    if (continuation.isActive) continuation.resume(null)
                }
            })
            .build()

        runCatching { transformer.start(EditedMediaItem.Builder(mediaItem).build(), output.absolutePath) }
            .onFailure {
                runCatching { output.delete() }
                if (continuation.isActive) continuation.resume(null)
            }

        continuation.invokeOnCancellation {
            runCatching { transformer.cancel() }
            runCatching { output.delete() }
        }
    }
}

data class PulseDraft(
    val id: String,
    val path: String,
    val caption: String,
    val hashtags: List<String>,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val durationMs: Long,
    val createdAt: Long
)
