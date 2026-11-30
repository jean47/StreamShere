package com.streamshere.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Post
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.AppRoleBadge
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.LocalImage
import com.streamshere.app.ui.components.PostCommentsSheet
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.NameWithBadge
import com.streamshere.app.ui.components.PostCard
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.components.StatColumn
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun ProfileScreen(
    state: StreamShereState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditProfile: () -> Unit
) {
    val user = state.currentUser
    val mine = state.posts
    var editTarget by remember { mutableStateOf<Post?>(null) }
    var deleteTarget by remember { mutableStateOf<Post?>(null) }
    var commentTarget by remember { mutableStateOf<Post?>(null) }
    val context = LocalContext.current
    val share = rememberPostSharer { id -> state.markShared(id) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                if (state.bannerPath.isNotBlank()) {
                    LocalImage(path = state.bannerPath, modifier = Modifier.fillMaxSize())
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF2B1B4D), NeonViolet, CyanAccent)
                                )
                            )
                    )
                }
                Box(Modifier.padding(12.dp)) {
                    IconCircle(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        description = "Retour",
                        onClick = onBack,
                        background = Color.Black.copy(alpha = 0.35f),
                        tint = Color.White
                    )
                }
                Box(Modifier.align(Alignment.TopEnd).padding(12.dp)) {
                    IconCircle(
                        icon = Icons.Filled.Settings,
                        description = "Paramètres",
                        onClick = onOpenSettings,
                        background = Color.Black.copy(alpha = 0.35f),
                        tint = Color.White
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.avatarPath.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .border(2.dp, NeonViolet, CircleShape)
                        ) {
                            LocalImage(
                                path = state.avatarPath,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    } else {
                        GradientAvatar(user, 76.dp, ring = true)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        NameWithBadge(user, style = MaterialTheme.typography.titleLarge)
                        Text(user.handle, color = TextMuted, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        AppRoleBadge(state.appRoleOf(state.handle))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = user.bio.ifBlank { "Ajoute une bio pour te présenter." },
                    color = if (user.bio.isBlank()) TextMuted else TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = if (user.bio.isBlank()) FontStyle.Italic else FontStyle.Normal
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(mine.size.toString(), "Publications")
                    StatColumn(user.followers, "Abonnés")
                    StatColumn("0", "Abonnements")
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onEditProfile,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
                    ) {
                        Text("Modifier le profil", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${user.name} (${user.handle}) sur StreamShere"
                                )
                            }
                            context.startActivity(Intent.createChooser(intent, "Partager le profil"))
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineSoft)
                    ) {
                        Text("Partager", fontSize = 12.sp, color = TextPrimary)
                    }
                }
            }
        }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                SectionHeader("Publications")
            }
        }
        if (mine.isEmpty()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GuideCard(
                        emoji = "✍️",
                        title = "Aucune publication",
                        text = "Tes posts apparaîtront ici. Depuis l'accueil, écris dans « Quoi de neuf ? » puis appuie sur Publier.",
                        actionLabel = "Modifier mon profil",
                        onAction = onEditProfile
                    )
                }
            }
        } else {
            items(mine, key = { it.id }) { post ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    PostCard(
                        post = post,
                        liked = post.id in state.liked,
                        onLike = { state.toggleLike(post.id) },
                        onComment = { commentTarget = post },
                        onShare = { share(post) },
                        onEdit = { editTarget = post },
                        onDelete = { deleteTarget = post },
                        onAuthorClick = { }
                    )
                }
            }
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
}
