package com.streamshere.app.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.streamshere.app.data.BroadcastEvent
import com.streamshere.app.data.BroadcastKeyStore
import com.streamshere.app.data.BroadcastSessionMachine
import com.streamshere.app.data.BroadcastStatus
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.CameraPreview
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright
import kotlinx.coroutines.delay

private const val INGEST_URL = "rtmps://ingest.streamshere.example/live"

private val broadcastCategories = listOf("Gaming", "Musique", "Discussion", "Sport", "Créatif", "IRL")
private val broadcastVisibilities = listOf("Public", "Non répertorié", "Privé")
private val chatModes = listOf("Tous", "Abonnés", "Lent", "Désactivé")

@Composable
fun BroadcastScreen(
    state: StreamShereState,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val keyStore = remember { BroadcastKeyStore(context) }

    var status by remember { mutableStateOf(BroadcastStatus.DRAFT) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(broadcastCategories.first()) }
    var visibility by remember { mutableStateOf(broadcastVisibilities.first()) }
    var chatMode by remember { mutableStateOf(chatModes.first()) }
    var record by remember { mutableStateOf(false) }
    var micOn by remember { mutableStateOf(true) }
    var cameraOn by remember { mutableStateOf(true) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var elapsedAtEnd by remember { mutableLongStateOf(0L) }
    var confirmEnd by remember { mutableStateOf(false) }
    var showKeys by remember { mutableStateOf(false) }

    var cameraGranted by remember { mutableStateOf(context.isGranted(Manifest.permission.CAMERA)) }
    var micGranted by remember { mutableStateOf(context.isGranted(Manifest.permission.RECORD_AUDIO)) }
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] ?: cameraGranted
        micGranted = result[Manifest.permission.RECORD_AUDIO] ?: micGranted
    }

    LaunchedEffect(status) {
        while (status == BroadcastStatus.LIVE) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    fun start() {
        var next = BroadcastSessionMachine.apply(status, BroadcastEvent.ARM)
        next = BroadcastSessionMachine.apply(next, BroadcastEvent.CONNECT)
        next = BroadcastSessionMachine.apply(next, BroadcastEvent.CONNECTED)
        startedAt = System.currentTimeMillis()
        now = startedAt
        status = next
    }

    fun stop() {
        elapsedAtEnd = if (startedAt > 0) (System.currentTimeMillis() - startedAt) / 1000 else 0
        status = BroadcastSessionMachine.apply(status, BroadcastEvent.STOP)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (status == BroadcastStatus.LIVE) Color.Black else Color.Black)
    ) {
        when {
            status == BroadcastStatus.LIVE -> LiveStage(
                title = title,
                elapsedSeconds = ((now - startedAt) / 1000).coerceAtLeast(0),
                micOn = micOn,
                cameraOn = cameraOn,
                lensFacing = lensFacing,
                onToggleMic = { micOn = !micOn },
                onToggleCamera = { cameraOn = !cameraOn },
                onSwitchCamera = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        CameraSelector.LENS_FACING_BACK
                    } else {
                        CameraSelector.LENS_FACING_FRONT
                    }
                },
                onEnd = { confirmEnd = true }
            )

            status.isTerminal -> EndedStage(
                title = title,
                elapsedSeconds = elapsedAtEnd,
                onDone = onBack
            )

            else -> PrepareStage(
                title = title,
                onTitle = { title = it },
                description = description,
                onDescription = { description = it },
                category = category,
                onCategory = { category = it },
                visibility = visibility,
                onVisibility = { visibility = it },
                chatMode = chatMode,
                onChatMode = { chatMode = it },
                record = record,
                onRecord = { record = it },
                cameraGranted = cameraGranted,
                micGranted = micGranted,
                onRequestPermissions = {
                    permissions.launch(
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                    )
                },
                onOpenKeys = { showKeys = true },
                onStart = { start() },
                onBack = onBack
            )
        }

        if (confirmEnd) {
            AlertDialog(
                onDismissRequest = { confirmEnd = false },
                containerColor = SurfaceDark,
                title = { Text("Terminer le direct ?", color = TextPrimary) },
                text = {
                    Text(
                        "Le direct sera coupé pour tous les spectateurs.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmEnd = false
                        stop()
                    }) { Text("Terminer", color = LiveRed) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmEnd = false }) {
                        Text("Continuer", color = TextMuted)
                    }
                }
            )
        }

        if (showKeys) {
            ExternalKeysDialog(
                keyStore = keyStore,
                onDismiss = { showKeys = false }
            )
        }
    }
}

