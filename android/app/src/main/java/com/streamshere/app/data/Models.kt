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
    val bannerTitle: String? = null,
    val bannerSubtitle: String? = null,
    val likes: Int = 0,
    val comments: Int = 0,
    val shares: Int = 0
)

data class LiveStream(
    val id: String,
    val title: String,
    val creator: Creator,
    val category: String,
    val viewers: String,
    val scheduled: Boolean = false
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
    val members: String,
    val activity: String,
    val colors: List<Color> = emptyList()
)

data class Category(
    val name: String,
    val members: String,
    val emoji: String
)

data class Trend(
    val tag: String,
    val posts: String
)
