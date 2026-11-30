package com.streamshere.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.PulseFeed
import com.streamshere.app.data.PulseFlow
import com.streamshere.app.data.PulseStore
import com.streamshere.app.data.PulseVideo
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.PulsePlayer
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseScreen(
    state: StreamShereState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { PulseStore(context) }

    var videos by remember { mutableStateOf(store.videos()) }
    var followed by remember { mutableStateOf(store.followedAuthors()) }
    var flow by remember { mutableStateOf(PulseFlow.POUR_TOI) }
    var importing by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<String?>(null) }
    var commentsFor by remember { mutableStateOf<PulseVideo?>(null) }

    val feed = remember(videos, flow, followed) {
        PulseFeed.forFlow(flow, videos, followed, System.currentTimeMillis())
    }
    val pagerState = rememberPagerState(pageCount = { feed.size })

    LaunchedEffect(flow) {
        if (feed.isNotEmpty()) pagerState.scrollToPage(0)
    }

    LaunchedEffect(pagerState.currentPage, flow) {
        feed.getOrNull(pagerState.currentPage)?.let { store.incrementView(it.id) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val path = withContext(Dispatchers.IO) { store.importFrom(uri) }
            importing = false
            pendingImport = path
        }
    }

    fun reload() {
        videos = store.videos()
        followed = store.followedAuthors()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (feed.isEmpty()) {
            PulseEmptyState(
                importing = importing,
                onImport = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                }
            )
        } else {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                val video = feed[page]
                PulsePage(
                    video = video,
                    active = pagerState.currentPage == page,
                    followed = video.author in followed,
                    onLike = {
                        store.toggleLike(video.id)
                        reload()
                    },
                    onFavorite = {
                        store.toggleFavorite(video.id)
                        reload()
                    },
                    onComments = { commentsFor = video },
                    onShare = { shareVideo(context, video) },
                    onFollow = {
                        store.toggleFollow(video.author)
                        reload()
                    }
                )
            }
        }

        PulseHeader(
            flow = flow,
            onFlow = { flow = it },
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (feed.isNotEmpty() && pendingImport == null) {
            IconButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 4.dp, end = 12.dp)
                    .size(38.dp)
                    .background(NeonViolet, CircleShape)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Publier une vidéo", tint = Color.White)
            }
        }

        if (importing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Text("Importation de la vidéo…", color = TextPrimary, fontSize = 14.sp)
            }
        }

        pendingImport?.let { path ->
            PulseCreateOverlay(
                path = path,
                onCancel = { pendingImport = null },
                onPublish = { caption, tags ->
                    store.publish(
                        path = path,
                        caption = caption,
                        hashtags = tags,
                        author = state.handle
                    )
                    pendingImport = null
                    flow = PulseFlow.NOUVEAUTES
                    reload()
                }
            )
        }

        commentsFor?.let { video ->
            val current = videos.firstOrNull { it.id == video.id } ?: video
            PulseCommentsSheet(
                video = current,
                onDismiss = { commentsFor = null },
                onSend = { text ->
                    store.addComment(current.id, state.handle, text)
                    reload()
                }
            )
        }
    }
}

