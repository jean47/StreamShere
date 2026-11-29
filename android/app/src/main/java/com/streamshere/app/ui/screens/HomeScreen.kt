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
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Creator
import com.streamshere.app.data.MockData
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.EmptyState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.PostCard
import com.streamshere.app.ui.components.SearchPill
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.components.StreamShereLogo
import com.streamshere.app.ui.components.StoryBubble
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun HomeScreen(
    state: StreamShereState,
    onOpenExplore: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCommunities: () -> Unit
) {
    var composerText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HomeHeader(
                unread = 0,
                onMessages = onOpenMessages,
                onProfile = onOpenProfile
            )
        }
        item { SearchPill("Rechercher sur StreamShere…", onClick = onOpenExplore) }
        if (MockData.stories.isNotEmpty()) {
            item { StoriesRow(state) }
        }
        item {
            ComposerCard(
                avatar = state.currentUser,
                text = composerText,
                onTextChange = { composerText = it },
                onPublish = {
                    state.publish(composerText)
                    composerText = ""
                }
            )
        }
        if (MockData.trends.isNotEmpty()) {
            item { TrendsRow() }
        }
        if (state.posts.isEmpty()) {
            item { EmptyState("Aucune publication pour l'instant. Écris le premier message.") }
        } else {
            items(state.posts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    liked = post.id in state.liked,
                    onLike = { state.toggleLike(post.id) },
                    onAuthorClick = onOpenProfile
                )
            }
        }
        item { JoinCommunityCard(onClick = onOpenCommunities) }
    }
}

@Composable
private fun HomeHeader(unread: Int, onMessages: () -> Unit, onProfile: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StreamShereLogo(38.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Accueil", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                "Ton fil d'actualité personnalisé",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
        BadgedBox(badge = { if (unread > 0) Badge { Text(unread.toString()) } }) {
            IconCircle(Icons.Filled.ChatBubble, "Messages", onMessages)
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.clickable { onProfile() }) {
            GradientAvatar(MockData.currentUser, 40.dp, ring = true)
        }
    }
}

@Composable
private fun StoriesRow(state: StreamShereState) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            StoryBubble(creator = null, label = "Votre story", isAdd = true)
        }
        items(MockData.stories, key = { it.id }) { creator ->
            StoryBubble(creator = creator, label = creator.name)
        }
    }
}

@Composable
private fun TrendsRow() {
    Column {
        SectionHeader("Tendances du moment 🔥")
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MockData.trends) { trend ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, OutlineSoft)
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Text(trend.tag, color = VioletBright, style = MaterialTheme.typography.labelLarge)
                        Text(trend.posts, color = TextMuted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerCard(
    avatar: Creator,
    text: String,
    onTextChange: (String) -> Unit,
    onPublish: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, OutlineSoft)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientAvatar(avatar, 40.dp)
                Spacer(Modifier.width(10.dp))
                TextField(
                    value = text,
                    onValueChange = onTextChange,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Quoi de neuf ?", color = TextMuted) },
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = VioletBright,
                        focusedPlaceholderColor = TextMuted,
                        unfocusedPlaceholderColor = TextMuted
                    )
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ComposerAction(Icons.Filled.PhotoCamera, "Photo")
                ComposerAction(Icons.Filled.Videocam, "Live")
                ComposerAction(Icons.Filled.Poll, "Sondage")
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onPublish,
                    enabled = text.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonViolet,
                        disabledContainerColor = SurfaceElevated,
                        disabledContentColor = TextMuted
                    )
                ) {
                    Text("Publier", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ComposerAction(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier
            .clickable { }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = TextMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
private fun JoinCommunityCard(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(NeonViolet, Color(0xFF2B1B4D))),
                RoundedCornerShape(22.dp)
            )
            .clickable { onClick() }
            .padding(18.dp)
    ) {
        Column {
            Text("Rejoins la communauté StreamShere 🚀", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "Découvre, partage, crée et fais partie de l'aventure.",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                Text(
                    "Découvrir",
                    color = NeonViolet,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}
