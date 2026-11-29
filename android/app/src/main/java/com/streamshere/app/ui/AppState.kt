package com.streamshere.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.streamshere.app.data.Community
import com.streamshere.app.data.Conversation
import com.streamshere.app.data.Creator
import com.streamshere.app.data.LiveStream
import com.streamshere.app.data.MemoryStore
import com.streamshere.app.data.Message
import com.streamshere.app.data.Post
import com.streamshere.app.data.Store
import com.streamshere.app.data.StoredCommunity
import com.streamshere.app.data.StoredConversation
import com.streamshere.app.data.StoredLive
import com.streamshere.app.data.StoredMessage
import com.streamshere.app.data.StoredPost

private val palette = listOf(
    listOf(Color(0xFFA855F7), Color(0xFF22D3EE)),
    listOf(Color(0xFFFF7AC6), Color(0xFF8B5CF6)),
    listOf(Color(0xFF22D3EE), Color(0xFF3B82F6)),
    listOf(Color(0xFFFFC24B), Color(0xFFFF6B6B))
)

private fun colorsFor(seed: String): List<Color> =
    palette[(seed.hashCode() and 0x7fffffff) % palette.size]

class StreamShereState(val store: Store = MemoryStore()) {

    var name by mutableStateOf(store.userName)
    var handle by mutableStateOf(store.userHandle)
    var bio by mutableStateOf(store.userBio)

    val posts = mutableStateListOf<Post>()
    val conversations = mutableStateListOf<Conversation>()
    val communities = mutableStateListOf<Community>()
    val lives = mutableStateListOf<LiveStream>()
    val messages = mutableStateMapOf<String, List<Message>>()
    val liked = mutableStateListOf<String>()
    val joined = mutableStateListOf<String>()

    var notificationsEnabled by mutableStateOf(store.flag("notifications", true))
    var activityVisible by mutableStateOf(store.flag("activity", true))
    var query by mutableStateOf("")

    val currentUser: Creator
        get() = Creator(
            id = "me",
            name = name,
            handle = handle,
            followers = "0",
            bio = bio,
            colors = listOf(Color(0xFFA855F7), Color(0xFF22D3EE))
        )

    init {
        reload()
    }

    fun reload() {
        posts.clear()
        posts.addAll(store.posts().map { it.toPost(currentUser) })
        conversations.clear()
        conversations.addAll(store.conversations().map { it.toConversation() })
        communities.clear()
        communities.addAll(store.communities().map { it.toCommunity() })
        joined.clear()
        joined.addAll(store.communities().filter { it.joined }.map { it.id })
        lives.clear()
        lives.addAll(store.lives().map { it.toLive(currentUser) })
        messages.clear()
        conversations.forEach { conversation ->
            messages[conversation.id] = store.messages(conversation.id).map { it.toMessage() }
        }
    }

    fun publish(text: String, imageUri: String?) {
        if (text.isBlank() && imageUri == null) return
        posts.add(
            0,
            Post(
                id = "p-${System.currentTimeMillis()}",
                author = currentUser,
                time = "À l'instant",
                text = text.trim(),
                imageUri = imageUri
            )
        )
        persistPosts()
    }

    fun updatePost(postId: String, text: String) {
        val index = posts.indexOfFirst { it.id == postId }
        if (index < 0) return
        if (text.isBlank() && posts[index].imageUri == null) return
        posts[index] = posts[index].copy(text = text.trim())
        persistPosts()
    }

    fun deletePost(postId: String) {
        posts.removeAll { it.id == postId }
        liked.remove(postId)
        persistPosts()
    }

    fun addComment(postId: String) {
        val index = posts.indexOfFirst { it.id == postId }
        if (index < 0) return
        posts[index] = posts[index].copy(comments = posts[index].comments + 1)
        persistPosts()
    }

    fun toggleLike(postId: String) {
        if (!liked.remove(postId)) liked.add(postId)
    }

    fun markShared(postId: String) {
        val index = posts.indexOfFirst { it.id == postId }
        if (index < 0) return
        posts[index] = posts[index].copy(shares = posts[index].shares + 1)
        persistPosts()
    }

    fun updateProfile(newName: String, newHandle: String, newBio: String) {
        val cleanName = newName.trim()
        if (cleanName.length >= 2) name = cleanName
        val cleanHandle = newHandle.trim().removePrefix("@").filter { it.isLetterOrDigit() || it == '_' }
        if (cleanHandle.isNotBlank()) handle = "@$cleanHandle"
        bio = newBio.trim()
        store.userName = name
        store.userHandle = handle
        store.userBio = bio
        for (index in posts.indices) {
            posts[index] = posts[index].copy(author = currentUser)
        }
        persistPosts()
    }

