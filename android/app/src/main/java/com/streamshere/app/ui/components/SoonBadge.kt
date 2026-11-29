package com.streamshere.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.ui.theme.GoldBadge

/** Marque une fonctionnalité annoncée mais volontairement non active. */
@Composable
fun SoonBadge(text: String = "Prochainement", modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(GoldBadge.copy(alpha = 0.14f), RoundedCornerShape(50))
            .border(1.dp, GoldBadge.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = GoldBadge,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
