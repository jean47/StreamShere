package com.streamshere.app.data

/**
 * Classement et filtrage des flux PULSE. Logique pure, sans Android : testable directement.
 *
 * Le classement reste volontairement simple pour le prototype : engagement pondéré, pénalité de
 * fraîcheur, et plafond par créateur pour éviter qu'un seul profil occupe tout le flux.
 */
object PulseFeed {

    private const val HOUR_MS = 3_600_000L
    const val MAX_PER_AUTHOR = 2

    fun score(video: PulseVideo, now: Long): Double {
        val engagement = video.likes * 3.0 +
            video.comments.size * 4.0 +
            video.views * 0.05 +
            if (video.favorite) 2.0 else 0.0
        val ageHours = (now - video.createdAt).coerceAtLeast(0) / HOUR_MS.toDouble()
        val freshness = 24.0 / (24.0 + ageHours)
        return engagement * freshness
    }

    fun forYou(videos: List<PulseVideo>, now: Long, maxPerAuthor: Int = MAX_PER_AUTHOR): List<PulseVideo> {
        val ranked = videos.sortedByDescending { score(it, now) }
        val kept = mutableListOf<PulseVideo>()
        val deferred = mutableListOf<PulseVideo>()
        val perAuthor = mutableMapOf<String, Int>()
        ranked.forEach { video ->
            val seen = perAuthor[video.author] ?: 0
            if (seen < maxPerAuthor) {
                kept += video
                perAuthor[video.author] = seen + 1
            } else {
                deferred += video
            }
        }
        return kept + deferred
    }

    fun following(videos: List<PulseVideo>, followedAuthors: Set<String>, now: Long): List<PulseVideo> =
        forYou(videos.filter { it.author in followedAuthors }, now)

    fun newest(videos: List<PulseVideo>): List<PulseVideo> =
        videos.sortedByDescending { it.createdAt }

    fun favorites(videos: List<PulseVideo>): List<PulseVideo> =
        newest(videos.filter { it.favorite })

    fun forFlow(
        flow: PulseFlow,
        videos: List<PulseVideo>,
        followedAuthors: Set<String>,
        now: Long
    ): List<PulseVideo> = when (flow) {
        PulseFlow.POUR_TOI -> forYou(videos, now)
        PulseFlow.ABONNEMENTS -> following(videos, followedAuthors, now)
        PulseFlow.NOUVEAUTES -> newest(videos)
        PulseFlow.FAVORIS -> favorites(videos)
    }

    fun hashtagsOf(videos: List<PulseVideo>): List<String> =
        videos.flatMap { it.hashtags }.groupingBy { it.lowercase() }.eachCount()
            .entries.sortedByDescending { it.value }
            .map { it.key }
}
