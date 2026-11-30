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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.AppRole
import com.streamshere.app.data.Person
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.AppRoleBadge
import com.streamshere.app.ui.components.GuideCard
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun AppRolesScreen(state: StreamShereState, onBack: () -> Unit) {
    val people = state.knownPeople()
    val myRole = state.appRoleOf(state.handle)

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
                    Text("Rôles de l'application", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Réservé au fondateur",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(NeonViolet.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.name.take(1).uppercase(), color = TextPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(state.name, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text(state.handle, color = TextMuted, fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    AppRoleBadge(myRole)
                }
            }
        }

        item {
            Text(
                "Attribue un rôle à chaque personne connue de l'application. " +
                    "Le rôle apparaît sur son profil et dans les communautés.",
                color = TextMuted,
                fontSize = 12.sp
            )
        }

        if (people.isEmpty()) {
            item {
                GuideCard(
                    emoji = "🎖️",
                    title = "Personne à promouvoir",
                    text = "Ajoute des membres à une communauté ou démarre une conversation : " +
                        "ils apparaîtront ici pour recevoir un rôle.",
                    steps = listOf(
                        "Ouvre une communauté dont tu es propriétaire",
                        "Appuie sur « Ajouter un membre »",
                        "Reviens ici pour choisir son rôle"
                    )
                )
            }
        } else {
            items(people, key = { it.handle }) { person ->
                PersonRoleRow(
                    person = person,
                    onRole = { role -> state.setAppRole(person.handle, role) }
                )
            }
        }
    }
}

@Composable
private fun PersonRoleRow(person: Person, onRole: (AppRole) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceElevated, RoundedCornerShape(12.dp))
            .clickable { menuOpen = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(NeonViolet.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                person.name.take(1).uppercase(),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(person.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(person.handle, color = TextMuted, fontSize = 11.sp)
        }
        Box {
            AppRoleBadge(person.appRole)
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                AppRole.assignableRoles.forEach { role ->
                    DropdownMenuItem(
                        text = { Text(role.label, color = TextPrimary) },
                        enabled = role != person.appRole,
                        onClick = {
                            menuOpen = false
                            onRole(role)
                        }
                    )
                }
            }
        }
    }
}
