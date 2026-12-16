package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class AmbientSkyCondition {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    OVERCAST,
    RAIN,
    STORM
}

private fun classifyWeatherCondition(weatherCode: Int, isDay: Boolean): AmbientSkyCondition {
    return when (weatherCode) {
        95, 96, 99 -> AmbientSkyCondition.STORM
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> AmbientSkyCondition.RAIN
        3, 45, 48 -> AmbientSkyCondition.OVERCAST
        2 -> AmbientSkyCondition.PARTLY_CLOUDY
        else -> if (isDay) AmbientSkyCondition.CLEAR_DAY else AmbientSkyCondition.CLEAR_NIGHT
    }
}

/**
 * Subtle, gradual adaptive sky background for "Clima Vivo (Dinâmico)" appearance mode.
 * Transitions smoothly over 2.4 seconds whenever sun/rain/night/overcast/storm shifts.
 */
@Composable
fun ClimaVivoSkyBackground(
    weatherCode: Int,
    isDay: Boolean,
    sleepModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (sleepModeActive) {
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }
    val condition = remember(weatherCode, isDay) { classifyWeatherCondition(weatherCode, isDay) }
    val (targetTop, targetMid, targetBot) = remember(condition, isDay) {
        when (condition) {
            AmbientSkyCondition.CLEAR_DAY -> Triple(
                Color(0xFF0B3B6E),
                Color(0xFF0E64A8),
                Color(0xFF1E3A5F)
            )
            AmbientSkyCondition.CLEAR_NIGHT -> Triple(
                Color(0xFF030712),
                Color(0xFF0B1328),
                Color(0xFF131D36)
            )
            AmbientSkyCondition.PARTLY_CLOUDY -> if (isDay) {
                Triple(Color(0xFF143558), Color(0xFF28557F), Color(0xFF1B2B44))
            } else {
                Triple(Color(0xFF090F1E), Color(0xFF152238), Color(0xFF0F172A))
            }
            AmbientSkyCondition.OVERCAST -> Triple(
                Color(0xFF1E293B),
                Color(0xFF334155),
                Color(0xFF0F172A)
            )
            AmbientSkyCondition.RAIN -> Triple(
                Color(0xFF0D1E33),
                Color(0xFF1A3452),
                Color(0xFF091321)
            )
            AmbientSkyCondition.STORM -> Triple(
                Color(0xFF080D1B),
                Color(0xFF181C32),
                Color(0xFF050811)
            )
        }
    }

    val top by animateColorAsState(targetTop, tween(2400), label = "sky_top")
    val mid by animateColorAsState(targetMid, tween(2400), label = "sky_mid")
    val bot by animateColorAsState(targetBot, tween(2400), label = "sky_bot")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(top, mid, bot)))
            .testTag("clima_vivo_sky_bg")
    )
}

/**
 * Lightweight 60fps ambient atmospheric overlay across slides:
 * - Clear day: golden rotating sun glow & rays
 * - Clear night: calm moon halo & softly twinkling stars
 * - Cloudy / Overcast: drifting translucent layered clouds
 * - Rain / Showers: clouds + falling diagonal rain droplets & subtle splashes
 * - Thunderstorm: dark storm clouds + brisk rain + periodic lightning flash pulse
 * Drawn strictly behind slide typography/charts with zero text obstruction.
 */
