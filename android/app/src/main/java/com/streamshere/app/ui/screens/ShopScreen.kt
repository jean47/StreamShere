package com.streamshere.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.billing.Shop
import com.streamshere.app.billing.ShopPlan
import com.streamshere.app.billing.ShopReadiness
import com.streamshere.app.billing.ShopStatus
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.GoldBadge
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun ShopScreen(onBack: () -> Unit, onOpenLegal: () -> Unit = {}) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Boutique", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "Abonnements StreamShere",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GoldBadge.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, null, tint = GoldBadge, modifier = Modifier.width(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            ShopStatus.OPENING_SOON.label,
                            color = GoldBadge,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        ShopStatus.OPENING_SOON.explanation,
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Conditions réunies avant ouverture : ${ShopReadiness.progress()}",
                        color = GoldBadge,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item { SectionLabel("Formules") }
        items(Shop.plans().size) { index ->
            val plan = Shop.plans()[index]
            PlanCard(plan, highlighted = plan.id == "premium")
        }

        item { SectionLabel("Abonnements aux créateurs") }
        items(Shop.creatorTiers().size) { index ->
            PlanCard(Shop.creatorTiers()[index], highlighted = false, compact = true)
        }

        item { SectionLabel("Avant l'ouverture") }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceDark,
                border = BorderStroke(1.dp, OutlineSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShopReadiness.items().forEach { item ->
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                if (item.done) "✓" else "○",
                                color = if (item.done) CyanAccent else TextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    item.title,
                                    color = if (item.done) TextPrimary else TextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(item.detail, color = TextMuted, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceElevated,
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenLegal
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Conditions de vente et mentions légales",
                        color = CyanAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Prix TTC, rétractation, médiation, données de paiement",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceDark,
                border = BorderStroke(1.dp, OutlineSoft),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Ce qu'il faudra pour ouvrir",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    listOf(
                        "Un prestataire de paiement (carte, prélèvement) et son compte marchand.",
                        "Un serveur qui reçoit la confirmation du paiement et active l'abonnement.",
                        "Une clé secrète qui reste sur ce serveur : jamais dans l'application.",
                        "Les mentions légales et les conditions de vente, obligatoires en France."
                    ).forEach { line ->
                        Text("•  $line", color = TextMuted, fontSize = 11.sp)
                    }
                }
            }
        }

        item {
            Text(
                "Aucun abonnement n'est actif aujourd'hui : la boutique est en vitrine. " +
                    "Rien n'est débité, aucune carte n'est demandée.",
                color = TextMuted,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, color = TextMuted, fontSize = 11.sp)
}

@Composable
private fun PlanCard(plan: ShopPlan, highlighted: Boolean, compact: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (highlighted) NeonViolet.copy(alpha = 0.10f) else SurfaceDark,
        border = BorderStroke(1.dp, if (highlighted) NeonViolet.copy(alpha = 0.5f) else OutlineSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        plan.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(plan.subtitle, color = TextMuted, fontSize = 11.sp)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(plan.monthly, color = CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    plan.yearly?.let {
                        Text(it, color = TextMuted, fontSize = 10.sp)
                    }
                }
            }

            if (!compact && plan.perks.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                plan.perks.forEach { perk ->
                    Text("•  $perk", color = TextMuted, fontSize = 11.sp)
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceElevated, RoundedCornerShape(12.dp))
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (plan.id == "free") "Inclus par défaut" else "Bientôt disponible",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
