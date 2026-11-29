package com.streamshere.app.ui.screens

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Post
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

/**
 * Ouvre la feuille de partage Android et n'incrémente le compteur que si
 * l'application cible renvoie RESULT_OK : un partage annulé ne compte pas.
 */
@Composable
fun rememberPostSharer(onShared: (String) -> Unit): (Post) -> Unit {
    val context = LocalContext.current
    var pendingId by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingId
        pendingId = null
        if (result.resultCode == Activity.RESULT_OK && id != null) {
            onShared(id)
        }
    }
    return { post ->
        pendingId = post.id
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "${post.author.name} sur StreamShere : ${post.text}")
        }
        launcher.launch(Intent.createChooser(intent, "Partager la publication"))
    }
}

@Composable
fun EditPostDialog(post: Post, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(post.id) { mutableStateOf(post.text) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Modifier la publication", color = TextPrimary) },
        text = {
            Column {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Ton texte…", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "L'image jointe est conservée.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(text) },
                enabled = text.isNotBlank() || post.imageUri != null
            ) {
                Text("Enregistrer", color = VioletBright)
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
fun DeletePostDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Supprimer la publication ?", color = TextPrimary) },
        text = { Text("Cette action est définitive.", color = TextMuted) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Supprimer", color = LiveRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextMuted)
            }
        }
    )
}
