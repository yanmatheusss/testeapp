package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WbSunny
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.weather.EnvironmentalIndexItem
import com.example.data.remote.weather.EnvironmentalSeverity
import com.example.data.remote.weather.WeatherSnapshot
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoraFontFamily
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.WeatherUiState

/**
 * Daily real-time local environmental indices slide ("Índices do tempo"):
 * Displays Mosquitos, UV Index, Air Quality, Lightning, Wildfire risk, and Fog
 * using graphical progress bars and severity badges updated from Open-Meteo Forecast + Air Quality.
 */
@Composable
fun WeatherIndicesSlideContent(
    clock: ClockUiState,
    weatherState: WeatherUiState,
    weatherSnapshot: WeatherSnapshot?,
    sleepModeActive: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val hideBackdrop = LocalHideContentBackdrop.current
    val clockLabel = remember(clock.timeHm, clock.use24HourFormat, clock.periodLabel) {
        buildString {
            append(clock.timeHm)
            if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
                append(" ${clock.periodLabel}")
            }
        }
    }

    SmartGlassCard(
        modifier = modifier
            .fillMaxSize()
            .testTag("weather_indices_slide"),
        contentPadding = if (compactHeight) 10.dp else 14.dp
    ) {
        if (weatherSnapshot != null && weatherSnapshot.environmentalIndices.isNotEmpty()) {
            val items = weatherSnapshot.environmentalIndices
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 12.dp)
            ) {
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
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(if (compactHeight) 18.dp else 22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Índices do tempo",
                                style = (if (compactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(weatherSnapshot.cityName)
                                        if (weatherSnapshot.indicesUpdatedDateLabel.isNotBlank()) {
                                            append(" · ${weatherSnapshot.indicesUpdatedDateLabel}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = clockLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val columns = when {
                        maxWidth >= 600.dp -> 3
                        maxWidth >= 340.dp -> 2
                        else -> 1
                    }
                    val rows = items.chunked(columns)
                    val fitsWithoutScroll = maxHeight >= 230.dp && rows.size <= 2

                    if (fitsWithoutScroll) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 10.dp)
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        EnvironmentalIndexCard(
                                            item = item,
                                            sleepModeActive = sleepModeActive,
                                            hideBackdrop = hideBackdrop,
                                            compact = compactHeight,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        EnvironmentalIndexCard(
                                            item = item,
                                            sleepModeActive = sleepModeActive,
                                            hideBackdrop = hideBackdrop,
                                            compact = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (weatherState is WeatherUiState.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text(
                        text = "Calculando índices ambientais e UV locais...",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Aguardando atualização dos índices do tempo para sua cidade...",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun EnvironmentalIndexCard(
    item: EnvironmentalIndexItem,
    sleepModeActive: Boolean,
    hideBackdrop: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val severityColor = remember(item.severity, sleepModeActive) {
        severityTint(item.severity, sleepModeActive)
    }
    val progressFraction by animateFloatAsState(
        targetValue = (item.score0To100 / 100f).coerceIn(0.06f, 1f),
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "index_bar_${item.id}"
    )

    val bgColor = when {
        hideBackdrop -> Color.Transparent
        sleepModeActive -> Color(0xFF0A0F18).copy(alpha = 0.88f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f)
    }
    val borderColor = if (hideBackdrop) {
        severityColor.copy(alpha = 0.35f)
    } else {
        LocalSmartDeckColors.current.glassBorder.copy(alpha = if (sleepModeActive) 0.32f else 0.90f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.testTag("weather_index_card_${item.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = severityColor.copy(alpha = if (sleepModeActive) 0.16f else 0.20f)
                    ) {
                        Icon(
                            imageVector = iconForIndex(item.id),
                            contentDescription = item.label,
                            tint = severityColor,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(if (compact) 16.dp else 19.dp)
                        )
                    }
                    Text(
                        text = item.label,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = CircleShape,
                    color = severityColor.copy(alpha = if (sleepModeActive) 0.20f else 0.24f),
                    border = BorderStroke(1.dp, severityColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = item.levelLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (sleepModeActive) severityColor.copy(alpha = 0.9f) else severityColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = item.metricValueText,
                        style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${item.score0To100}/100",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 7.dp else 9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(if (compact) 7.dp else 9.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        severityColor.copy(alpha = 0.72f),
                                        severityColor
                                    )
                                )
                            )
                    )
                }

                Text(
                    text = item.detailText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun iconForIndex(id: String): ImageVector = when (id) {
    "mosquito" -> Icons.Rounded.BugReport
    "uv" -> Icons.Rounded.WbSunny
    "air_quality" -> Icons.Rounded.Air
    "lightning" -> Icons.Rounded.Bolt
    "fire" -> Icons.Rounded.LocalFireDepartment
    "fog" -> Icons.Rounded.Cloud
    else -> Icons.Rounded.WbSunny
}

private fun severityTint(severity: EnvironmentalSeverity, sleepModeActive: Boolean): Color {
    return if (sleepModeActive) {
        when (severity) {
            EnvironmentalSeverity.LOW -> Color(0xFF15803D)
            EnvironmentalSeverity.MODERATE -> Color(0xFFB45309)
            EnvironmentalSeverity.HIGH -> Color(0xFFC2410C)
            EnvironmentalSeverity.VERY_HIGH, EnvironmentalSeverity.EXTREME -> Color(0xFF991B1B)
        }
    } else {
        when (severity) {
            EnvironmentalSeverity.LOW -> Color(0xFF10B981)
            EnvironmentalSeverity.MODERATE -> Color(0xFFF59E0B)
            EnvironmentalSeverity.HIGH -> Color(0xFFF97316)
            EnvironmentalSeverity.VERY_HIGH -> Color(0xFFEF4444)
            EnvironmentalSeverity.EXTREME -> Color(0xFFDC2626)
        }
    }
}
