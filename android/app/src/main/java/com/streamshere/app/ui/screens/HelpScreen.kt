package com.streamshere.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.BuildConfig
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.SectionHeader
import com.streamshere.app.ui.content.HelpContent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun HelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(emptySet<Int>()) }
    val version = BuildConfig.VERSION_NAME
    val code = BuildConfig.VERSION_CODE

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
                Text("Aide", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    "FAQ, mises à jour et support",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionHeader("Questions fréquentes")
            HelpContent.faq.forEachIndexed { index, item ->
                val open = index in expanded
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceDark, RoundedCornerShape(14.dp))
                        .clickable {
                            expanded = if (open) expanded - index else expanded + index
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.question,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (open) "Réduire" else "Développer",
                            tint = VioletBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (open) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            item.answer,
                            color = TextMuted,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionHeader(HelpContent.updateTitle)
            Text(
                HelpContent.updateText,
                color = TextPrimary.copy(alpha = 0.86f),
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
            Button(
                onClick = { openUrl(context, "https://github.com/jean47/StreamShere/releases") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SurfaceDark,
                    contentColor = TextPrimary
                )
            ) {
                Icon(
                    Icons.Filled.OpenInBrowser,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Voir les versions publiées", fontSize = 13.sp)
            }

            Spacer(Modifier.height(10.dp))
            SectionHeader(HelpContent.supportTitle)
            Text(
                HelpContent.supportText,
                color = TextPrimary.copy(alpha = 0.86f),
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
            Button(
                onClick = {
                    sendReport(
                        context = context,
                        versionName = version,
                        versionCode = code
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonViolet,
                    contentColor = TextPrimary
                )
            ) {
                Text("Écrire au support", fontSize = 13.sp)
            }
            Text(
                HelpContent.supportEmail,
                color = TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))
            Text(
                "StreamShere $version ($code) — données locales",
                color = TextMuted,
                fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private fun sendReport(context: Context, versionName: String, versionCode: Int) {
    val device = listOf(Build.MANUFACTURER, Build.MODEL)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .replaceFirstChar { it.uppercase() }
    val body = HelpContent.reportBody(
        versionName = versionName,
        versionCode = versionCode,
        device = device,
        android = Build.VERSION.RELEASE ?: "?"
    )
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${HelpContent.supportEmail}")).apply {
        putExtra(Intent.EXTRA_SUBJECT, "StreamShere $versionName — rapport de problème")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching { context.startActivity(intent) }
}
