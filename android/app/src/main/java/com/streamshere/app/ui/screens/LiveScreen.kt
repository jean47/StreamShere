package com.streamshere.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.LiveStream
import com.streamshere.app.data.MockData
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.LiveTag
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun LiveScreen(state: StreamShereState, onOpenProfile: () -> Unit, onWatch: (String) -> Unit) {
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf("En cours", "À venir", "Suivis")
    val lives = when (tab) {
        0 -> MockData.lives.filter { !it.scheduled }
        1 -> MockData.lives.filter { it.scheduled }
        else -> MockData.lives.filter { it.creator.id in state.followed }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Live",
                subtitle = "Suis tes créateurs en direct",
                onProfile = onOpenProfile
            )
        }
        item {
            TabRow(
                selectedTabIndex = tab,
                containerColor = Color.Transparent,
                contentColor = VioletBright,
                divider = {}
            ) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(label, fontSize = 13.sp) },
                        selectedContentColor = VioletBright,
                        unselectedContentColor = TextMuted
                    )
                }
            }
        }
        if (lives.isEmpty()) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Aucun direct ici pour le moment.\nSuis des créateurs pour les retrouver.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(lives, key = { it.id }) { live ->
                LiveCard(live = live, onWatch = { onWatch(live.id) })
            }
        }
    }
}

@Composable
private fun LiveCard(live: LiveStream, onWatch: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, OutlineSoft)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(
                        Brush.linearGradient(
                            live.creator.colors.ifEmpty { listOf(NeonViolet, CyanAccent) } + Color(0xFF120E24)
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (live.scheduled) {
                        Text(
                            "À VENIR",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    } else {
                        LiveTag()
                        ViewersTag(live.viewers)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                        .background(Color.Black.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = "Regarder",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GradientAvatar(live.creator, 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        live.title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${live.creator.name} · ${live.category}",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = onWatch,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (live.scheduled) SurfaceElevated else NeonViolet,
                        contentColor = if (live.scheduled) TextPrimary else Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (live.scheduled) "Rappel" else "Regarder", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ViewersTag(viewers: String) {
    Row(
        modifier = Modifier
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Visibility,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(10.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(viewers, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Medium)
    }
}