@Composable
private fun PrepareStage(
    title: String,
    onTitle: (String) -> Unit,
    description: String,
    onDescription: (String) -> Unit,
    category: String,
    onCategory: (String) -> Unit,
    visibility: String,
    onVisibility: (String) -> Unit,
    chatMode: String,
    onChatMode: (String) -> Unit,
    record: Boolean,
    onRecord: (Boolean) -> Unit,
    cameraGranted: Boolean,
    micGranted: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenKeys: () -> Unit,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    val ready = cameraGranted && micGranted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Retour",
                    tint = TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Créer un live", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Prépare ta diffusion",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }
            IconButton(onClick = onOpenKeys) {
                Icon(Icons.Filled.Settings, contentDescription = "Diffusion externe", tint = TextMuted)
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(9f / 16f)
                    .background(SurfaceDark, RoundedCornerShape(18.dp))
                    .border(1.dp, OutlineSoft, RoundedCornerShape(18.dp))
            ) {
                if (ready) {
                    CameraPreview(modifier = Modifier.fillMaxSize())
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "Caméra et micro nécessaires",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "StreamShere ne filme que lorsque tu lances un direct.",
                            color = TextMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = onRequestPermissions,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonViolet,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Autoriser la caméra et le micro", fontSize = 12.sp)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitle,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Titre du live", fontSize = 12.sp) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SurfaceElevated,
                    unfocusedContainerColor = SurfaceElevated
                ),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = description,
                onValueChange = onDescription,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Description", fontSize = 12.sp) },
                minLines = 2,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SurfaceElevated,
                    unfocusedContainerColor = SurfaceElevated
                ),
                shape = RoundedCornerShape(12.dp)
            )

            ChipRow(label = "Catégorie", options = broadcastCategories, selected = category, onSelect = onCategory)
            ChipRow(label = "Visibilité", options = broadcastVisibilities, selected = visibility, onSelect = onVisibility)
            ChipRow(label = "Chat", options = chatModes, selected = chatMode, onSelect = onChatMode)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(12.dp))
                    .clickable { onRecord(!record) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enregistrer ce live", color = TextPrimary, fontSize = 13.sp)
                    Text(
                        "Désactivé par défaut : filmer des personnes demande leur accord.",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
                Text(
                    if (record) "Activé" else "Désactivé",
                    color = if (record) CyanAccent else TextMuted,
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VioletBright.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                    .border(1.dp, VioletBright.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = VioletBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Mode local : la caméra s'ouvre, rien n'est envoyé. Le direct réel arrive avec le " +
                        "serveur d'ingestion.",
                    color = TextMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            Button(
                onClick = onStart,
                enabled = ready && title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveRed,
                    contentColor = Color.White
                )
            ) {
                Text("Démarrer le direct", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = TextMuted, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                val active = option == selected
                Text(
                    option,
                    color = if (active) Color.White else TextMuted,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .background(
                            if (active) NeonViolet else SurfaceDark,
                            RoundedCornerShape(50)
                        )
                        .clickable { onSelect(option) }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveStage(
    title: String,
    elapsedSeconds: Long,
    micOn: Boolean,
    cameraOn: Boolean,
    lensFacing: Int,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onSwitchCamera: () -> Unit,
    onEnd: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (cameraOn) {
            CameraPreview(modifier = Modifier.fillMaxSize(), lensFacing = lensFacing)
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SurfaceDark),
                contentAlignment = Alignment.Center
            ) {
                Text("Caméra coupée", color = TextMuted, fontSize = 13.sp)
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .background(LiveRed, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color.White, CircleShape)
                )
                Spacer(Modifier.width(5.dp))
                Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(8.dp))
            Text(formatDuration(elapsedSeconds), color = Color.White, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(title, color = Color.White, fontSize = 12.sp, maxLines = 1)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.45f))
                .navigationBarsPadding()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "0 spectateur · en attente du serveur",
                color = TextMuted,
                fontSize = 11.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                StageButton(
                    label = if (micOn) "Micro" else "Muet",
                    active = micOn,
                    onClick = onToggleMic
                )
                StageButton(
                    label = if (cameraOn) "Caméra" else "Coupée",
                    active = cameraOn,
                    onClick = onToggleCamera
                )
                StageButton(label = "Pivoter", active = true, onClick = onSwitchCamera)
                StageButton(label = "Terminer", active = false, danger = true, onClick = onEnd)
            }
        }
    }
}

