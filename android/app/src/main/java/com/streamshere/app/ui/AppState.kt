package com.streamshere.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.streamshere.app.data.AppRole
import com.streamshere.app.data.Community
import com.streamshere.app.data.CommunityMember
import com.streamshere.app.data.CommunityPost
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.data.Person
import com.streamshere.app.data.Conversation
import com.streamshere.app.data.Creator
import com.streamshere.app.data.LiveStream
import com.streamshere.app.data.MemoryStore
import com.streamshere.app.data.Message
import com.streamshere.app.data.Post
import com.streamshere.app.data.Store
import com.streamshere.app.data.StoredCommunity
import com.streamshere.app.data.StoredCommunityPost
import com.streamshere.app.data.StoredMember
import com.streamshere.app.data.StoredConversation
import com.streamshere.app.data.StoredLive
import com.streamshere.app.data.StoredMessage
import com.streamshere.app.data.AppNotification
import com.streamshere.app.ui.theme.Appearance
import com.streamshere.app.ui.theme.AppearanceMode
import com.streamshere.app.ui.theme.TextScale
import com.streamshere.app.data.NotificationKind
import com.streamshere.app.data.PostComment
import com.streamshere.app.data.StoredNotification
import com.streamshere.app.data.StoredPost
import com.streamshere.app.data.StoredPostComment

private val palette = listOf(
    listOf(Color(0xFFA855F7), Color(0xFF22D3EE)),
    listOf(Color(0xFFFF7AC6), Color(0xFF8B5CF6)),
    listOf(Color(0xFF22D3EE), Color(0xFF3B82F6)),
    listOf(Color(0xFFFFC24B), Color(0xFFFF6B6B))
)

private fun colorsFor(seed: String): List<Color> =
    palette[(seed.hashCode() and 0x7fffffff) % palette.size]

private const val MAX_NOTIFICATIONS = 60

class StreamShereState(val store: Store = MemoryStore()) {

    var name by mutableStateOf(store.userName)
    var handle by mutableStateOf(store.userHandle)
    var bio by mutableStateOf(store.userBio)
    var avatarPath by mutableStateOf(store.userAvatarPath)
    var bannerPath by mutableStateOf(store.userBannerPath)

    val posts = mutableStateListOf<Post>()
    val conversations = mutableStateListOf<Conversation>()
    val communities = mutableStateListOf<Community>()
    val lives = mutableStateListOf<LiveStream>()
    val messages = mutableStateMapOf<String, List<Message>>()
    val postComments = mutableStateMapOf<String, List<PostComment>>()
    val notifications = mutableStateListOf<AppNotification>()
    val liked = mutableStateListOf<String>()
    val joined = mutableStateListOf<String>()
    val appRoles = mutableStateMapOf<String, AppRole>()
    val communityMessages = mutableStateMapOf<String, List<CommunityPost>>()

    var notificationsEnabled by mutableStateOf(store.flag("notifications", true))
    var activityVisible by mutableStateOf(store.flag("activity", true))
    var query by mutableStateOf("")

    var appearance by mutableStateOf(
        when {
            store.flag("theme_light", false) -> AppearanceMode.LIGHT
            store.flag("theme_amoled", false) -> AppearanceMode.AMOLED
            else -> AppearanceMode.DARK
        }
    )

