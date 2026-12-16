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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateTimeUtils
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.remote.weather.WeatherSnapshot
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoraFontFamily
import com.example.ui.viewmodel.ClockUiState
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class DaylightPhase {
    BEFORE_SUNRISE,
    DAYTIME,
    AFTER_SUNSET
}

data class MoonPhaseInfo(
    val phaseName: String,
    val illuminationPercent: Int,
    val cycleDay: Int,
    val ageRatio: Float, // 0f = New, 0.25f = First Quarter, 0.5f = Full, 0.75f = Last Quarter
    val nextMilestoneLabel: String
)

data class SolarCycleState(
    val phase: DaylightPhase,
    val sunProgress: Float, // 0f at sunrise -> 1f at sunset
    val elevationDeg: Int,
    val sunriseHm: String,
    val sunsetHm: String,
    val dayLengthLabel: String,
    val phaseHeadline: String,
    val sunriseStatusLabel: String,
    val sunsetStatusLabel: String,
    val liveTimeHms: String,
    val periodLabel: String,
    val moonInfo: MoonPhaseInfo
) {
    val isDaytime: Boolean
        get() = phase == DaylightPhase.DAYTIME
}

object SolarCycleCalculator {
    private const val REFERENCE_NEW_MOON_MS = 947_182_440_000L // 2000-01-06 18:14 UTC
    private const val SYNODIC_MONTH_DAYS = 29.53058867
    private const val SYNODIC_MONTH_MS = SYNODIC_MONTH_DAYS * 86_400_000.0

    fun compute(
        nowMillis: Long,
        sunriseRaw: String?,
        sunsetRaw: String?,
        nowSecondsOfDayOverride: Int? = null,
        use24HourFormat: Boolean = true
    ): SolarCycleState {
        val sunriseHm24 = sanitizeHmOrDefault(sunriseRaw, "06:00")
        val sunsetHm24 = sanitizeHmOrDefault(sunsetRaw, "18:00")

        val sunriseSec = hmToSeconds(sunriseHm24, 6 * 3600)
        val sunsetSec = hmToSeconds(sunsetHm24, 18 * 3600).let {
            if (it <= sunriseSec + 1800) sunriseSec + 12 * 3600 else it
        }

        val nowSec = if (nowSecondsOfDayOverride != null) {
            nowSecondsOfDayOverride.coerceIn(0, 86_399)
        } else {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            cal.get(Calendar.HOUR_OF_DAY) * 3600 +
                cal.get(Calendar.MINUTE) * 60 +
                cal.get(Calendar.SECOND)
        }

        val h24 = nowSec / 3600
        val m = (nowSec % 3600) / 60
        val s = nowSec % 60
        val hmFormatted = DateTimeUtils.formatHourMinute(h24, m, use24HourFormat)
        val liveTimeHms = "$hmFormatted:${String.format(Locale.US, "%02d", s)}"
        val periodLabel = if (use24HourFormat) "" else DateTimeUtils.formatPeriodPtBr(h24)

        val sunriseHm = DateTimeUtils.formatHmString(sunriseHm24, use24HourFormat, includePeriod = !use24HourFormat)
        val sunsetHm = DateTimeUtils.formatHmString(sunsetHm24, use24HourFormat, includePeriod = !use24HourFormat)

        val dayDuration = (sunsetSec - sunriseSec).coerceAtLeast(60)
        val dayHours = dayDuration / 3600
        val dayMins = (dayDuration % 3600) / 60
        val dayLengthLabel = "Duração do dia: ${dayHours}h ${dayMins.toString().padStart(2, '0')}min"

        val phase = when {
            nowSec < sunriseSec -> DaylightPhase.BEFORE_SUNRISE
            nowSec < sunsetSec -> DaylightPhase.DAYTIME
            else -> DaylightPhase.AFTER_SUNSET
        }

        val sunProgress = when (phase) {
            DaylightPhase.BEFORE_SUNRISE -> 0f
            DaylightPhase.DAYTIME -> ((nowSec - sunriseSec).toFloat() / dayDuration.toFloat()).coerceIn(0f, 1f)
            DaylightPhase.AFTER_SUNSET -> 1f
        }

        val elevationDeg = if (phase == DaylightPhase.DAYTIME) {
            (sin(PI * sunProgress) * 90.0).roundToInt().coerceIn(0, 90)
        } else {
            0
        }

        val sunriseStatusLabel = when (phase) {
            DaylightPhase.BEFORE_SUNRISE -> formatRemainingCountdown(sunriseSec - nowSec)
            DaylightPhase.DAYTIME -> "Já nasceu hoje"
            DaylightPhase.AFTER_SUNSET -> {
                val secUntilTomorrowSunrise = (86_400 - nowSec) + sunriseSec
                "Próximo em ${formatCompactDuration(secUntilTomorrowSunrise)}"
            }
        }

        val sunsetStatusLabel = when (phase) {
            DaylightPhase.BEFORE_SUNRISE -> "Previsto para hoje"
            DaylightPhase.DAYTIME -> formatRemainingCountdown(sunsetSec - nowSec)
            DaylightPhase.AFTER_SUNSET -> "Já se pôs hoje"
        }

        val phaseHeadline = when (phase) {
            DaylightPhase.BEFORE_SUNRISE -> "Aguardando o nascer do sol"
            DaylightPhase.DAYTIME -> when {
                sunProgress < 0.14f -> "Nascer do sol · Início do dia"
                sunProgress < 0.38f -> "Sol da manhã subindo"
                sunProgress < 0.64f -> "Meio-dia solar · Sol no alto"
                sunProgress < 0.86f -> "Tarde · Descendo ao horizonte"
                else -> "Pôr do sol em instantes"
            }
            DaylightPhase.AFTER_SUNSET -> "Sol posto hoje às $sunsetHm"
        }

        val moonInfo = computeMoonPhase(nowMillis)

        return SolarCycleState(
            phase = phase,
            sunProgress = sunProgress,
            elevationDeg = elevationDeg,
            sunriseHm = sunriseHm,
            sunsetHm = sunsetHm,
            dayLengthLabel = dayLengthLabel,
            phaseHeadline = phaseHeadline,
            sunriseStatusLabel = sunriseStatusLabel,
            sunsetStatusLabel = sunsetStatusLabel,
            liveTimeHms = liveTimeHms,
            periodLabel = periodLabel,
            moonInfo = moonInfo
        )
    }

