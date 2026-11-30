package com.streamshere.app

import com.streamshere.app.data.PulseFeed
import com.streamshere.app.data.PulseFlow
import com.streamshere.app.data.PulseVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PulseFeedTest {

    private val now = 1_767_000_000_000L

    private fun video(
        id: String,
        author: String,
        hoursAgo: Long = 1,
        likes: Int = 0,
        views: Int = 0,
        favorite: Boolean = false,
        comments: Int = 0
    ) = PulseVideo(
        id = id,
        path = "/tmp/$id.mp4",
        caption = "vidéo $id",
        hashtags = listOf("gaming"),
        author = author,
        createdAt = now - hoursAgo * 3_600_000L,
        likes = likes,
        views = views,
        favorite = favorite,
        comments = (1..comments).map {
            com.streamshere.app.data.PulseComment("$id-$it", "@x", "commentaire", now)
        }
    )

    @Test
    fun le_score_monte_avec_l_engagement() {
        val faible = video("a", "@a", likes = 1)
        val fort = video("b", "@b", likes = 50)
        assertTrue(PulseFeed.score(fort, now) > PulseFeed.score(faible, now))
    }

    @Test
    fun la_fraicheur_departage_a_engagement_egal() {
        val recente = video("a", "@a", hoursAgo = 1, likes = 10)
        val ancienne = video("b", "@b", hoursAgo = 500, likes = 10)
        assertTrue(PulseFeed.score(recente, now) > PulseFeed.score(ancienne, now))
    }

    @Test
    fun pour_toi_plafonne_les_videos_par_createur() {
        val videos = listOf(
            video("a1", "@a", likes = 100),
            video("a2", "@a", likes = 90),
            video("a3", "@a", likes = 80),
            video("b1", "@b", likes = 10)
        )
        val feed = PulseFeed.forYou(videos, now, maxPerAuthor = 2)
        assertEquals(4, feed.size)
        assertEquals(2, feed.take(2).count { it.author == "@a" })
        assertEquals("@a", feed.first().author)
        assertEquals("@b", feed[2].author)
        assertEquals("a3", feed.last().id)
    }

    @Test
    fun pour_toi_garde_toutes_les_videos() {
        val videos = (1..6).map { video("v$it", "@createur$it", likes = it) }
        val feed = PulseFeed.forYou(videos, now)
        assertEquals(videos.size, feed.size)
        assertEquals(videos.map { it.id }.toSet(), feed.map { it.id }.toSet())
    }

    @Test
    fun abonnements_ne_garde_que_les_createurs_suivis() {
        val videos = listOf(
            video("a1", "@suivi"),
            video("b1", "@inconnu")
        )
        val feed = PulseFeed.forFlow(PulseFlow.ABONNEMENTS, videos, setOf("@suivi"), now)
        assertEquals(listOf("a1"), feed.map { it.id })
    }

    @Test
    fun nouveautes_trie_de_la_plus_recente_a_la_plus_ancienne() {
        val videos = listOf(
            video("vieille", "@a", hoursAgo = 100, likes = 999),
            video("recente", "@b", hoursAgo = 1)
        )
        assertEquals(listOf("recente", "vieille"), PulseFeed.newest(videos).map { it.id })
    }

    @Test
    fun favoris_ne_garde_que_les_favoris() {
        val videos = listOf(
            video("a", "@a", favorite = true),
            video("b", "@b", favorite = false)
        )
        assertEquals(listOf("a"), PulseFeed.forFlow(PulseFlow.FAVORIS, videos, emptySet(), now).map { it.id })
    }

    @Test
    fun les_hashtags_sont_comptes_sans_casse() {
        val videos = listOf(
            PulseVideo("1", "/1", "", listOf("Gaming", "live"), "@a", now),
            PulseVideo("2", "/2", "", listOf("gaming"), "@b", now)
        )
        assertEquals(listOf("gaming", "live"), PulseFeed.hashtagsOf(videos))
    }
}
