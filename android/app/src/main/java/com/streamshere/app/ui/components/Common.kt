package com.streamshere.app.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Creator
import com.streamshere.app.data.Post
import com.streamshere.app.ui.compactCount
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
fun StreamShereLogo(size: Dp = 36.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(
                Brush.linearGradient(listOf(NeonViolet, CyanAccent)),
                RoundedCornerShape(size * 0.3f)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "S",
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = (size.value * 0.55f).sp
        )
    }
}

@Composable
fun GradientAvatar(creator: Creator, size: Dp = 44.dp, ring: Boolean = false) {
    val colors = creator.colors.ifEmpty { listOf(NeonViolet, CyanAccent) }
    Box(
        modifier = Modifier
            .size(size)
            .then(
                if (ring) {
                    Modifier
                        .background(Brush.linearGradient(listOf(VioletBright, CyanAccent)), CircleShape)
                        .padding(2.dp)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(colors), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = creator.name.take(1),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.4f).sp
            )
        }
    }
}

@Composable
fun LiveTag(text: String = "LIVE", modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(LiveRed, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).background(Color.White, CircleShape))
        Spacer(Modifier.width(4.dp))
        Text(text, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}

@Composable
fun NameWithBadge(
    creator: Creator,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    maxLines: Int = 1
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = creator.name,
            style = style,
            color = TextPrimary,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        if (creator.verified) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Filled.Verified,
                contentDescription = "Vérifié",
                tint = CyanAccent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun SectionHeader(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        if (action != null) {
            Row(
                modifier = Modifier.clickable(enabled = onAction != null) { onAction?.invoke() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(action, style = MaterialTheme.typography.labelMedium, color = VioletBright)
                Icon(
                    Icons.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = VioletBright,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun SearchPill(text: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceElevated)
            .border(1.dp, OutlineSoft, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun StoryBubble(creator: Creator?, label: String, isAdd: Boolean = false, onClick: () -> Unit = {}) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clickable { onClick() }
    ) {
        if (isAdd || creator == null) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .background(SurfaceElevated, CircleShape)
                    .border(1.dp, OutlineSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Ajouter une story",
                    tint = VioletBright,
                    modifier = Modifier.size(26.dp)
                )
            }
        } else {
            GradientAvatar(creator, 62.dp, ring = true)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = TextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BannerMedia(title: String, subtitle: String, colors: List<Color>) {
    val palette = colors.ifEmpty { listOf(NeonViolet, CyanAccent) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(palette + Color(0xFF120E24)))
    ) {
        Box(
            Modifier
                .size(130.dp)
                .offset(x = 24.dp, y = 18.dp)
                .background(Color.White.copy(alpha = 0.07f), CircleShape)
        )
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiveTag()
                Spacer(Modifier.width(8.dp))
                Text(subtitle, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    liked: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onAuthorClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfaceDark,
        border = androidx.compose.foundation.BorderStroke(1.dp, OutlineSoft)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clickable { onAuthorClick() }) {
                    GradientAvatar(post.author, 46.dp, ring = true)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    NameWithBadge(post.author)
                    Text(
                        text = "${post.author.handle} · ${post.time}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                if (onEdit != null || onDelete != null) {
                    Box {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "Options de la publication",
                            tint = TextMuted,
                            modifier = Modifier.clickable { menuOpen = true }
                        )
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            if (onEdit != null) {
                                DropdownMenuItem(
                                    text = { Text("Modifier", color = TextPrimary) },
                                    onClick = {
                                        menuOpen = false
                                        onEdit()
                                    }
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    text = { Text("Supprimer", color = LiveRed) },
                                    onClick = {
                                        menuOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Options", tint = TextMuted)
                }
            }
            if (post.text.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(post.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
            post.imageUri?.let { uri ->
                Spacer(Modifier.height(12.dp))
                LocalImage(
                    uri = uri,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                )
            }
            if (post.bannerTitle != null) {
                Spacer(Modifier.height(12.dp))
                BannerMedia(post.bannerTitle, post.bannerSubtitle ?: "", post.author.colors)
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.clickable { onLike() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "J'aime",
                        tint = if (liked) LiveRed else TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = compactCount(post.likes + if (liked) 1 else 0),
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.width(18.dp))
                Row(
                    modifier = Modifier.clickable { onComment() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.ChatBubbleOutline,
                        contentDescription = "Commenter",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = compactCount(post.comments),
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.width(18.dp))
                Row(
                    modifier = Modifier.clickable { onShare() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = "Partager",
                        tint = TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = compactCount(post.shares),
                        color = TextMuted,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
fun LocalImage(uri: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(uri) {
        runCatching {
            context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Image",
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
fun IconCircle(
    icon: ImageVector,
    description: String?,
    onClick: () -> Unit,
    size: Dp = 40.dp,
    tint: Color = TextPrimary,
    background: Color = SurfaceElevated
) {
    Box(
        modifier = Modifier
            .size(size)
            .background(background, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun EmptyState(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
    }
}
