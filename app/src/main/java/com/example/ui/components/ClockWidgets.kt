package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.ClockStyle
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoraFontFamily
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
        ClockStyle.CLOCK_TOP_WEATHER_BOTTOM -> DigitalModernClock(clock, showSeconds, compactHeight, showDate, centered = true, modifier = modifier)
        ClockStyle.ANALOG_MINIMAL -> AnalogMinimalClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.ANALOG_SWISS -> AnalogSwissClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.FLIP_RETRO -> FlipRetroClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
        ClockStyle.COMPACT_INFO -> CompactEditorialClock(clock, showSeconds, compactHeight, showDate, centered, modifier)
    }
}

@Composable
fun AutoFitSingleLineText(
    text: String,
    style: TextStyle,
    color: Color,
    maxFontSize: TextUnit,
    minFontSize: TextUnit = 12.sp,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    var currentSp by remember(text, maxFontSize) { mutableFloatStateOf(maxFontSize.value) }
    Text(
        text = text,
        style = style.copy(fontSize = currentSp.sp),
        color = color,
        maxLines = 1,
        softWrap = false,
        textAlign = textAlign,
        onTextLayout = { result ->
            if (result.didOverflowWidth && currentSp > minFontSize.value) {
                currentSp = (currentSp * 0.90f).coerceAtLeast(minFontSize.value)
            }
        },
        modifier = modifier
    )
}

