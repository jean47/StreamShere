package com.streamshere.app.data

data class PulseComment(
    val id: String,
    val author: String,
    val text: String,
    val createdAt: Long,
    val parentId: String? = null
)

data class PulseVideo(
    val id: String,
    val path: String,
    val caption: String,
    val hashtags: List<String>,
    val author: String,
    val createdAt: Long,
    val likes: Int = 0,
    val liked: Boolean = false,
    val favorite: Boolean = false,
    val views: Int = 0,
    val commentsEnabled: Boolean = true,
    val comments: List<PulseComment> = emptyList()
) {
    val hashtagLine: String
        get() = hashtags.joinToString(" ") { "#$it" }
}

data class PulseReport(
    val targetType: String,
    val targetId: String,
    val reason: String,
    val createdAt: Long
)

enum class PulseFlow(val label: String) {
    POUR_TOI("Pour toi"),
    ABONNEMENTS("Abonnements"),
    NOUVEAUTES("Nouveautés"),
    FAVORIS("Favoris")
}
