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

    val stories = listOf(luna, pixel, milo, zenix, neko, dark)

    val posts = listOf(
        Post(
            id = "p1",
            author = luna,
            time = "il y a 2 min",
            text = "On se retrouve ce soir pour un live survolté ! Préparez-vous, ça va être légendaire 🔥",
            bannerTitle = "LIVE TONIGHT",
            bannerSubtitle = "20H00 · Multigaming",
            likes = 1200,
            comments = 124,
            shares = 289
        ),
        Post(
            id = "p2",
            author = pixel,
            time = "il y a 12 min",
            text = "Nouveau setup terminé 🎮 Ce soir on teste le 1440p ensemble. Des pronostics sur la config ?",
            likes = 640,
            comments = 58,
            shares = 41
        ),
        Post(
            id = "p3",
            author = neko,
            time = "il y a 25 min",
            text = "Une petite pause café ☕ avant le prochain live ! 😊💜",
            likes = 980,
            comments = 72,
            shares = 12
        ),
        Post(
            id = "p4",
            author = milo,
            time = "il y a 1 h",
            text = "3 heures de ranked, 0 défaite. Je ne touche plus à rien aujourd'hui 😅",
            likes = 431,
            comments = 33,
            shares = 8
        ),
        Post(
            id = "p5",
            author = zenix,
            time = "il y a 2 h",
            text = "Le clip de la finale est en ligne 🏆 Merci pour les 12 k messages, vous êtes incroyables.",
            bannerTitle = "FINAL CLIP",
            bannerSubtitle = "Esport · 4 min",
            likes = 2100,
            comments = 210,
            shares = 340
        ),
        Post(
            id = "p0",
            author = currentUser,
            time = "il y a 3 h",
            text = "Premier post sur StreamShere ! Content de retrouver la communauté ici 💜",
            likes = 312,
            comments = 27,
            shares = 14
        ),
        Post(
            id = "p6",
            author = currentUser,
            time = "hier",
            text = "Nouveau thème pour le stream, testé et approuvé. Vous en pensez quoi ?",
            likes = 188,
            comments = 19,
            shares = 6
        )
    )

    val lives = listOf(
        LiveStream("l1", "Ranked jusqu'au top 500", luna, "Gaming", "8,6 k"),
        LiveStream("l2", "On parle du nouveau setup", pixel, "Just Chatting", "3,2 k"),
        LiveStream("l3", "Session piano & lo-fi", neko, "Musique", "1,9 k"),
        LiveStream("l4", "Finale communautaire", zenix, "Esport", "1,4 k"),
        LiveStream("l5", "Découverte : nouveau jeu indé", milo, "Gaming", "—", scheduled = true),
        LiveStream("l6", "Questions / réponses créateurs", dark, "Talk", "—", scheduled = true)
    )

    val conversations = listOf(
        Conversation("c1", luna, "13:12", unread = 2),
        Conversation("c2", pixel, "12:47"),
        Conversation("c3", neko, "12:32", unread = 1),
        Conversation("c4", zenix, "11:59"),
        Conversation("c5", milo, "11:43"),
        Conversation("c6", dark, "10:32")
    )

    fun messagesFor(id: String): List<Message> = when (id) {
        "c1" -> listOf(
            Message("m1", "Ça va ? 😊", false, "13:10"),
            Message("m2", "Oui et toi ?", true, "13:11"),
            Message("m3", "Super ! Tu regardes le live ce soir ?", false, "13:12"),
            Message("m4", "Oui bien sûr ! 🔥", true, "13:12")
        )
        "c2" -> listOf(
            Message("m1", "Merci pour ton soutien ❤️", false, "12:47"),
            Message("m2", "Avec plaisir, c'était un super live !", true, "12:48")
        )
        "c3" -> listOf(
            Message("m1", "On fait un duo ? 😄", false, "12:30"),
            Message("m2", "Carrément, ce soir après 20 h ?", true, "12:31"),
            Message("m3", "Parfait !", false, "12:32")
        )
        "c4" -> listOf(
            Message("m1", "À ce soir pour la finale !", false, "11:59"),
            Message("m2", "Je serai là 🏆", true, "12:00")
        )
        "c5" -> listOf(
            Message("m1", "Top 1 🎉", false, "11:43"),
            Message("m2", "Énorme, bravo !", true, "11:44")
        )
        else -> listOf(
            Message("m1", "Bonne journée !", false, "10:32"),
            Message("m2", "Merci, à toi aussi ☀️", true, "10:33")
        )
    }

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

    val trends = listOf(
        Trend("#StreamShere", "48,7 k publications"),
        Trend("#Gaming", "32,1 k publications"),
        Trend("#Live", "28,9 k publications"),
        Trend("#Communauté", "24,3 k publications"),
        Trend("#Technologie", "20,7 k publications")
    )

    val badges = listOf(
        "Top Créateur" to "👑",
        "Community Leader" to "🛡️",
        "Streamer Pro" to "🎥",
        "Innovateur" to "🚀"
    )
}
