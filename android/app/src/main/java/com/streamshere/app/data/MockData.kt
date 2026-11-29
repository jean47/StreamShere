package com.streamshere.app.data

import androidx.compose.ui.graphics.Color

object MockData {

    val currentUser = Creator(
        id = "me",
        name = "Jakobobo",
        handle = "@jakobobo",
        followers = "12,8 k",
        verified = true,
        bio = "Passionné de stream, de technologie et de gaming !",
        colors = listOf(Color(0xFFA855F7), Color(0xFF22D3EE))
    )

    val luna = Creator("luna", "LunaDream", "@LunaDream", "1,2 M", verified = true, live = true,
        colors = listOf(Color(0xFFFF7AC6), Color(0xFF8B5CF6)))
    val pixel = Creator("pixel", "PixelRage", "@PixelRage", "890 k", verified = true, live = true,
        colors = listOf(Color(0xFF22D3EE), Color(0xFF3B82F6)))
    val milo = Creator("milo", "MiloGame", "@MiloGame", "755 k", live = true,
        colors = listOf(Color(0xFFFFC24B), Color(0xFFFF6B6B)))
    val zenix = Creator("zenix", "ZenixTV", "@ZenixTV", "640 k", verified = true, live = true,
        colors = listOf(Color(0xFFA855F7), Color(0xFF4C1D95)))
    val neko = Creator("neko", "NekoStream", "@NekoStream", "310 k",
        colors = listOf(Color(0xFFF9A8D4), Color(0xFFA855F7)))
    val dark = Creator("dark", "DarkVibes", "@DarkVibes", "120 k",
        colors = listOf(Color(0xFF64748B), Color(0xFF1E293B)))

    val creators = listOf(luna, pixel, milo, zenix, neko, dark)

    val stories: List<Creator> = emptyList()

    val posts: List<Post> = emptyList()

    val lives = listOf(
        LiveStream("l1", "Ranked jusqu'au top 500", luna, "Gaming", "8,6 k"),
        LiveStream("l2", "On parle du nouveau setup", pixel, "Just Chatting", "3,2 k"),
        LiveStream("l3", "Session piano & lo-fi", neko, "Musique", "1,9 k"),
        LiveStream("l4", "Finale communautaire", zenix, "Esport", "1,4 k"),
        LiveStream("l5", "Découverte : nouveau jeu indé", milo, "Gaming", "—", scheduled = true),
        LiveStream("l6", "Questions / réponses créateurs", dark, "Talk", "—", scheduled = true)
    )

    val conversations: List<Conversation> = emptyList()

    fun messagesFor(id: String): List<Message> = emptyList()

    val communities = listOf(
        Community("k1", "StreamShere France", "124 k membres", "24 en ligne", listOf(Color(0xFF8B5CF6), Color(0xFF22D3EE))),
        Community("k2", "Gaming Zone", "72 k membres", "12 en ligne", listOf(Color(0xFF22D3EE), Color(0xFF3B82F6))),
        Community("k3", "Tech & IA", "49 k membres", "8 en ligne", listOf(Color(0xFFA855F7), Color(0xFF6D28D9))),
        Community("k4", "Créateurs francophones", "38 k membres", "17 en ligne", listOf(Color(0xFFFF7AC6), Color(0xFF8B5CF6))),
        Community("k5", "Musique & Live", "26 k membres", "5 en ligne", listOf(Color(0xFFFFC24B), Color(0xFFFF6B6B)))
    )

    val categories = listOf(
        Category("Gaming", "2,4 M membres", "🎮"),
        Category("Live", "1,8 M membres", "🔴"),
        Category("Musique", "1,3 M membres", "🎙️"),
        Category("Tech & IA", "1,1 M membres", "🤖"),
        Category("Animaux", "860 k membres", "🐾"),
        Category("Sport", "1,4 M membres", "⚽"),
        Category("Art & Création", "720 k membres", "🎨"),
        Category("Cinéma & Séries", "980 k membres", "🎬")
    )

    val trends: List<Trend> = emptyList()

    val badges = listOf(
        "Top Créateur" to "👑",
        "Community Leader" to "🛡️",
        "Streamer Pro" to "🎥",
        "Innovateur" to "🚀"
    )
}
