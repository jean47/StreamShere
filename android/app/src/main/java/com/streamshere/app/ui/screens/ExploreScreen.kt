package com.streamshere.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

private val categories = listOf("Gaming", "Musique", "Tech", "Sport", "Art", "Cinéma")

@Composable
fun ExploreScreen(state: StreamShereState, onOpenProfile: () -> Unit) {
    val needle = state.query.trim()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Explorer",
                subtitle = "Découvre le contenu qui te correspond",
                onProfile = onOpenProfile,
                avatar = state.currentUser
            )
        }
        item {
            TextField(
                value = state.query,
                onValueChange = { state.query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Rechercher sur StreamShere…", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted)
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { state.query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Effacer", tint = TextMuted)
                        }
                    }
                },
                colors = authFieldColors()
            )
        }

        if (needle.isEmpty()) {
            item {
                GuideCard(
                    emoji = "🧭",
                    title = "Comment explorer",
                    text = "La recherche couvre tes publications, tes conversations et les communautés.",
                    steps = listOf(
                        "Tape un mot dans la recherche",
                        "Les résultats s'affichent sous le champ",
                        "Appuie sur une catégorie pour lancer une recherche"
                    )
                )
            }
            item { SectionHeader("Catégories") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, OutlineSoft),
                            modifier = Modifier.clickable { state.query = category }
                        ) {
                            Text(
                                category,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
            item {
                GuideCard(
                    emoji = "🔥",
                    title = "Les tendances arrivent",
                    text = "Quand la communauté publiera, les hashtags les plus utilisés remonteront ici."
                )
            }
            return@LazyColumn
        }

        val posts = state.posts.filter { it.text.contains(needle, ignoreCase = true) }
        val conversations = state.conversations.filter {
            it.creator.name.contains(needle, ignoreCase = true) ||
                it.creator.handle.contains(needle, ignoreCase = true)
        }
        val communities = state.communities.filter { it.name.contains(needle, ignoreCase = true) }

        if (posts.isEmpty() && conversations.isEmpty() && communities.isEmpty()) {
            item {
                GuideCard(
                    emoji = "🔍",
                    title = "Aucun résultat",
                    text = "Rien ne correspond à « $needle ». Essaie un autre mot ou publie sur ce sujet.",
                    actionLabel = "Effacer la recherche",
                    onAction = { state.query = "" }
                )
            }
            return@LazyColumn
        }

        if (posts.isNotEmpty()) {
            item { SectionHeader("Publications (${posts.size})") }
            items(posts, key = { "post-${it.id}" }) { post ->
                ResultRow(
                    title = post.author.name,
                    subtitle = post.text.ifBlank { "Publication avec image" },
                    badge = "Publication"
                )
            }
        }
        if (conversations.isNotEmpty()) {
            item { SectionHeader("Conversations (${conversations.size})") }
            items(conversations, key = { "conv-${it.id}" }) { conversation ->
                ResultRow(
                    title = conversation.creator.name,
                    subtitle = conversation.creator.handle,
                    badge = "Conversation"
                )
            }
        }
        if (communities.isNotEmpty()) {
            item { SectionHeader("Communautés (${communities.size})") }
            items(communities, key = { "comm-${it.id}" }) { community ->
                ResultRow(
                    title = community.name,
                    subtitle = "${community.members} · ${community.activity}",
                    badge = "Communauté"
                )
            }
        }
    }
}

@Composable
private fun ResultRow(title: String, subtitle: String, badge: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 2
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .background(VioletBright.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(badge, color = VioletBright, fontSize = 9.sp)
        }
    }
}
