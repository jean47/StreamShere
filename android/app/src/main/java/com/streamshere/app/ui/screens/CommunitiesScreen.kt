package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.Community
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.CommunityRoleChip
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.ScreenHeader
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun CommunitiesScreen(
    state: StreamShereState,
    onOpenProfile: () -> Unit,
    onOpenCommunity: (String) -> Unit
) {
    var createDialog by remember { mutableStateOf(false) }
    val mine = state.communities.filter { it.id in state.joined }
    val others = state.communities.filter { it.id !in state.joined }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                title = "Communautés",
                subtitle = "Rejoins les communautés qui te ressemblent",
                onProfile = onOpenProfile,
                avatar = state.currentUser
            )
        }
        item {
            Button(
                onClick = { createDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
            ) {
                Text("Créer une communauté", fontSize = 13.sp)
            }
        }

        item { SectionHeader("Mes communautés") }
        if (mine.isEmpty()) {
            item {
                GuideCard(
                    emoji = "🌍",
                    title = "Aucune communauté rejointe",
                    text = "Crée la tienne ou rejoins-en une depuis la liste des communautés.",
                    steps = listOf(
                        "Appuie sur « Créer une communauté »",
                        "Donne-lui un nom",
                        "Retrouve-la ici avec ses discussions"
                    ),
                    actionLabel = "Créer une communauté",
                    onAction = { createDialog = true }
                )
            }
        } else {
            items(mine, key = { it.id }) { community ->
                CommunityRow(
                    community = community,
                    joined = true,
                    myRole = community.roleOf(state.handle),
                    onOpen = { onOpenCommunity(community.id) },
                    onToggle = { state.toggleJoin(community.id) }
                )
            }
        }

        item { SectionHeader("Toutes les communautés") }
        if (others.isEmpty()) {
            item {
                GuideCard(
                    emoji = "✨",
                    title = "Aucune autre communauté",
                    text = "Les communautés créées par les membres apparaîtront ici. Tu pourras les rejoindre en un appui."
                )
            }
        } else {
            items(others, key = { it.id }) { community ->
                CommunityRow(
                    community = community,
                    joined = false,
                    myRole = null,
                    onOpen = { onOpenCommunity(community.id) },
                    onToggle = { state.toggleJoin(community.id) }
                )
            }
        }
    }

    if (createDialog) {
        CreateCommunityDialog(
            onDismiss = { createDialog = false },
            onConfirm = { name, description ->
                val before = state.communities.map { it.id }.toSet()
                state.createCommunity(name, description)
                createDialog = false
                state.communities.firstOrNull { it.id !in before }?.let { onOpenCommunity(it.id) }
            }
        )
    }
}

@Composable
private fun CommunityRow(
    community: Community,
    joined: Boolean,
    myRole: CommunityRole?,
    onOpen: () -> Unit,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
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
            Text(community.memberCountLabel, color = TextMuted, fontSize = 11.sp)
            if (myRole != null) {
                Spacer(Modifier.height(4.dp))
                CommunityRoleChip(myRole)
            }
        }
        if (myRole == CommunityRole.OWNER) {
            Text("Gérer", color = NeonViolet, fontSize = 12.sp)
        } else {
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
}

@Composable
private fun CreateCommunityDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Créer une communauté", color = TextPrimary) },
        text = {
            Column {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nom de la communauté", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Description (facultatif)", color = TextMuted) },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tu en deviens membre automatiquement. La description reste modifiable ensuite.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, description) }, enabled = name.isNotBlank()) {
                Text("Créer", color = NeonViolet)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextMuted)
            }
        }
    )
}
