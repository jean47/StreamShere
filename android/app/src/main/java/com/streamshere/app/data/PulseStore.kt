package com.streamshere.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Stockage local des vidéos PULSE : fichiers copiés dans le stockage privé de l'application,
 * métadonnées en JSON dans SharedPreferences. Aucun envoi réseau.
 */
class PulseStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("pulse", Context.MODE_PRIVATE)

    fun videos(): List<PulseVideo> = decode(prefs.getString(KEY_VIDEOS, null))

    fun reports(): List<PulseReport> = decodeReports(prefs.getString(KEY_REPORTS, null))

    fun drafts(): List<PulseDraft> = decodeDrafts(prefs.getString(KEY_DRAFTS, null))

    fun saveDraft(
        path: String,
        caption: String,
        hashtags: List<String>,
        trimStartMs: Long,
        trimEndMs: Long,
        durationMs: Long,
        existingId: String? = null,
        now: Long = System.currentTimeMillis()
    ): PulseDraft {
        val draft = PulseDraft(
            id = existingId ?: UUID.randomUUID().toString(),
            path = path,
            caption = caption.trim(),
            hashtags = hashtags,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            durationMs = durationMs,
            createdAt = now
        )
        val others = drafts().filterNot { it.id == draft.id }
        prefs.edit().putString(KEY_DRAFTS, encodeDrafts(others + draft)).apply()
        return draft
    }

    fun deleteDraft(id: String, deleteFile: Boolean = true) {
        val all = drafts()
        if (deleteFile) all.firstOrNull { it.id == id }?.let { runCatching { File(it.path).delete() } }
        prefs.edit().putString(KEY_DRAFTS, encodeDrafts(all.filterNot { it.id == id })).apply()
    }

    fun muted(): Boolean = prefs.getBoolean(KEY_MUTED, false)

    fun setMuted(value: Boolean) {
        prefs.edit().putBoolean(KEY_MUTED, value).apply()
    }

    fun followedAuthors(): Set<String> =
        prefs.getStringSet(KEY_FOLLOWING, emptySet()).orEmpty()

    fun toggleFollow(author: String): Set<String> {
        val current = followedAuthors().toMutableSet()
        if (!current.add(author)) current.remove(author)
        prefs.edit().putStringSet(KEY_FOLLOWING, current).apply()
        return current
    }

    fun publish(
        path: String,
        caption: String,
        hashtags: List<String>,
        author: String,
        now: Long = System.currentTimeMillis()
    ): PulseVideo {
        val video = PulseVideo(
            id = UUID.randomUUID().toString(),
            path = path,
            caption = caption.trim(),
            hashtags = hashtags,
            author = author,
            createdAt = now
        )
        save(videos() + video)
        return video
    }

    fun delete(id: String) {
        val all = videos()
        all.firstOrNull { it.id == id }?.let { runCatching { File(it.path).delete() } }
        save(all.filterNot { it.id == id })
    }

    fun edit(id: String, caption: String, hashtags: List<String>) = update(id) {
        it.copy(caption = caption.trim(), hashtags = hashtags)
    }

    fun setCommentsEnabled(id: String, enabled: Boolean) = update(id) {
        it.copy(commentsEnabled = enabled)
    }

    fun toggleLike(id: String) = update(id) { video ->
        if (video.liked) video.copy(liked = false, likes = (video.likes - 1).coerceAtLeast(0))
        else video.copy(liked = true, likes = video.likes + 1)
    }

    fun toggleFavorite(id: String) = update(id) { it.copy(favorite = !it.favorite) }

    fun addComment(
        id: String,
        author: String,
        text: String,
        parentId: String? = null,
        now: Long = System.currentTimeMillis()
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        update(id) { video ->
            video.copy(
                comments = video.comments + PulseComment(
                    id = UUID.randomUUID().toString(),
                    author = author,
                    text = clean,
                    createdAt = now,
                    parentId = parentId
                )
            )
        }
    }

    /** Supprime un commentaire et ses réponses : une réponse orpheline n'a pas de sens. */
    fun deleteComment(videoId: String, commentId: String) = update(videoId) { video ->
        video.copy(comments = video.comments.filterNot { it.id == commentId || it.parentId == commentId })
    }

    fun report(
        targetType: String,
        targetId: String,
        reason: String,
        now: Long = System.currentTimeMillis()
    ) {
        val reports = reports() + PulseReport(targetType, targetId, reason, now)
        prefs.edit().putString(KEY_REPORTS, encodeReports(reports)).apply()
    }

    fun incrementView(id: String) = update(id) { it.copy(views = it.views + 1) }

    /** Copie la vidéo choisie dans le stockage de l'application : l'URI de la galerie n'est pas stable. */
    fun importFrom(uri: Uri): String? = runCatching {
        val dir = File(appContext.filesDir, "pulse").apply { mkdirs() }
        val extension = extensionFor(uri)
        val target = File(dir, "pulse-${System.currentTimeMillis()}.$extension")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        if (target.length() == 0L) {
            target.delete()
            return null
        }
        target.absolutePath
    }.getOrNull()

    private fun extensionFor(uri: Uri): String = when (appContext.contentResolver.getType(uri)) {
        "video/quicktime" -> "mov"
        "video/webm" -> "webm"
        "video/3gpp" -> "3gp"
        else -> "mp4"
    }

    private fun update(id: String, transform: (PulseVideo) -> PulseVideo) {
        val all = videos()
        val index = all.indexOfFirst { it.id == id }
        if (index < 0) return
        save(all.toMutableList().also { it[index] = transform(it[index]) })
    }

    private fun save(list: List<PulseVideo>) {
        prefs.edit().putString(KEY_VIDEOS, encode(list)).apply()
    }

    private fun encode(list: List<PulseVideo>): String {
        val array = JSONArray()
        list.forEach { video ->
            val comments = JSONArray()
            video.comments.forEach { comment ->
                val json = JSONObject()
                    .put("id", comment.id)
                    .put("author", comment.author)
                    .put("text", comment.text)
                    .put("createdAt", comment.createdAt)
                comment.parentId?.let { json.put("parentId", it) }
                comments.put(json)
            }
            array.put(
                JSONObject()
                    .put("id", video.id)
                    .put("path", video.path)
                    .put("caption", video.caption)
                    .put("hashtags", JSONArray(video.hashtags))
                    .put("author", video.author)
                    .put("createdAt", video.createdAt)
                    .put("likes", video.likes)
                    .put("liked", video.liked)
                    .put("favorite", video.favorite)
                    .put("views", video.views)
                    .put("commentsEnabled", video.commentsEnabled)
                    .put("comments", comments)
            )
        }
        return array.toString()
    }

    private fun decode(raw: String?): List<PulseVideo> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val tags = json.optJSONArray("hashtags") ?: JSONArray()
                val commentsJson = json.optJSONArray("comments") ?: JSONArray()
                val comments = (0 until commentsJson.length()).mapNotNull { position ->
                    commentsJson.optJSONObject(position)?.let { comment ->
                        PulseComment(
                            id = comment.optString("id"),
                            author = comment.optString("author"),
                            text = comment.optString("text"),
                            createdAt = comment.optLong("createdAt"),
                            parentId = comment.optString("parentId").takeIf { it.isNotBlank() }
                        )
                    }
                }
                PulseVideo(
                    id = json.optString("id"),
                    path = json.optString("path"),
                    caption = json.optString("caption"),
                    hashtags = (0 until tags.length()).map { tags.optString(it) },
                    author = json.optString("author"),
                    createdAt = json.optLong("createdAt"),
                    likes = json.optInt("likes"),
                    liked = json.optBoolean("liked"),
                    favorite = json.optBoolean("favorite"),
                    views = json.optInt("views"),
                    commentsEnabled = json.optBoolean("commentsEnabled", true),
                    comments = comments
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDrafts(list: List<PulseDraft>): String {
        val array = JSONArray()
        list.forEach { draft ->
            array.put(
                JSONObject()
                    .put("id", draft.id)
                    .put("path", draft.path)
                    .put("caption", draft.caption)
                    .put("hashtags", JSONArray(draft.hashtags))
                    .put("trimStartMs", draft.trimStartMs)
                    .put("trimEndMs", draft.trimEndMs)
                    .put("durationMs", draft.durationMs)
                    .put("createdAt", draft.createdAt)
            )
        }
        return array.toString()
    }

    private fun decodeDrafts(raw: String?): List<PulseDraft> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                val json = array.optJSONObject(index) ?: return@mapNotNull null
                val tags = json.optJSONArray("hashtags") ?: JSONArray()
                PulseDraft(
                    id = json.optString("id"),
                    path = json.optString("path"),
                    caption = json.optString("caption"),
                    hashtags = (0 until tags.length()).map { tags.optString(it) },
                    trimStartMs = json.optLong("trimStartMs"),
                    trimEndMs = json.optLong("trimEndMs"),
                    durationMs = json.optLong("durationMs"),
                    createdAt = json.optLong("createdAt")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeReports(list: List<PulseReport>): String {
        val array = JSONArray()
        list.forEach { report ->
            array.put(
                JSONObject()
                    .put("targetType", report.targetType)
                    .put("targetId", report.targetId)
                    .put("reason", report.reason)
                    .put("createdAt", report.createdAt)
            )
        }
        return array.toString()
    }

    private fun decodeReports(raw: String?): List<PulseReport> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { json ->
                    PulseReport(
                        targetType = json.optString("targetType"),
                        targetId = json.optString("targetId"),
                        reason = json.optString("reason"),
                        createdAt = json.optLong("createdAt")
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_VIDEOS = "videos"
        const val KEY_FOLLOWING = "following"
        const val KEY_REPORTS = "reports"
        const val KEY_DRAFTS = "drafts"
        const val KEY_MUTED = "muted"
    }
}
