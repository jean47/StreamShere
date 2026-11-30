package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.BillingState
import com.streamshere.app.ui.components.SoonBadge
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

/**
 * Espace créateur : les abonnés de la personne connectée. En local il n'y a qu'un
 * utilisateur, donc la liste est vide : les vrais abonnés arriveront avec le serveur.
 */
@Composable
fun CreatorSubscribersScreen(billing: BillingState, handle: String, onBack: () -> Unit) {
    val subscribers = billing.subscriptions.filter { it.creatorId.equals(handle, ignoreCase = true) }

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
                    Text("Mes abonnés", color = TextPrimary, style = MaterialTheme.typography.titleLarge)
                    Text("Espace créateur", color = TextMuted, fontSize = 11.sp)
                }
                SoonBadge("Bêta")
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(SurfaceDark, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(subscribers.size.toString(), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Abonnés actifs", color = TextMuted, fontSize = 10.sp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .background(SurfaceDark, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text("0,00 €", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Revenus du mois", color = TextMuted, fontSize = 10.sp)
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceDark, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Aucun abonné pour l'instant", color = TextPrimary, fontSize = 13.sp)
                Text(
                    "Les abonnés arrivent quand d'autres personnes s'abonnent à ton profil. Cette " +
                        "version fonctionne sans serveur : elle ne voit que ton propre téléphone.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
                Text(
                    "Dès que le serveur sera en place, tu verras ici tes abonnés actifs, leur niveau " +
                        "(Fan, VIP, Légende), tes revenus, tes prochains versements et tes ajustements.",
                    color = TextMuted,
                    fontSize = 11.sp
                )
            }
        }

        item {
            Text(
                "Tu ne verras jamais les revenus d'un autre créateur ni les chiffres globaux de " +
                    "StreamShere : ces données resteront côté serveur.",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
