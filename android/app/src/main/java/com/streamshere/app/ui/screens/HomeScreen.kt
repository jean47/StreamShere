package com.streamshere.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Creator
import com.streamshere.app.data.Post
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.LocalImage
import com.streamshere.app.ui.components.PostCard
import com.streamshere.app.ui.components.PostCommentsSheet
import com.streamshere.app.ui.components.SearchPill
import com.streamshere.app.ui.components.StreamShereLogo
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun HomeScreen(
    state: StreamShereState,
    onOpenExplore: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCommunities: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    var composerText by remember { mutableStateOf("") }
    var composerImage by remember { mutableStateOf<String?>(null) }
    var commentTarget by remember { mutableStateOf<Post?>(null) }
    var editTarget by remember { mutableStateOf<Post?>(null) }
    var deleteTarget by remember { mutableStateOf<Post?>(null) }
    var pollDialog by remember { mutableStateOf(false) }
    var liveDialog by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        composerImage = uri?.toString()
    }
    val share = rememberPostSharer { id -> state.markShared(id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HomeHeader(
                avatar = state.currentUser,
                unread = state.unreadNotifications,
                onMessages = onOpenMessages,
                onNotifications = onOpenNotifications,
                onProfile = onOpenProfile
            )
        }
        item { SearchPill("Rechercher sur StreamShere…", onClick = onOpenExplore) }
        item {
            ComposerCard(
                avatar = state.currentUser,
                text = composerText,
                imageUri = composerImage,
                onTextChange = { composerText = it },
                onPickImage = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearImage = { composerImage = null },
                onPoll = { pollDialog = true },
                onLive = { liveDialog = true },
                onPublish = {
                    state.publish(composerText, composerImage)
                    composerText = ""
                    composerImage = null
                }
            )
        }
        if (state.posts.isEmpty()) {
            item {
                GuideCard(
                    emoji = "🌌",
                    title = "Ton fil est vide",
                    text = "Le fil Nexus affiche tes publications et celles des créateurs que tu suis.",
                    steps = listOf(
                        "Écris dans « Quoi de neuf ? » puis appuie sur Publier",
                        "Ajoute une photo avec l'icône Photo",
                        "Reviens ici pour lire, aimer et commenter"
                    ),
                    actionLabel = "Explorer les créateurs",
                    onAction = onOpenExplore
                )
            }
        } else {
            items(state.posts, key = { it.id }) { post ->
                PostCard(
                    post = post,
                    liked = post.id in state.liked,
                    onLike = { state.toggleLike(post.id) },
                    onComment = { commentTarget = post },
                    onShare = { share(post) },
                    onEdit = { editTarget = post },
                    onDelete = { deleteTarget = post },
                    onAuthorClick = onOpenProfile
                )
            }
        }
        item {
            GuideCard(
                emoji = "🚀",
                title = "Rejoins la communauté",
                text = "Galaxy Hub réunit les communautés du réseau : discussions, entraide et événements entre créateurs.",
                actionLabel = "Voir les communautés",
                onAction = onOpenCommunities
            )
        }
    }

    commentTarget?.let { post ->
        PostCommentsSheet(
            post = post,
            comments = state.commentsFor(post.id),
            onDismiss = { commentTarget = null },
            onSend = { text -> state.addPostComment(post.id, text) }
        )
    }

    editTarget?.let { post ->
        EditPostDialog(
            post = post,
            onDismiss = { editTarget = null },
            onSave = { text ->
                state.updatePost(post.id, text)
                editTarget = null
            }
        )
    }

    deleteTarget?.let { post ->
        DeletePostDialog(
            onDismiss = { deleteTarget = null },
            onConfirm = {
                state.deletePost(post.id)
                deleteTarget = null
            }
        )
    }

    if (liveDialog) {
        ScheduleLiveDialog(
            onDismiss = { liveDialog = false },
            onConfirm = { title, category ->
                state.scheduleLive(title, category)
                liveDialog = false
            }
        )
    }

    if (pollDialog) {
        InfoDialog(
            title = "Sondages",
            message = "Les sondages arrivent avec la v0.2. En attendant, tu peux poser ta question dans une publication.",
            onDismiss = { pollDialog = false }
        )
    }
}

@Composable
private fun HomeHeader(
    avatar: Creator,
    unread: Int,
    onMessages: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit
) {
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
        Box {
            IconCircle(Icons.Filled.Notifications, "Notifications", onNotifications)
            if (unread > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .background(LiveRed, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (unread > 9) "9+" else unread.toString(),
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        IconCircle(Icons.Filled.ChatBubble, "Messages", onMessages)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.clickable { onProfile() }) {
            GradientAvatar(avatar, 40.dp, ring = true)
        }
    }
}

@Composable
private fun ComposerCard(
    avatar: Creator,
    text: String,
    imageUri: String?,
    onTextChange: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onPoll: () -> Unit,
    onLive: () -> Unit,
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
                    colors = authFieldColors()
                )
            }
            if (imageUri != null) {
                Spacer(Modifier.height(10.dp))
                Box {
                    LocalImage(
                        uri = imageUri,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(26.dp)
                            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                            .clickable { onClearImage() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Retirer l'image",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                ComposerAction(Icons.Filled.PhotoCamera, "Photo", onPickImage)
                ComposerAction(Icons.Filled.Videocam, "Live", onLive)
                ComposerAction(Icons.Filled.Poll, "Sondage", onPoll)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = onPublish,
                    enabled = text.isNotBlank() || imageUri != null,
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
private fun ComposerAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = TextMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = TextMuted, fontSize = 11.sp)
    }
}

@Composable
fun ScheduleLiveDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Gaming") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Programmer un direct", color = TextPrimary) },
        text = {
            Column {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Titre du direct", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = category,
                    onValueChange = { category = it },
                    placeholder = { Text("Catégorie", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Il apparaîtra dans l'onglet « À venir » de Live.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(title, category) }, enabled = title.isNotBlank()) {
                Text("Programmer", color = VioletBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextMuted)
            }
        }
    )
}

@Composable
fun InfoDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text(title, color = TextPrimary) },
        text = { Text(message, color = TextMuted) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Compris", color = VioletBright)
            }
        }
    )
}
