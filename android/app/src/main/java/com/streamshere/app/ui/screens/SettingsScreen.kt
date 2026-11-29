package com.streamshere.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun SettingsScreen(onBack: () -> Unit, onLogout: () -> Unit) {
    var notifications by remember { mutableStateOf(true) }
    var activity by remember { mutableStateOf(true) }
    var darkMode by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Paramètres", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Personnalise ton expérience",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SettingsSwitch(
                title = "Notifications",
                subtitle = "Alertes des créateurs et des communautés",
                checked = notifications,
                onChange = { notifications = it }
            )
            SettingsSwitch(
                title = "Afficher mon activité",
                subtitle = "Partager ton statut en ligne",
                checked = activity,
                onChange = { activity = it }
            )
            SettingsSwitch(
                title = "Mode sombre",
                subtitle = "Toujours actif sur StreamShere",
                checked = darkMode,
                onChange = { darkMode = it }
            )
            SettingsInfo("Langue", "Français")
            SettingsInfo("Confidentialité", "Contrôler qui peut te contacter")
            SettingsInfo("Aide", "FAQ et support")
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiveRed.copy(alpha = 0.15f),
                    contentColor = LiveRed
                )
            ) {
                Text("Se déconnecter")
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "StreamShere 0.1.0 — démo locale, aucune donnée envoyée",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = NeonViolet,
                uncheckedThumbColor = TextMuted,
                uncheckedTrackColor = Color(0xFF2A2344)
            )
        )
    }
}

@Composable
private fun SettingsInfo(title: String, subtitle: String) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
        Text(subtitle, color = TextMuted, fontSize = 11.sp)
    }
}
