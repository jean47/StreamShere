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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.streamshere.app.billing.BundleSettings
import com.streamshere.app.billing.CreatorTier
import com.streamshere.app.billing.DiscountEngine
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
 * Vitrine publique des offres. Les tarifs réduits sont calculés par le module
 * billing ; l'abonnement créé reste local et ne déclenche aucun paiement.
 */
@Composable
fun OffersScreen(billing: BillingState, onBack: () -> Unit) {
    var pendingTier by remember { mutableStateOf<CreatorTier?>(null) }
    // Tarif annoncé, visible par tous (§7), indépendamment du grade du visiteur.
    val announced = BundleSettings(enabled = true, discountEnabled = true)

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
                    Text("Offres combinées", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text("Grades et soutien aux créateurs", color = TextMuted, fontSize = 11.sp)
                }
                SoonBadge()
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GoldBadge.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Text(
                        "Les paiements sont désactivés",
                        color = GoldBadge,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Les tarifs ci-dessous sont ceux annoncés. Un abonnement pris ici est enregistré " +
                            "localement pour tester le parcours : aucun débit, aucune carte demandée.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        item { SectionTitle("Mon grade StreamShere") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PriceHeader("Grade", "Mensuel", "Annuel")
                Grade.entries.forEach { grade ->
                    PriceRow(
                        label = grade.label,
                        first = grade.monthly.formatFr(),
                        second = grade.yearly.formatFr(),
                        highlight = grade == billing.grade
                    )
                }
            }
        }

        item {
            Text(
                "Ton grade actuel : ${billing.grade.label}. Premium retire les publicités StreamShere, " +
                    "ajoute les insignes et ouvre la réduction sur les abonnements éligibles.",
                color = TextMuted,
                fontSize = 11.sp
            )
        }

        item { SectionTitle("Abonnements créateurs") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PriceHeader("Niveau", "Normal", "Avec Premium")
                CreatorTier.entries.forEach { tier ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tier.label,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1.2f)
                        )
                        Text(
                            tier.monthly.formatFr(),
                            color = TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(0.9f),
                            textAlign = TextAlign.End
                        )
                        Text(
                            DiscountEngine.priceFor(tier, Grade.PREMIUM, announced).formatFr(),
                            color = CyanAccent,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(0.9f),
                            textAlign = TextAlign.End
                        )
                        TextButton(onClick = { pendingTier = tier }) {
                            Text("Choisir", fontSize = 11.sp, color = NeonViolet)
                        }
                    }
                }
            }
        }

        if (!billing.grade.bundleEligible) {
            item {
                Text(
                    "Ton grade actuel (${billing.grade.label}) ne donne pas droit à la réduction : " +
                        "tu paierais le tarif normal. Premium ou Creator ouvre les prix de la colonne « Avec Premium ».",
                    color = GoldBadge,
                    fontSize = 11.sp
                )
            }
        }

        item {
            Text(
                "La réduction porte sur l'abonnement au créateur, jamais sur ton grade. " +
                    "Elle est financée par StreamShere : le créateur garde sa rémunération sur le tarif normal.",
                color = TextMuted,
                fontSize = 11.sp
            )
        }

        item { SectionTitle("Exemple combiné") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExampleRow("Premium", Grade.PREMIUM.monthly.formatFr())
                ExampleRow("Abonnement Fan", CreatorTier.FAN.monthly.formatFr())
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .background(NeonViolet.copy(alpha = 0.25f), RoundedCornerShape(1.dp))
                        .height(1.dp)
                )
                ExampleRow("Prix normal", "8,98 €", muted = true)
                ExampleRow(
                    "Prix combiné Premium",
                    (Grade.PREMIUM.monthly + billing.priceFor(CreatorTier.FAN)).formatFr(),
                    accent = CyanAccent
                )
                ExampleRow(
                    "Économie",
                    "${billing.discountFor(CreatorTier.FAN).formatFr()} par mois",
                    accent = GoldBadge
                )
            }
        }

        item {
            Text(
                "Aucun moyen de paiement n'est enregistré. L'ouverture commerciale demandera une " +
                    "autorisation explicite du fondateur.",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    pendingTier?.let { tier ->
        SubscribeDialog(
            tier = tier,
            price = billing.priceFor(tier),
            onDismiss = { pendingTier = null },
            onConfirm = { creatorName ->
                billing.subscribe(creatorName, tier)
                pendingTier = null
            }
        )
    }
}

@Composable
private fun SubscribeDialog(
    tier: CreatorTier,
    price: com.streamshere.app.billing.Money,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var creatorName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = { Text("Abonnement ${tier.label}", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${price.formatFr()} par mois. Paiement désactivé : cet abonnement est enregistré " +
                        "localement pour tester le parcours, sans aucun débit.",
                    color = TextMuted,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = creatorName,
                    onValueChange = { creatorName = it },
                    label = { Text("Nom du créateur") },
                    singleLine = true,
                    colors = com.streamshere.app.ui.components.authFieldColors()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(creatorName) },
                enabled = creatorName.isNotBlank()
            ) { Text("S'abonner") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler", color = TextMuted) }
        }
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = TextPrimary, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun PriceHeader(first: String, second: String, third: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(first, color = TextMuted, fontSize = 10.sp, modifier = Modifier.weight(1.2f))
        Text(second, color = TextMuted, fontSize = 10.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
        Text(third, color = TextMuted, fontSize = 10.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
    }
}

@Composable
private fun PriceRow(label: String, first: String, second: String, highlight: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1.2f), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (highlight) {
                Spacer(Modifier.width(6.dp))
                SoonBadge("Actuel")
            }
        }
        Text(first, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
        Text(second, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
    }
}

@Composable
private fun ExampleRow(
    label: String,
    value: String,
    muted: Boolean = false,
    accent: Color = TextPrimary
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            color = if (muted) TextMuted else TextPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        Text(value, color = if (muted) TextMuted else accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
