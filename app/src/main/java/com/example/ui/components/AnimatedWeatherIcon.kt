package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
    size: Dp = 64.dp
) {
    val condition = WeatherMapper.conditionType(weatherCode, isDay)
    val transition = rememberInfiniteTransition(label = "weather_anim")

    val sunRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_rot"
    )

    val cloudDrift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloud_drift"
    )

    val rainProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_drop"
    )

    val flashAlpha by transition.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "storm_flash"
    )

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val driftPx = cloudDrift * (w * 0.04f)

        when (condition) {
            WeatherConditionType.CLEAR_DAY -> {
                drawSun(center = Offset(w * 0.5f, h * 0.5f), radius = w * 0.23f, rotationDeg = sunRotation)
            }
            WeatherConditionType.CLEAR_NIGHT -> {
                drawMoonAndStars(w, h, flashAlpha)
            }
            WeatherConditionType.PARTLY_CLOUDY -> {
                if (isDay) {
                    drawSun(center = Offset(w * 0.64f, h * 0.34f), radius = w * 0.16f, rotationDeg = sunRotation)
                } else {
                    drawMoonAndStars(w * 0.85f, h * 0.7f, flashAlpha)
                }
                drawCloud(
                    origin = Offset(w * 0.16f + driftPx, h * 0.40f),
                    width = w * 0.68f,
                    color = Color(0xFFE2E8F0)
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
                    color = Color(0xFFCBD5E1)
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
                        color = fogColor.copy(alpha = 0.8f),
                        start = Offset(w * 0.16f + shift, y),
                        end = Offset(w * 0.84f + shift, y),
                        strokeWidth = h * 0.06f,
                        cap = StrokeCap.Round
                    )
                }
            }
            WeatherConditionType.DRIZZLE, WeatherConditionType.RAIN, WeatherConditionType.HEAVY_RAIN -> {
                drawCloud(
                    origin = Offset(w * 0.14f + driftPx, h * 0.22f),
                    width = w * 0.72f,
                    color = Color(0xFF94A3B8)
                )
                val dropCount = if (condition == WeatherConditionType.HEAVY_RAIN) 5 else 3
                val dropColor = Color(0xFF38BDF8)
                for (i in 0 until dropCount) {
                    val x = w * (0.26f + i * (0.48f / (dropCount - 1).coerceAtLeast(1)))
                    val yOffset = ((rainProgress + i * 0.27f) % 1f) * (h * 0.28f)
                    val startY = h * 0.58f + yOffset
                    drawLine(
                        color = dropColor,
                        start = Offset(x, startY),
                        end = Offset(x - w * 0.04f, startY + h * 0.11f),
                        strokeWidth = w * 0.05f,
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
                        radius = w * 0.045f,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float, rotationDeg: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFDE047), Color(0xFFF59E0B)),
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
        radius = w * 0.035f,
        center = Offset(w * 0.78f, h * 0.26f)
    )
    drawCircle(
        color = Color(0xFFFFEF9C).copy(alpha = 1.1f - starAlpha * 0.6f),
        radius = w * 0.025f,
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