@Composable
private fun PulseHeader(
    flow: PulseFlow,
    onFlow: (PulseFlow) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour",
                    tint = TextPrimary
                )
            }
            Text(
                "PULSE",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                style = androidx.compose.material3.LocalTextStyle.current.copy(
                    brush = Brush.horizontalGradient(listOf(CyanAccent, VioletBright))
                )
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 4.dp, end = 56.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PulseFlow.entries.forEach { entry ->
                val selected = entry == flow
                Text(
                    entry.label,
                    color = if (selected) Color.White else TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .background(
                            if (selected) NeonViolet else SurfaceDark.copy(alpha = 0.72f),
                            RoundedCornerShape(50)
                        )
                        .clickable { onFlow(entry) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun PulsePage(
    video: PulseVideo,
    active: Boolean,
    followed: Boolean,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    onComments: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit
) {
    var paused by remember(video.id) { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (!active) paused = false
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PulsePlayer(
            path = video.path,
            active = active && !paused,
            modifier = Modifier
                .fillMaxSize()
                .clickable { paused = !paused }
        )

        if (paused) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription = "Reprendre",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .navigationBarsPadding()
                .padding(end = 10.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PulseAction(
                icon = if (video.liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                tint = if (video.liked) LiveRed else Color.White,
                label = formatCount(video.likes),
                description = "J'aime",
                onClick = onLike
            )
            PulseAction(
                icon = Icons.Filled.ChatBubbleOutline,
                label = formatCount(video.comments.size),
                description = "Commentaires",
                onClick = onComments
            )
            PulseAction(
                icon = if (video.favorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                tint = if (video.favorite) CyanAccent else Color.White,
                label = "Favori",
                description = "Favoris",
                onClick = onFavorite
            )
            PulseAction(
                icon = Icons.Filled.Share,
                label = "Partager",
                description = "Partager",
                onClick = onShare
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Filled.Visibility,
                    contentDescription = "Vues",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    formatCount(video.views),
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 10.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    video.author,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (followed) "Suivi" else "Suivre",
                    color = if (followed) TextMuted else CyanAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onFollow() }
                        .padding(vertical = 2.dp, horizontal = 4.dp)
                )
            }
            if (video.caption.isNotBlank()) {
                Text(video.caption, color = TextPrimary, fontSize = 13.sp)
            }
            if (video.hashtags.isNotEmpty()) {
                Text(video.hashtagLine, color = CyanAccent, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PulseAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    description: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(42.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
        ) {
            Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(label, color = Color.White, fontSize = 10.sp)
    }
}

@Composable
private fun PulseEmptyState(importing: Boolean, onImport: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "PULSE",
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            style = androidx.compose.material3.LocalTextStyle.current.copy(
                brush = Brush.horizontalGradient(listOf(CyanAccent, VioletBright))
            )
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "WATCH • CREATE • SHARE",
            color = TextMuted,
            fontSize = 10.sp,
            letterSpacing = 2.sp
        )
        Spacer(Modifier.height(26.dp))
        Text(
            "Aucune vidéo pour l'instant.",
            color = TextPrimary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Importe une vidéo depuis ton téléphone pour démarrer le flux. Tout reste sur cet appareil.",
            color = TextMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onImport,
            enabled = !importing,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonViolet,
                contentColor = Color.White
            )
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (importing) "Importation…" else "Importer une vidéo", fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PulseCommentsSheet(
    video: PulseVideo,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "${video.comments.size} commentaire${if (video.comments.size > 1) "s" else ""}",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (video.comments.isEmpty()) {
                Text(
                    "Aucun commentaire. Sois le premier.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            } else {
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(video.comments) { comment ->
                        Column(Modifier.padding(vertical = 6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    comment.author,
                                    color = VioletBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE)
                                        .format(Date(comment.createdAt)),
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                            Text(comment.text, color = TextPrimary, fontSize = 13.sp)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ajouter un commentaire", fontSize = 12.sp) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        onSend(draft)
                        draft = ""
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Envoyer", tint = NeonViolet)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun PulseCreateOverlay(
    path: String,
    onCancel: () -> Unit,
    onPublish: (caption: String, hashtags: List<String>) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Nouvelle vidéo",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.Close, contentDescription = "Annuler", tint = TextMuted)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black, RoundedCornerShape(16.dp))
        ) {
            PulsePlayer(path = path, active = true, modifier = Modifier.fillMaxSize())
        }

        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Description", fontSize = 12.sp) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SurfaceElevated,
                unfocusedContainerColor = SurfaceElevated
            ),
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = tags,
            onValueChange = { tags = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Hashtags (séparés par des espaces)", fontSize = 12.sp) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = SurfaceElevated,
                unfocusedContainerColor = SurfaceElevated
            ),
            shape = RoundedCornerShape(12.dp)
        )
        Button(
            onClick = { onPublish(caption, parseHashtags(tags)) },
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonViolet,
                contentColor = Color.White
            )
        ) {
            Text("Publier", fontSize = 14.sp)
        }
    }
}

private fun parseHashtags(raw: String): List<String> =
    raw.split(' ', ',', '\n')
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }
        .distinct()
        .take(10)

private fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> String.format(Locale.FRANCE, "%.1fM", value / 1_000_000.0)
    value >= 1_000 -> String.format(Locale.FRANCE, "%.1fk", value / 1_000.0)
    else -> value.toString()
}

private fun shareVideo(context: android.content.Context, video: PulseVideo) {
    val text = buildString {
        append("Regarde cette vidéo sur PULSE — ${video.author}")
        if (video.caption.isNotBlank()) append(" : ${video.caption}")
        if (video.hashtags.isNotEmpty()) append("\n${video.hashtagLine}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Partager la vidéo"))
    }
}
