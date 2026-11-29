package com.streamshere.app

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
    fun sharesOnlyIncreaseWhenRecorded() {
        val state = StreamShereState(MemoryStore())
        state.publish("Un partage", null)
        val id = state.posts.first().id

        assertEquals(0, state.posts.first().shares)
        state.markShared(id)
        assertEquals(1, state.posts.first().shares)
    }
}
