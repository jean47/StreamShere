package com.streamshere.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.data.PrefsStore
import com.streamshere.app.ui.StreamShereState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PrefsStoreMigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun legacyCommunityIsMigratedWithOwner() {
        val prefs = context.getSharedPreferences("streamshere_data", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("user_name", "Joko")
            .putString("user_handle", "@joko74")
            .putString(
                "communities",
                """[{"id":"k-1","name":"Bêta testeur","members":"1 membre","activity":"à l'instant","joined":true}]"""
            )
            .commit()

        val community = PrefsStore(context).communities().single()

        assertEquals("Bêta testeur", community.name)
        assertEquals(1, community.members.size)
        assertEquals("@joko74", community.members.first().handle)
        assertEquals(CommunityRole.OWNER.name, community.members.first().role)
    }

    @Test
    fun corruptedPreferencesDoNotCrashStartup() {
        val prefs = context.getSharedPreferences("streamshere_data", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("communities", "pas du json")
            .putString("posts", "{cassé")
            .putString("app_roles", "][")
            .putString("lives", "3")
            .commit()

        val state = StreamShereState(PrefsStore(context))

        assertEquals(0, state.communities.size)
        assertEquals(0, state.posts.size)
        assertEquals(0, state.lives.size)
    }
}
