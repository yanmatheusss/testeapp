package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.ClockStyle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.viewmodel.ClockUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StyledClockDisplay(
    clock: ClockUiState,
    style: ClockStyle,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean = true,
    centered: Boolean = false,
    modifier: Modifier = Modifier
) {
    when (style) {
        ClockStyle.DIGITAL_CLASSIC -> DigitalClassicClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.DIGITAL_MODERN -> DigitalModernClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.ANALOG_MINIMAL -> AnalogMinimalClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.FLIP_RETRO -> FlipRetroClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.COMPACT_INFO -> CompactEditorialClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
    }
}

@Composable
private fun DigitalClassicClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = clock.timeHm,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (compactHeight) 68.sp else 90.sp,
                    lineHeight = if (compactHeight) 72.sp else 94.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("clean_home_clock")
            )
            if (showSeconds) {
                Text(
                    text = ":${clock.seconds}",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFamily
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, bottom = if (compactHeight) 10.dp else 14.dp)
                )
            }
        }
        if (showDate) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = clock.fullDate,
                style = if (compactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start
            )
        }
    }
}

@Composable
private fun DigitalModernClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    val parts = clock.timeHm.split(":")
    val hour = parts.getOrNull(0) ?: "00"
    val min = parts.getOrNull(1) ?: "00"

    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = hour,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (compactHeight) 74.sp else 98.sp,
                    lineHeight = if (compactHeight) 76.sp else 100.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("clean_home_clock")
            )
            Text(
                text = ":",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (compactHeight) 62.sp else 80.sp,
                    fontWeight = FontWeight.Light
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = min,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (compactHeight) 74.sp else 98.sp,
                    lineHeight = if (compactHeight) 76.sp else 100.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (showSeconds) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = clock.seconds,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
        if (showDate) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Text(
                    text = clock.fullDate,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun FlipRetroClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    val extra = LocalSmartDeckColors.current
    val parts = clock.timeHm.split(":")
    val hour = parts.getOrNull(0) ?: "00"
    val min = parts.getOrNull(1) ?: "00"
    val fontSize = if (compactHeight) 58.sp else 78.sp

    Column(
        modifier = modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("clean_home_clock")
        ) {
            FlipTile(value = hour, fontSize = fontSize, borderColor = extra.glassBorder)
            FlipTile(value = min, fontSize = fontSize, borderColor = extra.glassBorder)
            if (showSeconds) {
                FlipTile(
                    value = clock.seconds,
                    fontSize = if (compactHeight) 30.sp else 40.sp,
                    borderColor = extra.glassBorder,
                    highlight = true
                )
            }
        }
        if (showDate) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = clock.fullDate,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FlipTile(
    value: String,
    fontSize: androidx.compose.ui.unit.TextUnit,
    borderColor: androidx.compose.ui.graphics.Color,
    highlight: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = fontSize,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AnalogMinimalClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    val parts = clock.timeHm.split(":")
    val hour24 = parts.getOrNull(0)?.toIntOrNull() ?: clock.currentHour
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val second = clock.seconds.toIntOrNull() ?: 0

    val dialSize = if (compactHeight) 142.dp else 188.dp
    val dialRing = MaterialTheme.colorScheme.outline
    val hourColor = MaterialTheme.colorScheme.onBackground
    val minColor = MaterialTheme.colorScheme.primary
    val secColor = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start
    ) {
        Canvas(modifier = Modifier.size(dialSize).testTag("clean_home_clock")) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = dialRing.copy(alpha = 0.4f),
                radius = radius - 4f,
                center = center,
                style = Stroke(width = 4f)
            )

            for (i in 0 until 12) {
                val angle = (i * 30.0 - 90.0) * PI / 180.0
                val inner = radius - if (i % 3 == 0) 18f else 11f
                val outer = radius - 6f
                drawLine(
                    color = if (i % 3 == 0) minColor else dialRing,
                    start = Offset(
                        center.x + (cos(angle) * inner).toFloat(),
                        center.y + (sin(angle) * inner).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(angle) * outer).toFloat(),
                        center.y + (sin(angle) * outer).toFloat()
                    ),
                    strokeWidth = if (i % 3 == 0) 4f else 2f,
                    cap = StrokeCap.Round
                )
            }

            val hourAngle = (((hour24 % 12) + minute / 60f) * 30.0 - 90.0) * PI / 180.0
            val minAngle = ((minute + (if (showSeconds) second / 60f else 0f)) * 6.0 - 90.0) * PI / 180.0

            drawLine(
                color = hourColor,
                start = center,
                end = Offset(
                    center.x + (cos(hourAngle) * radius * 0.50f).toFloat(),
                    center.y + (sin(hourAngle) * radius * 0.50f).toFloat()
                ),
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = minColor,
                start = center,
                end = Offset(
                    center.x + (cos(minAngle) * radius * 0.72f).toFloat(),
                    center.y + (sin(minAngle) * radius * 0.72f).toFloat()
                ),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            if (showSeconds) {
                val secAngle = (second * 6.0 - 90.0) * PI / 180.0
                drawLine(
                    color = secColor,
                    start = center,
                    end = Offset(
                        center.x + (cos(secAngle) * radius * 0.80f).toFloat(),
                        center.y + (sin(secAngle) * radius * 0.80f).toFloat()
                    ),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = minColor, radius = 6f, center = center)
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column {
            Text(
                text = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (showDate) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = clock.fullDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CompactEditorialClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Text(
                text = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = if (compactHeight) 52.sp else 64.sp,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("clean_home_clock")
            )
            if (showDate) {
                Text(
                    text = clock.fullDate,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
