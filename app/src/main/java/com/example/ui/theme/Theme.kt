package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.local.prefs.DashboardLayoutStyle

@Immutable
data class SmartDeckExtraColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val ambientGlow: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val isNightDimmed: Boolean,
    val isLightSurface: Boolean,
    val layoutStyle: DashboardLayoutStyle
)

val LocalSmartDeckColors = staticCompositionLocalOf {
    SmartDeckExtraColors(
        glassSurface = DarkSurface.copy(alpha = 0.78f),
        glassBorder = DarkOutline.copy(alpha = 0.7f),
        ambientGlow = Color(0xFF38BDF8).copy(alpha = 0.14f),
        success = StatusSuccess,
        warning = StatusWarning,
        danger = StatusDanger,
        isNightDimmed = false,
        isLightSurface = false,
        layoutStyle = DashboardLayoutStyle.ESCURA
    )
}

val SmartDeckShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    return runCatching {
        val parsed = clean.toLong(16)
        if (clean.length == 6) Color(parsed or 0xFF000000L) else Color(parsed)
    }.getOrNull()
}

fun isDynamicPaletteBright(hexColors: List<String>): Boolean {
    val colors = hexColors.mapNotNull { parseHexColorOrNull(it) }
    if (colors.isEmpty()) return false
    val avgLuminance = colors.map { it.luminance() }.average()
    return avgLuminance > 0.44
}

