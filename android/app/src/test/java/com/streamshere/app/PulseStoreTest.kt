package com.streamshere.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.streamshere.app.data.PulseStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PulseStoreTest {

    private lateinit var store: PulseStore

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context.getSharedPreferences("pulse", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
        store = PulseStore(context)
    }

    @Test
    fun publication_puis_relecture() {
        store.publish("/tmp/a.mp4", "  ma vidéo  ", listOf("gaming", "live"), "@jean")
        val videos = PulseStore(ApplicationProvider.getApplicationContext()).videos()
        assertEquals(1, videos.size)
        assertEquals("ma vidéo", videos.first().caption)
        assertEquals(listOf("gaming", "live"), videos.first().hashtags)
        assertEquals("@jean", videos.first().author)
        assertEquals(0, videos.first().likes)
    }

    @Test
    fun le_like_se_bascule_et_se_compte() {
        val video = store.publish("/tmp/a.mp4", "", emptyList(), "@jean")
        store.toggleLike(video.id)
        assertEquals(1, store.videos().first().likes)
        assertTrue(store.videos().first().liked)
        store.toggleLike(video.id)
        assertEquals(0, store.videos().first().likes)
        assertFalse(store.videos().first().liked)
    }

    @Test
    fun un_commentaire_vide_est_ignore() {
        val video = store.publish("/tmp/a.mp4", "", emptyList(), "@jean")
        store.addComment(video.id, "@jean", "   ")
        assertEquals(0, store.videos().first().comments.size)
        store.addComment(video.id, "@jean", "  premier !  ")
        val comments = store.videos().first().comments
        assertEquals(1, comments.size)
        assertEquals("premier !", comments.first().text)
        assertEquals("@jean", comments.first().author)
    }

    @Test
    fun les_favoris_et_les_vues_persistent() {
        val video = store.publish("/tmp/a.mp4", "", emptyList(), "@jean")
        store.toggleFavorite(video.id)
        store.incrementView(video.id)
        store.incrementView(video.id)
        val stored = PulseStore(ApplicationProvider.getApplicationContext()).videos().first()
        assertTrue(stored.favorite)
        assertEquals(2, stored.views)
    }

    @Test
    fun le_suivi_se_bascule() {
        assertTrue(store.followedAuthors().isEmpty())
        assertEquals(setOf("@jean"), store.toggleFollow("@jean"))
        assertEquals(setOf("@jean"), store.followedAuthors())
        assertTrue(store.toggleFollow("@jean").isEmpty())
    }

    @Test
    fun la_suppression_retire_la_video() {
        val video = store.publish("/tmp/a.mp4", "", emptyList(), "@jean")
        store.delete(video.id)
        assertTrue(store.videos().isEmpty())
    }

    @Test
    fun des_donnees_corrompues_ne_font_pas_planter() {
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("pulse", android.content.Context.MODE_PRIVATE)
            .edit().putString("videos", "{pas du json").commit()
        assertTrue(PulseStore(ApplicationProvider.getApplicationContext()).videos().isEmpty())
    }
}
