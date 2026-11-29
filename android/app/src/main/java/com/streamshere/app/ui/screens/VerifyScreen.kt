package com.streamshere.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.components.ErrorBanner
import com.streamshere.app.ui.components.IconCircle
import com.streamshere.app.ui.components.authFieldColors
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceElevated
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary
import com.streamshere.app.ui.theme.VioletBright

@Composable
fun VerifyScreen(
    email: String,
    demoCode: String,
    secondsLeft: Int,
    error: String?,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    val canResend = secondsLeft <= 240

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.AutoMirrored.Filled.ArrowBack, "Retour", onBack)
            Spacer(Modifier.weight(1f))
            Text(
                text = if (secondsLeft > 0) "Expire dans ${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}" else "Code expiré",
                color = TextMuted,
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(28.dp))
        Text("Vérifie ton adresse", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(
            "Saisis le code à 6 chiffres envoyé à $email.",
            color = TextMuted,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceElevated, RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Text("Mode local", color = CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(
                "Aucun e-mail n'est envoyé : cette version fonctionne en local. Ton code est :",
                color = TextMuted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                demoCode,
                color = TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
        }

        Spacer(Modifier.height(18.dp))
        if (error != null) {
            ErrorBanner(error)
            Spacer(Modifier.height(12.dp))
        }

        TextField(
            value = code,
            onValueChange = { value ->
                code = value.filter { it.isDigit() }.take(6)
            },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("123456", color = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            colors = authFieldColors()
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = { onVerify(code) },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet)
        ) {
            Text("Vérifier", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onResend,
            enabled = canResend,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (canResend) "Renvoyer un code" else "Nouveau code dans ${secondsLeft - 240} s",
                color = if (canResend) VioletBright else TextMuted,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Text(
                "Le code est valable 5 minutes et limité à 3 essais.",
                color = TextMuted,
                fontSize = 10.sp
            )
        }
    }
}