@Composable
fun SmartDeckTheme(
    darkTheme: Boolean = true,
    nightModeActive: Boolean = false,
    sleepModeActive: Boolean = false,
    layoutStyle: DashboardLayoutStyle = DashboardLayoutStyle.ESCURA,
    accentPalette: AccentPalette = AccentPalette.CYAN,
    dynamicBgColors: List<String> = emptyList(),
    wallpaperAccentHex: String = "#38BDF8",
    wallpaperIsLight: Boolean = false,
    content: @Composable () -> Unit
) {
    val dynamicLight = layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS &&
        isDynamicPaletteBright(dynamicBgColors)

    val effectiveDark = when {
        sleepModeActive || nightModeActive -> true
        layoutStyle == DashboardLayoutStyle.CLARA -> false
        layoutStyle == DashboardLayoutStyle.ALEGRE -> false
        layoutStyle == DashboardLayoutStyle.ESCURA -> true
        layoutStyle == DashboardLayoutStyle.MODERNA -> true
        layoutStyle == DashboardLayoutStyle.CLIMA_INTELIGENTE -> darkTheme
        layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> !wallpaperIsLight
        layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> !dynamicLight
        else -> darkTheme
    }

    val wallpaperAccent = parseHexColorOrNull(wallpaperAccentHex) ?: accentPalette.darkPrimary

    val colorScheme = if (effectiveDark) {
        val bg = when {
            sleepModeActive -> Color(0xFF000000)
            nightModeActive || layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF020408)
            layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> Color(0xFF060911)
            layoutStyle == DashboardLayoutStyle.CLIMA_INTELIGENTE -> Color(0xFF070D1A)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF080D18)
            layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF070D19)
            else -> DarkBackground
        }
        val surf = when {
            sleepModeActive -> Color(0xFF050608)
            nightModeActive || layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF0A0F1A)
            layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> Color(0xFF0E1624)
            layoutStyle == DashboardLayoutStyle.CLIMA_INTELIGENTE -> Color(0xFF10192D)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF0B1220)
            layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF111C33)
            else -> DarkSurface
        }
        val surfVar = when {
            sleepModeActive -> Color(0xFF0B0E12)
            layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> Color(0xFF1A2538)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF162036)
            nightModeActive -> NightSurfaceVariant
            else -> DarkSurfaceVariant
        }
        val outline = when {
            sleepModeActive -> Color(0xFF181C24)
            layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> Color.White.copy(alpha = 0.34f)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color.White.copy(alpha = 0.24f)
            layoutStyle == DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.38f)
            nightModeActive -> NightOutline
            else -> DarkOutline
        }
        val primary = when {
            sleepModeActive -> Color(0xFF9A5B13)
            layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> wallpaperAccent
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFFF8FAFC)
            nightModeActive -> accentPalette.darkPrimary.copy(alpha = 0.85f)
            else -> accentPalette.darkPrimary
        }
        val onBg = when {
            sleepModeActive -> Color(0xFF8391A4)
            nightModeActive -> Color(0xFFCBD5E1)
            else -> DarkTextPrimary
        }
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF06131E),
            primaryContainer = primary.copy(alpha = if (sleepModeActive) 0.10f else 0.18f),
            onPrimaryContainer = if (sleepModeActive) Color(0xFFB45309) else accentPalette.darkSecondary,
            secondary = if (sleepModeActive) Color(0xFF78350F) else if (layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE) Color.White.copy(alpha = 0.85f) else accentPalette.darkSecondary,
            onSecondary = Color(0xFF091522),
            secondaryContainer = surfVar,
            onSecondaryContainer = onBg,
            tertiary = if (sleepModeActive) Color(0xFF92400E) else StatusWarning,
            background = bg,
            onBackground = onBg,
            surface = surf,
            onSurface = onBg,
            surfaceVariant = surfVar,
            onSurfaceVariant = if (sleepModeActive) Color(0xFF64748B) else Color(0xFFCBD5E1),
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f),
            error = if (sleepModeActive) Color(0xFF991B1B) else StatusDanger,
            onError = Color.White
        )
    } else {
        val isAlegre = layoutStyle == DashboardLayoutStyle.ALEGRE
        val isVidroLight = layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE
        val primary = when {
            isAlegre -> Color(0xFFEA580C)
            isVidroLight -> wallpaperAccent
            else -> accentPalette.lightPrimary
        }
        val secondary = when {
            isAlegre -> Color(0xFF0EA5E9)
            isVidroLight -> accentPalette.lightSecondary
            else -> accentPalette.lightSecondary
        }
        val bg = when {
            isAlegre -> Color(0xFFFFFBEB)
            else -> LightBackground
        }
        val surf = when {
            isAlegre -> Color(0xFFFFFDF5)
            else -> LightSurface
        }
        val surfVar = when {
            isAlegre -> Color(0xFFFEF3C7)
            else -> LightSurfaceVariant
        }
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.16f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = surfVar,
            onSecondaryContainer = LightTextPrimary,
            tertiary = if (isAlegre) Color(0xFF10B981) else StatusWarning,
            background = bg,
            onBackground = LightTextPrimary,
            surface = surf,
            onSurface = LightTextPrimary,
            surfaceVariant = surfVar,
            onSurfaceVariant = LightTextSecondary,
            outline = if (isVidroLight) Color.White.copy(alpha = 0.55f) else if (isAlegre) Color(0xFFFCD34D) else LightOutline,
            outlineVariant = LightOutline.copy(alpha = 0.6f),
            error = StatusDanger,
            onError = Color.White
        )
    }

    val extraColors = if (effectiveDark) {
        SmartDeckExtraColors(
            glassSurface = when {
                sleepModeActive -> Color(0xFF030406).copy(alpha = 0.96f)
                layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> Color(0xFF0B1324).copy(alpha = 0.44f)
                layoutStyle == DashboardLayoutStyle.CLIMA_INTELIGENTE -> Color(0xFF0A1324).copy(alpha = 0.62f)
                layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF070C17).copy(alpha = 0.68f)
                layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF090E17).copy(alpha = 0.90f)
                layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF13203A).copy(alpha = 0.72f)
                layoutStyle == DashboardLayoutStyle.MODIFICADA -> Color(0xFF151E32).copy(alpha = 0.86f)
                else -> NightSurface.copy(alpha = 0.86f)
            },
            glassBorder = when {
                sleepModeActive -> Color(0xFF161920)
                layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> Color.White.copy(alpha = 0.36f)
                layoutStyle == DashboardLayoutStyle.CLIMA_INTELIGENTE -> Color.White.copy(alpha = 0.24f)
                layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color.White.copy(alpha = 0.28f)
                layoutStyle == DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.35f)
                layoutStyle == DashboardLayoutStyle.MODIFICADA -> accentPalette.darkSecondary.copy(alpha = 0.42f)
                else -> DarkOutline.copy(alpha = 0.65f)
            },
            ambientGlow = when {
                sleepModeActive -> Color.Transparent
                layoutStyle == DashboardLayoutStyle.VIDRO_IPHONE -> wallpaperAccent.copy(alpha = 0.16f)
                layoutStyle == DashboardLayoutStyle.CLIMA_INTELIGENTE -> accentPalette.darkPrimary.copy(alpha = 0.15f)
                layoutStyle == DashboardLayoutStyle.ESCURA -> accentPalette.darkPrimary.copy(alpha = 0.05f)
                layoutStyle == DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.22f)
                layoutStyle == DashboardLayoutStyle.MODIFICADA -> accentPalette.darkSecondary.copy(alpha = 0.18f)
                layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> accentPalette.darkPrimary.copy(alpha = 0.20f)
                else -> accentPalette.darkPrimary.copy(alpha = 0.10f)
            },
            success = if (sleepModeActive) Color(0xFF14532D) else StatusSuccess,
            warning = if (sleepModeActive) Color(0xFF92400E) else StatusWarning,
            danger = if (sleepModeActive) Color(0xFF7F1D1D) else StatusDanger,
            isNightDimmed = nightModeActive || sleepModeActive,
            isLightSurface = false,
            layoutStyle = layoutStyle
        )
    } else {
        SmartDeckExtraColors(
            glassSurface = when (layoutStyle) {
                DashboardLayoutStyle.VIDRO_IPHONE -> Color.White.copy(alpha = 0.48f)
                DashboardLayoutStyle.ALEGRE -> Color(0xFFFFFDF7).copy(alpha = 0.88f)
                DashboardLayoutStyle.CLIMA_INTELIGENTE -> Color.White.copy(alpha = 0.72f)
                DashboardLayoutStyle.CORES_DINAMICAS -> Color.White.copy(alpha = 0.78f)
                else -> LightSurface.copy(alpha = 0.94f)
            },
            glassBorder = when (layoutStyle) {
                DashboardLayoutStyle.VIDRO_IPHONE -> Color.White.copy(alpha = 0.72f)
                DashboardLayoutStyle.ALEGRE -> Color(0xFFF59E0B).copy(alpha = 0.45f)
                DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF0F172A).copy(alpha = 0.16f)
                else -> LightOutline.copy(alpha = 0.8f)
            },
            ambientGlow = if (layoutStyle == DashboardLayoutStyle.ALEGRE) {
                Color(0xFFFBBF24).copy(alpha = 0.22f)
            } else {
                accentPalette.lightPrimary.copy(alpha = 0.12f)
            },
            success = StatusSuccess,
            warning = StatusWarning,
            danger = StatusDanger,
            isNightDimmed = false,
            isLightSurface = true,
            layoutStyle = layoutStyle
        )
    }

    CompositionLocalProvider(LocalSmartDeckColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SmartDeckTypography,
            shapes = SmartDeckShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
