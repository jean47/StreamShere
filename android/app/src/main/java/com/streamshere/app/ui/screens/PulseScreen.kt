package com.streamshere.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.NotificationKind
import com.streamshere.app.data.PulseComment
import com.streamshere.app.data.PulseDraft
import com.streamshere.app.data.PulseEditor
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

private val reportReasons = listOf(
    "Spam ou contenu trompeur",
    "Harcèlement",
    "Violence ou danger",
    "Contenu sexuel",
    "Discours haineux",
    "Atteinte au droit d'auteur",
    "Autre"
)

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
    var editingDraft by remember { mutableStateOf<PulseDraft?>(null) }
    var drafts by remember { mutableStateOf(store.drafts()) }
    var showDrafts by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var commentsFor by remember { mutableStateOf<PulseVideo?>(null) }
    var editTarget by remember { mutableStateOf<PulseVideo?>(null) }
    var deleteTarget by remember { mutableStateOf<PulseVideo?>(null) }
    var reportTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var muted by remember { mutableStateOf(store.muted()) }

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

    fun reload() {
        videos = store.videos()
        followed = store.followedAuthors()
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            val path = withContext(Dispatchers.IO) { store.importFrom(uri) }
            importing = false
            editingDraft = null
            pendingImport = path
        }
    }

    fun launchPicker() {
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (feed.isEmpty()) {
            PulseEmptyState(importing = importing, onImport = { launchPicker() })
        } else {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1
            ) { page ->
                val video = feed[page]
                val mine = video.author == state.handle
                PulsePage(
                    video = video,
                    active = pagerState.currentPage == page,
                    muted = muted,
                    followed = video.author in followed,
                    mine = mine,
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
                    },
                    onToggleMute = {
                        muted = !muted
                        store.setMuted(muted)
                    },
                    onEdit = { editTarget = video },
                    onDelete = { deleteTarget = video },
                    onReport = { reportTarget = "video" to video.id },
                    onToggleComments = {
                        store.setCommentsEnabled(video.id, !video.commentsEnabled)
                        reload()
                    }
                )
            }
        }

        PulseHeader(
            flow = flow,
            onFlow = { flow = it },
            onBack = onBack,
            draftCount = drafts.size,
            onDrafts = { showDrafts = true },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        if (feed.isNotEmpty() && pendingImport == null) {
            IconButton(
                onClick = { launchPicker() },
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

        val editorPath = pendingImport ?: editingDraft?.path
        if (editorPath != null) {
            val draft = editingDraft
            val duration by produceState(initialValue = 0L, editorPath) {
                value = withContext(Dispatchers.IO) { PulseEditor.durationMs(editorPath) }
            }
            PulseEditorOverlay(
                path = editorPath,
                initialCaption = draft?.caption.orEmpty(),
                initialTags = draft?.hashtags?.joinToString(" ").orEmpty(),
                initialStartMs = draft?.trimStartMs ?: 0L,
                initialEndMs = draft?.trimEndMs ?: duration,
                durationMs = duration,
                exporting = exporting,
                onCancel = {
                    pendingImport = null
                    editingDraft = null
                },
                onSaveDraft = { caption, tags, start, end ->
                    store.saveDraft(editorPath, caption, tags, start, end, duration, draft?.id)
                    drafts = store.drafts()
                    pendingImport = null
                    editingDraft = null
                },
                onPublish = { caption, tags, start, end ->
                    scope.launch {
                        exporting = true
                        val finalPath = if (PulseEditor.needsTrim(start, end, duration)) {
                            withContext(Dispatchers.IO) {
                                PulseEditor.exportTrimmed(context, editorPath, start, end)
                            } ?: editorPath
                        } else {
                            editorPath
                        }
                        store.publish(
                            path = finalPath,
                            caption = caption,
                            hashtags = tags,
                            author = state.handle
                        )
                        state.notify(
                            NotificationKind.POSTS,
                            "Vidéo publiée",
                            caption.ifBlank { "Nouvelle vidéo PULSE" }
                        )
                        draft?.let { store.deleteDraft(it.id, deleteFile = finalPath != it.path) }
                        drafts = store.drafts()
                        exporting = false
                        pendingImport = null
                        editingDraft = null
                        flow = PulseFlow.NOUVEAUTES
                        reload()
                    }
                }
            )
        }

        if (showDrafts) {
            PulseDraftsSheet(
                drafts = drafts,
                onDismiss = { showDrafts = false },
                onResume = { draft ->
                    editingDraft = draft
                    showDrafts = false
                },
                onDelete = { draft ->
                    store.deleteDraft(draft.id)
                    drafts = store.drafts()
                }
            )
        }

        commentsFor?.let { selected ->
            val current = videos.firstOrNull { it.id == selected.id } ?: selected
            PulseCommentsSheet(
                video = current,
                currentUser = state.handle,
                onDismiss = { commentsFor = null },
                onSend = { text, parentId ->
                    store.addComment(current.id, state.handle, text, parentId)
                    reload()
                },
                onDeleteComment = { commentId ->
                    store.deleteComment(current.id, commentId)
                    reload()
                },
                onReportComment = { comment -> reportTarget = "comment" to comment.id }
            )
        }

        editTarget?.let { video ->
            PulseEditDialog(
                video = video,
                onDismiss = { editTarget = null },
                onSave = { caption, tags ->
                    store.edit(video.id, caption, tags)
                    editTarget = null
                    reload()
                }
            )
        }

        deleteTarget?.let { video ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                containerColor = SurfaceDark,
                title = { Text("Supprimer cette vidéo ?", color = TextPrimary) },
                text = {
                    Text(
                        "Le fichier sera effacé de cet appareil. Cette action est définitive.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        store.delete(video.id)
                        deleteTarget = null
                        reload()
                    }) { Text("Supprimer", color = LiveRed) }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) { Text("Annuler", color = TextMuted) }
                }
            )
        }

        reportTarget?.let { (type, id) ->
            PulseReportDialog(
                targetType = type,
                onDismiss = { reportTarget = null },
                onConfirm = { reason ->
                    store.report(type, id, reason)
                    reportTarget = null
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
    draftCount: Int,
    onDrafts: () -> Unit,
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
            Spacer(Modifier.weight(1f))
            if (draftCount > 0) {
                Text(
                    "Brouillons ($draftCount)",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .background(SurfaceDark.copy(alpha = 0.72f), RoundedCornerShape(50))
                        .clickable { onDrafts() }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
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
    muted: Boolean,
    followed: Boolean,
    mine: Boolean,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    onComments: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit,
    onToggleMute: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onToggleComments: () -> Unit
) {
    var paused by remember(video.id) { mutableStateOf(false) }
    var menuOpen by remember(video.id) { mutableStateOf(false) }

    LaunchedEffect(active) {
        if (!active) {
            paused = false
            menuOpen = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PulsePlayer(
            path = video.path,
            active = active && !paused,
            muted = muted,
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
            PulseAction(
                icon = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                label = if (muted) "Muet" else "Son",
                description = if (muted) "Activer le son" else "Couper le son",
                onClick = onToggleMute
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
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "Plus d'options",
                            tint = Color.White
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = SurfaceElevated
                    ) {
                        if (mine) {
                            DropdownMenuItem(
                                text = { Text("Modifier la description", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Filled.Edit, null, tint = TextMuted) },
                                onClick = {
                                    menuOpen = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (video.commentsEnabled) "Désactiver les commentaires"
                                        else "Activer les commentaires",
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.ChatBubbleOutline, null, tint = TextMuted)
                                },
                                onClick = {
                                    menuOpen = false
                                    onToggleComments()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Supprimer", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = LiveRed) },
                                onClick = {
                                    menuOpen = false
                                    onDelete()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Signaler", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Filled.Flag, null, tint = TextMuted) },
                                onClick = {
                                    menuOpen = false
                                    onReport()
                                }
                            )
                        }
                    }
                }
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
    icon: ImageVector,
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
    currentUser: String,
    onDismiss: () -> Unit,
    onSend: (text: String, parentId: String?) -> Unit,
    onDeleteComment: (commentId: String) -> Unit,
    onReportComment: (PulseComment) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<PulseComment?>(null) }
    val isOwner = video.author == currentUser
    val canComment = video.commentsEnabled || isOwner
    val roots = video.comments.filter { it.parentId == null }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${video.comments.size} commentaire${if (video.comments.size > 1) "s" else ""}",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (!video.commentsEnabled) {
                    Text("Désactivés", color = LiveRed, fontSize = 11.sp)
                }
            }

            if (roots.isEmpty()) {
                Text("Aucun commentaire. Sois le premier.", color = TextMuted, fontSize = 12.sp)
            } else {
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(roots) { root ->
                        CommentRow(
                            comment = root,
                            currentUser = currentUser,
                            videoAuthor = video.author,
                            canReply = canComment,
                            onReply = { replyTo = root },
                            onDelete = { onDeleteComment(root.id) },
                            onReport = { onReportComment(root) }
                        )
                        video.comments.filter { it.parentId == root.id }.forEach { reply ->
                            CommentRow(
                                comment = reply,
                                currentUser = currentUser,
                                videoAuthor = video.author,
                                canReply = canComment,
                                indented = true,
                                onReply = { replyTo = root },
                                onDelete = { onDeleteComment(reply.id) },
                                onReport = { onReportComment(reply) }
                            )
                        }
                    }
                }
            }

            if (canComment) {
                replyTo?.let { target ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Réponse à ${target.author}",
                            color = CyanAccent,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { replyTo = null }) {
                            Text("Annuler", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(
                                if (replyTo == null) "Ajouter un commentaire" else "Ta réponse",
                                fontSize = 12.sp
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = SurfaceElevated,
                            unfocusedContainerColor = SurfaceElevated
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            onSend(draft, replyTo?.id)
                            draft = ""
                            replyTo = null
                        },
                        enabled = draft.isNotBlank()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Envoyer", tint = NeonViolet)
                    }
                }
            } else {
                Text(
                    "Le créateur a désactivé les commentaires.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CommentRow(
    comment: PulseComment,
    currentUser: String,
    videoAuthor: String,
    canReply: Boolean,
    indented: Boolean = false,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    val canDelete = comment.author == currentUser || videoAuthor == currentUser
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (indented) 20.dp else 0.dp, top = 6.dp, bottom = 2.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                comment.author,
                color = VioletBright,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(8.dp))
            Text(
                SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(Date(comment.createdAt)),
                color = TextMuted,
                fontSize = 10.sp
            )
        }
        Text(comment.text, color = TextPrimary, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canReply) {
                Text(
                    "Répondre",
                    color = CyanAccent,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clickable { onReply() }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            if (canDelete) {
                Text(
                    "Supprimer",
                    color = LiveRed,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clickable { onDelete() }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                )
            } else {
                Text(
                    "Signaler",
                    color = TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clickable { onReport() }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PulseEditDialog(
    video: PulseVideo,
    onDismiss: () -> Unit,
    onSave: (caption: String, tags: List<String>) -> Unit
) {
    var caption by remember { mutableStateOf(video.caption) }
    var tags by remember { mutableStateOf(video.hashtags.joinToString(" ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Modifier la vidéo", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Description", fontSize = 12.sp) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    )
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Hashtags", fontSize = 12.sp) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SurfaceElevated,
                        unfocusedContainerColor = SurfaceElevated
                    )
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(caption, parseHashtags(tags)) }) {
                Text("Enregistrer", color = CyanAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = TextMuted) }
        }
    )
}

@Composable
private fun PulseReportDialog(
    targetType: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var selected by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text(
                if (targetType == "comment") "Signaler ce commentaire" else "Signaler cette vidéo",
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Choisis un motif. Le signalement est enregistré sur cet appareil.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(6.dp))
                reportReasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selected = reason }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (selected == reason) "◉" else "○",
                            color = if (selected == reason) CyanAccent else TextMuted,
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(reason, color = TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { selected?.let { onConfirm(it) } },
                enabled = selected != null
            ) { Text("Envoyer", color = CyanAccent) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = TextMuted) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PulseEditorOverlay(
    path: String,
    initialCaption: String,
    initialTags: String,
    initialStartMs: Long,
    initialEndMs: Long,
    durationMs: Long,
    exporting: Boolean,
    onCancel: () -> Unit,
    onSaveDraft: (caption: String, tags: List<String>, startMs: Long, endMs: Long) -> Unit,
    onPublish: (caption: String, tags: List<String>, startMs: Long, endMs: Long) -> Unit
) {
    var caption by remember(path) { mutableStateOf(initialCaption) }
    var tags by remember(path) { mutableStateOf(initialTags) }
    val max = durationMs.coerceAtLeast(1L).toFloat()
    var range by remember(path) {
        mutableStateOf(
            (initialStartMs.toFloat().coerceIn(0f, max))..(initialEndMs.toFloat().coerceIn(0f, max))
        )
    }
    val startMs = range.start.toLong()
    val endMs = range.endInclusive.toLong()
    val keptMs = (endMs - startMs).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (initialCaption.isBlank()) "Nouvelle vidéo" else "Brouillon",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onCancel, enabled = !exporting) {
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

        Text(
            "Découpe : ${formatTime(startMs)} → ${formatTime(endMs)}  ·  ${keptMs / 1000} s gardées sur ${durationMs / 1000} s",
            color = TextMuted,
            fontSize = 11.sp
        )
        RangeSlider(
            value = range,
            onValueChange = { newRange ->
                if (newRange.endInclusive - newRange.start >= 1000f) range = newRange
            },
            valueRange = 0f..max,
            enabled = !exporting
        )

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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = { onSaveDraft(caption, parseHashtags(tags), startMs, endMs) },
                enabled = !exporting,
                modifier = Modifier.weight(1f)
            ) {
                Text("Garder en brouillon", color = TextMuted, fontSize = 12.sp)
            }
            Button(
                onClick = { onPublish(caption, parseHashtags(tags), startMs, endMs) },
                enabled = !exporting,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonViolet,
                    contentColor = Color.White
                )
            ) {
                Text(if (exporting) "Découpe…" else "Publier", fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PulseDraftsSheet(
    drafts: List<PulseDraft>,
    onDismiss: () -> Unit,
    onResume: (PulseDraft) -> Unit,
    onDelete: (PulseDraft) -> Unit
) {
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
                "Brouillons",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (drafts.isEmpty()) {
                Text(
                    "Aucun brouillon. Garde une vidéo de côté pour la retravailler plus tard.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            } else {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(drafts) { draft ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                draft.caption.ifBlank { "Sans description" },
                                color = TextPrimary,
                                fontSize = 13.sp,
                                maxLines = 2
                            )
                            Text(
                                "${draft.durationMs / 1000} s · ${formatTime(draft.trimStartMs)} → ${formatTime(draft.trimEndMs)}",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Reprendre",
                                    color = CyanAccent,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .clickable { onResume(draft) }
                                        .padding(vertical = 4.dp)
                                )
                                Text(
                                    "Supprimer",
                                    color = LiveRed,
                                    fontSize = 11.sp,
                                    modifier = Modifier
                                        .clickable { onDelete(draft) }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return String.format(Locale.FRANCE, "%d:%02d", total / 60, total % 60)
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
