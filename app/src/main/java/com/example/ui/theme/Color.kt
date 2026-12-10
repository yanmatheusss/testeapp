package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AccentPalette(
    val id: String,
    val label: String,
    val darkPrimary: Color,
    val darkSecondary: Color,
    val lightPrimary: Color,
    val lightSecondary: Color
) {
    CYAN(
        id = "cyan",
        label = "Ciano Tech",
        darkPrimary = Color(0xFF38BDF8),
        darkSecondary = Color(0xFF7DD3FC),
        lightPrimary = Color(0xFF0284C7),
        lightSecondary = Color(0xFF0EA5E9)
    ),
    AMBER(
        id = "amber",
        label = "Âmbar Solar",
        darkPrimary = Color(0xFFFBBF24),
        darkSecondary = Color(0xFFFDE68A),
        lightPrimary = Color(0xFFD97706),
        lightSecondary = Color(0xFFF59E0B)
    ),
    EMERALD(
        id = "emerald",
        label = "Esmeralda",
        darkPrimary = Color(0xFF34D399),
        darkSecondary = Color(0xFF6EE7B7),
        lightPrimary = Color(0xFF059669),
        lightSecondary = Color(0xFF10B981)
    ),
    VIOLET(
        id = "violet",
        label = "Violeta Studio",
        darkPrimary = Color(0xFFA78BFA),
        darkSecondary = Color(0xFFC4B5FD),
        lightPrimary = Color(0xFF7C3AED),
        lightSecondary = Color(0xFF8B5CF6)
    ),
    CORAL(
        id = "coral",
        label = "Coral Pulse",
        darkPrimary = Color(0xFFFB7185),
        darkSecondary = Color(0xFFFDA4AF),
        lightPrimary = Color(0xFFE11D48),
        lightSecondary = Color(0xFFF43F5E)
    );

    companion object {
        fun fromId(id: String): AccentPalette = entries.find { it.id == id } ?: CYAN
    }
}

// Dark Smart Display Surfaces
val DarkBackground = Color(0xFF090D16)
val DarkSurface = Color(0xFF101726)
val DarkSurfaceVariant = Color(0xFF172033)
val DarkSurfaceElevated = Color(0xFF1E293B)
val DarkOutline = Color(0xFF28354D)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)

// Ultra-Dim OLED Night Surfaces
val NightBackground = Color(0xFF020408)
val NightSurface = Color(0xFF080C14)
val NightSurfaceVariant = Color(0xFF0E1420)
val NightOutline = Color(0xFF1A2233)

// Light Smart Display Surfaces
val LightBackground = Color(0xFFF1F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE2E8F0)
val LightSurfaceElevated = Color(0xFFF8FAFC)
val LightOutline = Color(0xFFCBD5E1)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Semantic Status Colors
val StatusSuccess = Color(0xFF22C55E)
val StatusWarning = Color(0xFFF59E0B)
val StatusDanger = Color(0xFFEF4444)
val StatusInfo = Color(0xFF38BDF8)