    fun computeMoonPhase(nowMillis: Long): MoonPhaseInfo {
        val diff = (nowMillis - REFERENCE_NEW_MOON_MS).toDouble()
        val wrapped = ((diff % SYNODIC_MONTH_MS) + SYNODIC_MONTH_MS) % SYNODIC_MONTH_MS
        val ageRatio = (wrapped / SYNODIC_MONTH_MS).toFloat().coerceIn(0f, 0.9999f)
        val cycleDay = ((ageRatio * SYNODIC_MONTH_DAYS).toInt() + 1).coerceIn(1, 30)
        val illumination = ((1.0 - cos(2.0 * PI * ageRatio)) / 2.0 * 100.0).roundToInt().coerceIn(0, 100)

        val phaseName = when {
            ageRatio < 0.035f || ageRatio >= 0.965f -> "Lua Nova"
            ageRatio < 0.215f -> "Lua Crescente"
            ageRatio < 0.285f -> "Quarto Crescente"
            ageRatio < 0.465f -> "Crescente Gibosa"
            ageRatio < 0.535f -> "Lua Cheia"
            ageRatio < 0.715f -> "Minguante Gibosa"
            ageRatio < 0.785f -> "Quarto Minguante"
            else -> "Lua Minguante"
        }

        val nextMilestoneLabel = when {
            ageRatio < 0.25f -> {
                val days = (((0.25f - ageRatio) * SYNODIC_MONTH_DAYS).roundToInt()).coerceAtLeast(1)
                "Quarto Crescente em ${days}d"
            }
            ageRatio < 0.50f -> {
                val days = (((0.50f - ageRatio) * SYNODIC_MONTH_DAYS).roundToInt()).coerceAtLeast(1)
                "Lua Cheia em ${days}d"
            }
            ageRatio < 0.75f -> {
                val days = (((0.75f - ageRatio) * SYNODIC_MONTH_DAYS).roundToInt()).coerceAtLeast(1)
                "Quarto Minguante em ${days}d"
            }
            else -> {
                val days = (((1.0f - ageRatio) * SYNODIC_MONTH_DAYS).roundToInt()).coerceAtLeast(1)
                "Lua Nova em ${days}d"
            }
        }

        return MoonPhaseInfo(
            phaseName = phaseName,
            illuminationPercent = illumination,
            cycleDay = cycleDay,
            ageRatio = ageRatio,
            nextMilestoneLabel = nextMilestoneLabel
        )
    }

    private fun sanitizeHmOrDefault(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (Regex("^\\d{2}:\\d{2}$").matches(trimmed)) trimmed else fallback
    }

    private fun hmToSeconds(hm: String, fallback: Int): Int {
        val parts = hm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return fallback
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: return fallback
        return h * 3600 + m * 60
    }

