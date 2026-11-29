package com.streamshere.app.ui

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import com.streamshere.app.data.Message
import com.streamshere.app.data.MockData
import com.streamshere.app.data.Post

class StreamShereState {
    val currentUser = MockData.currentUser
    val posts = mutableStateListOf<Post>().apply { addAll(MockData.posts) }
    val followed = mutableStateListOf<String>()
    val liked = mutableStateListOf<String>()
    val joined = mutableStateListOf("k1")
    val messages = mutableStateMapOf<String, List<Message>>().apply {
        MockData.conversations.forEach { put(it.id, MockData.messagesFor(it.id)) }
    }

    fun toggleFollow(id: String) {
        if (!followed.remove(id)) followed.add(id)
    }

    fun toggleLike(id: String) {
        if (!liked.remove(id)) liked.add(id)
    }

    fun toggleJoin(id: String) {
        if (!joined.remove(id)) joined.add(id)
    }

    fun publish(text: String) {
        if (text.isBlank()) return
        posts.add(
            0,
            Post(
                id = "post-${posts.size + 1}",
                author = currentUser,
                time = "À l'instant",
                text = text.trim(),
                likes = 0,
                comments = 0,
                shares = 0
            )
        )
    }

    fun send(conversationId: String, text: String) {
        if (text.isBlank()) return
        val current = messages[conversationId].orEmpty()
        messages[conversationId] = current + Message(
            id = "m-${current.size + 1}",
            text = text.trim(),
            mine = true,
            time = "maintenant"
        )
    }

    fun lastMessage(conversationId: String): String =
        messages[conversationId].orEmpty().lastOrNull()?.text ?: ""
}
