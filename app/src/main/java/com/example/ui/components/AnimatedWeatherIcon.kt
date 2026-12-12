package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.remote.weather.WeatherConditionType
import com.example.data.remote.weather.WeatherMapper
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedWeatherIcon(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animated: Boolean = true
) {
    val condition = WeatherMapper.conditionType(weatherCode, isDay)
    val transition = rememberInfiniteTransition(label = "weather_anim")

    val sunRotationAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_rot"
    )

    val cloudDriftAnim by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_drift"
    )

    val rainProgressAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_drop"
    )

    val flashAlphaAnim by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "storm_flash"
    )

    val sunRotation = if (animated) sunRotationAnim else 18f
    val cloudDrift = if (animated) cloudDriftAnim else 0f
    val rainProgress = if (animated) rainProgressAnim else 0.35f
    val flashAlpha = if (animated) flashAlphaAnim else 0.9f

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val driftPx = cloudDrift * (w * 0.048f)

        when (condition) {
            WeatherConditionType.CLEAR_DAY -> {
                drawSun(center = Offset(w * 0.5f, h * 0.5f), radius = w * 0.24f, rotationDeg = sunRotation)
            }
            WeatherConditionType.CLEAR_NIGHT -> {
                drawMoonAndStars(w, h, flashAlpha)
            }
            WeatherConditionType.PARTLY_CLOUDY -> {
                if (isDay) {
                    drawSun(center = Offset(w * 0.64f, h * 0.34f), radius = w * 0.165f, rotationDeg = sunRotation)
                } else {
                    drawMoonAndStars(w * 0.85f, h * 0.7f, flashAlpha)
                }
                drawCloud(
                    origin = Offset(w * 0.16f + driftPx, h * 0.40f),
                    width = w * 0.68f,
                    color = Color(0xFFF1F5F9)
                )
            }
            WeatherConditionType.CLOUDY -> {
                drawCloud(
                    origin = Offset(w * 0.24f - driftPx, h * 0.28f),
                    width = w * 0.58f,
                    color = Color(0xFF94A3B8)
                )
                drawCloud(
                    origin = Offset(w * 0.12f + driftPx, h * 0.42f),
                    width = w * 0.72f,
                    color = Color(0xFFE2E8F0)
                )
            }
            WeatherConditionType.FOG -> {
                drawCloud(
                    origin = Offset(w * 0.18f + driftPx, h * 0.24f),
                    width = w * 0.64f,
                    color = Color(0xFFCBD5E1)
                )
                val fogColor = Color(0xFF94A3B8)
                for (i in 0..2) {
                    val y = h * (0.62f + i * 0.11f)
                    val shift = if (i % 2 == 0) driftPx else -driftPx
                    drawLine(
                        color = fogColor.copy(alpha = 0.85f),
                        start = Offset(w * 0.16f + shift, y),
                        end = Offset(w * 0.84f + shift, y),
                        strokeWidth = h * 0.06f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherConditionType.DRIZZLE, WeatherConditionType.RAIN, WeatherConditionType.HEAVY_RAIN -> {
                drawCloud(
                    origin = Offset(w * 0.14f + driftPx, h * 0.20f),
                    width = w * 0.72f,
                    color = Color(0xFF94A3B8)
                )
                val dropCount = if (condition == WeatherConditionType.HEAVY_RAIN) 5 else 3
                val dropColor = Color(0xFF38BDF8)
                for (i in 0 until dropCount) {
                    val x = w * (0.26f + i * (0.48f / (dropCount - 1).coerceAtLeast(1)))
                    val yOffset = ((rainProgress + i * 0.27f) % 1f) * (h * 0.28f)
                    val startY = h * 0.56f + yOffset
                    drawLine(
                        color = dropColor,
                        start = Offset(x, startY),
                        end = Offset(x - w * 0.045f, startY + h * 0.12f),
                        strokeWidth = w * 0.052f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherConditionType.STORM -> {
                drawCloud(
                    origin = Offset(w * 0.14f + driftPx, h * 0.20f),
                    width = w * 0.72f,
                    color = Color(0xFF64748B)
                )
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.50f)
                    lineTo(w * 0.42f, h * 0.68f)
                    lineTo(w * 0.52f, h * 0.68f)
                    lineTo(w * 0.44f, h * 0.88f)
                    lineTo(w * 0.64f, h * 0.63f)
                    lineTo(w * 0.53f, h * 0.63f)
                    close()
                }
                drawPath(
                    path = bolt,
                    color = Color(0xFFFBBF24).copy(alpha = flashAlpha)
                )
            }
            WeatherConditionType.SNOW -> {
                drawCloud(
                    origin = Offset(w * 0.14f + driftPx, h * 0.22f),
                    width = w * 0.72f,
                    color = Color(0xFFE2E8F0)
                )
                for (i in 0..3) {
                    val x = w * (0.26f + i * 0.16f)
                    val y = h * 0.60f + ((rainProgress + i * 0.25f) % 1f) * (h * 0.26f)
                    drawCircle(
                        color = Color(0xFFE0F2FE),
                        radius = w * 0.048f,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

/**
 * Rich Google Weather atmospheric stage backdrop with multi-layer sky gradient,
 * volumetric glow, rain streaks + ripples, storm flashes, fog ribbons, or twinkling stars.
 */
@Composable
fun AnimatedWeatherGraphicStage(
    weatherCode: Int,
    isDay: Boolean,
    animated: Boolean,
    rainSoonHint: Boolean = false,
    sleepModeActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val condition = WeatherMapper.conditionType(weatherCode, isDay)
    val transition = rememberInfiniteTransition(label = "weather_stage")

    val particleFallAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stage_fall"
    )
    val driftAnim by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stage_drift"
    )
    val pulseAnim by transition.animateFloat(
        initialValue = 0.68f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stage_pulse"
    )

    val particleFall = if (animated) particleFallAnim else 0.35f
    val drift = if (animated) driftAnim else 0f
    val pulse = if (animated) pulseAnim else 0.85f
    val alphaScale = if (sleepModeActive) 0.22f else 0.90f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val shift = drift * (w * 0.045f)

        // Google-Weather inspired atmospheric backdrop gradient
        val skyTop: Color
        val skyBottom: Color
        when {
            sleepModeActive -> {
                skyTop = Color(0xFF050608)
                skyBottom = Color.Transparent
            }
            condition == WeatherConditionType.STORM -> {
                skyTop = Color(0xFF1E1B4B).copy(alpha = 0.42f * alphaScale)
                skyBottom = Color(0xFF0F172A).copy(alpha = 0.22f * alphaScale)
            }
            condition in listOf(WeatherConditionType.RAIN, WeatherConditionType.HEAVY_RAIN, WeatherConditionType.DRIZZLE) -> {
                skyTop = Color(0xFF0C4A6E).copy(alpha = 0.34f * alphaScale)
                skyBottom = Color(0xFF1E293B).copy(alpha = 0.16f * alphaScale)
            }
            condition == WeatherConditionType.CLEAR_DAY -> {
                skyTop = Color(0xFF0284C7).copy(alpha = 0.26f * alphaScale)
                skyBottom = Color(0xFFF59E0B).copy(alpha = 0.10f * alphaScale)
            }
            condition == WeatherConditionType.CLEAR_NIGHT -> {
                skyTop = Color(0xFF0F172A).copy(alpha = 0.48f * alphaScale)
                skyBottom = Color(0xFF312E81).copy(alpha = 0.20f * alphaScale)
            }
            else -> {
                skyTop = Color(0xFF334155).copy(alpha = 0.24f * alphaScale)
                skyBottom = Color(0xFF0F172A).copy(alpha = 0.10f * alphaScale)
            }
        }
        drawRect(brush = Brush.verticalGradient(listOf(skyTop, skyBottom, Color.Transparent)))

        if (!animated) return@Canvas

        when {
            condition == WeatherConditionType.STORM -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFACC15).copy(alpha = 0.16f * pulse * alphaScale), Color.Transparent),
                        center = Offset(w * 0.78f, h * 0.26f),
                        radius = w * 0.42f
                    ),
                    radius = w * 0.42f,
                    center = Offset(w * 0.78f, h * 0.26f)
                )
                for (i in 0..18) {
                    val x = ((i * 73) % 100) / 100f * w
                    val y = ((particleFall + i * 0.13f) % 1f) * h
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.36f * alphaScale),
                        start = Offset(x, y),
                        end = Offset(x - 12f, y + 32f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                }
                if (pulse > 0.88f) {
                    val bolt = Path().apply {
                        moveTo(w * 0.80f, h * 0.06f)
                        lineTo(w * 0.74f, h * 0.34f)
                        lineTo(w * 0.81f, h * 0.34f)
                        lineTo(w * 0.72f, h * 0.62f)
                        lineTo(w * 0.86f, h * 0.27f)
                        lineTo(w * 0.80f, h * 0.27f)
                        close()
                    }
                    drawPath(bolt, Color(0xFFFDE047).copy(alpha = 0.50f * alphaScale))
                }
            }

            condition in listOf(
                WeatherConditionType.RAIN,
                WeatherConditionType.HEAVY_RAIN,
                WeatherConditionType.DRIZZLE
            ) || rainSoonHint -> {
                val count = if (condition == WeatherConditionType.HEAVY_RAIN) 24 else 14
                for (i in 0 until count) {
                    val x = ((i * 61 + 17) % 100) / 100f * w
                    val y = ((particleFall + i * 0.19f) % 1f) * h
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.38f * alphaScale),
                        start = Offset(x, y),
                        end = Offset(x - 8f, y + 26f),
                        strokeWidth = 2.8f,
                        cap = StrokeCap.Round
                    )
                    if (y > h * 0.82f && i % 3 == 0) {
                        drawOval(
                            color = Color(0xFF38BDF8).copy(alpha = 0.22f * alphaScale),
                            topLeft = Offset(x - 16f, h * 0.90f),
                            size = Size(24f, 7f),
                            style = Stroke(width = 1.5f)
                        )
                    }
                }
            }

            condition == WeatherConditionType.FOG -> {
                for (i in 0..4) {
                    val y = h * (0.20f + i * 0.16f)
                    val dx = if (i % 2 == 0) shift * 1.5f else -shift * 1.5f
                    drawRoundRect(
                        color = Color(0xFF94A3B8).copy(alpha = 0.15f * alphaScale),
                        topLeft = Offset(w * 0.05f + dx, y),
                        size = Size(w * 0.90f, 18f),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }
            }

            condition == WeatherConditionType.CLEAR_DAY -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFDE047).copy(alpha = 0.30f * pulse * alphaScale),
                            Color(0xFFF59E0B).copy(alpha = 0.10f * alphaScale),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.86f, h * 0.18f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.86f, h * 0.18f)
                )
            }

            condition == WeatherConditionType.CLEAR_NIGHT -> {
                val stars = listOf(
                    0.12f to 0.18f, 0.26f to 0.12f, 0.42f to 0.22f,
                    0.68f to 0.14f, 0.85f to 0.26f, 0.90f to 0.12f,
                    0.18f to 0.72f, 0.78f to 0.76f, 0.55f to 0.10f
                )
                stars.forEachIndexed { idx, (sx, sy) ->
                    val tw = if (idx % 2 == 0) pulse else (1.45f - pulse * 0.6f)
                    drawCircle(
                        color = Color(0xFFFEF08A).copy(alpha = 0.54f * tw * alphaScale),
                        radius = 3.6f,
                        center = Offset(w * sx, h * sy)
                    )
                }
            }

            else -> {
                drawCloud(
                    origin = Offset(w * 0.64f + shift, h * 0.10f),
                    width = w * 0.28f,
                    color = Color(0xFFCBD5E1).copy(alpha = 0.18f * alphaScale)
                )
                drawCloud(
                    origin = Offset(w * 0.08f - shift, h * 0.64f),
                    width = w * 0.24f,
                    color = Color(0xFFCBD5E1).copy(alpha = 0.14f * alphaScale)
                )
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float, rotationDeg: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.40f), Color.Transparent),
            center = center,
            radius = radius * 1.9f
        ),
        radius = radius * 1.9f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
            center = center,
            radius = radius * 1.15f
        ),
        radius = radius,
        center = center
    )
    rotate(degrees = rotationDeg, pivot = center) {
        val rayInner = radius * 1.30f
        val rayOuter = radius * 1.65f
        for (i in 0 until 8) {
            val angleRad = Math.toRadians(i * 45.0)
            val start = Offset(
                center.x + (cos(angleRad) * rayInner).toFloat(),
                center.y + (sin(angleRad) * rayInner).toFloat()
            )
            val end = Offset(
                center.x + (cos(angleRad) * rayOuter).toFloat(),
                center.y + (sin(angleRad) * rayOuter).toFloat()
            )
            drawLine(
                color = Color(0xFFFBBF24),
                start = start,
                end = end,
                strokeWidth = radius * 0.20f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawMoonAndStars(w: Float, h: Float, starAlpha: Float) {
    val center = Offset(w * 0.50f, h * 0.52f)
    val radius = w * 0.26f
    drawCircle(
        color = Color(0xFFFDE68A),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xFF0E1626),
        radius = radius * 0.85f,
        center = Offset(center.x + radius * 0.42f, center.y - radius * 0.22f)
    )
    drawCircle(
        color = Color(0xFFFFEF9C).copy(alpha = starAlpha),
        radius = w * 0.038f,
        center = Offset(w * 0.78f, h * 0.26f)
    )
    drawCircle(
        color = Color(0xFFFFEF9C).copy(alpha = 1.1f - starAlpha * 0.6f),
        radius = w * 0.028f,
        center = Offset(w * 0.24f, h * 0.28f)
    )
}

private fun DrawScope.drawCloud(origin: Offset, width: Float, color: Color) {
    val height = width * 0.52f
    drawRoundRect(
        color = color,
        topLeft = Offset(origin.x, origin.y + height * 0.35f),
        size = Size(width, height * 0.65f),
        cornerRadius = CornerRadius(height * 0.35f, height * 0.35f)
    )
    drawCircle(
        color = color,
        radius = width * 0.24f,
        center = Offset(origin.x + width * 0.36f, origin.y + height * 0.38f)
    )
    drawCircle(
        color = color,
        radius = width * 0.19f,
        center = Offset(origin.x + width * 0.64f, origin.y + height * 0.44f)
    )
}