@Composable
private fun StageButton(
    label: String,
    active: Boolean,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    when {
                        danger -> LiveRed
                        active -> SurfaceElevated
                        else -> NeonViolet
                    },
                    CircleShape
                )
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                when {
                    danger -> Icons.Filled.Close
                    label == "Pivoter" -> Icons.Filled.Cameraswitch
                    active -> Icons.Filled.Check
                    else -> Icons.Filled.Close
                },
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(label, color = Color.White, fontSize = 9.sp)
    }
}

@Composable
private fun EndedStage(title: String, elapsedSeconds: Long, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Direct terminé", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(title, color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("Durée : ${formatDuration(elapsedSeconds)}", color = CyanAccent, fontSize = 12.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onDone,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonViolet,
                contentColor = Color.White
            )
        ) {
            Text("Retour au live", fontSize = 13.sp)
        }
    }
}

@Composable
private fun ExternalKeysDialog(
    keyStore: BroadcastKeyStore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var revealed by remember { mutableStateOf(false) }
    var confirmRegenerate by remember { mutableStateOf(false) }
    var confirmRevoke by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(0) }
    val key = remember(version) { keyStore.ensureKey() }
    val revoked = remember(version) { keyStore.isRevoked() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Diffusion externe", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pour OBS, Streamlabs ou tout logiciel compatible RTMPS.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                KeyLine(
                    label = "Adresse du serveur",
                    value = INGEST_URL,
                    onCopy = { context.copy(INGEST_URL) }
                )
                KeyLine(
                    label = "Clé de stream",
                    value = if (revoked) "clé révoquée" else if (revealed) key else keyStore.maskedKey(),
                    onCopy = { if (!revoked) context.copy(key) },
                    trailing = {
                        IconButton(
                            onClick = { revealed = !revealed },
                            enabled = !revoked,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (revealed) "Masquer" else "Afficher",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Régénérer",
                        color = CyanAccent,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(SurfaceElevated, RoundedCornerShape(50))
                            .clickable { confirmRegenerate = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                    Text(
                        "Révoquer",
                        color = LiveRed,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .background(SurfaceElevated, RoundedCornerShape(50))
                            .clickable { confirmRevoke = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    "La clé est chiffrée sur cet appareil et n'apparaît jamais en clair dans les " +
                        "journaux.",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = CyanAccent) }
        }
    )

    if (confirmRegenerate) {
        AlertDialog(
            onDismissRequest = { confirmRegenerate = false },
            containerColor = SurfaceDark,
            title = { Text("Régénérer la clé ?", color = TextPrimary) },
            text = {
                Text(
                    "L'ancienne clé cesse de fonctionner immédiatement. Un logiciel encore configuré " +
                        "avec elle sera refusé.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    keyStore.regenerate()
                    revealed = false
                    confirmRegenerate = false
                    version++
                }) { Text("Régénérer", color = CyanAccent) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRegenerate = false }) { Text("Annuler", color = TextMuted) }
            }
        )
    }

    if (confirmRevoke) {
        AlertDialog(
            onDismissRequest = { confirmRevoke = false },
            containerColor = SurfaceDark,
            title = { Text("Révoquer la clé ?", color = TextPrimary) },
            text = {
                Text(
                    "La diffusion externe sera impossible jusqu'à la création d'une nouvelle clé.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    keyStore.revoke()
                    revealed = false
                    confirmRevoke = false
                    version++
                }) { Text("Révoquer", color = LiveRed) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = false }) { Text("Annuler", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun KeyLine(
    label: String,
    value: String,
    onCopy: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = TextMuted, fontSize = 10.sp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceElevated, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                value,
                color = TextPrimary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            trailing?.invoke()
            IconButton(onClick = onCopy, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Filled.ContentCopy,
                    contentDescription = "Copier",
                    tint = CyanAccent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

private fun Context.isGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.copy(value: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("StreamShere", value))
}

private fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

