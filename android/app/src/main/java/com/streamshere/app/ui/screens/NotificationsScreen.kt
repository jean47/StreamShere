package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.AppNotification
import com.streamshere.app.data.NotificationKind
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

/**
 * Centre de notifications local. Les évènements viennent de ce que fait l'utilisateur sur cet
 * appareil : rien n'est reçu du réseau, et rien n'est envoyé.
 */
@Composable
fun NotificationsScreen(state: StreamShereState, onBack: () -> Unit) {
    val items = state.notifications

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Notifications",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        "${state.unreadNotifications} non lue${if (state.unreadNotifications > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                if (items.isNotEmpty()) {
                    TextButton(onClick = { state.markNotificationsRead() }) {
                        Text("Tout lire", color = CyanAccent, fontSize = 11.sp)
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                GuideCard(
                    emoji = "🔔",
                    title = "Rien pour l'instant",
                    text = "Publie, commente ou programme un direct : chaque action s'inscrit ici. Aucune alerte ne vient d'un serveur.",
                    actionLabel = null,
                    onAction = null
                )
            }
        } else {
            items(items, key = { it.id }) { notification ->
                NotificationRow(notification)
            }
            item {
                TextButton(onClick = { state.clearNotifications() }) {
                    Text("Vider le centre", color = TextMuted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(notification: AppNotification) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (notification.read) SurfaceDark else NeonViolet.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineSoft)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (notification.read) OutlineSoft else NeonViolet,
                        CircleShape
                    )
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    notification.kind.label,
                    color = CyanAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    notification.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (notification.body.isNotBlank()) {
                    Text(notification.body, color = TextMuted, fontSize = 12.sp)
                }
                Text(notification.time, color = TextMuted, fontSize = 10.sp)
            }
        }
    }
}

@Suppress("unused")
private val kinds = NotificationKind.entries
