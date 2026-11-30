package com.streamshere.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class StoredPost(
    val id: String,
    val text: String,
    val time: String,
    val likes: Int,
    val comments: Int,
    val shares: Int,
    val imageUri: String?
)

data class StoredConversation(
    val id: String,
    val name: String,
    val handle: String,
    val time: String,
    val unread: Int
)

data class StoredMessage(
    val id: String,
    val text: String,
    val mine: Boolean,
    val time: String
)

data class StoredMember(
    val id: String,
    val name: String,
    val handle: String,
    val role: String
)

data class StoredCommunity(
    val id: String,
    val name: String,
    val description: String,
    val members: List<StoredMember>,
    val joined: Boolean,
    val imagePath: String = ""
)

data class StoredNotification(
    val id: String,
    val kind: String,
    val title: String,
    val body: String,
    val time: String,
    val createdAt: Long,
    val read: Boolean
)

data class StoredPostComment(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val time: String
)

data class StoredCommunityPost(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val time: String
)

data class StoredLive(
    val id: String,
    val title: String,
    val category: String,
    val viewers: String,
    val scheduled: Boolean,
    val reminder: Boolean
)

interface Store {
    var userName: String
    var userHandle: String
    var userBio: String
    var userAvatarPath: String
    var userBannerPath: String

    fun posts(): List<StoredPost>
    fun savePosts(list: List<StoredPost>)

    fun conversations(): List<StoredConversation>
    fun saveConversations(list: List<StoredConversation>)

    fun messages(conversationId: String): List<StoredMessage>
    fun saveMessages(conversationId: String, list: List<StoredMessage>)

    fun communities(): List<StoredCommunity>
    fun saveCommunities(list: List<StoredCommunity>)

    fun appRoles(): Map<String, String>
    fun saveAppRoles(roles: Map<String, String>)

    fun communityPosts(communityId: String): List<StoredCommunityPost>
    fun saveCommunityPosts(communityId: String, list: List<StoredCommunityPost>)

    fun lives(): List<StoredLive>
    fun saveLives(list: List<StoredLive>)

    fun notifications(): List<StoredNotification>
    fun saveNotifications(list: List<StoredNotification>)

    fun postComments(): Map<String, List<StoredPostComment>>
    fun savePostComments(comments: Map<String, List<StoredPostComment>>)

    fun flag(key: String, default: Boolean): Boolean
    fun setFlag(key: String, value: Boolean)
}

class MemoryStore : Store {
    override var userName: String = "Jakobobo"
    override var userHandle: String = "@jakobobo"
    override var userBio: String = ""
    override var userAvatarPath: String = ""
    override var userBannerPath: String = ""

    private var storedPosts: List<StoredPost> = emptyList()
    private var storedConversations: List<StoredConversation> = emptyList()
    private val storedMessages = mutableMapOf<String, List<StoredMessage>>()
    private var storedCommunities: List<StoredCommunity> = emptyList()
    private var storedLives: List<StoredLive> = emptyList()
    private val flags = mutableMapOf<String, Boolean>()
    private var storedAppRoles: Map<String, String> = emptyMap()
    private val storedCommunityPosts = mutableMapOf<String, List<StoredCommunityPost>>()

    override fun posts() = storedPosts
    override fun savePosts(list: List<StoredPost>) {
        storedPosts = list
    }

    override fun conversations() = storedConversations
    override fun saveConversations(list: List<StoredConversation>) {
        storedConversations = list
    }

    override fun messages(conversationId: String) = storedMessages[conversationId].orEmpty()
    override fun saveMessages(conversationId: String, list: List<StoredMessage>) {
        storedMessages[conversationId] = list
    }

    override fun communities() = storedCommunities
    override fun saveCommunities(list: List<StoredCommunity>) {
        storedCommunities = list
    }

    private var storedNotifications: List<StoredNotification> = emptyList()

    override fun notifications(): List<StoredNotification> = storedNotifications

    override fun saveNotifications(list: List<StoredNotification>) {
        storedNotifications = list
    }

    private var storedPostComments: Map<String, List<StoredPostComment>> = emptyMap()

    override fun postComments(): Map<String, List<StoredPostComment>> = storedPostComments

    override fun savePostComments(comments: Map<String, List<StoredPostComment>>) {
        storedPostComments = comments
    }

    override fun communityPosts(communityId: String) =
        storedCommunityPosts[communityId].orEmpty()

    override fun saveCommunityPosts(communityId: String, list: List<StoredCommunityPost>) {
        storedCommunityPosts[communityId] = list
    }

    override fun appRoles() = storedAppRoles
    override fun saveAppRoles(roles: Map<String, String>) {
        storedAppRoles = roles
    }

    override fun lives() = storedLives
    override fun saveLives(list: List<StoredLive>) {
        storedLives = list
    }

    override fun flag(key: String, default: Boolean) = flags[key] ?: default
    override fun setFlag(key: String, value: Boolean) {
        flags[key] = value
    }
}

