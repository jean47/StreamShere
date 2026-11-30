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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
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
import com.streamshere.app.data.CommunityMember
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.AppRoleBadge
import com.streamshere.app.ui.components.CommunityRoleChip
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.components.RoleLegend
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.SurfaceVariantDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun CommunityDetailScreen(state: StreamShereState, communityId: String, onBack: () -> Unit) {
    val community = state.communityById(communityId)
    var addMemberDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    var transferTarget by remember { mutableStateOf<CommunityMember?>(null) }
    var editDescriptionDialog by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }

    if (community == null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("Cette communauté n'existe plus.", color = TextMuted)
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBack) { Text("Retour") }
        }
        return
    }

    val myRole = community.roleOf(state.handle) ?: CommunityRole.MEMBER
    val isOwner = myRole == CommunityRole.OWNER
    val canModerate = myRole == CommunityRole.OWNER || myRole == CommunityRole.ADMIN
    val posts = state.communityPosts(communityId)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Retour",
                        tint = TextPrimary
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(community.name, color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(community.memberCountLabel, color = TextMuted, fontSize = 11.sp)
                }
                CommunityRoleChip(myRole)
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(
                            Brush.linearGradient(community.colors.ifEmpty { listOf(NeonViolet, CyanAccent) }),
                            RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        community.name.take(1),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(community.name, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        community.description.ifBlank { "Aucune description." },
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
                if (canModerate) {
                    IconButton(
                        onClick = { editDescriptionDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Modifier la description",
                            tint = TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        item { RoleLegend() }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (canModerate) {
                    Button(
                        onClick = { addMemberDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Ajouter un membre", fontSize = 12.sp)
                    }
                }
                if (isOwner) {
                    OutlinedButton(
                        onClick = { deleteDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Supprimer", fontSize = 12.sp, color = LiveRed)
                    }
                }
            }
        }

        item { SectionHeader("Membres") }
        items(community.members, key = { it.id }) { member ->
            MemberRow(
                member = member,
                canManage = isOwner && member.role != CommunityRole.OWNER,
                canRemove = canModerate && member.role != CommunityRole.OWNER &&
                    !(myRole == CommunityRole.ADMIN && member.role == CommunityRole.ADMIN),
                onRole = { role -> state.setCommunityRole(communityId, member.id, role) },
                onTransfer = { transferTarget = member },
                onRemove = { state.removeCommunityMember(communityId, member.id) }
            )
        }

        item { SectionHeader("Discussion") }
        if (posts.isEmpty()) {
            item {
                GuideCard(
                    emoji = "💬",
                    title = "Aucun message",
                    text = "Lance la discussion : annonces, entraide, rendez-vous de direct.",
                    steps = listOf(
                        "Écris ton message ci-dessous",
                        "Appuie sur Publier",
                        "Les membres de la communauté le verront ici"
                    )
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(post.authorName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Spacer(Modifier.width(6.dp))
                            Text(post.authorHandle, color = TextMuted, fontSize = 11.sp)
                            Spacer(Modifier.weight(1f))
                            Text(post.time, color = TextMuted, fontSize = 10.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(post.text, color = TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Écrire dans la communauté…", color = TextMuted, fontSize = 12.sp) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        state.postToCommunity(communityId, message)
                        message = ""
                    },
                    enabled = message.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text("Publier", fontSize = 12.sp)
                }
            }
        }
    }

    if (editDescriptionDialog) {
        EditDescriptionDialog(
            initial = community.description,
            onDismiss = { editDescriptionDialog = false },
            onSave = { text ->
                state.updateCommunityDescription(communityId, text)
                editDescriptionDialog = false
            }
        )
    }

    if (addMemberDialog) {
        AddMemberDialog(
            onDismiss = { addMemberDialog = false },
            onConfirm = { name, handle ->
                if (state.addCommunityMember(communityId, name, handle)) addMemberDialog = false
            }
        )
    }

    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Supprimer la communauté ?", color = TextPrimary) },
            text = { Text("La communauté, ses membres et sa discussion seront effacés.", color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    deleteDialog = false
                    state.deleteCommunity(communityId)
                    onBack()
                }) {
                    Text("Supprimer", color = LiveRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialog = false }) { Text("Annuler", color = TextMuted) }
            }
        )
    }

    transferTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { transferTarget = null },
            containerColor = SurfaceDark,
            title = { Text("Transmettre la propriété ?", color = TextPrimary) },
            text = {
                Text(
                    "${target.name} devient propriétaire de la communauté. Tu passes Admin.",
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    state.transferOwnership(communityId, target.id)
                    transferTarget = null
                }) {
                    Text("Transmettre", color = NeonViolet)
                }
            },
            dismissButton = {
                TextButton(onClick = { transferTarget = null }) { Text("Annuler", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun MemberRow(
    member: CommunityMember,
    canManage: Boolean,
    canRemove: Boolean,
    onRole: (CommunityRole) -> Unit,
    onTransfer: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(NeonViolet.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(member.initials, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(member.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(member.handle, color = TextMuted, fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CommunityRoleChip(member.role)
                if (member.appRole != com.streamshere.app.data.AppRole.MEMBER) {
                    AppRoleBadge(member.appRole)
                }
            }
        }
        if (canManage) {
            Box {
                Icon(
                    Icons.Filled.MoreVert,
                    contentDescription = "Gérer ${member.name}",
                    tint = TextMuted,
                    modifier = Modifier.clickable { menuOpen = true }
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    CommunityRole.entries.filter { it != CommunityRole.OWNER }.forEach { role ->
                        DropdownMenuItem(
                            text = { Text("Nommer ${role.label}", color = TextPrimary) },
                            enabled = role != member.role,
                            onClick = {
                                menuOpen = false
                                onRole(role)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Transférer la propriété", color = CyanAccent) },
                        onClick = {
                            menuOpen = false
                            onTransfer()
                        }
                    )
                    if (canRemove) {
                        DropdownMenuItem(
                            text = { Text("Retirer de la communauté", color = LiveRed) },
                            onClick = {
                                menuOpen = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddMemberDialog(onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Ajouter un membre", color = TextPrimary) },
        text = {
            Column {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Nom affiché", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = handle,
                    onValueChange = { handle = it },
                    placeholder = { Text("@pseudo (facultatif)", color = TextMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Il rejoint la communauté avec le rôle Membre.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, handle) }, enabled = name.trim().length >= 2) {
                Text("Ajouter", color = NeonViolet)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = TextMuted) }
        }
    )
}

@Composable
fun CommunityRoleRow(member: CommunityMember) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceVariantDark, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(member.name, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        CommunityRoleChip(member.role)
    }
}

@Composable
private fun EditDescriptionDialog(
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Description de la communauté", color = TextPrimary) },
        text = {
            Column {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Décris la communauté", color = TextMuted) },
                    minLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Visible par tous les membres.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) {
                Text("Enregistrer", color = NeonViolet)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextMuted)
            }
        }
    )
}
