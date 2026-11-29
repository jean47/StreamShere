package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.components.StreamShereLogo
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

private data class Page(val emoji: String, val title: String, val text: String)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var index by remember { mutableStateOf(0) }
    val pages = listOf(
        Page(
            emoji = "🌌",
            title = "Ton fil, ton univers",
            text = "L’accueil, c’est Nexus : publie du texte ou une image, et retrouve les publications des créateurs que tu suis."
        ),
        Page(
            emoji = "🧭",
            title = "Découvre et regarde",
            text = "Explorer te fait chercher des créateurs par catégorie. Live montre qui est en direct : ouvre une carte pour regarder et écrire dans le chat."
        ),
        Page(
            emoji = "💬",
            title = "Discute et rejoins",
            text = "Messages sert aux conversations privées. Communautés réunit les groupes du réseau. Profil, c’est toi : bio, badges et paramètres."
        )
    )
    val page = pages[index]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StreamShereLogo(32.dp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onFinish) {
                Text("Passer", color = TextMuted)
            }
        }

        Spacer(Modifier.weight(1f))
        Text(page.emoji, fontSize = 64.sp)
        Spacer(Modifier.height(20.dp))
        Text(
            page.title,
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            page.text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            pages.indices.forEach { dot ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (dot == index) 9.dp else 6.dp)
                        .background(
                            if (dot == index) VioletBright else Color(0xFF2A2344),
                            CircleShape
                        )
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { if (index == pages.lastIndex) onFinish() else index++ },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
        ) {
            Text(
                if (index == pages.lastIndex) "C’est parti" else "Suivant",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
