package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateTimeUtils
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.remote.weather.AlertSeverity
import com.example.data.remote.weather.WeatherAlert
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoraFontFamily
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.WeatherUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dedicated Civil Defense / Meteorological Alerts display slide:
 * - No interactive buttons on screen (pure at-a-glance ambient display).
 * - Active alert: Bold, scannable hero headline, glowing pulsing '!' radar beacon,
 *   concise orientation highlight, and continuous breaking-news footer.
 * - No alerts: Serene, peaceful twilight aurora backdrop with tranquil confirmation text.
 */
@Composable
fun CivilDefenseSlideContent(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    weatherState: WeatherUiState,
    weatherSnapshot: WeatherSnapshot?,
    sleepModeActive: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val hideBackdrop = LocalHideContentBackdrop.current
    val activeAlert = remember(weatherSnapshot?.alerts) {
        weatherSnapshot?.alerts?.firstOrNull {
            it.isCivilDefense || it.severity != AlertSeverity.INFO
        }
    }
    val clockLabel = remember(clock.timeHm, clock.use24HourFormat, clock.periodLabel) {
        buildString {
            append(clock.timeHm)
            if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
                append(" ${clock.periodLabel}")
            }
        }
    }
    val updatedLabel = remember(weatherSnapshot?.updatedAtMillis, clock.use24HourFormat) {
        weatherSnapshot?.updatedAtMillis?.let {
            DateTimeUtils.formatClockWithPeriod(it, clock.use24HourFormat, showSeconds = false)
        }
    }

    SmartGlassCard(
        modifier = modifier.fillMaxSize().testTag("civil_defense_slide"),
        contentPadding = 0.dp
    ) {
        if (weatherSnapshot != null) {
            if (activeAlert != null) {
                BreakingNewsCivilDefenseView(
                    alert = activeAlert,
                    cityName = weatherSnapshot.cityName,
                    clockLabel = clockLabel,
                    updatedLabel = updatedLabel,
                    animated = slide.weatherAnimated && !sleepModeActive,
                    sleepModeActive = sleepModeActive,
                    hideBackdrop = hideBackdrop,
                    compactHeight = compactHeight
                )
            } else {
                AllClearCivilDefenseView(
                    snapshot = weatherSnapshot,
                    clockLabel = clockLabel,
                    updatedLabel = updatedLabel,
                    animated = !sleepModeActive,
                    sleepModeActive = sleepModeActive,
                    hideBackdrop = hideBackdrop,
                    compactHeight = compactHeight
                )
            }
        } else if (weatherState is WeatherUiState.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        "Consultando alertas da Defesa Civil...",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Aguardando sincronização meteorológica para avisos locais...",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakingNewsCivilDefenseView(
    alert: WeatherAlert,
    cityName: String,
    clockLabel: String,
    updatedLabel: String?,
    animated: Boolean,
    sleepModeActive: Boolean,
    hideBackdrop: Boolean,
    compactHeight: Boolean
) {
    val isSevere = alert.severity == AlertSeverity.SEVERE
    val accentColor = when {
        sleepModeActive -> Color(0xFF991B1B)
        isSevere -> Color(0xFFEF4444)
        else -> Color(0xFFF97316)
    }
    val secondaryGlow = when {
        sleepModeActive -> Color(0xFF450A0A)
        isSevere -> Color(0xFFFB7185)
        else -> Color(0xFFFBBF24)
    }
    val textPrimary = if (sleepModeActive) Color(0xFFE2E8F0).copy(alpha = 0.85f) else Color.White
    val textMuted = if (sleepModeActive) Color(0xFF94A3B8) else Color(0xFFFEE2E2)

    val transition = rememberInfiniteTransition(label = "civil_defense_pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "exclamation_pulse"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "exclamation_halo"
    )
    val radarPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_phase"
    )

    val activeScale = if (animated) pulseScale else 1f
    val activeHalo = if (animated) haloAlpha else 0.25f

    val conciseTitle = remember(alert.title) {
        alert.title
            .replace("Defesa Civil / INMET · ", "", ignoreCase = true)
            .replace("Alerta Defesa Civil · ", "", ignoreCase = true)
            .replace("Aviso Defesa Civil · ", "", ignoreCase = true)
            .trim()
            .ifBlank { alert.title }
    }
    val conciseImpact = remember(alert.description, alert.instruction) {
        val raw = alert.description.ifBlank { alert.instruction }.trim()
        val firstSentence = raw.substringBefore(". ").trim()
        when {
            firstSentence.length in 10..95 -> firstSentence
            raw.length > 105 -> raw.take(102).trimEnd() + "…"
            else -> raw
        }
    }
    val marqueeSummary = remember(alert, cityName) {
        buildString {
            append("PLANTÃO DEFESA CIVIL · $cityName: ${alert.title}")
            if (alert.description.isNotBlank()) append(" • ${alert.description}")
            if (alert.instruction.isNotBlank()) append(" • Orientação: ${alert.instruction}")
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .testTag("civil_defense_alert_active")
    ) {
        val narrow = maxWidth < 460.dp
        val tight = compactHeight || maxHeight < 360.dp

        if (!hideBackdrop) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseColors = when {
                    sleepModeActive -> listOf(Color(0xFF100607), Color(0xFF07090D))
                    isSevere -> listOf(Color(0xFF520810), Color(0xFF280710), Color(0xFF120B1A))
                    else -> listOf(Color(0xFF4A1806), Color(0xFF261009), Color(0xFF100E1B))
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = baseColors,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                val beaconCenter = Offset(size.width * 0.16f, size.height * 0.50f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (sleepModeActive) 0.16f else 0.34f),
                            secondaryGlow.copy(alpha = if (sleepModeActive) 0.04f else 0.10f),
                            Color.Transparent
                        ),
                        center = beaconCenter,
                        radius = size.maxDimension * 0.62f
                    ),
                    center = beaconCenter,
                    radius = size.maxDimension * 0.62f
                )
                if (animated) {
                    for (i in 0..2) {
                        val ringProgress = (radarPhase + i / 3f) % 1f
                        val ringRadius = size.minDimension * (0.14f + ringProgress * 0.44f)
                        val ringAlpha = (1f - ringProgress) * 0.28f
                        drawCircle(
                            color = secondaryGlow.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = beaconCenter,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (tight) 12.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Clean Breaking-News Header Strip (Zero interactive buttons)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = if (sleepModeActive) 0.38f else 0.90f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = if (sleepModeActive) 0.12f else 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = if (sleepModeActive) 0.55f else 1f),
                            modifier = Modifier.size(9.dp)
                        ) {}
                        Text(
                            text = if (isSevere) "PLANTÃO URGENTE · DEFESA CIVIL" else "ALERTA METEOROLÓGICO",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.7.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "$cityName · $clockLabel",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 2. Hero Alert Visual Centerpiece — Big, Crisp, Readable at a Glance
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = if (tight) 6.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(if (narrow || tight) 14.dp else 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pulsing '!' Beacon Emblem
                Box(
                    modifier = Modifier
                        .size(if (tight || narrow) 82.dp else 112.dp)
                        .testTag("civil_defense_exclamation_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(activeScale)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = activeHalo * 0.52f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = accentColor,
                        border = BorderStroke(3.dp, Color.White.copy(alpha = if (sleepModeActive) 0.45f else 0.92f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(if (tight || narrow) 62.dp else 84.dp)
                            .scale(if (animated) (0.97f + (activeScale - 0.94f) * 0.25f) else 1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "!",
                                fontSize = if (tight || narrow) 38.sp else 52.sp,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                    }
                }

                // Scannable Giant Headline + Key Impact + Compact Timing/Instruction Pills
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 10.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (alert.startedLabel.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = textMuted, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${alert.startedLabel}${if (alert.expiresLabel.isNotBlank()) " · ${alert.expiresLabel}" else ""}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMuted
                                    )
                                }
                            }
                        }
                        if (alert.durationDaysLabel.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = accentColor.copy(alpha = 0.34f),
                                border = BorderStroke(1.dp, secondaryGlow.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("civil_defense_duration_chip")
                            ) {
                                Text(
                                    text = "Duração: ${alert.durationDaysLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    val heroTitleSize = when {
                        tight || narrow -> 26.sp
                        else -> 36.sp
                    }
                    Text(
                        text = conciseTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = heroTitleSize,
                            lineHeight = (heroTitleSize.value * 1.12f).sp,
                            lineHeightStyle = LineHeightStyle(
                                alignment = LineHeightStyle.Alignment.Center,
                                trim = LineHeightStyle.Trim.Both
                            ),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        color = textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (conciseImpact.isNotBlank()) {
                        Text(
                            text = conciseImpact,
                            style = (if (tight || narrow) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = textPrimary.copy(alpha = 0.90f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (alert.instruction.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = if (sleepModeActive) 0.45f else 0.34f),
                            border = BorderStroke(1.dp, secondaryGlow.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = secondaryGlow,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = alert.instruction,
                                    style = if (tight) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 3. Bottom Breaking News Scrolling Marquee
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = if (sleepModeActive) 0.72f else 0.50f),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .testTag("civil_defense_breaking_marquee")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "URGENTE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = accentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = marqueeSummary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = textPrimary,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    updatedLabel?.let {
                        Text(
                            text = "Sync $it",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllClearCivilDefenseView(
    snapshot: WeatherSnapshot,
    clockLabel: String,
    updatedLabel: String?,
    animated: Boolean,
    sleepModeActive: Boolean,
    hideBackdrop: Boolean,
    compactHeight: Boolean
) {
    val calmMint = if (sleepModeActive) Color(0xFF14532D) else Color(0xFF34D399)
    val calmTeal = if (sleepModeActive) Color(0xFF0F3D3E) else Color(0xFF2DD4BF)
    val calmTextPrimary = if (sleepModeActive) Color(0xFFCBD5E1).copy(alpha = 0.80f) else Color(0xFFF0FDF4)
    val calmTextSecondary = if (sleepModeActive) Color(0xFF64748B) else Color(0xFFA7F3D0).copy(alpha = 0.86f)

    val calmMotion = rememberInfiniteTransition(label = "civil_defense_calm")
    val breathScale by calmMotion.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "calm_breath"
    )
    val auroraShift by calmMotion.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "calm_wave"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .testTag("civil_defense_all_clear")
    ) {
        val tight = compactHeight || maxHeight < 360.dp

        if (!hideBackdrop) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bgColors = if (sleepModeActive) {
                    listOf(Color(0xFF030706), Color(0xFF060B10))
                } else {
                    listOf(Color(0xFF04221C), Color(0xFF062C2B), Color(0xFF081829))
                }
                drawRect(
                    brush = Brush.linearGradient(
                        colors = bgColors,
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )

                val centerGlow = Offset(size.width * 0.50f, size.height * 0.44f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            calmMint.copy(alpha = if (sleepModeActive) 0.08f else 0.22f),
                            calmTeal.copy(alpha = if (sleepModeActive) 0.03f else 0.08f),
                            Color.Transparent
                        ),
                        center = centerGlow,
                        radius = size.maxDimension * 0.55f
                    ),
                    center = centerGlow,
                    radius = size.maxDimension * 0.55f
                )

                if (!sleepModeActive) {
                    val phase = if (animated) auroraShift else 0.8f
                    val wave1 = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, size.height * 0.78f)
                        val steps = 28
                        for (i in 0..steps) {
                            val x = size.width * (i / steps.toFloat())
                            val y = size.height * 0.78f +
                                sin(phase + i * 0.28f) * (size.height * 0.045f)
                            lineTo(x, y)
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(wave1, color = calmTeal.copy(alpha = 0.09f))

                    val wave2 = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(0f, size.height * 0.86f)
                        val steps = 28
                        for (i in 0..steps) {
                            val x = size.width * (i / steps.toFloat())
                            val y = size.height * 0.86f +
                                cos(phase * 0.8f + i * 0.32f) * (size.height * 0.035f)
                            lineTo(x, y)
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(wave2, color = calmMint.copy(alpha = 0.11f))

                    for (p in 0..6) {
                        val px = size.width * (0.10f + ((p * 0.14f + 0.04f * sin(phase + p)) % 0.84f))
                        val py = size.height * (0.20f + ((p * 0.11f + 0.05f * cos(phase * 0.7f + p)) % 0.52f))
                        drawCircle(
                            color = calmMint.copy(alpha = 0.24f),
                            radius = (3 + (p % 3)).dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (tight) 14.dp else 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Calm City Badge + Clock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = calmMint.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, calmMint.copy(alpha = 0.42f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = calmMint,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Defesa Civil · ${snapshot.cityName}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (hideBackdrop) MaterialTheme.colorScheme.onSurface else calmTextPrimary
                        )
                    }
                }

                Text(
                    text = clockLabel,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (hideBackdrop) MaterialTheme.colorScheme.primary else calmMint
                )
            }

            // Center: Serene Breathing Sanctuary Emblem + Peaceful Message
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (tight) 8.dp else 14.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(if (tight) 76.dp else 104.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(if (animated) breathScale else 1f)
                            .clip(CircleShape)
                            .background(calmMint.copy(alpha = if (sleepModeActive) 0.10f else 0.16f))
                    )
                    Surface(
                        shape = CircleShape,
                        color = calmMint.copy(alpha = if (sleepModeActive) 0.18f else 0.22f),
                        border = BorderStroke(1.5.dp, calmMint.copy(alpha = 0.62f)),
                        modifier = Modifier.size(if (tight) 58.dp else 76.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (sleepModeActive) Icons.Rounded.CheckCircle else Icons.Rounded.Spa,
                                contentDescription = "Tudo em paz e sem avisos",
                                tint = calmMint,
                                modifier = Modifier.size(if (tight) 30.dp else 40.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Tudo em paz e sem avisos",
                    style = (if (tight) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall).copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (hideBackdrop) MaterialTheme.colorScheme.onSurface else calmTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "O céu segue tranquilo em ${snapshot.cityName}. Nenhum alerta meteorológico ativo — aproveite seu dia com serenidade.",
                    style = if (tight) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge,
                    color = if (hideBackdrop) MaterialTheme.colorScheme.onSurfaceVariant else calmTextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(0.86f)
                )
            }

            // Bottom: Serene Ambient Weather Condition Pill
            val cond = remember(snapshot) { WeatherMapper.describeDetailedStatus(snapshot) }
            val syncSuffix = updatedLabel?.let { " · Verificado $it" }.orEmpty()
            Surface(
                shape = CircleShape,
                color = calmMint.copy(alpha = if (sleepModeActive) 0.10f else 0.14f),
                border = BorderStroke(1.dp, calmMint.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = calmMint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${snapshot.currentTempC.roundToInt()}°C · $cond$syncSuffix",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = if (hideBackdrop) MaterialTheme.colorScheme.onSurface else calmTextPrimary
                    )
                }
            }
        }
    }
}
