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
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.LiveTag
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun LiveScreen(
    state: StreamShereState,
    onOpenProfile: () -> Unit,
    onOpenExplore: () -> Unit,
    onWatch: (String) -> Unit,
    onCreateLive: () -> Unit = {}
) {
    var tab by remember { mutableStateOf(0) }
    var scheduleDialog by remember { mutableStateOf(false) }
    val tabs = listOf("En cours", "À venir")
    val liveNow = state.lives.filter { !it.scheduled }
    val upcoming = state.lives.filter { it.scheduled }
    val shown = if (tab == 0) liveNow else upcoming

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = "Live",
                subtitle = "Suis tes créateurs en direct",
                onProfile = onOpenProfile,
                avatar = state.currentUser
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
        item {
            Button(
                onClick = onCreateLive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveRed,
                    contentColor = Color.White
                )
            ) {
                Text("Créer un live", fontSize = 13.sp)
            }
        }
        item {
            Button(
                onClick = { scheduleDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SurfaceElevated,
                    contentColor = TextPrimary
                ),
                border = BorderStroke(1.dp, OutlineSoft)
            ) {
                Text("Programmer un direct", fontSize = 13.sp)
            }
        }
        if (shown.isEmpty()) {
            item {
                if (tab == 0) {
                    GuideCard(
                        emoji = "🔴",
                        title = "Aucun direct en cours",
                        text = "Programme un direct : il apparaîtra dans « À venir », puis ici quand tu le démarres.",
                        steps = listOf(
                            "Appuie sur « Programmer un direct »",
                            "Retrouve-le dans l'onglet « À venir »",
                            "Démarre-le pour le voir en cours"
                        )
                    )
                } else {
                    GuideCard(
                        emoji = "🗓️",
                        title = "Aucun direct programmé",
                        text = "Les directs annoncés à l'avance s'affichent ici avec leur catégorie.",
                        actionLabel = "Programmer un direct",
                        onAction = { scheduleDialog = true }
                    )
                }
            }
        } else {
            items(shown, key = { it.id }) { live ->
                LiveCard(
                    live = live,
                    onWatch = { onWatch(live.id) },
                    onReminder = { state.toggleReminder(live.id) },
                    onStart = { state.startLive(live.id) }
                )
            }
        }
        item {
            GuideCard(
                emoji = "💬",
                title = "Le chat du direct",
                text = "Ouvre un direct en cours pour regarder et écrire dans le chat avec les autres spectateurs.",
                actionLabel = "Explorer les créateurs",
                onAction = onOpenExplore
            )
        }
    }

    if (scheduleDialog) {
        ScheduleLiveDialog(
            onDismiss = { scheduleDialog = false },
            onConfirm = { title, category ->
                state.scheduleLive(title, category)
                scheduleDialog = false
                tab = 1
            }
        )
    }
}

@Composable
private fun LiveCard(
    live: LiveStream,
    onWatch: () -> Unit,
    onReminder: () -> Unit,
    onStart: () -> Unit
) {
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
                            Text(live.viewers, color = Color.White, fontSize = 9.sp)
                        }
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
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (live.scheduled) {
                        Button(
                            onClick = onReminder,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (live.reminder) NeonViolet else SurfaceElevated,
                                contentColor = if (live.reminder) Color.White else TextPrimary
                            )
                        ) {
                            Text(if (live.reminder) "Rappel activé" else "Me rappeler", fontSize = 12.sp)
                        }
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
                        ) {
                            Text("Démarrer", fontSize = 12.sp)
                        }
                    } else {
                        Button(
                            onClick = onWatch,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
                        ) {
                            Text("Regarder", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
