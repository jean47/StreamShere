package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.billing.CreatorTier
import com.streamshere.app.billing.Grade
import com.streamshere.app.ui.BillingState
import com.streamshere.app.ui.components.SoonBadge
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.GoldBadge
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

/**
 * Centre de contrôle du fondateur : indicateurs, paramètres de l'offre et journal
 * d'audit. Réservé au rôle fondateur ; en local, la restriction n'est qu'un garde-fou
 * d'interface, la vraie vérification appartiendra au serveur.
 */
@Composable
fun BundleAdminScreen(billing: BillingState, onBack: () -> Unit) {
    val settings = billing.settings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Text("Centre de contrôle", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text("Offres combinées et abonnements", color = TextMuted, fontSize = 11.sp)
                }
                SoonBadge("Fondateur")
            }
        }

        item { SectionTitle("Indicateurs") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metric("Abonnements actifs", billing.activeSubscriptions.size.toString(), Modifier.weight(1f))
                    Metric("Remisés", billing.discountedSubscriptions.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metric("Économies accordées", billing.monthlySavings.formatFr(), Modifier.weight(1f))
                    Metric("Coût des remises", billing.monthlySavings.formatFr(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metric("Revenus abonnements", billing.monthlyPayableTotal.formatFr(), Modifier.weight(1f))
                    Metric("Revenus créateurs", billing.creatorRevenue.formatFr(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Metric("Net plateforme", billing.platformNet.formatFr(), Modifier.weight(1f))
                    Metric("Comptes Premium", if (billing.grade.bundleEligible) "1" else "0", Modifier.weight(1f))
                }
                Text(
                    "Taux de renouvellement et de résiliation : indisponibles tant que l'historique " +
                        "n'est pas conservé côté serveur.",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        item { SectionTitle("Paramètres de l'offre") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToggleRow(
                    "Offre activée",
                    "Ouvre l'offre combinée aux utilisateurs",
                    settings.enabled
                ) { billing.toggleBundle("fondateur") }
                ToggleRow(
                    "Remise activée",
                    "Applique la réduction sur les abonnements éligibles",
                    settings.discountEnabled
                ) { billing.toggleDiscount("fondateur") }

                Text("Pourcentage de réduction", color = TextMuted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0L, 5L, 10L, 15L, 20L).forEach { percent ->
                        Chip(
                            label = "$percent %",
                            selected = settings.discountPercent == percent
                        ) { billing.setDiscountPercent(percent, "fondateur") }
                    }
                }

                Text("Grades éligibles", color = TextMuted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Grade.PREMIUM, Grade.CREATOR).forEach { grade ->
                        Chip(
                            label = grade.label,
                            selected = grade in settings.eligibleGrades
                        ) { billing.toggleGradeEligibility(grade, "fondateur") }
                    }
                }

                Text("Niveaux éligibles", color = TextMuted, fontSize = 11.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CreatorTier.entries.forEach { tier ->
                        Chip(
                            label = tier.label,
                            selected = tier in settings.eligibleTiers
                        ) { billing.toggleTierEligibility(tier, "fondateur") }
                    }
                }

                Text(
                    "Budget de remise maximal : illimité. Les dates de promotion et le budget " +
                        "chiffré seront exposés quand l'offre sera réellement ouverte.",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        item { SectionTitle("Mon grade (simulation locale)") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "En production, le grade est attribué par le serveur après paiement. Ici, il sert " +
                        "uniquement à vérifier le calcul de la remise.",
                    color = TextMuted,
                    fontSize = 10.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Grade.entries.forEach { grade ->
                        Chip(
                            label = grade.label,
                            selected = billing.grade == grade
                        ) { billing.setGrade(grade, "fondateur") }
                    }
                }
            }
        }

        item { SectionTitle("Historique des modifications") }
        if (billing.audit.isEmpty()) {
            item {
                Text("Aucune modification enregistrée.", color = TextMuted, fontSize = 11.sp)
            }
        } else {
            items(billing.audit.size.coerceAtMost(10)) { index ->
                val entry = billing.audit[billing.audit.size - 1 - index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceElevated, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.field, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "${formatDate(entry.at)} · ${entry.actor}",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        "${entry.before} → ${entry.after}",
                        color = CyanAccent,
                        fontSize = 10.sp,
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        item {
            Text(
                "Chaque changement est consigné. Aucune modification de tarif commercial n'est " +
                    "appliquée sans validation explicite du fondateur.",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(SurfaceDark, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextMuted, fontSize = 10.sp)
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = TextMuted, fontSize = 10.sp)
        }
        Switch(checked = checked, onCheckedChange = { onChange() })
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    val border = if (selected) CyanAccent else TextMuted.copy(alpha = 0.4f)
    val background: Color = if (selected) CyanAccent.copy(alpha = 0.12f) else Color.Transparent
    Row(
        modifier = Modifier
            .background(background, RoundedCornerShape(50))
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            color = if (selected) CyanAccent else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
