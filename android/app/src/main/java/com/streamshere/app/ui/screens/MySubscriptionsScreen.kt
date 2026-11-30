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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.billing.InvoiceStatus
import com.streamshere.app.billing.Money
import com.streamshere.app.ui.BillingState
import com.streamshere.app.ui.components.SoonBadge
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.GoldBadge
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** « Mes abonnements » : grade, abonnements, échéances, économie, factures. */
@Composable
fun MySubscriptionsScreen(
    billing: BillingState,
    onBack: () -> Unit,
    onOpenOffers: () -> Unit,
    onOpenAdmin: () -> Unit,
    isFounder: Boolean
) {
    val active = billing.activeSubscriptions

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
                    Text("Mes abonnements", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text("Grade, créateurs et factures", color = TextMuted, fontSize = 11.sp)
                }
                SoonBadge("Ouverture prochaine — non actif")
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Mon grade StreamShere", color = TextMuted, fontSize = 11.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        billing.grade.label,
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(billing.grade.monthly.formatFr() + " / mois", color = CyanAccent, fontSize = 12.sp)
                }
                Text(
                    if (billing.grade.bundleEligible) {
                        "Réduction de ${billing.settings.discountPercent} % sur les abonnements éligibles."
                    } else {
                        "Aucune réduction : passe Premium pour en bénéficier."
                    },
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        item { SectionTitle("Mes abonnements créateurs") }
        if (active.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Aucun abonnement pour l'instant", color = TextPrimary, fontSize = 13.sp)
                    Text(
                        "Soutenir un créateur donne accès à ses avantages et finance son travail.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                    TextButton(onClick = onOpenOffers) { Text("Découvrir les offres", color = NeonViolet) }
                }
            }
        } else {
            items(active.size) { index ->
                val subscription = active[index]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(subscription.creatorId, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(subscription.tier.label, color = CyanAccent, fontSize = 11.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                subscription.priceFor(billing.grade, billing.settings).formatFr(),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "au lieu de ${subscription.tier.monthly.formatFr()}",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Prochain prélèvement : ${formatDate(subscription.nextRenewalAt)}",
                            color = TextMuted,
                            fontSize = 10.sp,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { billing.cancel(subscription.id) }) {
                            Text("Résilier", color = GoldBadge, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item { SectionTitle("Mon économie mensuelle") }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SummaryRow("Total sans réduction", billing.monthlyReferenceTotal.formatFr())
                SummaryRow("Total à payer", billing.monthlyPayableTotal.formatFr(), accent = TextPrimary)
                SummaryRow("Économie Premium", billing.monthlySavings.formatFr(), accent = CyanAccent)
            }
        }

        item { SectionTitle("Mes factures") }
        if (billing.invoices.isEmpty()) {
            item {
                Text("Aucune facture : rien n'a encore été enregistré.", color = TextMuted, fontSize = 11.sp)
            }
        } else {
            items(billing.invoices.size.coerceAtMost(6)) { index ->
                val invoice = billing.invoices[billing.invoices.size - 1 - index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(invoice.creatorId, color = TextPrimary, fontSize = 12.sp)
                        Text(
                            "${formatDate(invoice.paidAt)} · ${invoice.tier.label} · ${statusLabel(invoice.status)}",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                    Text(invoice.paid.formatFr(), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        item { SectionTitle("Mes moyens de paiement") }
        item {
            Text(
                "Aucun moyen de paiement enregistré. Les paiements seront ouverts plus tard, avec " +
                    "une autorisation explicite du fondateur.",
                color = TextMuted,
                fontSize = 11.sp
            )
        }

        item {
            LinkRow("Découvrir les offres combinées", onOpenOffers)
        }
        if (isFounder) {
            item { LinkRow("Centre de contrôle des offres", onOpenAdmin) }
        }

        item {
            Text(
                "Les abonnements de cette version sont des simulations locales : aucun débit, aucune " +
                    "carte, aucune donnée bancaire.",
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
private fun SummaryRow(label: String, value: String, accent: androidx.compose.ui.graphics.Color = TextMuted) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, color = TextMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceDark, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = TextPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
}

private fun statusLabel(status: InvoiceStatus): String = when (status) {
    InvoiceStatus.PAID -> "payée"
    InvoiceStatus.SIMULATED -> "simulée"
    InvoiceStatus.FAILED -> "refusée"
    InvoiceStatus.REFUNDED -> "remboursée"
    InvoiceStatus.PARTIALLY_REFUNDED -> "remboursée en partie"
}

internal fun formatDate(millis: Long): String =
    if (millis <= 0) "—"
    else SimpleDateFormat("d MMM yyyy", Locale.FRANCE).format(Date(millis))
