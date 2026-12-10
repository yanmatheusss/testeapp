package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.remote.weather.HourlyForecastPoint
import kotlin.math.roundToInt

@Composable
fun Temperature24hChart(
    points: List<HourlyForecastPoint>,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val lineColor = MaterialTheme.colorScheme.primary
    val rainColor = Color(0xFF38BDF8).copy(alpha = 0.35f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val minTemp = points.minOf { it.temperatureC }
    val maxTemp = points.maxOf { it.temperatureC }
    val range = (maxTemp - minTemp).coerceAtLeast(2.0)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Mín ${minTemp.roundToInt()}°C",
                style = MaterialTheme.typography.labelMedium,
                color = labelColor
            )
            Text(
                text = "Máx ${maxTemp.roundToInt()}°C",
                style = MaterialTheme.typography.labelMedium,
                color = lineColor
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .padding(vertical = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            val stepX = w / (points.size - 1).coerceAtLeast(1)

            // Draw rain probability bars in background
            val barWidth = (stepX * 0.55f).coerceAtLeast(4f)
            points.forEachIndexed { idx, pt ->
                if (pt.rainProbability > 0) {
                    val barH = (pt.rainProbability / 100f) * (h * 0.45f)
                    val x = idx * stepX - barWidth / 2f
                    drawRoundRect(
                        color = rainColor,
                        topLeft = Offset(x.coerceIn(0f, w - barWidth), h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                }
            }

            // Compute curve coordinates
            val coords = points.mapIndexed { idx, pt ->
                val x = idx * stepX
                val normY = ((pt.temperatureC - minTemp) / range).toFloat()
                val y = h * 0.82f - normY * (h * 0.66f)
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

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            coords.forEachIndexed { idx, pt ->
                if (idx % 4 == 0 || idx == coords.lastIndex) {
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        val indices = listOf(0, points.size / 4, points.size / 2, (points.size * 3) / 4, points.lastIndex)
            .distinct()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            indices.forEach { idx ->
                val pt = points[idx]
                Column {
                    Text(
                        text = "${pt.temperatureC.roundToInt()}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = pt.hourLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
            }
        }
    }
}