    fun createConversation(contactName: String, contactHandle: String) {
        val cleanName = contactName.trim().ifBlank { "Contact" }
        val cleanHandle = "@" + contactHandle.trim().removePrefix("@").ifBlank { "contact" }
        val id = "c-${System.currentTimeMillis()}"
        conversations.add(
            0,
            Conversation(
                id = id,
                creator = Creator(id, cleanName, cleanHandle, "0", colors = colorsFor(cleanHandle)),
                time = "maintenant"
            )
        )
        messages[id] = emptyList()
        persistConversations()
    }

    fun send(conversationId: String, text: String) {
        if (text.isBlank()) return
        val updated = messages[conversationId].orEmpty() + Message(
            id = "m-${System.currentTimeMillis()}",
            text = text.trim(),
            mine = true,
            time = "maintenant"
        )
        messages[conversationId] = updated
        store.saveMessages(
            conversationId,
            updated.map { StoredMessage(it.id, it.text, it.mine, it.time) }
        )
    }

    fun markRead(conversationId: String) {
        val index = conversations.indexOfFirst { it.id == conversationId }
        if (index >= 0 && conversations[index].unread > 0) {
            conversations[index] = conversations[index].copy(unread = 0)
            persistConversations()
        }
    }

    fun createCommunity(communityName: String) {
        val cleanName = communityName.trim()
        if (cleanName.isBlank()) return
        val id = "k-${System.currentTimeMillis()}"
        communities.add(0, Community(id, cleanName, "1 membre", "à l'instant", colorsFor(cleanName)))
        joined.add(id)
        persistCommunities()
    }

    fun toggleJoin(communityId: String) {
        if (!joined.remove(communityId)) joined.add(communityId)
        persistCommunities()
    }

    fun scheduleLive(title: String, category: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        lives.add(
            0,
            LiveStream(
                id = "l-${System.currentTimeMillis()}",
                title = cleanTitle,
                creator = currentUser,
                category = category.trim().ifBlank { "Gaming" },
                viewers = "—",
                scheduled = true
            )
        )
        persistLives()
    }

    fun startLive(liveId: String) {
        val index = lives.indexOfFirst { it.id == liveId }
        if (index < 0) return
        lives[index] = lives[index].copy(scheduled = false, viewers = "1")
        persistLives()
    }

    fun toggleReminder(liveId: String) {
        val index = lives.indexOfFirst { it.id == liveId }
        if (index < 0) return
        lives[index] = lives[index].copy(reminder = !lives[index].reminder)
        persistLives()
    }

    fun applyNotifications(enabled: Boolean) {
        notificationsEnabled = enabled
        store.setFlag("notifications", enabled)
    }

    fun applyActivityVisibility(enabled: Boolean) {
        activityVisible = enabled
        store.setFlag("activity", enabled)
    }

    private fun persistPosts() {
        store.savePosts(
            posts.map { StoredPost(it.id, it.text, it.time, it.likes, it.comments, it.shares, it.imageUri) }
        )
    }

    private fun persistConversations() {
        store.saveConversations(
            conversations.map {
                StoredConversation(it.id, it.creator.name, it.creator.handle, it.time, it.unread)
            }
        )
    }

    private fun persistCommunities() {
        store.saveCommunities(
            communities.map {
                StoredCommunity(it.id, it.name, it.members, it.activity, it.id in joined)
            }
        )
    }

    private fun persistLives() {
        store.saveLives(
            lives.map { StoredLive(it.id, it.title, it.category, it.viewers, it.scheduled, it.reminder) }
        )
    }

    private fun StoredPost.toPost(author: Creator) = Post(
        id = id,
        author = author,
        time = time,
        text = text,
        imageUri = imageUri,
        likes = likes,
        comments = comments,
        shares = shares
    )

    private fun StoredConversation.toConversation() = Conversation(
        id = id,
        creator = Creator(id, name, handle, "0", colors = colorsFor(handle)),
        time = time,
        unread = unread
    )

    private fun StoredCommunity.toCommunity() = Community(
        id = id,
        name = name,
        members = members,
        activity = activity,
        colors = colorsFor(name)
    )

    private fun StoredLive.toLive(creator: Creator) = LiveStream(
        id = id,
        title = title,
        creator = creator,
        category = category,
        viewers = viewers,
        scheduled = scheduled,
        reminder = reminder
    )

    private fun StoredMessage.toMessage() = Message(id = id, text = text, mine = mine, time = time)
}
