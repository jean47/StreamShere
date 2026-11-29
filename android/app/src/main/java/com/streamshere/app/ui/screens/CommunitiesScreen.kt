package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Community
import com.streamshere.app.data.MockData
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.components.SearchPill
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun CommunitiesScreen(state: StreamShereState, onOpenProfile: () -> Unit) {
    val mine = MockData.communities.filter { it.id in state.joined }
    val popular = MockData.communities.filter { it.id !in state.joined }
    val discussions = listOf(
        "Quelle est votre plus grosse victoire en live ?" to "34 réponses · il y a 5 min",
        "La prochaine mise à jour va être incroyable !" to "12 réponses · il y a 8 min",
        "L'IA va-t-elle remplacer les créateurs ?" to "67 réponses · il y a 12 min"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Communautés",
                subtitle = "Rejoins les communautés qui te ressemblent",
                onProfile = onOpenProfile
            )
        }
        item { SearchPill("Rechercher une communauté…") }

        item { SectionHeader("Mes communautés") }
        if (mine.isEmpty()) {
            item {
                Text(
                    "Tu n'as rejoint aucune communauté pour l'instant.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            items(mine, key = { it.id }) { community ->
                CommunityRow(
                    community = community,
                    joined = true,
                    onToggle = { state.toggleJoin(community.id) }
                )
            }
        }

        item { SectionHeader("Communautés populaires") }
        items(popular, key = { it.id }) { community ->
            CommunityRow(
                community = community,
                joined = false,
                onToggle = { state.toggleJoin(community.id) }
            )
        }

        item { SectionHeader("Discussions populaires") }
        items(discussions) { discussion ->
            Column {
                Text(discussion.first, color = TextPrimary, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(2.dp))
                Text(discussion.second, color = TextMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun CommunityRow(community: Community, joined: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(
                    Brush.linearGradient(community.colors.ifEmpty { listOf(NeonViolet, Color(0xFF22D3EE)) }),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(community.name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(community.name, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            Text(
                "${community.members} · ${community.activity}",
                color = TextMuted,
                fontSize = 11.sp
            )
        }
        Button(
            onClick = onToggle,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (joined) SurfaceElevated else NeonViolet,
                contentColor = if (joined) TextPrimary else Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(if (joined) "Quitter" else "Rejoindre", fontSize = 12.sp)
        }
    }
}
