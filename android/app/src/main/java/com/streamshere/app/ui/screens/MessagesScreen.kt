package com.streamshere.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Conversation
import com.streamshere.app.data.MockData
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.EmptyState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.NameWithBadge
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.components.SearchPill
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun MessagesScreen(
    state: StreamShereState,
    onOpenProfile: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "Messages",
                subtitle = "Reste connecté avec ta communauté",
                onProfile = onOpenProfile
            )
        }
        item { SearchPill("Rechercher une conversation…") }
        if (MockData.conversations.isEmpty()) {
            item { EmptyState("Aucune conversation pour l'instant.") }
        } else {
            items(MockData.conversations, key = { it.id }) { conversation ->
                ConversationRow(
                    conversation = conversation,
                    last = state.lastMessage(conversation.id),
                    onClick = { onOpenChat(conversation.id) }
                )
            }
        }
    }
}

@Composable
private fun ConversationRow(conversation: Conversation, last: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GradientAvatar(conversation.creator, 50.dp, ring = conversation.unread > 0)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NameWithBadge(conversation.creator, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                Text(conversation.time, color = TextMuted, fontSize = 10.sp)
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = last,
                    color = if (conversation.unread > 0) TextPrimary else TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (conversation.unread > 0) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .background(NeonViolet, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            conversation.unread.toString(),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
