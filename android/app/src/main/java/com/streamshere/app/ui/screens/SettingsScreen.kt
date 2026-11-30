package com.streamshere.app.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.BuildConfig
import com.streamshere.app.data.AppRole
import com.streamshere.app.data.NotificationKind
import com.streamshere.app.ui.StreamShereState
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun SettingsScreen(
    state: StreamShereState,
    onBack: () -> Unit,
    onCheckUpdate: () -> Unit,
    updateMessage: String?,
    onTutorial: () -> Unit,
    onOpenRoles: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenCreatorSubscribers: () -> Unit,
    onOpenBundleAdmin: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenHelp: () -> Unit,
    onLogout: () -> Unit
) {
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
                checked = state.notificationsEnabled,
                onChange = { state.applyNotifications(it) }
            )
            SettingsAction(
                title = "Centre de notifications",
                subtitle = if (state.unreadNotifications > 0)
                    "${state.unreadNotifications} non lue${if (state.unreadNotifications > 1) "s" else ""}"
                else "Aucune alerte non lue",
                onClick = onOpenNotifications
            )
            SettingsAction(
                title = "Apparence",
                subtitle = "${state.appearance.label} · texte ${state.textScale.label.lowercase()}",
                onClick = onOpenAppearance
            )
            SettingsSection("Préférences de notification")
            NotificationKind.entries.forEach { kind ->
                key(kind.name, state.notificationsPrefVersion) {
                    SettingsSwitch(
                        title = kind.label,
                        subtitle = when (kind) {
                            NotificationKind.POSTS -> "Publications et vidéos PULSE"
                            NotificationKind.COMMENTS -> "Commentaires reçus"
                            NotificationKind.LIVES -> "Directs programmés et terminés"
                            NotificationKind.COMMUNITIES -> "Création et modifications de communautés"
                            NotificationKind.SYSTEM -> "Application : mises à jour, réglages"
                        },
                        checked = state.notificationPref(kind),
                        onChange = { state.setNotificationPref(kind, it) }
                    )
                }
            }
            SettingsSwitch(
                title = "Afficher mon activité",
                subtitle = "Partager ton statut en ligne",
                checked = state.activityVisible,
                onChange = { state.applyActivityVisibility(it) }
            )
            SettingsAction(
                title = "Conditions et mentions légales",
                subtitle = "CGV, rétractation, données de paiement",
                onClick = onOpenLegal
            )
            SettingsAction(
                title = "Boutique",
                subtitle = "Ouverture prochaine — abonnements non actifs",
                onClick = onOpenShop
            )
            SettingsAction(
                title = "Abonnements",
                subtitle = "Grade, abonnements créateurs, factures — paiements désactivés",
                onClick = onOpenSubscriptions
            )
            SettingsAction(
                title = "Mes abonnés",
                subtitle = "Espace créateur : abonnés, revenus, versements",
                onClick = onOpenCreatorSubscribers
            )
            SettingsAction(
                title = "Rechercher une mise à jour",
                subtitle = updateMessage ?: "Vérifier la dernière version disponible",
                onClick = onCheckUpdate
            )
            SettingsAction(
                title = "Revoir l'introduction",
                subtitle = "Revoir les écrans de présentation",
                onClick = onTutorial
            )
            if (state.appRoleOf(state.handle) == AppRole.FOUNDER) {
                SettingsAction(
                    title = "Centre de contrôle des offres",
                    subtitle = "Indicateurs, paramètres et journal d'audit",
                    onClick = onOpenBundleAdmin
                )
                SettingsAction(
                    title = "Rôles de l'application",
                    subtitle = "Attribuer les rôles Admin, Modérateur, Bêta testeur, Streamer",
                    onClick = onOpenRoles
                )
            }
            SettingsInfo("Langue", "Français")
            SettingsAction(
                title = "Confidentialité",
                subtitle = "Politique de confidentialité — tes données restent sur ce téléphone",
                onClick = onOpenPrivacy
            )
            SettingsAction(
                title = "Aide",
                subtitle = "FAQ, mises à jour et support",
                onClick = onOpenHelp
            )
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
                "StreamShere ${BuildConfig.VERSION_NAME} — données locales",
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
private fun SettingsSection(title: String) {
    Spacer(Modifier.height(10.dp))
    Text(
        title,
        color = TextMuted,
        fontSize = 11.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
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
private fun SettingsAction(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = VioletBright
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
