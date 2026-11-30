package com.streamshere.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright
import com.streamshere.app.update.UpdateInfo

@Composable
fun UpdateDialog(
    info: UpdateInfo,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
    onOpenPage: (() -> Unit)? = null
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
                Text(
                    "StreamShere télécharge la mise à jour et vérifie son empreinte SHA-256 " +
                        "avant de lancer l'installation. Tu gardes tes données.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDownload) {
                Text("Télécharger", color = VioletBright)
            }
        },
        dismissButton = {
            Row {
                if (onOpenPage != null) {
                    TextButton(onClick = onOpenPage) {
                        Text("Navigateur", color = TextMuted)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Plus tard", color = TextMuted)
                }
            }
        }
    )
}