    var textScale by mutableStateOf(
        when {
            store.flag("text_xlarge", false) -> TextScale.XLARGE
            store.flag("text_large", false) -> TextScale.LARGE
            else -> TextScale.NORMAL
        }
    )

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
        // Une préférence illisible ne doit jamais empêcher l'application de démarrer.
        val storedCommunities = runCatching { store.communities() }.getOrDefault(emptyList())
        posts.clear()
        posts.addAll(runCatching { store.posts() }.getOrDefault(emptyList()).map { it.toPost(currentUser) })
        conversations.clear()
        conversations.addAll(
            runCatching { store.conversations() }.getOrDefault(emptyList()).map { it.toConversation() }
        )
        appRoles.clear()
        runCatching { store.appRoles() }.getOrDefault(emptyMap()).forEach { (memberHandle, role) ->
            appRoles[memberHandle] = AppRole.fromName(role)
        }
        communities.clear()
        communities.addAll(storedCommunities.map { it.toCommunity() })
        communityMessages.clear()
        storedCommunities.forEach { community ->
            communityMessages[community.id] =
                runCatching { store.communityPosts(community.id) }
                    .getOrDefault(emptyList())
                    .map { it.toCommunityPost() }
        }
        joined.clear()
        joined.addAll(storedCommunities.filter { it.joined }.map { it.id })
        notifications.clear()
        runCatching { store.notifications() }.getOrDefault(emptyList()).forEach {
            notifications.add(
                AppNotification(
                    id = it.id,
                    kind = NotificationKind.fromName(it.kind),
                    title = it.title,
                    body = it.body,
                    time = it.time,
                    createdAt = it.createdAt,
                    read = it.read
                )
            )
        }
        postComments.clear()
        runCatching { store.postComments() }.getOrDefault(emptyMap()).forEach { (postId, list) ->
            postComments[postId] = list.map {
                PostComment(it.id, it.authorName, it.authorHandle, it.text, it.time)
            }
        }
        lives.clear()
        lives.addAll(runCatching { store.lives() }.getOrDefault(emptyList()).map { it.toLive(currentUser) })
        messages.clear()
        conversations.forEach { conversation ->
            messages[conversation.id] =
                runCatching { store.messages(conversation.id) }
                    .getOrDefault(emptyList())
                    .map { it.toMessage() }
        }
    }

    fun publish(text: String, imageUri: String?) {
        if (text.isBlank() && imageUri == null) return
        posts.add(
            0,
            Post(
                id = newId("p"),
                author = currentUser,
                time = "À l'instant",
                text = text.trim(),
                imageUri = imageUri
            )
        )
        persistPosts()
        notify(NotificationKind.POSTS, "Publication envoyée", text.trim().take(80).ifBlank { "Photo publiée" })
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

    fun commentsFor(postId: String): List<PostComment> = postComments[postId].orEmpty()

    fun addPostComment(postId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val existing = commentsFor(postId)
        val comment = PostComment(
            id = newId("c"),
            authorName = name,
            authorHandle = handle,
            text = clean,
            time = "à l'instant"
        )
        postComments[postId] = existing + comment
        store.savePostComments(
            postComments.mapValues { (_, list) ->
                list.map { StoredPostComment(it.id, it.authorName, it.authorHandle, it.text, it.time) }
            }
        )
        val index = posts.indexOfFirst { it.id == postId }
        if (index >= 0) {
            posts[index] = posts[index].copy(comments = existing.size + 1)
            persistPosts()
        }
        notify(NotificationKind.COMMENTS, "Nouveau commentaire", clean.take(80))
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

    fun updateProfile(
        newName: String,
        newHandle: String,
        newBio: String,
        newAvatarPath: String = avatarPath,
        newBannerPath: String = bannerPath
    ) {
        val cleanName = newName.trim()
        if (cleanName.length >= 2) name = cleanName
        val cleanHandle = newHandle.trim().removePrefix("@").filter { it.isLetterOrDigit() || it == '_' }
        if (cleanHandle.isNotBlank()) handle = "@$cleanHandle"
        bio = newBio.trim()
        avatarPath = newAvatarPath
        bannerPath = newBannerPath
        store.userName = name
        store.userHandle = handle
        store.userBio = bio
        store.userAvatarPath = avatarPath
        store.userBannerPath = bannerPath
        for (index in posts.indices) {
            posts[index] = posts[index].copy(author = currentUser)
        }
        persistPosts()
    }

    fun createConversation(contactName: String, contactHandle: String) {
        val cleanName = contactName.trim().ifBlank { "Contact" }
        val cleanHandle = "@" + contactHandle.trim().removePrefix("@").ifBlank { "contact" }
        val id = newId("c")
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
            id = newId("m"),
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

    fun createCommunity(
        communityName: String,
        communityDescription: String = "",
        imagePath: String = ""
    ) {
        val cleanName = communityName.trim()
        if (cleanName.isBlank()) return
        val id = newId("k")
        val owner = CommunityMember("me", name, handle, CommunityRole.OWNER, appRoleOf(handle))
        communities.add(
            0,
            Community(
                id = id,
                name = cleanName,
                description = communityDescription.trim().ifBlank { "Communauté créée par $name." },
                members = listOf(owner),
                colors = colorsFor(cleanName),
                imagePath = imagePath
            )
        )
        joined.add(id)
        communityMessages[id] = emptyList()
        persistCommunities()
        notify(NotificationKind.COMMUNITIES, "Communauté créée", cleanName)
    }

    /** Le fondateur et les admins peuvent modifier nom, description et image, à tout moment. */
    fun updateCommunity(
        communityId: String,
        name: String,
        description: String,
        imagePath: String
    ): Boolean {
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return false
        val role = communities[index].roleOf(handle) ?: CommunityRole.MEMBER
        if (role != CommunityRole.OWNER && role != CommunityRole.ADMIN) return false
        val current = communities[index]
        val cleanName = name.trim().ifBlank { current.name }
        communities[index] = current.copy(
            name = cleanName,
            description = description.trim(),
            imagePath = imagePath
        )
        persistCommunities()
        notify(NotificationKind.COMMUNITIES, "Communauté mise à jour", cleanName)
        return true
    }

    fun updateCommunityDescription(communityId: String, description: String): Boolean {
        val current = communities.firstOrNull { it.id == communityId } ?: return false
        return updateCommunity(communityId, current.name, description, current.imagePath)
    }

    fun toggleJoin(communityId: String) {
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return
        val community = communities[index]
        if (community.roleOf(handle) == CommunityRole.OWNER) return
        if (joined.contains(communityId)) {
            communities[index] = community.copy(members = community.members.filterNot { it.handle == handle })
            joined.remove(communityId)
        } else {
            val me = CommunityMember("me", name, handle, CommunityRole.MEMBER, appRoleOf(handle))
            communities[index] = community.copy(members = community.members + me)
            joined.add(communityId)
        }
        persistCommunities()
    }

    fun communityById(communityId: String): Community? =
        communities.firstOrNull { it.id == communityId }

    fun addCommunityMember(communityId: String, memberName: String, memberHandle: String): Boolean {
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return false
        val cleanName = memberName.trim()
        if (cleanName.length < 2) return false
        val cleanHandle = normalizeHandle(memberHandle, cleanName)
        val community = communities[index]
        if (community.members.any { it.handle == cleanHandle }) return false
        val member = CommunityMember(
            id = newId("m"),
            name = cleanName,
            handle = cleanHandle,
            role = CommunityRole.MEMBER,
            appRole = appRoleOf(cleanHandle)
        )
        communities[index] = community.copy(members = community.members + member)
        persistCommunities()
        return true
    }

    fun removeCommunityMember(communityId: String, memberId: String) {
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return
        val community = communities[index]
        val role = community.roleOf(handle) ?: return
        if (role != CommunityRole.OWNER && role != CommunityRole.ADMIN) return
        val target = community.members.firstOrNull { it.id == memberId } ?: return
        if (target.role == CommunityRole.OWNER) return
        if (role == CommunityRole.ADMIN && target.role == CommunityRole.ADMIN) return
        communities[index] = community.copy(members = community.members.filterNot { it.id == memberId })
        persistCommunities()
    }

    fun setCommunityRole(communityId: String, memberId: String, role: CommunityRole) {
        if (role == CommunityRole.OWNER) return
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return
        val community = communities[index]
        if (community.roleOf(handle) != CommunityRole.OWNER) return
        val target = community.members.firstOrNull { it.id == memberId } ?: return
        if (target.role == CommunityRole.OWNER) return
        communities[index] = community.copy(
            members = community.members.map { if (it.id == memberId) it.copy(role = role) else it }
        )
        persistCommunities()
    }

    fun transferOwnership(communityId: String, memberId: String) {
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return
        val community = communities[index]
        if (community.roleOf(handle) != CommunityRole.OWNER) return
        val target = community.members.firstOrNull { it.id == memberId } ?: return
        if (target.handle == handle) return
        communities[index] = community.copy(
            members = community.members.map { member ->
                when {
                    member.id == target.id -> member.copy(role = CommunityRole.OWNER)
                    member.handle == handle -> member.copy(role = CommunityRole.ADMIN)
                    else -> member
                }
            }
        )
        persistCommunities()
    }

    fun deleteCommunity(communityId: String) {
        val index = communities.indexOfFirst { it.id == communityId }
        if (index < 0) return
        if (communities[index].roleOf(handle) != CommunityRole.OWNER) return
        communities.removeAt(index)
        joined.remove(communityId)
        communityMessages.remove(communityId)
        store.saveCommunityPosts(communityId, emptyList())
        persistCommunities()
    }

    fun communityPosts(communityId: String): List<CommunityPost> =
        communityMessages[communityId].orEmpty()

    fun postToCommunity(communityId: String, text: String) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val community = communities.firstOrNull { it.id == communityId } ?: return
        if (community.roleOf(handle) == null) return
        val post = CommunityPost(
            id = newId("cp"),
            authorName = name,
            authorHandle = handle,
            text = cleanText
        )
        val updated = communityMessages[communityId].orEmpty() + post
        communityMessages[communityId] = updated
        store.saveCommunityPosts(
            communityId,
            updated.map { StoredCommunityPost(it.id, it.authorName, it.authorHandle, it.text, it.time) }
        )
    }

    fun appRoleOf(memberHandle: String): AppRole =
        if (memberHandle == handle) AppRole.FOUNDER else appRoles[memberHandle] ?: AppRole.MEMBER

    fun setAppRole(memberHandle: String, role: AppRole) {
        if (memberHandle == handle || role == AppRole.FOUNDER) return
        appRoles[memberHandle] = role
        store.saveAppRoles(appRoles.mapValues { it.value.name })
        val updated = communities.map { community ->
            community.copy(
                members = community.members.map { member ->
                    if (member.handle == memberHandle) member.copy(appRole = role) else member
                }
            )
        }
        communities.clear()
        communities.addAll(updated)
        persistCommunities()
    }

    fun knownPeople(): List<Person> {
        val people = mutableMapOf<String, Person>()
        communities.forEach { community ->
            community.members.filterNot { it.handle == handle }.forEach { member ->
                people[member.handle] = Person(member.name, member.handle, appRoleOf(member.handle))
            }
        }
        conversations.forEach { conversation ->
            val contact = conversation.creator
            if (contact.handle != handle) {
                people[contact.handle] = Person(contact.name, contact.handle, appRoleOf(contact.handle))
            }
        }
        return people.values.sortedBy { it.name.lowercase() }
    }

    private var idCounter = 0

    private fun newId(prefix: String): String = "$prefix-${System.currentTimeMillis()}-${idCounter++}"

    private fun normalizeHandle(raw: String, fallbackName: String): String {
        val cleaned = raw.trim().removePrefix("@").replace(" ", "").lowercase()
        return if (cleaned.isBlank()) "@" + fallbackName.trim().lowercase().replace(" ", "") else "@$cleaned"
    }

    fun scheduleLive(title: String, category: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return
        lives.add(
            0,
            LiveStream(
                id = newId("l"),
                title = cleanTitle,
                creator = currentUser,
                category = category.trim().ifBlank { "Gaming" },
                viewers = "—",
                scheduled = true
            )
        )
        persistLives()
        notify(NotificationKind.LIVES, "Direct programmé", title.trim())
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

    val unreadNotifications: Int
        get() = notifications.count { !it.read }

    fun notificationPref(kind: NotificationKind): Boolean =
        store.flag("notif_${kind.name.lowercase()}", true)

    fun setNotificationPref(kind: NotificationKind, enabled: Boolean) {
        store.setFlag("notif_${kind.name.lowercase()}", enabled)
        // Réveille les écrans qui lisent la préférence.
        notificationsPrefVersion++
    }

    var notificationsPrefVersion by mutableStateOf(0)
        private set

    /** Enregistre un évènement local. Aucun envoi réseau : tout reste sur l'appareil. */
    fun notify(kind: NotificationKind, title: String, body: String) {
        if (!notificationsEnabled) return
        if (!notificationPref(kind)) return
        notifications.add(
            0,
            AppNotification(
                id = newId("n"),
                kind = kind,
                title = title,
                body = body,
                time = "à l'instant",
                createdAt = System.currentTimeMillis()
            )
        )
        if (notifications.size > MAX_NOTIFICATIONS) {
            notifications.removeRange(MAX_NOTIFICATIONS, notifications.size)
        }
        persistNotifications()
    }

    fun markNotificationsRead() {
        val updated = notifications.map { it.copy(read = true) }
        notifications.clear()
        notifications.addAll(updated)
        persistNotifications()
    }

    fun clearNotifications() {
        notifications.clear()
        persistNotifications()
    }

    private fun persistNotifications() {
        store.saveNotifications(
            notifications.map {
                StoredNotification(it.id, it.kind.name, it.title, it.body, it.time, it.createdAt, it.read)
            }
        )
    }

    fun applyAppearance(mode: AppearanceMode) {
        appearance = mode
        Appearance.mode = mode
        store.setFlag("theme_light", mode == AppearanceMode.LIGHT)
        store.setFlag("theme_amoled", mode == AppearanceMode.AMOLED)
    }

    fun applyTextScale(scale: TextScale) {
        textScale = scale
        Appearance.textScale = scale
        store.setFlag("text_large", scale == TextScale.LARGE)
        store.setFlag("text_xlarge", scale == TextScale.XLARGE)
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
            communities.map { community ->
                StoredCommunity(
                    id = community.id,
                    name = community.name,
                    description = community.description,
                    members = community.members.map { StoredMember(it.id, it.name, it.handle, it.role.name) },
                    joined = community.id in joined,
                    imagePath = community.imagePath
                )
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
        description = description,
        members = members.map { member ->
            CommunityMember(
                id = member.id,
                name = member.name,
                handle = member.handle,
                role = CommunityRole.fromName(member.role),
                appRole = if (member.handle == handle) AppRole.FOUNDER
                else appRoles[member.handle] ?: AppRole.MEMBER
            )
        },
        colors = colorsFor(name)
    )

    private fun StoredCommunityPost.toCommunityPost() = CommunityPost(
        id = id,
        authorName = authorName,
        authorHandle = authorHandle,
        text = text,
        time = time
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