    private fun formatRemainingCountdown(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val hrs = clamped / 3600
        val mins = (clamped % 3600) / 60
        val secs = clamped % 60
        return when {
            hrs > 0 -> "Faltam ${hrs}h ${mins.toString().padStart(2, '0')}min"
            mins > 0 -> "Faltam ${mins}min ${secs.toString().padStart(2, '0')}s"
            else -> "Faltam ${secs}s"
        }
    }

    private fun formatCompactDuration(seconds: Int): String {
        val clamped = seconds.coerceAtLeast(0)
        val hrs = clamped / 3600
        val mins = (clamped % 3600) / 60
        return "${hrs}h ${mins.toString().padStart(2, '0')}min"
    }
}

/**
 * Tela 6 (Fixa):
 * Dedicated real-time Sunrise & Sunset live solar arc for the day + live Lunar Phase readout
 * (Lua Crescente, Quarto Crescente, Lua Cheia, Lua Minguante, Lua Nova, illumination %, cycle day).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolarLiveSlideContent(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    weatherSnapshot: WeatherSnapshot?,
    sleepModeActive: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier,
    nowSecondsOfDayOverride: Int? = null,
    nowMillisOverride: Long? = null
) {
    val hideBackdrop = LocalHideContentBackdrop.current
    var liveSolarTickMillis by remember(nowMillisOverride) {
        mutableLongStateOf(nowMillisOverride ?: System.currentTimeMillis())
    }

    // Battery optimization: only recalculate solar position every 30s (test overrides stay instant)
    LaunchedEffect(nowSecondsOfDayOverride, nowMillisOverride) {
        if (nowSecondsOfDayOverride == null && nowMillisOverride == null) {
            while (true) {
                liveSolarTickMillis = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }

    val solarState = remember(
        liveSolarTickMillis,
        weatherSnapshot?.sunriseToday,
        weatherSnapshot?.sunsetToday,
        nowSecondsOfDayOverride,
        clock.use24HourFormat
    ) {
        SolarCycleCalculator.compute(
            nowMillis = liveSolarTickMillis,
            sunriseRaw = weatherSnapshot?.sunriseToday,
            sunsetRaw = weatherSnapshot?.sunsetToday,
            nowSecondsOfDayOverride = nowSecondsOfDayOverride,
            use24HourFormat = clock.use24HourFormat
        )
    }

    val animated = slide.weatherAnimated && !sleepModeActive
    val infiniteTransition = rememberInfiniteTransition(label = "solar_live_anim")
    val sunBreath by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "solar_breath"
    )
    val sunBeamRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 52_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "solar_beam_rotation"
    )
    val twilightTwinkle by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twilight_twinkle"
    )

    SmartGlassCard(modifier = modifier.fillMaxSize().testTag("solar_live_slide")) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tightLayout = compactHeight || maxHeight < 420.dp
            val ultraTight = maxHeight < 340.dp
            val narrowWidth = maxWidth < 480.dp

            val skyBrush = buildSolarDaySkyBrush(
                phase = solarState.phase,
                progress = solarState.sunProgress,
                sleepModeActive = sleepModeActive
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .let { base ->
                        if (hideBackdrop) base else base.background(skyBrush)
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (tightLayout) 10.dp else 16.dp,
                            vertical = if (ultraTight) 6.dp else if (tightLayout) 8.dp else 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (ultraTight) 4.dp else 8.dp)
                ) {
                    // 1. Header: Nascer & Pôr do Sol ao Vivo + Real-Time Clock + Test Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = "Sol do dia",
                                tint = when {
                                    sleepModeActive -> Color(0xFF9A5B13)
                                    solarState.phase == DaylightPhase.DAYTIME -> Color(0xFFFDE047)
                                    else -> Color(0xFFFB923C)
                                },
                                modifier = Modifier.size(if (ultraTight) 22.dp else 26.dp)
                            )
                            Column {
                                Text(
                                    text = "Nascer & Pôr do Sol",
                                    style = (if (tightLayout || narrowWidth) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (sleepModeActive) Color(0xFF94A3B8) else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subtitle = buildString {
                                    append(solarState.phaseHeadline)
                                    if (weatherSnapshot != null) {
                                        append(" · ${weatherSnapshot.cityName}")
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sleepModeActive) Color(0xFF64748B) else Color.White.copy(alpha = 0.84f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        SolarLiveClockColumn(
                            fallbackTimeHms = solarState.liveTimeHms,
                            fallbackPeriodLabel = solarState.periodLabel,
                            fullDate = clock.fullDate,
                            use24HourFormat = clock.use24HourFormat,
                            nowSecondsOfDayOverride = nowSecondsOfDayOverride,
                            nowMillisOverride = nowMillisOverride,
                            compact = ultraTight || narrowWidth,
                            sleepModeActive = sleepModeActive
                        )
                    }

                    // 2. Real-Time Solar Horizon Arc (Sunrise Left -> Solar Noon -> Sunset Right)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("solar_live_canvas")
                        ) {
                            val w = size.width
                            val h = size.height
                            val horizonY = h * 0.80f
                            val padX = (w * 0.08f).coerceAtLeast(24f)
                            val cx = w / 2f
                            val rx = ((w - padX * 2f) / 2f).coerceAtLeast(40f)
                            val ry = (horizonY - h * 0.16f).coerceAtLeast(44f)

                            val breathScale = if (animated) sunBreath else 1.0f
                            val beamRot = if (animated) sunBeamRotation else 14f
                            val twinkle = if (animated) twilightTwinkle else 0.7f

                            if (solarState.phase != DaylightPhase.DAYTIME && !sleepModeActive) {
                                val stars = listOf(
                                    0.12f to 0.16f, 0.24f to 0.28f, 0.36f to 0.12f,
                                    0.50f to 0.20f, 0.65f to 0.14f, 0.78f to 0.25f,
                                    0.89f to 0.17f, 0.18f to 0.48f, 0.84f to 0.44f
                                )
                                stars.forEachIndexed { idx, (sx, sy) ->
                                    val starAlpha = if (idx % 2 == 0) twinkle else (1.35f - twinkle)
                                    drawCircle(
                                        color = Color(0xFFE0F2FE).copy(alpha = (0.48f * starAlpha).coerceIn(0.12f, 0.65f)),
                                        radius = if (idx % 3 == 0) 2.2.dp.toPx() else 1.5.dp.toPx(),
                                        center = Offset(w * sx, h * sy)
                                    )
                                }
                            }

                            val angle = PI * (1.0 - solarState.sunProgress.toDouble())
                            val sunX = cx + rx * cos(angle).toFloat()
                            val sunY = horizonY - ry * sin(angle).toFloat()

                            val sleepScale = if (sleepModeActive) 0.24f else 1.0f
                            val horizonScatterColor = when {
                                sleepModeActive -> Color(0xFF78350F)
                                solarState.phase == DaylightPhase.DAYTIME -> if (solarState.sunProgress in 0.20f..0.80f) {
                                    Color(0xFFFDE68A)
                                } else {
                                    Color(0xFFFB923C)
                                }
                                solarState.phase == DaylightPhase.BEFORE_SUNRISE -> Color(0xFFF472B6)
                                else -> Color(0xFFEA580C)
                            }
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        horizonScatterColor.copy(alpha = (if (solarState.phase == DaylightPhase.DAYTIME) 0.30f else 0.22f) * sleepScale),
                                        horizonScatterColor.copy(alpha = 0.08f * sleepScale),
                                        Color.Transparent
                                    ),
                                    center = Offset(sunX, horizonY),
                                    radius = w * 0.34f * breathScale
                                ),
                                radius = w * 0.34f * breathScale,
                                center = Offset(sunX, horizonY)
                            )

                            val distantRidgePath = Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, horizonY + 2f)
                                quadraticTo(w * 0.18f, horizonY - 16f, w * 0.38f, horizonY - 2f)
                                quadraticTo(w * 0.60f, horizonY + 10f, w * 0.80f, horizonY - 12f)
                                quadraticTo(w * 0.92f, horizonY - 20f, w, horizonY - 4f)
                                lineTo(w, h)
                                close()
                            }
                            drawPath(
                                path = distantRidgePath,
                                color = Color(0xFF0A192F).copy(alpha = if (sleepModeActive) 0.65f else 0.42f)
                            )

                            val foregroundHillPath = Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, horizonY + 12f)
                                quadraticTo(w * 0.25f, horizonY - 6f, w * 0.52f, horizonY + 6f)
                                quadraticTo(w * 0.78f, horizonY + 16f, w, horizonY + 2f)
                                lineTo(w, h)
                                close()
                            }
                            drawPath(
                                path = foregroundHillPath,
                                color = Color(0xFF040D1A).copy(alpha = if (sleepModeActive) 0.82f else 0.62f)
                            )

                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (sleepModeActive) 0.12f else 0.40f),
                                        Color.White.copy(alpha = if (sleepModeActive) 0.12f else 0.40f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(padX * 0.2f, horizonY),
                                end = Offset(w - padX * 0.2f, horizonY),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )

                            val arcSteps = 56
                            val fullArcPath = Path().apply {
                                for (step in 0..arcSteps) {
                                    val p = step.toFloat() / arcSteps.toFloat()
                                    val ang = PI * (1.0 - p)
                                    val px = cx + rx * cos(ang).toFloat()
                                    val py = horizonY - ry * sin(ang).toFloat()
                                    if (step == 0) moveTo(px, py) else lineTo(px, py)
                                }
                            }
                            drawPath(
                                path = fullArcPath,
                                color = Color.White.copy(alpha = if (sleepModeActive) 0.09f else 0.24f),
                                style = Stroke(
                                    width = 1.6.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
                                )
                            )

                            val solarGold = if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFBBF24)
                            if (solarState.sunProgress > 0f) {
                                val traversedSteps = (solarState.sunProgress * arcSteps).roundToInt().coerceAtLeast(1)
                                val traversedPath = Path().apply {
                                    for (step in 0..traversedSteps) {
                                        val p = (step.toFloat() / arcSteps.toFloat()).coerceAtMost(solarState.sunProgress)
                                        val ang = PI * (1.0 - p)
                                        val px = cx + rx * cos(ang).toFloat()
                                        val py = horizonY - ry * sin(ang).toFloat()
                                        if (step == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                }
                                drawPath(
                                    path = traversedPath,
                                    color = (if (sleepModeActive) Color(0xFF78350F) else Color(0xFFFDE047)).copy(alpha = 0.26f * sleepScale),
                                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                                )
                                drawPath(
                                    path = traversedPath,
                                    brush = Brush.horizontalGradient(
                                        colors = if (sleepModeActive) {
                                            listOf(Color(0xFF7C2D12), Color(0xFF9A5B13))
                                        } else {
                                            listOf(Color(0xFFFB923C), Color(0xFFFDE047))
                                        }
                                    ),
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }

                            if (solarState.phase == DaylightPhase.DAYTIME) {
                                drawLine(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            solarGold.copy(alpha = 0.34f * sleepScale),
                                            solarGold.copy(alpha = 0.04f * sleepScale)
                                        ),
                                        startY = sunY,
                                        endY = horizonY
                                    ),
                                    start = Offset(sunX, sunY),
                                    end = Offset(sunX, horizonY),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
                                )
                            }
                            drawCircle(
                                color = solarGold.copy(alpha = if (sleepModeActive) 0.45f else 0.85f),
                                radius = 3.6.dp.toPx(),
                                center = Offset(sunX, horizonY)
                            )

                            val sunriseDotColor = if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFDE047)
                            val sunsetDotColor = if (sleepModeActive) Color(0xFF9A3412) else Color(0xFFFB923C)
                            drawCircle(
                                color = sunriseDotColor.copy(alpha = 0.25f * sleepScale),
                                radius = 8.dp.toPx(),
                                center = Offset(cx - rx, horizonY)
                            )
                            drawCircle(
                                color = sunriseDotColor,
                                radius = 3.8.dp.toPx(),
                                center = Offset(cx - rx, horizonY)
                            )
                            drawCircle(
                                color = sunsetDotColor.copy(alpha = 0.25f * sleepScale),
                                radius = 8.dp.toPx(),
                                center = Offset(cx + rx, horizonY)
                            )
                            drawCircle(
                                color = sunsetDotColor,
                                radius = 3.8.dp.toPx(),
                                center = Offset(cx + rx, horizonY)
                            )

                            val sunRadius = if (ultraTight) 15.dp.toPx() else 21.dp.toPx()
                            val isDay = solarState.phase == DaylightPhase.DAYTIME
                            val coronaAlpha = (if (isDay) 0.56f else 0.30f) * sleepScale

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        (if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFDE68A)).copy(alpha = coronaAlpha * 0.52f),
                                        (if (sleepModeActive) Color(0xFF7C2D12) else Color(0xFFF97316)).copy(alpha = coronaAlpha * 0.22f),
                                        Color.Transparent
                                    ),
                                    center = Offset(sunX, sunY),
                                    radius = sunRadius * 4.4f * breathScale
                                ),
                                radius = sunRadius * 4.4f * breathScale,
                                center = Offset(sunX, sunY)
                            )

                            if (!sleepModeActive) {
                                val beamCount = 6
                                val beamLen = sunRadius * (if (isDay) 3.4f else 2.2f) * breathScale
                                val beamHalfSpreadRad = Math.toRadians(13.0)
                                for (b in 0 until beamCount) {
                                    val centerDeg = (b * (360.0 / beamCount)) + beamRot
                                    val centerRad = Math.toRadians(centerDeg)
                                    val a1 = centerRad - beamHalfSpreadRad
                                    val a2 = centerRad + beamHalfSpreadRad
                                    val beamPath = Path().apply {
                                        moveTo(sunX, sunY)
                                        lineTo(
                                            sunX + beamLen * cos(a1).toFloat(),
                                            sunY + beamLen * sin(a1).toFloat()
                                        )
                                        lineTo(
                                            sunX + beamLen * cos(a2).toFloat(),
                                            sunY + beamLen * sin(a2).toFloat()
                                        )
                                        close()
                                    }
                                    drawPath(
                                        path = beamPath,
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                Color(0xFFFEF9C3).copy(alpha = if (isDay) 0.16f else 0.08f),
                                                Color(0xFFFDE047).copy(alpha = if (isDay) 0.06f else 0.02f),
                                                Color.Transparent
                                            ),
                                            center = Offset(sunX, sunY),
                                            radius = beamLen
                                        )
                                    )
                                }
                            }

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        (if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFFFBEB)).copy(alpha = (if (isDay) 0.85f else 0.48f) * sleepScale),
                                        (if (sleepModeActive) Color(0xFF78350F) else Color(0xFFFACC15)).copy(alpha = (if (isDay) 0.42f else 0.20f) * sleepScale),
                                        Color.Transparent
                                    ),
                                    center = Offset(sunX, sunY),
                                    radius = sunRadius * 2.15f * breathScale
                                ),
                                radius = sunRadius * 2.15f * breathScale,
                                center = Offset(sunX, sunY)
                            )

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = when {
                                        sleepModeActive -> listOf(
                                            Color(0xFFB45309),
                                            Color(0xFF92400E),
                                            Color(0xFF451A03)
                                        )
                                        isDay -> listOf(
                                            Color(0xFFFFFFFF),
                                            Color(0xFFFEF9C3),
                                            Color(0xFFFDE047),
                                            Color(0xFFF59E0B)
                                        )
                                        else -> listOf(
                                            Color(0xFFFEF3C7),
                                            Color(0xFFFDBA74),
                                            Color(0xFFEA580C)
                                        )
                                    },
                                    center = Offset(sunX - sunRadius * 0.20f, sunY - sunRadius * 0.20f),
                                    radius = sunRadius * 1.25f
                                ),
                                radius = sunRadius,
                                center = Offset(sunX, sunY)
                            )

                            drawCircle(
                                color = (if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFFFBEB)).copy(alpha = if (sleepModeActive) 0.32f else if (isDay) 0.65f else 0.35f),
                                radius = sunRadius,
                                center = Offset(sunX, sunY),
                                style = Stroke(width = 1.4.dp.toPx())
                            )

                            if (isDay && !sleepModeActive) {
                                val vx = cx - sunX
                                val vy = horizonY * 0.65f - sunY
                                drawCircle(
                                    color = Color(0xFFFEF08A).copy(alpha = 0.14f),
                                    radius = sunRadius * 0.42f,
                                    center = Offset(sunX + vx * 0.28f, sunY + vy * 0.28f)
                                )
                                drawCircle(
                                    color = Color(0xFF38BDF8).copy(alpha = 0.10f),
                                    radius = sunRadius * 0.24f,
                                    center = Offset(sunX + vx * 0.46f, sunY + vy * 0.46f)
                                )
                            }
                        }

                        // Horizon labels
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Nascer · ${solarState.sunriseHm}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFDE68A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!narrowWidth) {
                                Text(
                                    text = solarState.dayLengthLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = if (sleepModeActive) Color(0xFF64748B) else Color.White.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }
                            Text(
                                text = "Pôr · ${solarState.sunsetHm}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = if (sleepModeActive) Color(0xFF9A3412) else Color(0xFFFDBA74),
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                    }

                    // 3. Bottom Strip: Responsive 3-card row on wide screens, 2 + 1 stack on narrow portrait screens
                    val sunriseAccent = if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFDE047)
                    val sunsetAccent = if (sleepModeActive) Color(0xFF9A3412) else Color(0xFFFB923C)
                    if (narrowWidth) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SolarMetricPill(
                                    title = "Nascer do Sol",
                                    value = solarState.sunriseHm,
                                    subtitle = solarState.sunriseStatusLabel,
                                    accentColor = sunriseAccent,
                                    compact = ultraTight,
                                    sleepModeActive = sleepModeActive,
                                    modifier = Modifier.weight(1f).testTag("solar_sunrise_card")
                                )
                                SolarMetricPill(
                                    title = "Pôr do Sol",
                                    value = solarState.sunsetHm,
                                    subtitle = solarState.sunsetStatusLabel,
                                    accentColor = sunsetAccent,
                                    compact = ultraTight,
                                    sleepModeActive = sleepModeActive,
                                    modifier = Modifier.weight(1f).testTag("solar_countdown_card")
                                )
                            }
                            MoonPhaseCard(
                                moonInfo = solarState.moonInfo,
                                compact = ultraTight,
                                sleepModeActive = sleepModeActive,
                                modifier = Modifier.fillMaxWidth().testTag("moon_phase_card")
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (tightLayout) 6.dp else 10.dp)
                        ) {
                            SolarMetricPill(
                                title = "Nascer do Sol",
                                value = solarState.sunriseHm,
                                subtitle = solarState.sunriseStatusLabel,
                                accentColor = sunriseAccent,
                                compact = ultraTight,
                                sleepModeActive = sleepModeActive,
                                modifier = Modifier.weight(0.95f).testTag("solar_sunrise_card")
                            )

                            SolarMetricPill(
                                title = "Pôr do Sol",
                                value = solarState.sunsetHm,
                                subtitle = solarState.sunsetStatusLabel,
                                accentColor = sunsetAccent,
                                compact = ultraTight,
                                sleepModeActive = sleepModeActive,
                                modifier = Modifier.weight(1.05f).testTag("solar_countdown_card")
                            )

                            MoonPhaseCard(
                                moonInfo = solarState.moonInfo,
                                compact = ultraTight,
                                sleepModeActive = sleepModeActive,
                                modifier = Modifier.weight(1.25f).testTag("moon_phase_card")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SolarLiveClockColumn(
    fallbackTimeHms: String,
    fallbackPeriodLabel: String,
    fullDate: String,
    use24HourFormat: Boolean,
    nowSecondsOfDayOverride: Int?,
    nowMillisOverride: Long?,
    compact: Boolean,
    sleepModeActive: Boolean
) {
    var tickNowMillis by remember(nowMillisOverride) {
        mutableLongStateOf(nowMillisOverride ?: System.currentTimeMillis())
    }
    LaunchedEffect(nowSecondsOfDayOverride, nowMillisOverride) {
        if (nowSecondsOfDayOverride == null && nowMillisOverride == null) {
            while (true) {
                tickNowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    val liveTimeHms: String
    val periodLabel: String
    if (nowSecondsOfDayOverride != null || nowMillisOverride != null) {
        liveTimeHms = fallbackTimeHms
        periodLabel = fallbackPeriodLabel
    } else {
        val cal = Calendar.getInstance().apply { timeInMillis = tickNowMillis }
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        val hm = DateTimeUtils.formatHourMinute(h24, m, use24HourFormat)
        liveTimeHms = "$hm:${String.format(Locale.US, "%02d", s)}"
        periodLabel = if (use24HourFormat) "" else DateTimeUtils.formatPeriodPtBr(h24)
    }

    Column(horizontalAlignment = Alignment.End) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = liveTimeHms,
                style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall).copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (sleepModeActive) Color(0xFF94A3B8) else Color.White,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("solar_live_clock")
            )
        }
        if (periodLabel.isNotBlank()) {
            Text(
                text = periodLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (sleepModeActive) Color(0xFF9A5B13) else Color(0xFFFDE68A),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("solar_live_period")
            )
        }
        Text(
            text = fullDate,
            style = MaterialTheme.typography.labelSmall,
            color = if (sleepModeActive) Color(0xFF64748B) else Color.White.copy(alpha = 0.76f),
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MoonPhaseCard(
    moonInfo: MoonPhaseInfo,
    compact: Boolean,
    sleepModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    val hideBackdrop = LocalHideContentBackdrop.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            hideBackdrop -> Color.Transparent
            sleepModeActive -> Color(0xFF03060E).copy(alpha = 0.60f)
            else -> Color(0xFF07101F).copy(alpha = 0.66f)
        },
        border = if (hideBackdrop) null else BorderStroke(
            1.dp,
            LocalSmartDeckColors.current.glassBorder.copy(alpha = if (sleepModeActive) 0.30f else 0.65f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 6.dp else 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            MoonPhaseIcon(
                ageRatio = moonInfo.ageRatio,
                size = if (compact) 28.dp else 36.dp,
                sleepModeActive = sleepModeActive
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "Lua do Dia · Dia ${moonInfo.cycleDay} do ciclo",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (sleepModeActive) Color(0xFF475569) else Color(0xFF93C5FD),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = moonInfo.phaseName,
                    style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (sleepModeActive) Color(0xFF94A3B8) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!compact) {
                    Text(
                        text = "${moonInfo.illuminationPercent}% iluminada · ${moonInfo.nextMilestoneLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (sleepModeActive) Color(0xFF64748B) else Color.White.copy(alpha = 0.76f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MoonPhaseIcon(
    ageRatio: Float,
    size: Dp,
    sleepModeActive: Boolean
) {
    Canvas(modifier = Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(
            color = if (sleepModeActive) Color(0xFF0F172A) else Color(0xFF1E293B),
            radius = r,
            center = center
        )

        val litColor = if (sleepModeActive) Color(0xFF64748B) else Color(0xFFF8FAFC)
        val angle = ageRatio * 2.0 * PI
        val k = cos(angle).toFloat()
        val waxing = ageRatio < 0.5f

        val litPath = Path().apply {
            val oval = Rect(center.x - r, center.y - r, center.x + r, center.y + r)
            if (waxing) {
                arcTo(oval, -90f, 180f, false)
                val rxTerm = (r * abs(k)).coerceAtLeast(0.5f)
                val termOval = Rect(center.x - rxTerm, center.y - r, center.x + rxTerm, center.y + r)
                val sweepBack = if (k > 0f) -180f else 180f
                arcTo(termOval, 90f, sweepBack, false)
            } else {
                arcTo(oval, 90f, 180f, false)
                val rxTerm = (r * abs(k)).coerceAtLeast(0.5f)
                val termOval = Rect(center.x - rxTerm, center.y - r, center.x + rxTerm, center.y + r)
                val sweepBack = if (k < 0f) 180f else -180f
                arcTo(termOval, -90f, sweepBack, false)
            }
            close()
        }

        drawPath(path = litPath, color = litColor)
        drawCircle(
            color = (if (sleepModeActive) Color(0xFF475569) else Color(0xFF93C5FD)).copy(alpha = if (sleepModeActive) 0.32f else 0.55f),
            radius = r,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

@Composable
private fun SolarMetricPill(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    compact: Boolean,
    sleepModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    val hideBackdrop = LocalHideContentBackdrop.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = when {
            hideBackdrop -> Color.Transparent
            sleepModeActive -> Color(0xFF03060E).copy(alpha = 0.60f)
            else -> Color(0xFF07101F).copy(alpha = 0.66f)
        },
        border = if (hideBackdrop) null else BorderStroke(
            1.dp,
            LocalSmartDeckColors.current.glassBorder.copy(alpha = if (sleepModeActive) 0.30f else 0.65f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = if (compact) 6.dp else 9.dp
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(
                    imageVector = Icons.Rounded.WbTwilight,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = (if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (sleepModeActive) Color(0xFF94A3B8) else Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (sleepModeActive) Color(0xFF64748B) else Color.White.copy(alpha = 0.76f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun buildSolarDaySkyBrush(
    phase: DaylightPhase,
    progress: Float,
    sleepModeActive: Boolean
): Brush {
    if (sleepModeActive) {
        return Brush.verticalGradient(listOf(Color(0xFF03050B), Color(0xFF080D1A)))
    }
    return when (phase) {
        DaylightPhase.BEFORE_SUNRISE -> Brush.verticalGradient(
            listOf(Color(0xFF0B1533), Color(0xFF1E293B), Color(0xFF582F58))
        )
        DaylightPhase.AFTER_SUNSET -> Brush.verticalGradient(
            listOf(Color(0xFF091026), Color(0xFF28193D), Color(0xFF7C2D12).copy(alpha = 0.82f))
        )
        DaylightPhase.DAYTIME -> when {
            progress < 0.16f -> {
                val t = progress / 0.16f
                Brush.verticalGradient(
                    listOf(
                        lerp(Color(0xFF1E2B58), Color(0xFF0C4A6E), t),
                        lerp(Color(0xFF7C3AED), Color(0xFF0284C7), t),
                        lerp(Color(0xFFFB923C), Color(0xFF38BDF8), t * 0.65f)
                    )
                )
            }
            progress > 0.78f -> {
                val t = ((progress - 0.78f) / 0.22f).coerceIn(0f, 1f)
                Brush.verticalGradient(
                    listOf(
                        lerp(Color(0xFF0C4A6E), Color(0xFF1E1B4B), t),
                        lerp(Color(0xFF0284C7), Color(0xFF9D174D), t),
                        lerp(Color(0xFFFBBF24), Color(0xFFEA580C), t)
                    )
                )
            }
            else -> Brush.verticalGradient(
                listOf(
                    Color(0xFF073B6F),
                    Color(0xFF0284C7),
                    Color(0xFF38BDF8).copy(alpha = 0.88f)
                )
            )
        }
    }
}
