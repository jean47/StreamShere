package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.LiveStream
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.LiveTag
import com.streamshere.app.ui.components.NameWithBadge
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun LiveDetailScreen(live: LiveStream, state: StreamShereState, onBack: () -> Unit) {
    var draft by remember { mutableStateOf("") }
    val chat = remember {
        mutableStateListOf(
            "NekoStream" to "Ce clip 😂",
            "PixelRage" to "GG pour la game !",
            "MiloGame" to "Le setup est propre 🔥",
            "ZenixTV" to "On tient le top 500 ce soir",
            "LunaDream" to "Merci pour les subs 💜"
        )
    }
    val following = live.creator.id in state.followed

    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(
                    Brush.linearGradient(
                        live.creator.colors.ifEmpty { listOf(NeonViolet, CyanAccent) } + Color(0xFF0B0816)
                    )
                )
        ) {
            Box(Modifier.padding(12.dp)) {
                IconCircle(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    description = "Retour",
                    onClick = onBack,
                    background = Color.Black.copy(alpha = 0.4f),
                    tint = Color.White
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveTag()
                Spacer(Modifier.width(6.dp))
                Row(
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Visibility, null, tint = Color.White, modifier = Modifier.size(10.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(live.viewers, color = Color.White, fontSize = 9.sp)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .background(Color.Black.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, "Lecture", tint = Color.White, modifier = Modifier.size(36.dp))
            }
        }

        Column(Modifier.padding(16.dp)) {
            Text(live.title, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GradientAvatar(live.creator, 40.dp, ring = true)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    NameWithBadge(live.creator, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${live.creator.followers} abonnés · ${live.category}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = { state.toggleFollow(live.creator.id) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (following) SurfaceElevated else NeonViolet,
                        contentColor = if (following) TextPrimary else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(if (following) "Suivi" else "Suivre", fontSize = 12.sp)
                }
            }
        }

        HorizontalDivider(color = OutlineSoft)

        Text(
            "Chat du live",
            color = TextPrimary,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(chat) { line ->
                Row {
                    Text(
                        line.first,
                        color = VioletBright,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(line.second, color = TextPrimary, fontSize = 12.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Écrire dans le chat…", color = TextMuted) },
                maxLines = 3,
                shape = CircleShape,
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
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(NeonViolet, CircleShape)
                    .then(
                        Modifier.background(Color.Transparent)
                    ),
                contentAlignment = Alignment.Center
            ) {
                IconCircle(
                    icon = Icons.AutoMirrored.Filled.Send,
                    description = "Envoyer",
                    onClick = {
                        if (draft.isNotBlank()) {
                            chat.add("Toi" to draft.trim())
                            draft = ""
                        }
                    },
                    size = 44.dp,
                    background = NeonViolet,
                    tint = Color.White
                )
            }
        }
    }
}
