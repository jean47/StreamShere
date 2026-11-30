package com.streamshere.app.data

import androidx.compose.ui.graphics.Color

object MockData {
    val currentUser = Creator(
        id = "me",
        name = "Jakobobo",
        handle = "@jakobobo",
        followers = "0",
        colors = listOf(Color(0xFFA855F7), Color(0xFF22D3EE))
    )

    val lives: List<LiveStream> = emptyList()
    val conversations: List<Conversation> = emptyList()
}
