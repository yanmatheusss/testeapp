package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.prefs.GadgetPosition
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SlideScreenType
import com.example.data.remote.server.LanServerState
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.data.repository.AlexaConnectionState
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.MetricChip
import com.example.ui.components.SmartGlassCard
import com.example.ui.components.StyledClockDisplay
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.WeatherUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val SlowSilkyEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun DashboardScreen(
    clock: ClockUiState,
    settings: PanelSettings,
    weatherState: WeatherUiState,
    lanServerState: LanServerState,
    calendarEvents: List<CalendarEventEntity>,
    alexaState: AlexaConnectionState,
    onOpenIpGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enabledSlides = remember(settings.slideConfigs) {
        settings.slideConfigs
            .filter { it.enabled }
            .sortedBy { it.slot }
            .ifEmpty { listOf(PanelSettings.defaultSlides().first()) }
    }

    var currentIndex by remember(enabledSlides) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, enabledSlides.lastIndex)
    val activeSlide = enabledSlides[safeIndex]

    // Jump smoothly if Web UI requests previewing a specific slide slot
    LaunchedEffect(lanServerState.slideFocusNonce) {
        val reqSlot = lanServerState.requestedSlideSlot
        if (reqSlot != null && lanServerState.slideFocusNonce > 0L) {
            val foundIdx = enabledSlides.indexOfFirst { it.slot == reqSlot }
            if (foundIdx >= 0) {
                currentIndex = foundIdx
            }
        }
    }

    // Automatic slide rotation on the phone
    LaunchedEffect(enabledSlides, settings.slideshowAutoRotate, safeIndex) {
        if (settings.slideshowAutoRotate && enabledSlides.size > 1) {
            val waitMs = activeSlide.durationSeconds.coerceIn(10, 3600) * 1000L
            delay(waitMs)
            currentIndex = (safeIndex + 1) % enabledSlides.size
        }
    }

    val weatherSnapshot = when (weatherState) {
        is WeatherUiState.Success -> weatherState.snapshot
        is WeatherUiState.Error -> weatherState.cached
        else -> null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val isWide = maxWidth >= 520.dp || isLandscape
        val compactHeight = maxHeight < 460.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isWide) 22.dp else 14.dp,
                    vertical = if (compactHeight) 10.dp else 16.dp
                )
        ) {
            // Slow, silky, cinematic crossfade + subtle glide + gentle scale transition
            AnimatedContent(
                targetState = activeSlide,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 1550, easing = SlowSilkyEasing)) +
                        slideInHorizontally(animationSpec = tween(durationMillis = 1550, easing = SlowSilkyEasing)) { w ->
                            (w * 0.06f).toInt()
                        } +
                        scaleIn(
                            initialScale = 0.98f,
                            animationSpec = tween(durationMillis = 1550, easing = SlowSilkyEasing)
                        )) togetherWith
                        (fadeOut(animationSpec = tween(durationMillis = 1250, easing = SlowSilkyEasing)) +
                            slideOutHorizontally(animationSpec = tween(durationMillis = 1250, easing = SlowSilkyEasing)) { w ->
                                -(w * 0.05f).toInt()
                            } +
                            scaleOut(
                                targetScale = 0.985f,
                                animationSpec = tween(durationMillis = 1250, easing = SlowSilkyEasing)
                            ))
                },
                label = "slow_smooth_slide_transition",
                modifier = Modifier.fillMaxSize()
            ) { slide ->
                SlideStageLayout(
                    slide = slide,
                    clock = clock,
                    settings = settings,
                    weatherState = weatherState,
                    weatherSnapshot = weatherSnapshot,
                    calendarEvents = calendarEvents,
                    alexaState = alexaState,
                    isWide = isWide,
                    compactHeight = compactHeight
                )
            }

            // ONLY ONE discreet button on the entire phone screen: shows IP & How-To Guide
            IconButton(
                onClick = onOpenIpGuide,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .alpha(0.38f)
                    .testTag("dashboard_discreet_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Ver IP e como configurar",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(19.dp)
                )
            }

            // Read-only animated pill indicator for active rotating slide
            if (enabledSlides.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    enabledSlides.forEachIndexed { idx, _ ->
                        val active = idx == safeIndex
                        val pillWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 6.dp,
                            animationSpec = tween(durationMillis = 700, easing = SlowSilkyEasing),
                            label = "slide_pill_width"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(pillWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideStageLayout(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    settings: PanelSettings,
    weatherState: WeatherUiState,
    weatherSnapshot: WeatherSnapshot?,
    calendarEvents: List<CalendarEventEntity>,
    alexaState: AlexaConnectionState,
    isWide: Boolean,
    compactHeight: Boolean
) {
    val hasGadgets = slide.gadgetIds.isNotEmpty()
    val position = slide.gadgetPosition

    val mainContent: @Composable (Modifier) -> Unit = { mod ->
        Box(modifier = mod, contentAlignment = Alignment.Center) {
            when (slide.screenType) {
                SlideScreenType.CLOCK_WEATHER -> {
                    ClockAndWeatherMainView(
                        slide = slide,
                        clock = clock,
                        showSeconds = settings.showSecondsInClock,
                        weatherState = weatherState,
                        weatherSnapshot = weatherSnapshot,
                        isWide = isWide,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.PHOTO_GIF -> {
                    PhotoGifSlideContent(
                        slide = slide,
                        clock = clock,
                        showSeconds = settings.showSecondsInClock,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.CALENDAR -> {
                    CalendarSlideContent(
                        clock = clock,
                        showSeconds = settings.showSecondsInClock,
                        calendarEvents = calendarEvents,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.CLOCK_ONLY -> {
                    StyledClockDisplay(
                        clock = clock,
                        style = slide.clockStyle,
                        showSeconds = settings.showSecondsInClock,
                        compactHeight = compactHeight,
                        showDate = true,
                        centered = true
                    )
                }
                SlideScreenType.ALEXA_ACTIVE -> {
                    AlexaActiveSlideContent(
                        settings = settings,
                        alexaState = alexaState,
                        compactHeight = compactHeight
                    )
                }
            }
        }
    }

    val gadgetsHorizontal = position == GadgetPosition.TOP || position == GadgetPosition.BOTTOM || !isWide
    val gadgetSection: @Composable (Modifier) -> Unit = { mod ->
        SlideGadgetRack(
            gadgetIds = slide.gadgetIds,
            horizontal = gadgetsHorizontal,
            weatherSnapshot = weatherSnapshot,
            calendarEvents = calendarEvents,
            alexaState = alexaState,
            modifier = mod
        )
    }

    if (!hasGadgets) {
        mainContent(Modifier.fillMaxSize())
        return
    }

    when {
        position == GadgetPosition.TOP || (!isWide && position != GadgetPosition.BOTTOM) -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                gadgetSection(Modifier.fillMaxWidth())
                mainContent(Modifier.weight(1f).fillMaxWidth())
            }
        }
        position == GadgetPosition.BOTTOM -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                mainContent(Modifier.weight(1f).fillMaxWidth())
                gadgetSection(Modifier.fillMaxWidth())
            }
        }
        position == GadgetPosition.LEFT -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                gadgetSection(Modifier.weight(0.55f))
                mainContent(Modifier.weight(1.25f))
            }
        }
        else -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                mainContent(Modifier.weight(1.25f))
                gadgetSection(Modifier.weight(0.55f))
            }
        }
    }
}

@Composable
private fun ClockAndWeatherMainView(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    showSeconds: Boolean,
    weatherState: WeatherUiState,
    weatherSnapshot: WeatherSnapshot?,
    isWide: Boolean,
    compactHeight: Boolean
) {
    val isOfflineFallback = weatherState is WeatherUiState.Error
    val isRefreshing = (weatherState as? WeatherUiState.Success)?.isRefreshing == true
    val updatedLabel = remember(weatherSnapshot?.updatedAtMillis) {
        weatherSnapshot?.updatedAtMillis?.let {
            SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(Date(it))
        }
    }

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(if (compactHeight) 16.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.05f), verticalArrangement = Arrangement.Center) {
                StyledClockDisplay(
                    clock = clock,
                    style = slide.clockStyle,
                    showSeconds = showSeconds,
                    compactHeight = compactHeight,
                    showDate = true,
                    centered = false
                )
                Spacer(modifier = Modifier.height(10.dp))
                WeatherStatusBadge(updatedLabel, isOfflineFallback, isRefreshing)
            }

            SmartGlassCard(modifier = Modifier.weight(0.95f).testTag("clean_home_weather_card")) {
                MainWeatherCardBody(weatherSnapshot, weatherState, compactHeight)
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            StyledClockDisplay(
                clock = clock,
                style = slide.clockStyle,
                showSeconds = showSeconds,
                compactHeight = compactHeight,
                showDate = true,
                centered = true
            )
            WeatherStatusBadge(updatedLabel, isOfflineFallback, isRefreshing)
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("clean_home_weather_card")) {
                MainWeatherCardBody(weatherSnapshot, weatherState, compactHeight)
            }
        }
    }
}

