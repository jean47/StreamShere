package com.streamshere.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun EditProfileScreen(state: StreamShereState, onBack: () -> Unit) {
    var name by remember { mutableStateOf(state.name) }
    var handle by remember { mutableStateOf(state.handle) }
    var bio by remember { mutableStateOf(state.bio) }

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
                    "Ces informations apparaissent sur tes publications",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        GradientAvatar(state.currentUser, 72.dp, ring = true)
        Spacer(Modifier.height(20.dp))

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
        Spacer(Modifier.height(8.dp))
        Text(
            "Le pseudo doit contenir au moins une lettre.",
            color = TextMuted,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                state.updateProfile(name, handle, bio)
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
