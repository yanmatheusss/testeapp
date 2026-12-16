package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateTimeUtils
import com.example.data.remote.weather.HourlyForecastPoint
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import kotlin.math.roundToInt

enum class WeatherChartMode(val label: String, val accentColor: Color) {
    TEMPERATURE("Temperatura", Color(0xFFFBBF24)),
    PRECIPITATION("Precipitação", Color(0xFF38BDF8)),
    WIND("Vento", Color(0xFF2DD4BF))
}

private val ChartSlowSilkyEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun Temperature24hChart(
    points: List<HourlyForecastPoint>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 92.dp,
    use24HourFormat: Boolean = true
) {
    WeatherHourlyChart(
        points = points,
        mode = WeatherChartMode.TEMPERATURE,
        chartHeight = chartHeight,
        use24HourFormat = use24HourFormat,
        modifier = modifier
    )
}

@Composable
fun WeatherHourlyChart(
    points: List<HourlyForecastPoint>,
    mode: WeatherChartMode,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 92.dp,
    use24HourFormat: Boolean = true,
    fillAvailableHeight: Boolean = false
) {
    if (points.size < 2) return
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val hasBoundedHeight = fillAvailableHeight && constraints.hasBoundedHeight
        val availableHeight = maxHeight
        val showSecondaryRainLabel = if (hasBoundedHeight) {
            availableHeight >= 108.dp
        } else {
            chartHeight >= 60.dp
        }
        val tightVerticalPadding = hasBoundedHeight && availableHeight < 96.dp
        val narrow = maxWidth < 360.dp
        val stepDenominator = if (narrow) 4 else 6
        val indices = (0..stepDenominator).map { step ->
            ((points.size - 1) * step) / stepDenominator
        }.distinct()

        AnimatedContent(
            targetState = mode,
            modifier = if (hasBoundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            transitionSpec = {
                (fadeIn(tween(950, easing = ChartSlowSilkyEasing)) +
                    slideInHorizontally(tween(950, easing = ChartSlowSilkyEasing)) { it / 12 } +
                    scaleIn(
                        initialScale = 0.97f,
                        animationSpec = tween(950, easing = ChartSlowSilkyEasing)
                    )) togetherWith (
                    fadeOut(tween(750, easing = ChartSlowSilkyEasing)) +
                        slideOutHorizontally(tween(750, easing = ChartSlowSilkyEasing)) { -it / 12 } +
                        scaleOut(
                            targetScale = 0.985f,
                            animationSpec = tween(750, easing = ChartSlowSilkyEasing)
                        )
                    )
            },
            label = "weather_chart_mode"
        ) { activeMode ->
            val revealProgress = remember(activeMode) { Animatable(0f) }
            LaunchedEffect(activeMode) {
                revealProgress.snapTo(0f)
                revealProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
                )
            }

            val values: List<Double> = when (activeMode) {
                WeatherChartMode.TEMPERATURE -> points.map { it.temperatureC }
                WeatherChartMode.PRECIPITATION -> points.map { it.rainProbability.toDouble() }
                WeatherChartMode.WIND -> points.map { it.windSpeedKmh }
            }
            val minVal = when (activeMode) {
                WeatherChartMode.PRECIPITATION -> 0.0
                else -> values.minOrNull() ?: 0.0
            }
            val maxVal = when (activeMode) {
                WeatherChartMode.PRECIPITATION -> 100.0
                else -> values.maxOrNull() ?: 1.0
            }
            val range = (maxVal - minVal).coerceAtLeast(
                when (activeMode) {
                    WeatherChartMode.TEMPERATURE -> 2.0
                    WeatherChartMode.PRECIPITATION -> 100.0
                    WeatherChartMode.WIND -> 5.0
                }
            )
            val isDimmed = LocalSmartDeckColors.current.isNightDimmed
            val lineColor = if (isDimmed) {
                when (activeMode) {
                    WeatherChartMode.TEMPERATURE -> Color(0xFFB45309)
                    WeatherChartMode.PRECIPITATION -> Color(0xFF0369A1)
                    WeatherChartMode.WIND -> Color(0xFF0F766E)
                }
            } else {
                activeMode.accentColor
            }

            Column(modifier = if (hasBoundedHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
                // Top value labels aligned across key intervals
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    indices.forEach { idx ->
                        val pt = points[idx]
                        val topValue = when (activeMode) {
                            WeatherChartMode.TEMPERATURE -> "${pt.temperatureC.roundToInt()}°"
                            WeatherChartMode.PRECIPITATION -> "${pt.rainProbability}%"
                            WeatherChartMode.WIND -> if (narrow) "${pt.windSpeedKmh.roundToInt()}km" else "${pt.windSpeedKmh.roundToInt()} km/h"
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = topValue,
                                style = (if (narrow) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall).copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                ),
                                color = if (activeMode == WeatherChartMode.TEMPERATURE) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    lineColor
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                            if (activeMode == WeatherChartMode.TEMPERATURE && pt.rainProbability >= 20 && showSecondaryRainLabel) {
                                Text(
                                    text = "${pt.rainProbability}%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    ),
                                    color = if (isDimmed) Color(0xFF0369A1) else Color(0xFF38BDF8),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                val canvasModifier = if (hasBoundedHeight) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = if (tightVerticalPadding) 2.dp else 4.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .height(chartHeight.coerceAtLeast(48.dp))
                        .padding(vertical = 4.dp)
                }

                Canvas(modifier = canvasModifier) {
                    val w = size.width
                    val h = size.height
                    val stepX = w / (points.size - 1).coerceAtLeast(1)
                    val sweep = revealProgress.value.coerceIn(0f, 1f)

                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    listOf(0.25f, 0.55f, 0.85f).forEach { frac ->
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, h * frac),
                            end = Offset(w, h * frac),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = dashEffect
                        )
                    }

                    if (activeMode == WeatherChartMode.PRECIPITATION || activeMode == WeatherChartMode.TEMPERATURE) {
                        val barAlpha = if (activeMode == WeatherChartMode.PRECIPITATION) 0.58f else 0.24f
                        val barHeightScale = if (activeMode == WeatherChartMode.PRECIPITATION) 0.78f else 0.42f
                        val barWidth = (stepX * 0.52f).coerceIn(5f, 22f)
                        points.forEachIndexed { idx, pt ->
                            if (pt.rainProbability > 0) {
                                val barH = (pt.rainProbability / 100f) * (h * barHeightScale) * sweep
                                val x = (idx * stepX - barWidth / 2f).coerceIn(0f, (w - barWidth).coerceAtLeast(0f))
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            (if (isDimmed) Color(0xFF0369A1) else Color(0xFF38BDF8)).copy(alpha = barAlpha),
                                            (if (isDimmed) Color(0xFF075985) else Color(0xFF0284C7)).copy(alpha = barAlpha * 0.35f)
                                        ),
                                        startY = h - barH,
                                        endY = h
                                    ),
                                    topLeft = Offset(x, h - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                            }
                        }
                    }

                    val verticalInset = (h * 0.14f).coerceIn(3.dp.toPx(), 14.dp.toPx())
                    val usableHeight = (h - 2f * verticalInset).coerceAtLeast(4f)
                    val coords = values.mapIndexed { idx, value ->
                        val x = idx * stepX
                        val normY = ((value - minVal) / range).toFloat().coerceIn(0f, 1f)
                        val y = (h - verticalInset) - normY * usableHeight
                        Offset(x, y)
                    }

                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, h)
                        lineTo(coords.first().x, h)
                        close()
                    }

                    clipRect(right = (w * sweep).coerceAtLeast(1f)) {
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent)
                            )
                        )
                    }

                    val pathMeasure = PathMeasure().apply { setPath(linePath, false) }
                    val revealedLinePath = Path()
                    pathMeasure.getSegment(0f, pathMeasure.length * sweep, revealedLinePath, true)

                    drawPath(
                        path = revealedLinePath,
                        color = lineColor.copy(alpha = 0.22f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawPath(
                        path = revealedLinePath,
                        color = lineColor,
                        style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    val denom = (points.size - 1).coerceAtLeast(1).toFloat()
                    indices.forEach { idx ->
                        val pt = coords.getOrNull(idx) ?: return@forEach
                        val ptRatio = idx.toFloat() / denom
                        val dotFactor = ((sweep - ptRatio * 0.72f) / 0.28f).coerceIn(0f, 1f)
                        if (dotFactor > 0f) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.28f * dotFactor),
                                radius = 6.5.dp.toPx() * dotFactor,
                                center = pt
                            )
                            drawCircle(
                                color = lineColor.copy(alpha = dotFactor),
                                radius = 3.6.dp.toPx() * dotFactor,
                                center = pt
                            )
                        }
                    }
                }

                // Bottom hourly timestamps honoring 24h / 12h setting
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = if (tightVerticalPadding) 1.dp else 2.dp)
                        .testTag("weather_chart_hours_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    indices.forEach { idx ->
                        val pt = points[idx]
                        val label = DateTimeUtils.formatHmString(
                            hm24 = pt.hourLabel,
                            use24HourFormat = use24HourFormat,
                            includePeriod = false
                        )
                        val periodSuffix = if (!use24HourFormat) {
                            val h24 = pt.hourLabel.substringBefore(":").toIntOrNull()
                            if (h24 != null) {
                                if (h24 < 12) "am" else "pm"
                            } else ""
                        } else ""
                        Text(
                            text = if (periodSuffix.isNotEmpty()) "$label$periodSuffix" else label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = if (narrow) 11.sp else 12.sp,
                                lineHeight = 14.sp,
                                fontFeatureSettings = "tnum",
                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                            ),
                            color = labelColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