@Composable
private fun WeatherStatusBadge(
    updatedLabel: String?,
    isOffline: Boolean,
    isRefreshing: Boolean
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = if (isOffline) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = if (isOffline) StatusWarning else StatusSuccess,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = when {
                    isOffline && updatedLabel != null -> "Modo salvo · $updatedLabel"
                    updatedLabel != null -> "Clima 1 min · $updatedLabel"
                    else -> "Sincronizando clima..."
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MainWeatherCardBody(
    snapshot: WeatherSnapshot?,
    weatherState: WeatherUiState,
    compactHeight: Boolean
) {
    if (snapshot != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnimatedWeatherIcon(snapshot.weatherCode, snapshot.isDay, size = if (compactHeight) 52.dp else 64.dp)
                Column {
                    Text(
                        text = "${snapshot.currentTempC.roundToInt()}°C",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = WeatherMapper.describeWmoCode(snapshot.weatherCode),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text(snapshot.cityName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("Sensação ${snapshot.feelsLikeC.roundToInt()}°C", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(modifier = Modifier.height(if (compactHeight) 8.dp else 12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricChip(Icons.Rounded.WaterDrop, "Umidade", "${snapshot.humidityPercent}%", Modifier.weight(1f))
            MetricChip(Icons.Rounded.Umbrella, "Chuva", "${snapshot.rainProbabilityNow}%", Modifier.weight(1f))
            MetricChip(Icons.Rounded.Air, "Vento", "${snapshot.windSpeedKmh.roundToInt()} km/h", Modifier.weight(1f))
        }
    } else if (weatherState is WeatherUiState.Loading) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text("Carregando clima...")
        }
    } else {
        Text(
            text = "Aguardando atualização do clima via internet...",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
        )
    }
}
