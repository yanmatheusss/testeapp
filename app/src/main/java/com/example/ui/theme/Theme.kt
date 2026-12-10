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
        layoutStyle = DashboardLayoutStyle.ESCURA
    )
}

val SmartDeckShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SmartDeckTheme(
    darkTheme: Boolean = true,
    nightModeActive: Boolean = false,
    layoutStyle: DashboardLayoutStyle = DashboardLayoutStyle.ESCURA,
    accentPalette: AccentPalette = AccentPalette.CYAN,
    content: @Composable () -> Unit
) {
    // CLARA forces light mode unless automatic night mode is active; ESCURA/MODERNA/MODIFICADA respect dark
    val effectiveDark = when {
        nightModeActive -> true
        layoutStyle == DashboardLayoutStyle.CLARA -> false
        layoutStyle == DashboardLayoutStyle.ESCURA -> true
        layoutStyle == DashboardLayoutStyle.MODERNA -> true
        else -> darkTheme
    }

    val colorScheme = if (effectiveDark) {
        val bg = when {
            nightModeActive || layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF020408)
            layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF070D19)
            else -> DarkBackground
        }
        val surf = when {
            nightModeActive || layoutStyle == DashboardLayoutStyle.ESCURA -> Color(0xFF0A0F1A)
            layoutStyle == DashboardLayoutStyle.MODERNA -> Color(0xFF111C33)
            else -> DarkSurface
        }
        val surfVar = if (nightModeActive) NightSurfaceVariant else DarkSurfaceVariant
        val outline = if (layoutStyle == DashboardLayoutStyle.MODERNA) {
            accentPalette.darkPrimary.copy(alpha = 0.38f)
        } else if (nightModeActive) {
            NightOutline
        } else {
            DarkOutline
        }
        val primary = if (nightModeActive) accentPalette.darkPrimary.copy(alpha = 0.85f) else accentPalette.darkPrimary
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF06131E),
            primaryContainer = primary.copy(alpha = 0.16f),
            onPrimaryContainer = accentPalette.darkSecondary,
            secondary = accentPalette.darkSecondary,
            onSecondary = Color(0xFF091522),
            secondaryContainer = surfVar,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = StatusWarning,
            background = bg,
            onBackground = if (nightModeActive) Color(0xFFCBD5E1) else DarkTextPrimary,
            surface = surf,
            onSurface = if (nightModeActive) Color(0xFFCBD5E1) else DarkTextPrimary,
            surfaceVariant = surfVar,
            onSurfaceVariant = DarkTextSecondary,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.5f),
            error = StatusDanger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentPalette.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPalette.lightPrimary.copy(alpha = 0.12f),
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
            glassSurface = when (layoutStyle) {
                DashboardLayoutStyle.ESCURA -> Color(0xFF090E17).copy(alpha = 0.9f)
                DashboardLayoutStyle.MODERNA -> Color(0xFF13203A).copy(alpha = 0.72f)
                DashboardLayoutStyle.MODIFICADA -> Color(0xFF151E32).copy(alpha = 0.86f)
                else -> NightSurface.copy(alpha = 0.86f)
            },
            glassBorder = when (layoutStyle) {
                DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.35f)
                DashboardLayoutStyle.MODIFICADA -> accentPalette.darkSecondary.copy(alpha = 0.42f)
                else -> DarkOutline.copy(alpha = 0.65f)
            },
            ambientGlow = when (layoutStyle) {
                DashboardLayoutStyle.ESCURA -> accentPalette.darkPrimary.copy(alpha = 0.05f)
                DashboardLayoutStyle.MODERNA -> accentPalette.darkPrimary.copy(alpha = 0.22f)
                DashboardLayoutStyle.MODIFICADA -> accentPalette.darkSecondary.copy(alpha = 0.18f)
                else -> accentPalette.darkPrimary.copy(alpha = 0.10f)
            },
            success = StatusSuccess,
            warning = StatusWarning,
            danger = StatusDanger,
            isNightDimmed = nightModeActive,
            layoutStyle = layoutStyle
        )
    } else {
        SmartDeckExtraColors(
            glassSurface = LightSurface.copy(alpha = 0.94f),
            glassBorder = LightOutline.copy(alpha = 0.8f),
            ambientGlow = accentPalette.lightPrimary.copy(alpha = 0.10f),
            success = StatusSuccess,
            warning = StatusWarning,
            danger = StatusDanger,
            isNightDimmed = false,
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
