package com.streamshere.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.GradientAvatar
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.theme.AppearanceMode
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.TextScale

@Composable
fun AppearanceScreen(state: StreamShereState, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Apparence", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "Thème et taille du texte, appliqués à toute l'application",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Text("Thème", color = TextMuted, fontSize = 11.sp)
        AppearanceMode.entries.forEach { mode ->
            ChoiceRow(
                title = mode.label,
                subtitle = mode.description,
                selected = state.appearance == mode,
                onClick = { state.applyAppearance(mode) }
            )
        }

        Spacer(Modifier.height(4.dp))
        Text("Taille du texte", color = TextMuted, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextScale.entries.forEach { scale ->
                val selected = state.textScale == scale
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) NeonViolet.copy(alpha = 0.18f) else SurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) NeonViolet else OutlineSoft),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { state.applyTextScale(scale) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            scale.label,
                            color = if (selected) TextPrimary else TextMuted,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text("Aperçu", color = TextMuted, fontSize = 11.sp)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, OutlineSoft),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GradientAvatar(state.currentUser, 40.dp, ring = true)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(state.name, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                        Text(state.handle, color = TextMuted, fontSize = 11.sp)
                    }
                }
                Text(
                    "Voici comment ton fil s'affichera avec ce réglage.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Les couleurs et la taille du texte suivent ton choix immédiatement, sans redémarrage.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
                Text("Bouton d'action", color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Text(
            "Le thème clair éclaircit les fonds ; certaines images de couverture restent sombres, " +
                "c'est voulu : elles gardent leur propre contraste.",
            color = TextMuted,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun ChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) NeonViolet.copy(alpha = 0.14f) else SurfaceDark,
        border = BorderStroke(1.dp, if (selected) NeonViolet else OutlineSoft),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
    }
}
