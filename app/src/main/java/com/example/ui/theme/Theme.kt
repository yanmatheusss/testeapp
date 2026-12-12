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
    content: @Composable () -> Unit
) {
    val dynamicLight = layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS &&
        isDynamicPaletteBright(dynamicBgColors)

    val effectiveDark = when {
        sleepModeActive || nightModeActive -> true
        layoutStyle == DashboardLayoutStyle.CLARA -> false
        layoutStyle == DashboardLayoutStyle.ESCURA -> true
        layoutStyle == DashboardLayoutStyle.MODERNA -> true
        layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> !dynamicLight
        else -> darkTheme
    }

    val colorScheme = if (effectiveDark) {
        val bg = when {
            sleepModeActive -> Color(0xFF000000)
            nightModeActive || layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF020408)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF080D18)
            layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF070D19)
            else -> DarkBackground
        }
        val surf = when {
            sleepModeActive -> Color(0xFF060709)
            nightModeActive || layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF0A0F1A)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF0B1220)
            layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF111C33)
            else -> DarkSurface
        }
        val surfVar = when {
            sleepModeActive -> Color(0xFF0D1014)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF162036)
            nightModeActive -> NightSurfaceVariant
            else -> DarkSurfaceVariant
        }
        val outline = when {
            sleepModeActive -> Color(0xFF1E222A)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color.White.copy(alpha = 0.24f)
            layoutStyle == DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.38f)
            nightModeActive -> NightOutline
            else -> DarkOutline
        }
        val primary = when {
            sleepModeActive -> Color(0xFFB45309)
            layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFFF8FAFC)
            nightModeActive -> accentPalette.darkPrimary.copy(alpha = 0.85f)
            else -> accentPalette.darkPrimary
        }
        val onBg = when {
            sleepModeActive -> Color(0xFF94A3B8)
            nightModeActive -> Color(0xFFCBD5E1)
            else -> DarkTextPrimary
        }
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF06131E),
            primaryContainer = primary.copy(alpha = if (sleepModeActive) 0.12f else 0.18f),
            onPrimaryContainer = if (sleepModeActive) Color(0xFFD97706) else accentPalette.darkSecondary,
            secondary = if (sleepModeActive) Color(0xFF92400E) else accentPalette.darkSecondary,
            onSecondary = Color(0xFF091522),
            secondaryContainer = surfVar,
            onSecondaryContainer = onBg,
            tertiary = StatusWarning,
            background = bg,
            onBackground = onBg,
            surface = surf,
            onSurface = onBg,
            surfaceVariant = surfVar,
            onSurfaceVariant = if (sleepModeActive) Color(0xFF64748B) else Color(0xFFCBD5E1),
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.55f),
            error = StatusDanger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentPalette.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPalette.lightPrimary.copy(alpha = 0.14f),
            onPrimaryContainer = accentPalette.lightPrimary,
            secondary = accentPalette.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceVariant,
            onSecondaryContainer = LightTextPrimary,
            tertiary = StatusWarning,
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightTextSecondary,
            outline = LightOutline,
            outlineVariant = LightOutline.copy(alpha = 0.6f),
            error = StatusDanger,
            onError = Color.White
        )
    }

    val extraColors = if (effectiveDark) {
        SmartDeckExtraColors(
            glassSurface = when {
                sleepModeActive -> Color(0xFF040507).copy(alpha = 0.94f)
                layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color(0xFF070C17).copy(alpha = 0.68f)
                layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF090E17).copy(alpha = 0.90f)
                layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF13203A).copy(alpha = 0.72f)
                layoutStyle == DashboardLayoutStyle.MODIFICADA -> Color(0xFF151E32).copy(alpha = 0.86f)
                else -> NightSurface.copy(alpha = 0.86f)
            },
            glassBorder = when {
                sleepModeActive -> Color(0xFF1C2026)
                layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> Color.White.copy(alpha = 0.28f)
                layoutStyle == DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.35f)
                layoutStyle == DashboardLayoutStyle.MODIFICADA -> accentPalette.darkSecondary.copy(alpha = 0.42f)
                else -> DarkOutline.copy(alpha = 0.65f)
            },
            ambientGlow = when {
                sleepModeActive -> Color.Transparent
                layoutStyle == DashboardLayoutStyle.ESCURA -> accentPalette.darkPrimary.copy(alpha = 0.05f)
                layoutStyle == DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.22f)
                layoutStyle == DashboardLayoutStyle.MODIFICADA -> accentPalette.darkSecondary.copy(alpha = 0.18f)
                layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS -> accentPalette.darkPrimary.copy(alpha = 0.20f)
                else -> accentPalette.darkPrimary.copy(alpha = 0.10f)
            },
            success = if (sleepModeActive) Color(0xFF15803D) else StatusSuccess,
            warning = if (sleepModeActive) Color(0xFFB45309) else StatusWarning,
            danger = if (sleepModeActive) Color(0xFF991B1B) else StatusDanger,
            isNightDimmed = nightModeActive || sleepModeActive,
            isLightSurface = false,
            layoutStyle = layoutStyle
        )
    } else {
        SmartDeckExtraColors(
            glassSurface = if (layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS) {
                Color.White.copy(alpha = 0.78f)
            } else {
                LightSurface.copy(alpha = 0.94f)
            },
            glassBorder = if (layoutStyle == DashboardLayoutStyle.CORES_DINAMICAS) {
                Color(0xFF0F172A).copy(alpha = 0.16f)
            } else {
                LightOutline.copy(alpha = 0.8f)
            },
            ambientGlow = accentPalette.lightPrimary.copy(alpha = 0.10f),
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