@Composable
fun WeatherAmbientOverlay(
    weatherCode: Int,
    isDay: Boolean,
    animated: Boolean,
    sleepModeActive: Boolean,
    emphasisMultiplier: Float = 1f,
    modifier: Modifier = Modifier
) {
    if (!animated || sleepModeActive) return

    val condition = remember(weatherCode, isDay) { classifyWeatherCondition(weatherCode, isDay) }
    val alphaScale = emphasisMultiplier.coerceIn(0.45f, 1.35f)

    val transition = rememberInfiniteTransition(label = "weather_ambient_loop")
    val linearCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_cycle"
    )
    val rainCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_cycle"
    )
    val pulseCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_cycle"
    )

    val starCoords = remember {
        listOf(
            0.09f to 0.14f, 0.19f to 0.28f, 0.27f to 0.11f, 0.39f to 0.21f,
            0.48f to 0.09f, 0.59f to 0.24f, 0.68f to 0.13f, 0.77f to 0.31f,
            0.86f to 0.16f, 0.92f to 0.26f, 0.14f to 0.42f, 0.83f to 0.44f
        )
    }

    val rainSeeds = remember {
        (0 until 24).map { idx ->
            Triple(
                ((idx * 37 + 11) % 100) / 100f,
                ((idx * 53 + 17) % 100) / 100f,
                0.75f + (idx % 4) * 0.14f
            )
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("weather_ambient_overlay_${condition.name.lowercase()}")
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (condition) {
            AmbientSkyCondition.CLEAR_DAY -> {
                val sunCenter = Offset(w * 0.85f, h * 0.16f)
                val sunR = size.minDimension * 0.12f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE68A).copy(alpha = (0.28f * alphaScale).coerceAtMost(0.42f)),
                            Color(0xFFF59E0B).copy(alpha = (0.10f * alphaScale).coerceAtMost(0.20f)),
                            Color.Transparent
                        ),
                        center = sunCenter,
                        radius = sunR * 3.8f
                    ),
                    radius = sunR * 3.8f,
                    center = sunCenter
                )
                val rayRot = linearCycle * 360f
                for (i in 0 until 8) {
                    val ang = Math.toRadians((i * 45.0) + rayRot)
                    val rStart = sunR * 1.1f
                    val rEnd = sunR * (if (i % 2 == 0) 2.3f else 1.8f)
                    drawLine(
                        color = Color(0xFFFEF08A).copy(alpha = (0.16f * alphaScale).coerceAtMost(0.28f)),
                        start = Offset(
                            sunCenter.x + rStart * cos(ang).toFloat(),
                            sunCenter.y + rStart * sin(ang).toFloat()
                        ),
                        end = Offset(
                            sunCenter.x + rEnd * cos(ang).toFloat(),
                            sunCenter.y + rEnd * sin(ang).toFloat()
                        ),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            AmbientSkyCondition.CLEAR_NIGHT -> {
                val moonCenter = Offset(w * 0.86f, h * 0.17f)
                val moonR = size.minDimension * 0.08f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFBAE6FD).copy(alpha = (0.20f * alphaScale).coerceAtMost(0.32f)),
                            Color.Transparent
                        ),
                        center = moonCenter,
                        radius = moonR * 3.2f
                    ),
                    radius = moonR * 3.2f,
                    center = moonCenter
                )
                drawCircle(
                    color = Color(0xFFE0F2FE).copy(alpha = (0.26f * alphaScale).coerceAtMost(0.42f)),
                    radius = moonR,
                    center = moonCenter
                )
                starCoords.forEachIndexed { idx, (sx, sy) ->
                    val tw = 0.35f + 0.65f * ((sin(pulseCycle * 2f * PI.toFloat() + idx * 1.3f) + 1f) / 2f)
                    drawCircle(
                        color = Color(0xFFE0F2FE).copy(alpha = (0.45f * tw * alphaScale).coerceIn(0.08f, 0.72f)),
                        radius = if (idx % 3 == 0) 2.0.dp.toPx() else 1.3.dp.toPx(),
                        center = Offset(w * sx, h * sy)
                    )
                }
            }

            AmbientSkyCondition.PARTLY_CLOUDY -> {
                if (isDay) {
                    val orb = Offset(w * 0.82f, h * 0.18f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFDE68A).copy(alpha = (0.22f * alphaScale).coerceAtMost(0.35f)),
                                Color.Transparent
                            ),
                            center = orb,
                            radius = size.minDimension * 0.32f
                        ),
                        radius = size.minDimension * 0.32f,
                        center = orb
                    )
                }
                drawDriftingClouds(
                    progress = linearCycle,
                    cloudColor = Color(0xFFCBD5E1).copy(alpha = (0.14f * alphaScale).coerceAtMost(0.24f)),
                    count = 3
                )
            }

            AmbientSkyCondition.OVERCAST -> {
                drawDriftingClouds(
                    progress = linearCycle,
                    cloudColor = Color(0xFF94A3B8).copy(alpha = (0.20f * alphaScale).coerceAtMost(0.30f)),
                    count = 4
                )
            }

            AmbientSkyCondition.RAIN -> {
                drawDriftingClouds(
                    progress = linearCycle,
                    cloudColor = Color(0xFF64748B).copy(alpha = (0.24f * alphaScale).coerceAtMost(0.34f)),
                    count = 4
                )
                drawRainStreaks(
                    rainCycle = rainCycle,
                    seeds = rainSeeds,
                    dropColor = Color(0xFF7DD3FC).copy(alpha = (0.34f * alphaScale).coerceAtMost(0.55f)),
                    stormy = false
                )
            }

            AmbientSkyCondition.STORM -> {
                drawDriftingClouds(
                    progress = linearCycle,
                    cloudColor = Color(0xFF475569).copy(alpha = (0.28f * alphaScale).coerceAtMost(0.38f)),
                    count = 4
                )
                drawRainStreaks(
                    rainCycle = rainCycle,
                    seeds = rainSeeds,
                    dropColor = Color(0xFFBAE6FD).copy(alpha = (0.40f * alphaScale).coerceAtMost(0.62f)),
                    stormy = true
                )
                // Periodic realistic double-flicker lightning flash & bolt (around pulseCycle 0.82..0.90)
                val flashIntensity = when {
                    pulseCycle in 0.81f..0.84f -> 1f - ((pulseCycle - 0.81f) / 0.03f)
                    pulseCycle in 0.86f..0.885f -> 0.72f * (1f - ((pulseCycle - 0.86f) / 0.025f))
                    else -> 0f
                }.coerceIn(0f, 1f)

                if (flashIntensity > 0.01f) {
                    drawRect(
                        color = Color(0xFFE0F2FE).copy(alpha = (0.22f * flashIntensity * alphaScale).coerceAtMost(0.30f))
                    )
                    val bx = w * 0.74f
                    val boltPath = Path().apply {
                        moveTo(bx, h * 0.06f)
                        lineTo(bx - 18.dp.toPx(), h * 0.24f)
                        lineTo(bx + 6.dp.toPx(), h * 0.26f)
                        lineTo(bx - 24.dp.toPx(), h * 0.46f)
                    }
                    drawPath(
                        path = boltPath,
                        color = Color(0xFFFDE047).copy(alpha = (0.70f * flashIntensity).coerceIn(0f, 0.85f)),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawDriftingClouds(
    progress: Float,
    cloudColor: Color,
    count: Int
) {
    val w = size.width
    val h = size.height
    for (i in 0 until count) {
        val baseY = h * (0.10f + i * 0.14f)
        val cloudW = w * (0.26f + (i % 2) * 0.08f)
        val cloudH = cloudW * 0.28f
        val xRatio = ((progress * (1.0f + i * 0.15f) + i * 0.29f) % 1.35f) - 0.25f
        val cx = w * xRatio
        drawOval(
            color = cloudColor,
            topLeft = Offset(cx, baseY),
            size = Size(cloudW, cloudH)
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.62f,
            center = Offset(cx + cloudW * 0.34f, baseY + cloudH * 0.18f)
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.50f,
            center = Offset(cx + cloudW * 0.64f, baseY + cloudH * 0.26f)
        )
    }
}

private fun DrawScope.drawRainStreaks(
    rainCycle: Float,
    seeds: List<Triple<Float, Float, Float>>,
    dropColor: Color,
    stormy: Boolean
) {
    val w = size.width
    val h = size.height
    val slantX = if (stormy) -18.dp.toPx() else -10.dp.toPx()
    val streakLen = if (stormy) 26.dp.toPx() else 18.dp.toPx()
    val strokeW = if (stormy) 2.0.dp.toPx() else 1.5.dp.toPx()

    seeds.forEach { (sx, sy, speed) ->
        val yProgress = (sy + rainCycle * speed) % 1.0f
        val startX = sx * w - yProgress * 32.dp.toPx()
        val wrappedX = ((startX % w) + w) % w
        val startY = yProgress * (h + streakLen) - streakLen
        drawLine(
            color = dropColor,
            start = Offset(wrappedX, startY),
            end = Offset(wrappedX + slantX, startY + streakLen),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}
