package com.streamshere.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

enum class AppearanceMode(val label: String, val description: String) {
    DARK("Sombre", "Le thème d'origine, violet sur fond profond"),
    AMOLED("Noir absolu", "Fonds noirs, économise la batterie sur écran OLED"),
    LIGHT("Clair", "Fond clair, texte sombre, pour la lumière du jour")
}

enum class TextScale(val label: String, val factor: Float) {
    NORMAL("Normal", 1f),
    LARGE("Grand", 1.15f),
    XLARGE("Très grand", 1.3f)
}

/**
 * Réglages d'apparence lus par le thème. Le thème enveloppe toute l'application : il ne peut pas
 * dépendre de l'état métier, d'où ce point unique, alimenté par [com.streamshere.app.ui.StreamShereState].
 */
object Appearance {
    var mode by mutableStateOf(AppearanceMode.DARK)
    var textScale by mutableStateOf(TextScale.NORMAL)
}

data class Palette(
    val deepSpace: Color,
    val surfaceDark: Color,
    val surfaceElevated: Color,
    val surfaceVariant: Color,
    val neonViolet: Color,
    val violetBright: Color,
    val cyanAccent: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val liveRed: Color,
    val goldBadge: Color,
    val outlineSoft: Color
)

private val DarkPalette = Palette(
    deepSpace = Color(0xFF07060E),
    surfaceDark = Color(0xFF100D1C),
    surfaceElevated = Color(0xFF171329),
    surfaceVariant = Color(0xFF221C3B),
    neonViolet = Color(0xFF8B5CF6),
    violetBright = Color(0xFFA855F7),
    cyanAccent = Color(0xFF22D3EE),
    textPrimary = Color(0xFFF5F3FF),
    textMuted = Color(0xFF9A93B8),
    liveRed = Color(0xFFFF3B5C),
    goldBadge = Color(0xFFFFC24B),
    outlineSoft = Color(0xFF2A2344)
)

private val AmoledPalette = DarkPalette.copy(
    deepSpace = Color(0xFF000000),
    surfaceDark = Color(0xFF050409),
    surfaceElevated = Color(0xFF0C0A14),
    surfaceVariant = Color(0xFF151022),
    textMuted = Color(0xFFA9A2C6),
    outlineSoft = Color(0xFF231D38)
)

private val LightPalette = Palette(
    deepSpace = Color(0xFFF6F4FC),
    surfaceDark = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF1EEFA),
    surfaceVariant = Color(0xFFE7E2F5),
    neonViolet = Color(0xFF6D28D9),
    violetBright = Color(0xFF7C3AED),
    cyanAccent = Color(0xFF0E7490),
    textPrimary = Color(0xFF171226),
    textMuted = Color(0xFF5B5470),
    liveRed = Color(0xFFD91F3F),
    goldBadge = Color(0xFF9A6B12),
    outlineSoft = Color(0xFFDCD5EE)
)

private fun currentPalette(): Palette = when (Appearance.mode) {
    AppearanceMode.DARK -> DarkPalette
    AppearanceMode.AMOLED -> AmoledPalette
    AppearanceMode.LIGHT -> LightPalette
}

// Getters plutôt que constantes : changer de thème recompose les écrans qui lisent ces couleurs.
val DeepSpace: Color get() = currentPalette().deepSpace
val SurfaceDark: Color get() = currentPalette().surfaceDark
val SurfaceElevated: Color get() = currentPalette().surfaceElevated
val SurfaceVariantDark: Color get() = currentPalette().surfaceVariant
val NeonViolet: Color get() = currentPalette().neonViolet
val VioletBright: Color get() = currentPalette().violetBright
val CyanAccent: Color get() = currentPalette().cyanAccent
val TextPrimary: Color get() = currentPalette().textPrimary
val TextMuted: Color get() = currentPalette().textMuted
val LiveRed: Color get() = currentPalette().liveRed
val GoldBadge: Color get() = currentPalette().goldBadge
val OutlineSoft: Color get() = currentPalette().outlineSoft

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
    val palette = currentPalette()
    val scheme = if (Appearance.mode == AppearanceMode.LIGHT) {
        lightColorScheme(
            primary = palette.neonViolet,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEDE7FB),
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.violetBright,
            onSecondary = Color.White,
            tertiary = palette.cyanAccent,
            onTertiary = Color.White,
            background = palette.deepSpace,
            onBackground = palette.textPrimary,
            surface = palette.surfaceDark,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textMuted,
            outline = palette.outlineSoft,
            error = palette.liveRed,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = palette.neonViolet,
            onPrimary = Color.White,
            primaryContainer = Color(0xFF3B2A6B),
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.violetBright,
            onSecondary = Color.White,
            tertiary = palette.cyanAccent,
            onTertiary = Color(0xFF04202A),
            background = palette.deepSpace,
            onBackground = palette.textPrimary,
            surface = palette.surfaceDark,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.textMuted,
            outline = palette.outlineSoft,
            error = palette.liveRed,
            onError = Color.White
        )
    }

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = density.density,
            fontScale = density.fontScale * Appearance.textScale.factor
        )
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = StreamShereTypography,
            content = content
        )
    }
}
