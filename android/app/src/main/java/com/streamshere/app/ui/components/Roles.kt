package com.streamshere.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.streamshere.app.data.AppRole
import com.streamshere.app.data.CommunityRole
import com.streamshere.app.ui.theme.CyanAccent
import com.streamshere.app.ui.theme.GoldBadge
import com.streamshere.app.ui.theme.LiveRed
import com.streamshere.app.ui.theme.NeonViolet
import com.streamshere.app.ui.theme.SurfaceVariantDark
import com.streamshere.app.ui.theme.TextMuted
import com.streamshere.app.ui.theme.TextPrimary

private fun CommunityRole.tint(): Color = when (this) {
    CommunityRole.OWNER -> GoldBadge
    CommunityRole.ADMIN -> NeonViolet
    CommunityRole.MODERATOR -> CyanAccent
    CommunityRole.MEMBER -> TextMuted
}

private fun AppRole.tint(): Color = when (this) {
    AppRole.FOUNDER -> CyanAccent
    AppRole.ADMIN -> NeonViolet
    AppRole.MODERATOR -> CyanAccent
    AppRole.BETA_TESTER -> GoldBadge
    AppRole.STREAMER -> LiveRed
    AppRole.MEMBER -> TextMuted
}

@Composable
fun CommunityRoleChip(role: CommunityRole, modifier: Modifier = Modifier) {
    val tint = role.tint()
    Box(
        modifier = modifier
            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(50))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(role.label, color = tint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Le rôle Fondateur est rendu en néon (dégradé + halo), les autres en pastille simple. */
@Composable
fun AppRoleBadge(role: AppRole, modifier: Modifier = Modifier) {
    if (role == AppRole.FOUNDER) {
        Box(
            modifier = modifier
                .shadow(12.dp, RoundedCornerShape(50), ambientColor = CyanAccent, spotColor = VioletBrightNeon)
                .background(
                    Brush.horizontalGradient(listOf(CyanAccent, VioletBrightNeon)),
                    RoundedCornerShape(50)
                )
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                role.label,
                color = Color(0xFF0B0716),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    } else {
        val tint = role.tint()
        Box(
            modifier = modifier
                .background(tint.copy(alpha = 0.14f), RoundedCornerShape(50))
                .border(1.dp, tint.copy(alpha = 0.4f), RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 3.dp)
        ) {
            Text(role.label, color = tint, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private val VioletBrightNeon = Color(0xFFA855F7)

@Composable
fun RoleLegend(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(SurfaceVariantDark, RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(
            "Propriétaire : gère la communauté, peut la supprimer ou transmettre la propriété. " +
                "Admin et Modo : modèrent les membres. Membre : participe aux discussions.",
            color = TextPrimary,
            fontSize = 11.sp
        )
    }
}
