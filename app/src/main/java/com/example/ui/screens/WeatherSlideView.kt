package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateTimeUtils
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.remote.weather.AlertSeverity
import com.example.data.remote.weather.TemperatureTrendInfo
import com.example.data.remote.weather.WeatherAlert
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.ui.components.AnimatedWeatherGraphicStage
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.CivilDefenseShieldIcon
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.SmartGlassCard
import com.example.ui.components.WeatherChartMode
import com.example.ui.components.WeatherHourlyChart
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoraFontFamily
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.WeatherUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val DEFAULT_CHART_CYCLE_INTERVAL_MS = 9_000L

/**
 * Google Search Weather-inspired display slide:
 * - Optional compact scrolling Civil Defense ticker strip (with start date) that yields 100% of its room when absent.
 * - Authentic Google Search hero layout (Big icon + giant Outfit temperature + inline Rain/Humidity/Wind on left; City + Day/Time + Status on right).
 * - Interactive Temperatura | Precipitação | Vento tabs with smooth hourly curve.
 * - 7-Day forecast strip with selectable day highlight.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeatherOnlySlideContent(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    weatherState: WeatherUiState,
    weatherSnapshot: WeatherSnapshot?,
    sleepModeActive: Boolean,
    compactHeight: Boolean,
    hasSideGadgets: Boolean = false,
    modifier: Modifier = Modifier,
    autoCycleIntervalMs: Long = DEFAULT_CHART_CYCLE_INTERVAL_MS
) {
    var selectedChartMode by remember { mutableStateOf(WeatherChartMode.TEMPERATURE) }
    var manualChartTabTick by remember { mutableIntStateOf(0) }
    var selectedDayIndex by remember(weatherSnapshot?.cityName) { mutableIntStateOf(0) }

    val hasChartData = (weatherSnapshot?.hourly24?.size ?: 0) >= 4
    LaunchedEffect(selectedChartMode, manualChartTabTick, sleepModeActive, hasChartData, autoCycleIntervalMs) {
        if (hasChartData && !sleepModeActive && autoCycleIntervalMs > 0L) {
            delay(autoCycleIntervalMs)
            val modes = WeatherChartMode.entries
            selectedChartMode = modes[(modes.indexOf(selectedChartMode) + 1) % modes.size]
        }
    }

    val hideBackdrop = LocalHideContentBackdrop.current

    SmartGlassCard(modifier = modifier.fillMaxSize()) {
        if (weatherSnapshot != null) {
            val statusText = remember(weatherSnapshot) { WeatherMapper.describeDetailedStatus(weatherSnapshot) }
            val rainSoonHint = remember(weatherSnapshot) {
                (weatherSnapshot.hourly24.getOrNull(1)?.rainProbability ?: 0) >= 65
            }
            val primaryAlert = remember(weatherSnapshot.alerts) {
                weatherSnapshot.alerts.firstOrNull { it.isCivilDefense || it.severity != AlertSeverity.INFO }
            }
            val trendInfo = remember(weatherSnapshot.daily7) {
                WeatherMapper.computeFourDayTrend(weatherSnapshot)
            }
            var showTrendBanner by remember(slide.slot, trendInfo?.message) {
                mutableStateOf(trendInfo != null)
            }
            LaunchedEffect(slide.slot, trendInfo?.message) {
                if (trendInfo != null) {
                    showTrendBanner = true
                    delay(6_800L)
                    showTrendBanner = false
                }
            }
            val weekdayOnly = remember(clock.fullDate) {
                clock.fullDate.substringBefore(",").trim().ifBlank { "Hoje" }
            }
            val timeWithPeriod = buildString {
                append(clock.timeHm)
                if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
                    append(" ${clock.periodLabel}")
                }
            }
            val safeDayIdx = selectedDayIndex.coerceIn(0, (weatherSnapshot.daily7.size - 1).coerceAtLeast(0))
            val highlightedDay = weatherSnapshot.daily7.getOrNull(safeDayIdx)

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tightLayout = compactHeight || hasSideGadgets || maxHeight < 420.dp
                val ultraTight = maxHeight < 350.dp
                val narrowWidth = maxWidth < 460.dp

                if (!hideBackdrop) {
                    AnimatedWeatherGraphicStage(
                        weatherCode = weatherSnapshot.weatherCode,
                        isDay = weatherSnapshot.isDay,
                        animated = slide.weatherAnimated && !sleepModeActive,
                        rainSoonHint = rainSoonHint,
                        sleepModeActive = sleepModeActive,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            horizontal = if (tightLayout) 8.dp else 14.dp,
                            vertical = if (ultraTight) 4.dp else if (tightLayout) 6.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (ultraTight) 4.dp else if (tightLayout) 6.dp else 10.dp)
                ) {
                    // 1. Compact Civil Defense Scrolling Ticker Bar (omitted cleanly when no active alert)
                    if (primaryAlert != null) {
                        CivilDefenseTickerBar(
                            alert = primaryAlert,
                            sleepModeActive = sleepModeActive,
                            compact = ultraTight
                        )
                    }

                    // 1b. Transient 4-Day Temperature Trend Sliding Ticker (appears once for ~7s, fades out slowly)
                    if (trendInfo != null) {
                        AnimatedVisibility(
                            visible = showTrendBanner,
                            enter = fadeIn(tween(380, easing = FastOutSlowInEasing)) +
                                expandVertically(tween(420, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(1500, easing = FastOutSlowInEasing)) +
                                shrinkVertically(tween(1300, easing = FastOutSlowInEasing))
                        ) {
                            TemperatureTrendTickerBar(
                                trend = trendInfo,
                                compact = ultraTight
                            )
                        }
                    }

                    // 2. Google Search Weather Hero Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Big Icon + Giant Temperature + Inline Google Telemetry (Chuva / Umidade / Vento)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (tightLayout) 8.dp else 14.dp),
                            modifier = Modifier.weight(1.28f)
                        ) {
                            AnimatedWeatherIcon(
                                weatherCode = weatherSnapshot.weatherCode,
                                isDay = weatherSnapshot.isDay,
                                size = when {
                                    ultraTight -> 44.dp
                                    tightLayout -> 54.dp
                                    else -> 74.dp
                                },
                                animated = slide.weatherAnimated && !sleepModeActive
                            )

                            Row(verticalAlignment = Alignment.Top) {
                                AutoFitSingleLineText(
                                    text = "${weatherSnapshot.currentTempC.roundToInt()}",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxFontSize = when {
                                        ultraTight -> 44.sp
                                        tightLayout -> 52.sp
                                        else -> 70.sp
                                    },
                                    minFontSize = 30.sp
                                )
                                Text(
                                    text = "°C",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                                )
                            }

                            if (!narrowWidth) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(start = 4.dp).weight(1f, fill = false)
                                ) {
                                    GoogleHeroMetricLine(
                                        icon = Icons.Rounded.Umbrella,
                                        label = "Chuva: ${weatherSnapshot.rainProbabilityNow}%",
                                        tint = Color(0xFF38BDF8)
                                    )
                                    GoogleHeroMetricLine(
                                        icon = Icons.Rounded.WaterDrop,
                                        label = "Umidade: ${weatherSnapshot.humidityPercent}%",
                                        tint = Color(0xFF60A5FA)
                                    )
                                    val windDir = WeatherMapper.windCardinal(weatherSnapshot.windDirectionDeg)
                                    GoogleHeroMetricLine(
                                        icon = Icons.Rounded.Air,
                                        label = "Vento: ${weatherSnapshot.windSpeedKmh.roundToInt()} km/h $windDir",
                                        tint = Color(0xFF2DD4BF)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Right: Google Search Weather Title Block (adaptive wrapping, no abrupt cut-off)
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1.0f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = weatherSnapshot.cityName,
                                    style = (if (tightLayout || narrowWidth) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall).copy(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.End,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "$weekdayOnly, $timeWithPeriod",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statusText,
                                style = if (tightLayout || narrowWidth) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val daySummary = if (highlightedDay != null) {
                                "${highlightedDay.dayLabel}: ${highlightedDay.maxTempC.roundToInt()}° / ${highlightedDay.minTempC.roundToInt()}° · Sensação ${weatherSnapshot.feelsLikeC.roundToInt()}°"
                            } else {
                                "Sensação ${weatherSnapshot.feelsLikeC.roundToInt()}°C"
                            }
                            Text(
                                text = daySummary,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Compact inline metrics pill bar for ultra-narrow portrait screens
                    if (narrowWidth) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            GoogleHeroMetricLine(
                                icon = Icons.Rounded.Umbrella,
                                label = "Chuva ${weatherSnapshot.rainProbabilityNow}%",
                                tint = Color(0xFF38BDF8)
                            )
                            GoogleHeroMetricLine(
                                icon = Icons.Rounded.WaterDrop,
                                label = "Umidade ${weatherSnapshot.humidityPercent}%",
                                tint = Color(0xFF60A5FA)
                            )
                            GoogleHeroMetricLine(
                                icon = Icons.Rounded.Air,
                                label = "${weatherSnapshot.windSpeedKmh.roundToInt()} km/h",
                                tint = Color(0xFF2DD4BF)
                            )
                        }
                    }

                    // 3. Google Weather Metric Tabs + Hourly Chart
                    val chartSlice = weatherSnapshot.hourly24.take(12)
                    if (chartSlice.size >= 4) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                            border = if (hideBackdrop) null else BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp, vertical = if (ultraTight) 2.dp else if (tightLayout) 4.dp else 8.dp)
                            ) {
                                val dynamicChartHeight = (maxHeight - 86.dp).coerceIn(38.dp, 146.dp)
                                val chartNarrow = maxWidth < 380.dp
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val tabPulseTransition = rememberInfiniteTransition(label = "weather_tab_pulse")
                                    val indicatorPulseAlpha by tabPulseTransition.animateFloat(
                                        initialValue = 0.62f,
                                        targetValue = 1.0f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "tab_indicator_alpha"
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(if (chartNarrow) 2.dp else 6.dp),
                                            modifier = Modifier.weight(1f, fill = false)
                                        ) {
                                            WeatherChartMode.entries.forEach { mode ->
                                                val selected = selectedChartMode == mode
                                                val tag = when (mode) {
                                                    WeatherChartMode.TEMPERATURE -> "weather_tab_temp"
                                                    WeatherChartMode.PRECIPITATION -> "weather_tab_precip"
                                                    WeatherChartMode.WIND -> "weather_tab_wind"
                                                }
                                                val pillBgColor by animateColorAsState(
                                                    targetValue = if (selected) {
                                                        mode.accentColor.copy(alpha = 0.16f)
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                                                    label = "tab_bg_${mode.name}"
                                                )
                                                val tabTextColor by animateColorAsState(
                                                    targetValue = if (selected) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
                                                    label = "tab_text_${mode.name}"
                                                )
                                                val indicatorWidth by animateDpAsState(
                                                    targetValue = if (selected) 38.dp else 0.dp,
                                                    animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                                                    label = "tab_width_${mode.name}"
                                                )

                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(pillBgColor)
                                                        .clickable {
                                                            selectedChartMode = mode
                                                            manualChartTabTick++
                                                        }
                                                        .padding(horizontal = if (chartNarrow) 6.dp else 10.dp, vertical = 6.dp)
                                                        .testTag(tag),
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = mode.label,
                                                        style = if (chartNarrow) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                        color = tabTextColor,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    Spacer(modifier = Modifier.height(3.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .width(indicatorWidth)
                                                            .height(2.8.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (selected) {
                                                                    mode.accentColor.copy(alpha = indicatorPulseAlpha)
                                                                } else {
                                                                    Color.Transparent
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                        }

                                        if (!narrowWidth) {
                                            val updatedLabel = remember(weatherSnapshot.updatedAtMillis, clock.use24HourFormat) {
                                                DateTimeUtils.formatClockWithPeriod(
                                                    millis = weatherSnapshot.updatedAtMillis,
                                                    use24HourFormat = clock.use24HourFormat,
                                                    showSeconds = false
                                                )
                                            }
                                            val riseFmt = remember(weatherSnapshot.sunriseToday, clock.use24HourFormat) {
                                                DateTimeUtils.formatHmString(weatherSnapshot.sunriseToday, clock.use24HourFormat, includePeriod = false)
                                            }
                                            val setFmt = remember(weatherSnapshot.sunsetToday, clock.use24HourFormat) {
                                                DateTimeUtils.formatHmString(weatherSnapshot.sunsetToday, clock.use24HourFormat, includePeriod = false)
                                            }
                                            val isSyncing = (weatherState as? WeatherUiState.Success)?.isRefreshing == true
                                            val sourcePrefix = if (weatherSnapshot.dataSourceLabel.startsWith("Windy")) "Windy · " else ""
                                            val syncSuffix = if (isSyncing) "Atualizando..." else "Atualizado $updatedLabel"
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${sourcePrefix}Sol $riseFmt–$setFmt · UV ${weatherSnapshot.uvIndexNow.roundToInt()} · $syncSuffix",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.End,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false).testTag("weather_meta_updated")
                                            )
                                        }
                                    }

                                    WeatherHourlyChart(
                                        points = chartSlice,
                                        mode = selectedChartMode,
                                        chartHeight = dynamicChartHeight,
                                        use24HourFormat = clock.use24HourFormat,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("weather_chart_mode_${selectedChartMode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    // 4. Google Weather 7-Day Forecast Strip
                    val days = weatherSnapshot.daily7.take(if (narrowWidth) 5 else 7)
                    if (days.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (tightLayout) 6.dp else 8.dp)
                        ) {
                            days.forEachIndexed { idx, d ->
                                val isSelected = idx == safeDayIdx
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        hideBackdrop -> Color.Transparent
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.44f)
                                    },
                                    border = when {
                                        isSelected -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
                                        hideBackdrop -> null
                                        else -> BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedDayIndex = idx }
                                        .testTag("weather_day_card_$idx")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(
                                            vertical = if (ultraTight) 4.dp else if (tightLayout) 6.dp else 8.dp,
                                            horizontal = 3.dp
                                        ),
                                        verticalArrangement = Arrangement.spacedBy(if (ultraTight) 2.dp else 3.dp)
                                    ) {
                                        Text(
                                            text = d.dayLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        AnimatedWeatherIcon(
                                            weatherCode = d.weatherCode,
                                            isDay = true,
                                            size = if (ultraTight) 20.dp else if (tightLayout) 24.dp else 28.dp,
                                            animated = slide.weatherAnimated && !sleepModeActive
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${d.maxTempC.roundToInt()}°",
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = OutfitFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = "${d.minTempC.roundToInt()}°",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = OutfitFontFamily,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (weatherState is WeatherUiState.Loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(30.dp))
                    Text("Carregando previsão e alertas Defesa Civil...", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Aguardando dados do clima pela internet...",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun GoogleHeroMetricLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CivilDefenseTickerBar(
    alert: WeatherAlert,
    sleepModeActive: Boolean,
    compact: Boolean = false
) {
    val isSevere = alert.severity == AlertSeverity.SEVERE
    val alertColor = if (isSevere) Color(0xFFDC2626) else Color(0xFFEA580C)
    val tickerText = remember(alert) {
        buildString {
            append(alert.title)
            if (alert.startedLabel.isNotBlank()) {
                append("  •  Início: ${alert.startedLabel}")
            }
            if (alert.expiresLabel.isNotBlank()) {
                append("  •  ${alert.expiresLabel}")
            }
            if (alert.description.isNotBlank()) {
                append("  •  ${alert.description}")
            }
            if (alert.instruction.isNotBlank()) {
                append("  •  ${alert.instruction}")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = alertColor.copy(alpha = if (sleepModeActive) 0.16f else 0.22f),
        border = BorderStroke(1.dp, alertColor.copy(alpha = 0.72f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 32.dp else 36.dp)
            .testTag("civil_defense_alert_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CivilDefenseShieldIcon(isSevere = isSevere, size = 20.dp)
            Surface(
                shape = CircleShape,
                color = alertColor.copy(alpha = 0.90f)
            ) {
                Text(
                    text = if (isSevere) "DEFESA CIVIL" else "AVISO",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            if (alert.startedLabel.isNotBlank()) {
                Text(
                    text = "Início ${alert.startedLabel}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (LocalSmartDeckColors.current.isLightSurface) alertColor else Color(0xFFFECACA),
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.testTag("civil_defense_start_date")
                )
            }
            Text(
                text = tickerText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (LocalSmartDeckColors.current.isLightSurface) alertColor else Color(0xFFFEE2E2),
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(iterations = Int.MAX_VALUE)
                    .testTag("civil_defense_marquee_text")
            )
        }
    }
}

@Composable
private fun TemperatureTrendTickerBar(
    trend: TemperatureTrendInfo,
    compact: Boolean = false
) {
    val accentColor = if (trend.isCooling) Color(0xFF38BDF8) else Color(0xFFF59E0B)
    val icon = if (trend.isCooling) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 30.dp else 34.dp)
            .testTag("weather_temp_trend_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = trend.message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .basicMarquee(iterations = Int.MAX_VALUE)
            )
        }
    }
}
