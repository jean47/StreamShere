package com.streamshere.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.LocalImages
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.LocalImage
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditProfileScreen(state: StreamShereState, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(state.name) }
    var handle by remember { mutableStateOf(state.handle) }
    var bio by remember { mutableStateOf(state.bio) }
    var avatarPath by remember { mutableStateOf(state.avatarPath) }
    var bannerPath by remember { mutableStateOf(state.bannerPath) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) { LocalImages.import(context, uri, "avatar") }
                ?.let { avatarPath = it }
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        scope.launch {
            withContext(Dispatchers.IO) { LocalImages.import(context, uri, "banner") }
                ?.let { bannerPath = it }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Modifier le profil", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Aperçu en haut de la page, comme sur ton profil",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            if (bannerPath.isNotBlank()) {
                LocalImage(path = bannerPath, modifier = Modifier.fillMaxSize())
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF2B1B4D), NeonViolet, CyanAccent)))
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .clickable { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text("Changer la bannière", color = Color.White, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(2.dp, OutlineSoft, CircleShape)
                    .clickable { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                contentAlignment = Alignment.Center
            ) {
                if (avatarPath.isNotBlank()) {
                    LocalImage(path = avatarPath, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    GradientAvatar(state.currentUser, 72.dp, ring = true)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "Photo de profil",
                    color = TextPrimary,
                    fontSize = 12.sp
                )
                Row {
                    TextButton(
                        onClick = {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    ) {
                        Text("Choisir", color = CyanAccent, fontSize = 11.sp)
                    }
                    if (avatarPath.isNotBlank()) {
                        TextButton(onClick = {
                            LocalImages.delete(avatarPath)
                            avatarPath = ""
                        }) {
                            Text("Retirer", color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        TextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Nom affiché", color = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors()
        )
        Spacer(Modifier.height(10.dp))
        TextField(
            value = handle,
            onValueChange = { handle = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("@pseudo", color = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors()
        )
        Spacer(Modifier.height(10.dp))
        TextField(
            value = bio,
            onValueChange = { bio = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            placeholder = { Text("Ta bio", color = TextMuted) },
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors()
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "${bio.length}/280 caractères · le pseudo doit contenir au moins une lettre.",
            color = TextMuted,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                state.updateProfile(name, handle, bio.take(280), avatarPath, bannerPath)
                onBack()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
            enabled = name.trim().length >= 2
        ) {
            Text("Enregistrer")
        }
    }
}
