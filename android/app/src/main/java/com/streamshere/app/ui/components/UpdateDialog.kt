package com.streamshere.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright
import com.streamshere.app.update.UpdateInfo

@Composable
fun UpdateDialog(
    info: UpdateInfo,
    progress: Int?,
    error: String?,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Mise à jour ${info.version}", color = TextPrimary) },
        text = {
            Column {
                Text(
                    info.notes.ifBlank { "Une nouvelle version de StreamShere est disponible." },
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                when {
                    progress != null -> {
                        Text("Téléchargement… $progress %", color = TextMuted, fontSize = 11.sp)
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = NeonViolet
                        )
                    }
                    error != null -> Text(error, color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                    else -> Text(
                        "L'APK sera téléchargé puis installé par Android. Tu gardes tes données.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onInstall, enabled = progress == null) {
                Text(if (error != null) "Réessayer" else "Installer", color = VioletBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Plus tard", color = TextMuted)
            }
        }
    )
}
