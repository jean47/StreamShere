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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Conversation
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.NameWithBadge
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun MessagesScreen(
    state: StreamShereState,
    onOpenProfile: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    var newConversation by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    val shown = state.conversations.filter {
        filter.isBlank() ||
            it.creator.name.contains(filter, ignoreCase = true) ||
            it.creator.handle.contains(filter, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "Messages",
                subtitle = "Reste connecté avec ta communauté",
                onProfile = onOpenProfile,
                avatar = state.currentUser
            )
        }
        item {
            TextField(
                value = filter,
                onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Rechercher une conversation…", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = authFieldColors()
            )
        }
        item {
            Button(
                onClick = { newConversation = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
            ) {
                Text("Nouvelle conversation", fontSize = 13.sp)
            }
        }
        item { SectionHeader("Conversations") }

        if (state.conversations.isEmpty()) {
            item {
                GuideCard(
                    emoji = "💬",
                    title = "Aucune conversation",
                    text = "Messages, c'est Connect Social : les échanges privés entre membres du réseau.",
                    steps = listOf(
                        "Appuie sur « Nouvelle conversation »",
                        "Indique le nom et le pseudo de ton contact",
                        "Écris ton premier message"
                    ),
                    actionLabel = "Nouvelle conversation",
                    onAction = { newConversation = true }
                )
            }
        } else {
            items(shown, key = { it.id }) { conversation ->
                ConversationRow(
                    conversation = conversation,
                    last = state.messages[conversation.id].orEmpty().lastOrNull()?.text
                        ?: "Aucun message pour l'instant",
                    onClick = { onOpenChat(conversation.id) }
                )
            }
            if (shown.isEmpty()) {
                item {
                    GuideCard(
                        emoji = "🔍",
                        title = "Aucun contact trouvé",
                        text = "Aucune conversation ne correspond à « $filter »."
                    )
                }
            }
        }
    }

    if (newConversation) {
        NewConversationDialog(
            onDismiss = { newConversation = false },
            onConfirm = { name, handle ->
                state.createConversation(name, handle)
                newConversation = false
            }
        )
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

@Composable
private fun NewConversationDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.streamshere.app.ui.theme.SurfaceDark,
        title = { Text("Nouvelle conversation", color = TextPrimary) },
        text = {
            Column {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nom du contact", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = handle,
                    onValueChange = { handle = it },
                    placeholder = { Text("@pseudo", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, handle) },
                enabled = name.isNotBlank()
            ) {
                Text("Créer", color = NeonViolet)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextMuted)
            }
        }
    )
}