class PrefsStore(context: Context) : Store {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("streamshere_data", Context.MODE_PRIVATE)

    override var userName: String
        get() = prefs.getString("user_name", "Jakobobo").orEmpty()
        set(value) = prefs.edit().putString("user_name", value).apply()

    override var userHandle: String
        get() = prefs.getString("user_handle", "@jakobobo").orEmpty()
        set(value) = prefs.edit().putString("user_handle", value).apply()

    override var userBio: String
        get() = prefs.getString("user_bio", "").orEmpty()
        set(value) = prefs.edit().putString("user_bio", value).apply()

    override var userAvatarPath: String
        get() = prefs.getString("user_avatar", "").orEmpty()
        set(value) = prefs.edit().putString("user_avatar", value).apply()

    override var userBannerPath: String
        get() = prefs.getString("user_banner", "").orEmpty()
        set(value) = prefs.edit().putString("user_banner", value).apply()

    override fun posts(): List<StoredPost> {
        val array = runCatching { JSONArray(prefs.getString("posts", "[]")) }.getOrNull()
            ?: return emptyList()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            StoredPost(
                id = item.getString("id"),
                text = item.optString("text"),
                time = item.optString("time"),
                likes = item.optInt("likes"),
                comments = item.optInt("comments"),
                shares = item.optInt("shares"),
                imageUri = item.optString("imageUri").ifBlank { null }
            )
        }
    }

    override fun savePosts(list: List<StoredPost>) {
        val array = JSONArray()
        list.forEach { post ->
            array.put(
                JSONObject()
                    .put("id", post.id)
                    .put("text", post.text)
                    .put("time", post.time)
                    .put("likes", post.likes)
                    .put("comments", post.comments)
                    .put("shares", post.shares)
                    .put("imageUri", post.imageUri ?: "")
            )
        }
        prefs.edit().putString("posts", array.toString()).apply()
    }

    override fun conversations(): List<StoredConversation> {
        val array = runCatching { JSONArray(prefs.getString("conversations", "[]")) }.getOrNull()
            ?: return emptyList()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            StoredConversation(
                id = item.getString("id"),
                name = item.optString("name"),
                handle = item.optString("handle"),
                time = item.optString("time"),
                unread = item.optInt("unread")
            )
        }
    }

    override fun saveConversations(list: List<StoredConversation>) {
        val array = JSONArray()
        list.forEach { conversation ->
            array.put(
                JSONObject()
                    .put("id", conversation.id)
                    .put("name", conversation.name)
                    .put("handle", conversation.handle)
                    .put("time", conversation.time)
                    .put("unread", conversation.unread)
            )
        }
        prefs.edit().putString("conversations", array.toString()).apply()
    }

    override fun messages(conversationId: String): List<StoredMessage> {
        val array = runCatching { JSONArray(prefs.getString("messages_$conversationId", "[]")) }
            .getOrNull() ?: return emptyList()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            StoredMessage(
                id = item.getString("id"),
                text = item.optString("text"),
                mine = item.optBoolean("mine"),
                time = item.optString("time")
            )
        }
    }

    override fun saveMessages(conversationId: String, list: List<StoredMessage>) {
        val array = JSONArray()
        list.forEach { message ->
            array.put(
                JSONObject()
                    .put("id", message.id)
                    .put("text", message.text)
                    .put("mine", message.mine)
                    .put("time", message.time)
            )
        }
        prefs.edit().putString("messages_$conversationId", array.toString()).apply()
    }

    override fun communities(): List<StoredCommunity> {
        val array = runCatching { JSONArray(prefs.getString("communities", "[]")) }.getOrNull()
            ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            runCatching {
                val item = array.getJSONObject(index)
                val joined = item.optBoolean("joined")
                StoredCommunity(
                    id = item.getString("id"),
                    name = item.optString("name"),
                    description = item.optString("description"),
                    members = readMembers(item.opt("members"), joined),
                    joined = joined,
                    imagePath = item.optString("image_path")
                )
            }.getOrNull()
        }
    }

    /** Les versions 0.1 à 0.3 stockaient le nombre de membres en texte libre. */
    private fun readMembers(raw: Any?, joined: Boolean): List<StoredMember> {
        if (raw is JSONArray) {
            return (0 until raw.length()).mapNotNull { index ->
                runCatching {
                    val member = raw.getJSONObject(index)
                    StoredMember(
                        id = member.optString("id").ifBlank { "m-$index" },
                        name = member.optString("name"),
                        handle = member.optString("handle"),
                        role = member.optString("role")
                    )
                }.getOrNull()
            }
        }
        return if (joined) {
            listOf(StoredMember("me", userName, userHandle, CommunityRole.OWNER.name))
        } else {
            emptyList()
        }
    }

    override fun saveCommunities(list: List<StoredCommunity>) {
        val array = JSONArray()
        list.forEach { community ->
            val members = JSONArray()
            community.members.forEach { member ->
                members.put(
                    JSONObject()
                        .put("id", member.id)
                        .put("name", member.name)
                        .put("handle", member.handle)
                        .put("role", member.role)
                )
            }
            array.put(
                JSONObject()
                    .put("id", community.id)
                    .put("name", community.name)
                    .put("description", community.description)
                    .put("members", members)
                    .put("joined", community.joined)
                    .put("image_path", community.imagePath)
            )
        }
        prefs.edit().putString("communities", array.toString()).apply()
    }

    override fun communityPosts(communityId: String): List<StoredCommunityPost> {
        val array = runCatching { JSONArray(prefs.getString("community_posts_$communityId", "[]")) }
            .getOrNull() ?: return emptyList()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            StoredCommunityPost(
                id = item.getString("id"),
                authorName = item.optString("authorName"),
                authorHandle = item.optString("authorHandle"),
                text = item.optString("text"),
                time = item.optString("time")
            )
        }
    }

    override fun saveCommunityPosts(communityId: String, list: List<StoredCommunityPost>) {
        val array = JSONArray()
        list.forEach { post ->
            array.put(
                JSONObject()
                    .put("id", post.id)
                    .put("authorName", post.authorName)
                    .put("authorHandle", post.authorHandle)
                    .put("text", post.text)
                    .put("time", post.time)
            )
        }
        prefs.edit().putString("community_posts_$communityId", array.toString()).apply()
    }

    override fun notifications(): List<StoredNotification> {
        val array = runCatching { JSONArray(prefs.getString("notifications", "[]")) }.getOrNull()
            ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let { item ->
                StoredNotification(
                    id = item.optString("id"),
                    kind = item.optString("kind"),
                    title = item.optString("title"),
                    body = item.optString("body"),
                    time = item.optString("time"),
                    createdAt = item.optLong("created_at"),
                    read = item.optBoolean("read")
                )
            }
        }
    }

    override fun saveNotifications(list: List<StoredNotification>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("kind", item.kind)
                    .put("title", item.title)
                    .put("body", item.body)
                    .put("time", item.time)
                    .put("created_at", item.createdAt)
                    .put("read", item.read)
            )
        }
        prefs.edit().putString("notifications", array.toString()).apply()
    }

    override fun postComments(): Map<String, List<StoredPostComment>> {
        val raw = prefs.getString("post_comments", "{}") ?: "{}"
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val result = mutableMapOf<String, List<StoredPostComment>>()
        root.keys().forEach { postId ->
            val array = root.optJSONArray(postId) ?: return@forEach
            result[postId] = (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let { item ->
                    StoredPostComment(
                        id = item.optString("id"),
                        authorName = item.optString("author_name"),
                        authorHandle = item.optString("author_handle"),
                        text = item.optString("text"),
                        time = item.optString("time")
                    )
                }
            }
        }
        return result
    }

    override fun savePostComments(comments: Map<String, List<StoredPostComment>>) {
        val root = JSONObject()
        comments.forEach { (postId, list) ->
            val array = JSONArray()
            list.forEach { comment ->
                array.put(
                    JSONObject()
                        .put("id", comment.id)
                        .put("author_name", comment.authorName)
                        .put("author_handle", comment.authorHandle)
                        .put("text", comment.text)
                        .put("time", comment.time)
                )
            }
            root.put(postId, array)
        }
        prefs.edit().putString("post_comments", root.toString()).apply()
    }

    override fun appRoles(): Map<String, String> {
        val json = runCatching { JSONObject(prefs.getString("app_roles", "{}") ?: "{}") }.getOrNull()
            ?: return emptyMap()
        return json.keys().asSequence().associateWith { json.optString(it) }
    }

    override fun saveAppRoles(roles: Map<String, String>) {
        val json = JSONObject()
        roles.forEach { (handle, role) -> json.put(handle, role) }
        prefs.edit().putString("app_roles", json.toString()).apply()
    }

    override fun lives(): List<StoredLive> {
        val array = runCatching { JSONArray(prefs.getString("lives", "[]")) }.getOrNull()
            ?: return emptyList()
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            StoredLive(
                id = item.getString("id"),
                title = item.optString("title"),
                category = item.optString("category"),
                viewers = item.optString("viewers"),
                scheduled = item.optBoolean("scheduled"),
                reminder = item.optBoolean("reminder")
            )
        }
    }

    override fun saveLives(list: List<StoredLive>) {
        val array = JSONArray()
        list.forEach { live ->
            array.put(
                JSONObject()
                    .put("id", live.id)
                    .put("title", live.title)
                    .put("category", live.category)
                    .put("viewers", live.viewers)
                    .put("scheduled", live.scheduled)
                    .put("reminder", live.reminder)
            )
        }
        prefs.edit().putString("lives", array.toString()).apply()
    }

    override fun flag(key: String, default: Boolean): Boolean = prefs.getBoolean("flag_$key", default)
    override fun setFlag(key: String, value: Boolean) {
        prefs.edit().putBoolean("flag_$key", value).apply()
    }
}
