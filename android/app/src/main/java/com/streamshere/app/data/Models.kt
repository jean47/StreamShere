package com.streamshere.app.data

import androidx.compose.ui.graphics.Color

data class Creator(
    val id: String,
    val name: String,
    val handle: String,
    val followers: String,
    val verified: Boolean = false,
    val live: Boolean = false,
    val bio: String = "",
    val colors: List<Color> = emptyList()
)

data class Post(
    val id: String,
    val author: Creator,
    val time: String,
    val text: String,
    val imageUri: String? = null,
    val bannerTitle: String? = null,
    val bannerSubtitle: String? = null,
    val likes: Int = 0,
    val comments: Int = 0,
    val shares: Int = 0
)

enum class NotificationKind(val label: String) {
    POSTS("Publications"),
    COMMENTS("Commentaires"),
    LIVES("Directs"),
    COMMUNITIES("Communautés"),
    SYSTEM("Application");

    companion object {
        fun fromName(value: String?): NotificationKind =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val body: String,
    val time: String,
    val createdAt: Long,
    val read: Boolean = false
)

data class PostComment(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val time: String
)

data class LiveStream(
    val id: String,
    val title: String,
    val creator: Creator,
    val category: String,
    val viewers: String,
    val scheduled: Boolean = false,
    val reminder: Boolean = false
)

data class Conversation(
    val id: String,
    val creator: Creator,
    val time: String,
    val unread: Int = 0
)

data class Message(
    val id: String,
    val text: String,
    val mine: Boolean,
    val time: String
)

data class Community(
    val id: String,
    val name: String,
    val description: String = "",
    val members: List<CommunityMember> = emptyList(),
    val colors: List<Color> = emptyList(),
    val imagePath: String = ""
) {
    val memberCountLabel: String
        get() = if (members.size <= 1) "${members.size} membre" else "${members.size} membres"

    fun roleOf(handle: String): CommunityRole? = members.firstOrNull { it.handle == handle }?.role
}

data class CommunityPost(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val time: String = "À l'instant"
)

/** Rôle à l'intérieur d'une communauté. */
enum class CommunityRole(val label: String) {
    OWNER("Propriétaire"),
    ADMIN("Admin"),
    MODERATOR("Modo"),
    MEMBER("Membre");

    companion object {
        fun fromName(name: String?): CommunityRole =
            entries.firstOrNull { it.name == name } ?: MEMBER
    }
}

/** Rôle sur l'application entière, affiché sur les profils. */
enum class AppRole(val label: String) {
    FOUNDER("Fondateur de StreamShere"),
    ADMIN("Admin"),
    MODERATOR("Modérateur"),
    BETA_TESTER("Bêta testeur"),
    STREAMER("Streamer"),
    MEMBER("Membre");

    val assignable: Boolean
        get() = this != FOUNDER

    companion object {
        fun fromName(name: String?): AppRole =
            entries.firstOrNull { it.name == name } ?: MEMBER

        /** Rôles que le fondateur peut attribuer aux autres membres. */
        val assignableRoles: List<AppRole> = entries.filter { it.assignable }
    }
}

data class CommunityMember(
    val id: String,
    val name: String,
    val handle: String,
    val role: CommunityRole,
    val appRole: AppRole = AppRole.MEMBER
) {
    val initials: String
        get() = name.trim().take(1).uppercase().ifBlank { "S" }
}

data class Person(
    val name: String,
    val handle: String,
    val appRole: AppRole
)