@Composable
fun ClockPeriodBadge(
    periodLabel: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (periodLabel.isBlank()) return
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)),
        modifier = modifier.testTag("clock_period_label")
    ) {
        Text(
            text = periodLabel,
            style = (if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall).copy(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(
                horizontal = if (compact) 9.dp else 12.dp,
                vertical = if (compact) 3.dp else 5.dp
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitalClassicClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availWidth = maxWidth
        val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()
        val widthCapSp = when {
            availWidth < 250.dp -> if (showSeconds) 40f else 48f
            availWidth < 340.dp -> if (showSeconds) 52f else 62f
            availWidth < 460.dp -> if (showSeconds) 66f else 78f
            else -> if (compactHeight) 74f else 94f
        }
        val baseSp = if (compactHeight) minOf(widthCapSp, 72f) else widthCapSp
        val secSp = (baseSp * 0.34f).coerceIn(18f, 34f)
        val displayTime = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.align(Alignment.Bottom)
                ) {
                    AutoFitSingleLineText(
                        text = clock.timeHm,
                        style = MaterialTheme.typography.displayLarge.copy(
                            lineHeight = (baseSp * 1.04f).sp,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-2.0).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxFontSize = baseSp.sp,
                        minFontSize = 28.sp,
                        modifier = Modifier.testTag("clean_home_clock")
                    )
                    if (showSeconds) {
                        Text(
                            text = ":${clock.seconds}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontSize = secSp.sp,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 4.dp, bottom = (baseSp * 0.14f).dp.coerceIn(4.dp, 14.dp))
                        )
                    }
                }
                if (hasPeriod) {
                    ClockPeriodBadge(
                        periodLabel = clock.periodLabel,
                        compact = compactHeight || availWidth < 360.dp,
                        modifier = Modifier
                            .align(Alignment.Bottom)
                            .padding(bottom = (baseSp * 0.12f).dp.coerceIn(2.dp, 12.dp))
                    )
                }
            }
            if (showDate && displayTime.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = clock.fullDate,
                    style = if (compactHeight || availWidth < 340.dp) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitalModernClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availWidth = maxWidth
        val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()
        val parts = clock.timeHm.split(":")
        val hour = parts.getOrNull(0) ?: "00"
        val min = parts.getOrNull(1) ?: "00"

        val widthCapSp = when {
            availWidth < 250.dp -> if (showSeconds) 44f else 54f
            availWidth < 340.dp -> if (showSeconds) 58f else 70f
            availWidth < 460.dp -> if (showSeconds) 72f else 86f
            else -> if (compactHeight) 80f else 104f
        }
        val baseSp = if (compactHeight) minOf(widthCapSp, 78f) else widthCapSp
        val colonSp = (baseSp * 0.80f).coerceAtLeast(24f)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (availWidth < 320.dp) 4.dp else 8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text(
                        text = hour,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = baseSp.sp,
                            lineHeight = (baseSp * 1.03f).sp,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-2.5).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.testTag("clean_home_clock")
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = colonSp.sp,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = min,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = baseSp.sp,
                            lineHeight = (baseSp * 1.03f).sp,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-2.5).sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (showSeconds) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = clock.seconds,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = (baseSp * 0.28f).coerceIn(14f, 24f).sp,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                if (hasPeriod) {
                    ClockPeriodBadge(
                        periodLabel = clock.periodLabel,
                        compact = compactHeight || availWidth < 360.dp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
            if (showDate) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = clock.fullDate,
                        style = (if (availWidth < 340.dp) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium).copy(
                            fontFamily = SoraFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availWidth = maxWidth
        val fontSizeSp = when {
            availWidth < 260.dp -> if (showSeconds) 32f else 42f
            availWidth < 360.dp -> if (showSeconds) 42f else 54f
            availWidth < 480.dp -> if (showSeconds) 52f else 66f
            else -> if (compactHeight) 62f else 80f
        }
        val secFontSp = (fontSizeSp * 0.54f).coerceIn(20f, 44f)
        val tilePadH = if (availWidth < 340.dp) 10.dp else 16.dp
        val tilePadV = if (availWidth < 340.dp) 8.dp else 11.dp
        val gap = if (availWidth < 340.dp) 8.dp else 12.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(gap, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("clean_home_clock")
            ) {
                FlipTile(
                    value = hour,
                    fontSize = fontSizeSp.sp,
                    borderColor = extra.glassBorder,
                    padH = tilePadH,
                    padV = tilePadV
                )
                FlipTile(
                    value = min,
                    fontSize = fontSizeSp.sp,
                    borderColor = extra.glassBorder,
                    padH = tilePadH,
                    padV = tilePadV
                )
                if (showSeconds) {
                    FlipTile(
                        value = clock.seconds,
                        fontSize = secFontSp.sp,
                        borderColor = extra.glassBorder,
                        padH = (tilePadH.value * 0.85f).dp,
                        padV = tilePadV,
                        highlight = true
                    )
                }
                if (hasPeriod) {
                    ClockPeriodBadge(
                        periodLabel = clock.periodLabel,
                        compact = compactHeight || availWidth < 360.dp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
            if (showDate) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = clock.fullDate,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FlipTile(
    value: String,
    fontSize: TextUnit,
    borderColor: Color,
    padH: androidx.compose.ui.unit.Dp,
    padV: androidx.compose.ui.unit.Dp,
    highlight: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        },
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = padH, vertical = padV)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = fontSize,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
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
    val hour24 = clock.currentHour
    val minute = clock.currentMinute
    val second = clock.seconds.toIntOrNull() ?: 0
    val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()

    val dialRing = MaterialTheme.colorScheme.outline
    val hourColor = MaterialTheme.colorScheme.onBackground
    val minColor = MaterialTheme.colorScheme.primary
    val secColor = MaterialTheme.colorScheme.tertiary

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isNarrow = maxWidth < 360.dp
        val maxSide = min(maxWidth * 0.44f, if (compactHeight) 150.dp else 205.dp).coerceIn(104.dp, 205.dp)
        val dialSize = if (isNarrow) min(maxWidth * 0.48f, 146.dp) else maxSide

        val timeReadout = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm

        val canvasBlock: @Composable () -> Unit = {
            Canvas(modifier = Modifier.size(dialSize).testTag("clean_home_clock")) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = dialRing.copy(alpha = 0.45f),
                    radius = radius - 4f,
                    center = center,
                    style = Stroke(width = 5f)
                )

                for (i in 0 until 12) {
                    val angle = (i * 30.0 - 90.0) * PI / 180.0
                    val inner = radius - if (i % 3 == 0) 20f else 12f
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
                        strokeWidth = if (i % 3 == 0) 5f else 2.5f,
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
                    strokeWidth = 9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = minColor,
                    start = center,
                    end = Offset(
                        center.x + (cos(minAngle) * radius * 0.72f).toFloat(),
                        center.y + (sin(minAngle) * radius * 0.72f).toFloat()
                    ),
                    strokeWidth = 5.5f,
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
                drawCircle(color = minColor, radius = 6.5f, center = center)
            }
        }

        val infoColumn: @Composable (Modifier) -> Unit = { colMod ->
            Column(
                modifier = colMod,
                horizontalAlignment = if (isNarrow && centered) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AutoFitSingleLineText(
                        text = timeReadout,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxFontSize = if (isNarrow) 26.sp else 32.sp,
                        minFontSize = 18.sp
                    )
                    if (hasPeriod) {
                        ClockPeriodBadge(periodLabel = clock.periodLabel, compact = true)
                    }
                }
                if (showDate) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = clock.fullDate,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (isNarrow && centered) TextAlign.Center else TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isNarrow) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                canvasBlock()
                infoColumn(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (centered) Arrangement.Center else Arrangement.Start
            ) {
                canvasBlock()
                Spacer(modifier = Modifier.width(16.dp))
                infoColumn(Modifier.widthIn(max = 320.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactEditorialClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()
    val hideBackdrop = LocalHideContentBackdrop.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val availWidth = maxWidth
        val fontSizeSp = when {
            availWidth < 260.dp -> if (showSeconds) 32f else 40f
            availWidth < 360.dp -> if (showSeconds) 44f else 54f
            else -> if (compactHeight) 54f else 70f
        }
        val displayText = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
            border = if (hideBackdrop) null else BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder)
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = if (availWidth < 320.dp) 14.dp else 22.dp,
                    vertical = if (compactHeight) 12.dp else 16.dp
                ),
                horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                    verticalArrangement = Arrangement.Center
                ) {
                    AutoFitSingleLineText(
                        text = displayText,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxFontSize = fontSizeSp.sp,
                        minFontSize = 24.sp,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .testTag("clean_home_clock")
                    )
                    if (hasPeriod) {
                        ClockPeriodBadge(
                            periodLabel = clock.periodLabel,
                            compact = compactHeight || availWidth < 360.dp,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
                if (showDate) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = clock.fullDate,
                        style = if (availWidth < 340.dp) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalogSwissClock(
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    showDate: Boolean,
    centered: Boolean,
    modifier: Modifier
) {
    val hour24 = clock.currentHour
    val minute = clock.currentMinute
    val second = clock.seconds.toIntOrNull() ?: 0
    val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()

    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f)
    val rimColor = MaterialTheme.colorScheme.outline
    val tickColor = MaterialTheme.colorScheme.onBackground
    val handColor = MaterialTheme.colorScheme.onBackground
    val secondColor = Color(0xFFEF4444)

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val targetMax = if (compactHeight) 174.dp else 238.dp
        val dialSize = min(maxWidth * 0.76f, targetMax).coerceIn(116.dp, 238.dp)

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
        ) {
            Canvas(modifier = Modifier.size(dialSize).testTag("clean_home_clock")) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = surfaceColor,
                    radius = radius - 2f,
                    center = center
                )
                drawCircle(
                    color = rimColor.copy(alpha = 0.58f),
                    radius = radius - 3f,
                    center = center,
                    style = Stroke(width = 5f)
                )

                for (i in 0 until 60) {
                    val isHour = i % 5 == 0
                    val angle = (i * 6.0 - 90.0) * PI / 180.0
                    val inner = radius - if (isHour) 24f else 12f
                    val outer = radius - 6f
                    drawLine(
                        color = if (isHour) tickColor else tickColor.copy(alpha = 0.45f),
                        start = Offset(
                            center.x + (cos(angle) * inner).toFloat(),
                            center.y + (sin(angle) * inner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(angle) * outer).toFloat(),
                            center.y + (sin(angle) * outer).toFloat()
                        ),
                        strokeWidth = if (isHour) 6f else 2f,
                        cap = StrokeCap.Butt
                    )
                }

                val hourAngle = (((hour24 % 12) + minute / 60f) * 30.0 - 90.0) * PI / 180.0
                val minAngle = ((minute + (if (showSeconds) second / 60f else 0f)) * 6.0 - 90.0) * PI / 180.0

                drawLine(
                    color = handColor,
                    start = Offset(
                        center.x - (cos(hourAngle) * radius * 0.14f).toFloat(),
                        center.y - (sin(hourAngle) * radius * 0.14f).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(hourAngle) * radius * 0.54f).toFloat(),
                        center.y + (sin(hourAngle) * radius * 0.54f).toFloat()
                    ),
                    strokeWidth = 10f,
                    cap = StrokeCap.Round
                )

                drawLine(
                    color = handColor,
                    start = Offset(
                        center.x - (cos(minAngle) * radius * 0.16f).toFloat(),
                        center.y - (sin(minAngle) * radius * 0.16f).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(minAngle) * radius * 0.78f).toFloat(),
                        center.y + (sin(minAngle) * radius * 0.78f).toFloat()
                    ),
                    strokeWidth = 6.5f,
                    cap = StrokeCap.Round
                )

                if (showSeconds) {
                    val secAngle = (second * 6.0 - 90.0) * PI / 180.0
                    val tipX = center.x + (cos(secAngle) * radius * 0.74f).toFloat()
                    val tipY = center.y + (sin(secAngle) * radius * 0.74f).toFloat()
                    drawLine(
                        color = secondColor,
                        start = Offset(
                            center.x - (cos(secAngle) * radius * 0.22f).toFloat(),
                            center.y - (sin(secAngle) * radius * 0.22f).toFloat()
                        ),
                        end = Offset(tipX, tipY),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = secondColor,
                        radius = 7f,
                        center = Offset(tipX, tipY)
                    )
                }

                drawCircle(color = handColor, radius = 6f, center = center)
            }

            if (hasPeriod || showDate) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, if (centered) Alignment.CenterHorizontally else Alignment.Start),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (hasPeriod) {
                        ClockPeriodBadge(
                            periodLabel = "${clock.timeHm} ${clock.periodLabel}",
                            compact = true,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    if (showDate) {
                        Text(
                            text = clock.fullDate,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
            }
        }
    }
}
