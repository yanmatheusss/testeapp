package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SatelliteAlt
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.Coil
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.core.DateTimeUtils
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SatelliteMapStyle
import com.example.data.remote.weather.SatelliteFrame
import com.example.data.remote.weather.SatelliteTileMath
import com.example.data.remote.weather.WeatherSnapshot
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SoraFontFamily
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.SatelliteUiState
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private enum class SatelliteWindowRange(val id: String, val label: String, val spanMs: Long) {
    H1("1h", "1h", 90L * 60_000L),
    H6("6h", "6h", 6L * 3_600_000L),
    H24("24h", "24h", 24L * 3_600_000L)
}

/**
 * Native Jetpack Compose Animated Infrared Satellite Map:
 * - Zero WebView: renders crisp georeferenced XYZ tiles directly in Compose.
 * - 3-layer stack matching the user's dark-gray Infrared reference:
 *     1) Esri World Dark Gray Base (muted charcoal terrain)
 *     2) SSEC RealEarth GOES-East / Global IR timestamped cloud frames (double-buffered for zero-flicker animation)
 *     3) Esri World Dark Gray Reference (city names, highways & borders sharp ABOVE clouds)
 * - Exact-center pulsing blue pin, interactive Play/Pause, 1h/6h/24h range filter,
 *   live moving timestamp pill ("14:13 · há 41 min"), and 1-minute auto-sync.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SatelliteLiveSlideContent(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    satelliteState: SatelliteUiState,
    weatherSnapshot: WeatherSnapshot?,
    sleepModeActive: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier,
    mapStyle: String = SatelliteMapStyle.INFRA.id,
    zoomLevel: Int = 10,
    windyModel: String = "gfs",
    frameCycleIntervalMs: Long = 850L,
    onSelectMapStyle: (String) -> Unit = {},
    onSelectZoomLevel: (Int) -> Unit = {}
) {
    val snapshot = when (satelliteState) {
        is SatelliteUiState.Success -> satelliteState.snapshot
        is SatelliteUiState.Error -> satelliteState.cached
        else -> null
    }
    val hideBackdrop = LocalHideContentBackdrop.current
    var activeStyle by remember(mapStyle) { mutableStateOf(SatelliteTileMath.normalizeOverlay(mapStyle)) }
    var activeZoom by remember(zoomLevel) { mutableIntStateOf(zoomLevel.coerceIn(4, 13)) }
    var selectedRange by remember { mutableStateOf(SatelliteWindowRange.H1) }
    var isPlaying by remember(slide.weatherAnimated) { mutableStateOf(slide.weatherAnimated) }

    val allFrames = snapshot?.frames.orEmpty()
    val filteredFrames = remember(allFrames, selectedRange) {
        if (allFrames.isEmpty()) {
            emptyList()
        } else {
            val newestMs = allFrames.maxOf { it.timestampMs }
            val cutoff = newestMs - selectedRange.spanMs
            val inWindow = allFrames.filter { it.timestampMs >= cutoff }
            when (selectedRange) {
                SatelliteWindowRange.H1 -> {
                    if (inWindow.size >= 4) inWindow else allFrames.takeLast(minOf(6, allFrames.size))
                }
                SatelliteWindowRange.H6 -> {
                    if (inWindow.size >= 4) inWindow else allFrames.takeLast(minOf(12, allFrames.size))
                }
                SatelliteWindowRange.H24 -> allFrames
            }
        }
    }

    var selectedFrameIdx by remember(filteredFrames.size, snapshot?.fetchedAtMillis, selectedRange) {
        mutableIntStateOf(0)
    }
    var previousFrameIdx by remember(filteredFrames.size, snapshot?.fetchedAtMillis, selectedRange) {
        mutableIntStateOf(0)
    }

    LaunchedEffect(filteredFrames.size, isPlaying, sleepModeActive, frameCycleIntervalMs) {
        if (filteredFrames.size > 1 && isPlaying && !sleepModeActive && frameCycleIntervalMs > 0L) {
            while (true) {
                val isLast = selectedFrameIdx >= filteredFrames.size - 1
                delay(if (isLast) (frameCycleIntervalMs + 700L) else frameCycleIntervalMs)
                previousFrameIdx = selectedFrameIdx
                selectedFrameIdx = (selectedFrameIdx + 1) % filteredFrames.size
            }
        }
    }

    val effectiveLat = snapshot?.latitude ?: weatherSnapshot?.latitude ?: -23.5505
    val effectiveLon = snapshot?.longitude ?: weatherSnapshot?.longitude ?: -46.6333
    val effectiveCity = snapshot?.cityName ?: weatherSnapshot?.cityName ?: "São Paulo"
    val maxSatZoom = snapshot?.maxSatZoom ?: 8
    val productId = snapshot?.productId ?: SatelliteTileMath.candidateProductsFor(activeStyle, effectiveLat, effectiveLon).first()

    val safeFrameIdx = if (filteredFrames.isEmpty()) 0 else selectedFrameIdx.coerceIn(0, filteredFrames.lastIndex)
    val safePrevIdx = if (filteredFrames.isEmpty()) 0 else previousFrameIdx.coerceIn(0, filteredFrames.lastIndex)
    val activeFrame: SatelliteFrame? = filteredFrames.getOrNull(safeFrameIdx)
    val previousFrame: SatelliteFrame? = filteredFrames.getOrNull(safePrevIdx)

    val cloudPct = snapshot?.currentCloudCoverPercent ?: weatherSnapshot?.cloudCoverPercent
    val frameTimeLabel = remember(activeFrame?.timestampMs, clock.use24HourFormat) {
        activeFrame?.let {
            DateTimeUtils.formatClockWithPeriod(
                millis = it.timestampMs,
                use24HourFormat = clock.use24HourFormat,
                showSeconds = false
            )
        }
    }
    val relativeAgeLabel = remember(activeFrame?.timestampMs, snapshot?.fetchedAtMillis) {
        activeFrame?.let { frame ->
            val refMs = maxOf(System.currentTimeMillis(), snapshot?.fetchedAtMillis ?: 0L)
            val diffMin = ((refMs - frame.timestampMs) / 60_000L).coerceAtLeast(0L)
            when {
                diffMin <= 2L -> "agora"
                diffMin < 60L -> "há ${diffMin}m"
                else -> {
                    val h = diffMin / 60L
                    val m = diffMin % 60L
                    if (m == 0L) "há ${h}h" else "há ${h}h${m.toString().padStart(2, '0')}"
                }
            }
        }
    }
    val lastSyncLabel = remember(snapshot?.fetchedAtMillis, clock.use24HourFormat) {
        snapshot?.fetchedAtMillis?.let {
            DateTimeUtils.formatClockWithPeriod(
                millis = it,
                use24HourFormat = clock.use24HourFormat,
                showSeconds = false
            )
        }
    }

    SmartGlassCard(modifier = modifier.fillMaxSize().testTag("satellite_live_slide")) {
        if (snapshot != null || weatherSnapshot != null || satelliteState !is SatelliteUiState.Loading) {
            val clockLabel = remember(clock.use24HourFormat, clock.timeHm, clock.periodLabel) {
                buildString {
                    append(clock.timeHm)
                    if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
                        append(" ${clock.periodLabel}")
                    }
                }
            }
            val coordsLabel = remember(effectiveLat, effectiveLon) {
                String.format(Locale.US, "%.2f°, %.2f°", effectiveLat, effectiveLon)
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 8.dp)
            ) {
                // Header: Title + City + Layer Switcher + Zoom + Live Clock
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
                        Icon(
                            imageVector = Icons.Rounded.SatelliteAlt,
                            contentDescription = "Satélite Infravermelho",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(if (compactHeight) 20.dp else 24.dp)
                        )
                        Column {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = if (activeStyle == SatelliteMapStyle.IR_MONO.id) {
                                        "Satélite Nuvens IR"
                                    } else {
                                        "Satélite · Infra (INF)"
                                    },
                                    style = (if (compactHeight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                                        fontFamily = SoraFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFEA580C).copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, Color(0xFFFB923C).copy(alpha = 0.65f)),
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                ) {
                                    Text(
                                        text = if (isPlaying && !sleepModeActive) "INFRA · 1 MIN" else "PAUSADO",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFDBA74),
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            val syncSuffix = lastSyncLabel?.let { " · Sync $it" }.orEmpty()
                            val satShort = when {
                                productId.startsWith("G19", true) -> "GOES-19"
                                productId.startsWith("G16", true) -> "GOES-16"
                                else -> "Global IR"
                            }
                            Text(
                                text = "$effectiveCity ($coordsLabel) · $satShort · Zoom ${activeZoom}x$syncSuffix",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Layer switcher (Infra colorized vs IR Mono gray clouds)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    SatelliteMapStyle.INFRA.id to "Infra",
                                    SatelliteMapStyle.IR_MONO.id to "Nuvens IR"
                                ).forEach { (id, label) ->
                                    val selected = activeStyle == id
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (selected) {
                                            if (id == SatelliteMapStyle.INFRA.id) Color(0xFFC2410C) else MaterialTheme.colorScheme.primary
                                        } else Color.Transparent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                activeStyle = id
                                                onSelectMapStyle(id)
                                            }
                                            .testTag("satellite_style_$id")
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Zoom controls
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val next = (activeZoom - 1).coerceIn(4, 13)
                                            activeZoom = next
                                            onSelectZoomLevel(next)
                                        }
                                        .testTag("satellite_zoom_out"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Diminuir zoom", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "${activeZoom}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            val next = (activeZoom + 1).coerceIn(4, 13)
                                            activeZoom = next
                                            onSelectZoomLevel(next)
                                        }
                                        .testTag("satellite_zoom_in"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Aumentar zoom", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        // Clock & Optional Windy Cloud/Temp readout
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = clockLabel,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("satellite_live_timestamp")
                            )
                            val cloudNote = cloudPct?.let { "Nuvens $it%" }
                            val tempVal = snapshot?.currentTempC ?: weatherSnapshot?.currentTempC
                            val tempNote = tempVal?.let { "${it.roundToInt()}°C" }
                            val summaryLine = listOfNotNull(cloudNote, tempNote).joinToString(" · ")
                            if (summaryLine.isNotBlank()) {
                                Text(
                                    text = summaryLine,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Native Multi-Layer Animated Satellite Map Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF2E343D).copy(alpha = if (hideBackdrop) 0.55f else 0.94f))
                        .testTag("satellite_live_map")
                ) {
                    NativeAnimatedSatelliteMap(
                        latitude = effectiveLat,
                        longitude = effectiveLon,
                        displayZoom = activeZoom,
                        maxSatZoom = maxSatZoom,
                        activeFrame = activeFrame ?: SatelliteFrame(
                            timestampMs = System.currentTimeMillis(),
                            dateYmd = "",
                            timeHms = "",
                            productId = productId,
                            isLatestFallback = true
                        ),
                        previousFrame = previousFrame,
                        allLoopFrames = filteredFrames,
                        sleepModeActive = sleepModeActive,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Exact-center pulsing blue city pin
                    val pinTransition = rememberInfiniteTransition(label = "sat_pin_pulse")
                    val pulseScale by pinTransition.animateFloat(
                        initialValue = 0.88f,
                        targetValue = 1.48f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "sat_pin_scale"
                    )
                    val activePulse = if (!sleepModeActive && isPlaying) pulseScale else 1.0f

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                            .testTag("satellite_live_pin"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size((20f * activePulse).dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8).copy(alpha = 0.34f))
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0EA5E9),
                            border = BorderStroke(2.dp, Color.White),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(12.dp)
                        ) {}
                    }

                    // Bottom Floating Timeline & Infra Legend Bar (Matching Reference Screenshot)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Left + Center Player Dock
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (hideBackdrop) Color(0xFF0F172A).copy(alpha = 0.58f) else Color(0xFF0F172A).copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Play / Pause Button
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF1E293B),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { isPlaying = !isPlaying }
                                        .testTag("satellite_play_pause")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (isPlaying) "Pausar animação" else "Iniciar animação",
                                            tint = Color(0xFFF8FAFC),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // 1h / 6h / 24h selector
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SatelliteWindowRange.entries.forEach { range ->
                                        val isRangeSelected = selectedRange == range
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isRangeSelected) Color(0xFFD97706) else Color.White.copy(alpha = 0.08f),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { selectedRange = range }
                                                .testTag("satellite_range_${range.id}")
                                        ) {
                                            Text(
                                                text = range.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isRangeSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                // Moving active timestamp pill + clickable frame timeline dots
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val timeDisplay = if (snapshot?.hasLiveTimestamps == false) {
                                        "Ao vivo · Última captura"
                                    } else {
                                        listOfNotNull(frameTimeLabel, relativeAgeLabel).joinToString(" · ")
                                            .ifBlank { "Sincronizando..." }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFD97706),
                                        modifier = Modifier.testTag("satellite_active_frame_info")
                                    ) {
                                        Text(
                                            text = timeDisplay,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }

                                    if (filteredFrames.size > 1) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            filteredFrames.forEachIndexed { idx, _ ->
                                                val isActive = idx == safeFrameIdx
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = if (isActive) 16.dp else 7.dp, height = 6.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isActive) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.35f)
                                                        )
                                                        .clickable {
                                                            previousFrameIdx = safeFrameIdx
                                                            selectedFrameIdx = idx
                                                        }
                                                        .testTag("satellite_frame_dot_$idx")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom-Right Kelvin Infrared Scale Legend & Wind Metrics
                        if (!compactHeight) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val frameWind = snapshot?.currentWindSpeedKmh ?: weatherSnapshot?.windSpeedKmh
                                val frameHumidity = weatherSnapshot?.humidityPercent
                                if (cloudPct != null || frameWind != null || frameHumidity != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF0F172A).copy(alpha = 0.76f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                                    ) {
                                        AnimatedContent(
                                            targetState = Triple(cloudPct, frameHumidity, frameWind?.roundToInt()),
                                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(200)) },
                                            label = "sat_hud_metrics"
                                        ) { (cPct, humPct, windInt) ->
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                cPct?.let { pct ->
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Color(0xFFE2E8F0), modifier = Modifier.size(13.dp))
                                                        Text("$pct%", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                                    }
                                                }
                                                humPct?.let { hum ->
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(13.dp))
                                                        Text("$hum%", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                                    }
                                                }
                                                windInt?.let { wind ->
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Icon(Icons.Rounded.Air, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(13.dp))
                                                        Text("$wind km/h", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (activeStyle == SatelliteMapStyle.INFRA.id) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFF0F172A).copy(alpha = 0.80f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                        modifier = Modifier.testTag("satellite_kelvin_legend")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    Brush.horizontalGradient(
                                                        colors = listOf(
                                                            Color(0xFF334155),
                                                            Color(0xFF2563EB),
                                                            Color(0xFF06B6D4),
                                                            Color(0xFF22C55E),
                                                            Color(0xFFEAB308),
                                                            Color(0xFFF97316),
                                                            Color(0xFFDC2626)
                                                        )
                                                    )
                                                )
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                listOf("K", "240", "230", "220", "210", "200").forEach { kLabel ->
                                                    Text(
                                                        text = kLabel,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    Text("Sincronizando satélite infravermelho...", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun NativeAnimatedSatelliteMap(
    latitude: Double,
    longitude: Double,
    displayZoom: Int,
    maxSatZoom: Int,
    activeFrame: SatelliteFrame,
    previousFrame: SatelliteFrame?,
    allLoopFrames: List<SatelliteFrame>,
    sleepModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val safeDisplayZoom = displayZoom.coerceIn(4, 13)
    val satZoom = safeDisplayZoom.coerceAtMost(maxSatZoom.coerceIn(6, 8))
    val satScale = 1 shl (safeDisplayZoom - satZoom)

    val (baseCx, baseCy) = remember(latitude, longitude, safeDisplayZoom) {
        SatelliteTileMath.exactMercatorTileCoords(latitude, longitude, safeDisplayZoom)
    }
    val (satCx, satCy) = remember(latitude, longitude, satZoom) {
        SatelliteTileMath.exactMercatorTileCoords(latitude, longitude, satZoom)
    }

    BoxWithConstraints(modifier = modifier.clip(RoundedCornerShape(16.dp))) {
        val viewW = with(density) { maxWidth.toPx() }
        val viewH = with(density) { maxHeight.toPx() }
        val baseTilePx = with(density) { 256.dp.toPx() }
        val satTilePx = baseTilePx * satScale

        val baseTileCount = 1 shl safeDisplayZoom
        val minBaseTx = floor(baseCx - (viewW / 2f) / baseTilePx).toInt()
        val maxBaseTx = ceil(baseCx + (viewW / 2f) / baseTilePx).toInt() - 1
        val minBaseTy = floor(baseCy - (viewH / 2f) / baseTilePx).toInt().coerceIn(0, baseTileCount - 1)
        val maxBaseTy = (ceil(baseCy + (viewH / 2f) / baseTilePx).toInt() - 1).coerceIn(0, baseTileCount - 1)

        val satTileCount = 1 shl satZoom
        val minSatTx = floor(satCx - (viewW / 2f) / satTilePx).toInt()
        val maxSatTx = ceil(satCx + (viewW / 2f) / satTilePx).toInt() - 1
        val minSatTy = floor(satCy - (viewH / 2f) / satTilePx).toInt().coerceIn(0, satTileCount - 1)
        val maxSatTy = (ceil(satCy + (viewH / 2f) / satTilePx).toInt() - 1).coerceIn(0, satTileCount - 1)

        // Pre-warm every frame in the visible satellite grid so playback never flickers
        LaunchedEffect(allLoopFrames, minSatTx, maxSatTx, minSatTy, maxSatTy, satZoom) {
            if (allLoopFrames.isEmpty()) return@LaunchedEffect
            val loader = Coil.imageLoader(context)
            allLoopFrames.forEach { frame ->
                for (tx in minSatTx..maxSatTx) {
                    for (ty in minSatTy..maxSatTy) {
                        val url = SatelliteTileMath.satelliteTileUrl(
                            productId = frame.productId,
                            dateYmd = frame.dateYmd,
                            timeHms = frame.timeHms,
                            zoom = satZoom,
                            tileX = tx,
                            tileY = ty,
                            isLatestFallback = frame.isLatestFallback
                        )
                        loader.enqueue(
                            ImageRequest.Builder(context)
                                .data(url)
                                .memoryCachePolicy(CachePolicy.ENABLED)
                                .diskCachePolicy(CachePolicy.ENABLED)
                                .build()
                        )
                    }
                }
            }
        }

        // Layer 1: Muted Gray Earth Base Map (Esri World Dark Gray Base)
        val baseTileSizeDp = 256.dp
        for (tx in minBaseTx..maxBaseTx) {
            for (ty in minBaseTy..maxBaseTy) {
                val offsetX = ((viewW / 2f) + (tx - baseCx) * baseTilePx).roundToInt()
                val offsetY = ((viewH / 2f) + (ty - baseCy) * baseTilePx).roundToInt()
                val tileUrl = SatelliteTileMath.baseMapTileUrl(safeDisplayZoom, tx, ty)
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(tileUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .size(baseTileSizeDp + 1.dp)
                )
            }
        }

        // Layer 2: Double-Buffered Animated SSEC RealEarth Infrared Satellite Clouds
        val cloudAlpha = if (sleepModeActive) 0.56f else 0.78f
        val satTileSizeDp = with(density) { satTilePx.toDp() } + 1.dp

        if (previousFrame != null && (previousFrame.dateYmd != activeFrame.dateYmd || previousFrame.timeHms != activeFrame.timeHms)) {
            SatelliteTileGridLayer(
                frame = previousFrame,
                satZoom = satZoom,
                satCx = satCx,
                satCy = satCy,
                viewW = viewW,
                viewH = viewH,
                satTilePx = satTilePx,
                satTileSizeDp = satTileSizeDp,
                minTx = minSatTx,
                maxTx = maxSatTx,
                minTy = minSatTy,
                maxTy = maxSatTy,
                alpha = cloudAlpha * 0.92f
            )
        }

        SatelliteTileGridLayer(
            frame = activeFrame,
            satZoom = satZoom,
            satCx = satCx,
            satCy = satCy,
            viewW = viewW,
            viewH = viewH,
            satTilePx = satTilePx,
            satTileSizeDp = satTileSizeDp,
            minTx = minSatTx,
            maxTx = maxSatTx,
            minTy = minSatTy,
            maxTy = maxSatTy,
            alpha = cloudAlpha
        )

        // Layer 3: Crisp City Labels, Highways & Borders Drawn ABOVE Clouds (Esri Dark Gray Reference)
        val labelAlpha = if (sleepModeActive) 0.65f else 0.96f
        for (tx in minBaseTx..maxBaseTx) {
            for (ty in minBaseTy..maxBaseTy) {
                val offsetX = ((viewW / 2f) + (tx - baseCx) * baseTilePx).roundToInt()
                val offsetY = ((viewH / 2f) + (ty - baseCy) * baseTilePx).roundToInt()
                val labelUrl = SatelliteTileMath.labelOverlayTileUrl(safeDisplayZoom, tx, ty)
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(labelUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .size(baseTileSizeDp + 1.dp)
                        .alpha(labelAlpha)
                )
            }
        }

        if (sleepModeActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.38f))
            )
        }
    }
}

@Composable
private fun SatelliteTileGridLayer(
    frame: SatelliteFrame,
    satZoom: Int,
    satCx: Double,
    satCy: Double,
    viewW: Float,
    viewH: Float,
    satTilePx: Float,
    satTileSizeDp: androidx.compose.ui.unit.Dp,
    minTx: Int,
    maxTx: Int,
    minTy: Int,
    maxTy: Int,
    alpha: Float
) {
    val context = LocalContext.current
    for (tx in minTx..maxTx) {
        for (ty in minTy..maxTy) {
            val offsetX = ((viewW / 2f) + (tx - satCx) * satTilePx).roundToInt()
            val offsetY = ((viewH / 2f) + (ty - satCy) * satTilePx).roundToInt()
            val satUrl = SatelliteTileMath.satelliteTileUrl(
                productId = frame.productId,
                dateYmd = frame.dateYmd,
                timeHms = frame.timeHms,
                zoom = satZoom,
                tileX = tx,
                tileY = ty,
                isLatestFallback = frame.isLatestFallback
            )
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(satUrl)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(160)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(satTileSizeDp)
                    .alpha(alpha)
            )
        }
    }
}
