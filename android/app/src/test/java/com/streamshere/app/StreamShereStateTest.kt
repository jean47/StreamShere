package com.streamshere.app

import com.streamshere.app.data.AppRole
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.data.MemoryStore
import com.streamshere.app.ui.StreamShereState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamShereStateTest {

    @Test
    fun publishUpdateThenDeletePost() {
        val store = MemoryStore()
        val state = StreamShereState(store)

        state.publish("Premier message", null)
        assertEquals(1, state.posts.size)
        assertEquals("Premier message", state.posts.first().text)
        assertEquals(1, store.posts().size)

        val id = state.posts.first().id
        state.updatePost(id, "Message corrigé")
        assertEquals("Message corrigé", state.posts.first().text)
        assertEquals("Message corrigé", store.posts().first().text)

        state.updatePost(id, "   ")
        assertEquals("Message corrigé", state.posts.first().text)

        state.deletePost(id)
        assertTrue(state.posts.isEmpty())
        assertTrue(store.posts().isEmpty())
    }

    @Test
    fun communityRolesOwnershipAndDeletion() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Bêta testeur")
        val community = state.communities.first()
        assertEquals(CommunityRole.OWNER, community.roleOf(state.handle))
        assertEquals(1, community.members.size)

        state.addCommunityMember(community.id, "Nora", "@nora")
        val nora = state.communities.first().members.first { it.handle == "@nora" }
        assertEquals(CommunityRole.MEMBER, nora.role)

        state.setCommunityRole(community.id, nora.id, CommunityRole.MODERATOR)
        assertEquals(CommunityRole.MODERATOR, state.communities.first().roleOf("@nora"))

        state.transferOwnership(community.id, nora.id)
        assertEquals(CommunityRole.OWNER, state.communities.first().roleOf("@nora"))
        assertEquals(CommunityRole.ADMIN, state.communities.first().roleOf(state.handle))

        state.deleteCommunity(community.id)
        assertEquals(1, state.communities.size)
    }

    @Test
    fun communityPostsAreStored() {
        val store = MemoryStore()
        val state = StreamShereState(store)
        state.createCommunity("Test")
        val id = state.communities.first().id
        state.postToCommunity(id, "Premier message")
        assertEquals(1, state.communityPosts(id).size)
        assertEquals("Premier message", store.communityPosts(id).first().text)
    }

    @Test
    fun founderAssignsAppRoles() {
        val state = StreamShereState(MemoryStore())
        state.createCommunity("Test")
        val id = state.communities.first().id
        state.addCommunityMember(id, "Nora", "@nora")

        assertEquals(AppRole.FOUNDER, state.appRoleOf(state.handle))
        assertEquals(AppRole.MEMBER, state.appRoleOf("@nora"))

        state.setAppRole("@nora", AppRole.BETA_TESTER)
        assertEquals(AppRole.BETA_TESTER, state.appRoleOf("@nora"))
        assertEquals(AppRole.BETA_TESTER, state.knownPeople().first { it.handle == "@nora" }.appRole)

        state.setAppRole(state.handle, AppRole.MEMBER)
        assertEquals(AppRole.FOUNDER, state.appRoleOf(state.handle))
    }

    @Test
    fun sharesOnlyIncreaseWhenRecorded() {
        val state = StreamShereState(MemoryStore())
        state.publish("Un partage", null)
        val id = state.posts.first().id

        assertEquals(0, state.posts.first().shares)
        state.markShared(id)
        assertEquals(1, state.posts.first().shares)
    }
}
