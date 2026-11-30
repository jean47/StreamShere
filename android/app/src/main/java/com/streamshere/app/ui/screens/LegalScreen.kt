package com.streamshere.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.billing.Legal
import com.streamshere.app.billing.LegalDocument
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.theme.GoldBadge
import com.streamshere.app.ui.theme.OutlineSoft
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

@Composable
fun LegalScreen(documentId: String?, onBack: () -> Unit, onOpenDocument: (String) -> Unit) {
    val document = documentId?.let { Legal.byId(it) }
    if (document == null) {
        LegalIndex(onBack = onBack, onOpenDocument = onOpenDocument)
    } else {
        LegalDetail(document = document, onBack = onBack)
    }
}

@Composable
private fun LegalIndex(onBack: () -> Unit, onOpenDocument: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Conditions et mentions",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        "Ce qui encadre la vente des abonnements",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldBadge.copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "Modèles à compléter",
                        color = GoldBadge,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Ces textes sont des bases de travail. Les champs entre crochets doivent être " +
                            "remplis par l'éditeur, et l'ensemble relu avant la première vente. " +
                            "${Legal.placeholders().size} champs restent à renseigner.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        items(Legal.documents) { doc ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceDark,
                border = BorderStroke(1.dp, OutlineSoft),
                onClick = { onOpenDocument(doc.id) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        doc.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(doc.subtitle, color = TextMuted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun LegalDetail(document: LegalDocument, onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(document.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(document.subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
        }

        items(document.sections) { section ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    section.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                section.paragraphs.forEach { paragraph ->
                    Text(paragraph, color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}
