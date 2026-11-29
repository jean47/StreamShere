package com.streamshere.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DeepSpace = Color(0xFF07060E)
val SurfaceDark = Color(0xFF100D1C)
val SurfaceElevated = Color(0xFF171329)
val SurfaceVariantDark = Color(0xFF221C3B)
val NeonViolet = Color(0xFF8B5CF6)
val VioletBright = Color(0xFFA855F7)
val CyanAccent = Color(0xFF22D3EE)
val TextPrimary = Color(0xFFF5F3FF)
val TextMuted = Color(0xFF9A93B8)
val LiveRed = Color(0xFFFF3B5C)
val GoldBadge = Color(0xFFFFC24B)
val OutlineSoft = Color(0xFF2A2344)

private val StreamShereColors = darkColorScheme(
    primary = NeonViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3B2A6B),
    onPrimaryContainer = TextPrimary,
    secondary = VioletBright,
    onSecondary = Color.White,
    tertiary = CyanAccent,
    onTertiary = Color(0xFF04202A),
    background = DeepSpace,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMuted,
    outline = OutlineSoft,
    error = LiveRed,
    onError = Color.White
)

private val StreamShereTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 23.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.2.sp)
)

@Composable
fun StreamShereTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StreamShereColors,
        typography = StreamShereTypography,
        content = content
    )
}
