package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.prefs.ImageFitMode
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SlideGadgetOption
import com.example.data.local.prefs.TextAnimStyle
import com.example.data.remote.weather.AlertSeverity
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.CalendarEmblemIcon
import com.example.ui.components.CivilDefenseShieldIcon
import com.example.ui.components.ClockEmblemIcon
import com.example.ui.components.ClockPeriodBadge
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.MetricChip
import com.example.ui.components.NewsEmblemIcon
import com.example.ui.components.SmartGlassCard
import com.example.ui.components.WeatherAmbientOverlay
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.viewmodel.ClockUiState
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SlideGadgetRack(
    gadgets: List<SlideGadgetOption>,
    horizontal: Boolean,
    clock: ClockUiState,
    showSeconds: Boolean,
    weatherSnapshot: WeatherSnapshot?,
    calendarEvents: List<CalendarEventEntity>,
    newsArticles: List<NewsArticleEntity>,
    newsRotationIndex: Int,
    sleepModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    if (gadgets.isEmpty()) return
    val sleepAlpha = if (sleepModeActive) 0.72f else 1f

    if (horizontal) {
        Row(
            modifier = modifier.fillMaxWidth().alpha(sleepAlpha),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            gadgets.forEach { gadget ->
                key(gadget) {
                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedGadgetEntrance {
                            SingleGadgetCard(
                                gadget = gadget,
                                clock = clock,
                                showSeconds = showSeconds,
                                weatherSnapshot = weatherSnapshot,
                                calendarEvents = calendarEvents,
                                newsArticles = newsArticles,
                                newsRotationIndex = newsRotationIndex,
                                sleepModeActive = sleepModeActive
                            )
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .alpha(sleepAlpha),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            gadgets.forEach { gadget ->
                key(gadget) {
                    AnimatedGadgetEntrance {
                        SingleGadgetCard(
                            gadget = gadget,
                            clock = clock,
                            showSeconds = showSeconds,
                            weatherSnapshot = weatherSnapshot,
                            calendarEvents = calendarEvents,
                            newsArticles = newsArticles,
                            newsRotationIndex = newsRotationIndex,
                            sleepModeActive = sleepModeActive
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedGadgetEntrance(content: @Composable () -> Unit) {
    var visible by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { visible = 1 }
    AnimatedVisibility(
        visible = visible == 1,
        enter = fadeIn(tween(460)) +
            scaleIn(initialScale = 0.92f, animationSpec = tween(480)) +
            slideInVertically(tween(480)) { it / 4 }
    ) {
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SingleGadgetCard(
    gadget: SlideGadgetOption,
    clock: ClockUiState,
    showSeconds: Boolean,
    weatherSnapshot: WeatherSnapshot?,
    calendarEvents: List<CalendarEventEntity>,
    newsArticles: List<NewsArticleEntity>,
    newsRotationIndex: Int,
    sleepModeActive: Boolean
) {
    when (gadget) {
        SlideGadgetOption.CLOCK_MINI -> {
            val hasPeriod = !clock.use24HourFormat && clock.periodLabel.isNotBlank()
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val narrow = maxWidth < 250.dp
                    val clockMaxSp = if (narrow) 34.sp else 44.sp
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                ClockEmblemIcon(size = 22.dp)
                                Text(
                                    text = "Hora Atual",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!narrow) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = clock.fullDate.substringBefore(",").ifBlank { clock.fullDate },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                modifier = Modifier.align(Alignment.Bottom)
                            ) {
                                AutoFitSingleLineText(
                                    text = clock.timeHm,
                                    style = MaterialTheme.typography.displayMedium.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxFontSize = clockMaxSp,
                                    minFontSize = 24.sp
                                )
                                if (showSeconds) {
                                    Text(
                                        text = ":${clock.seconds}",
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = if (narrow) 18.sp else 22.sp,
                                            fontFamily = OutfitFontFamily,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(start = 3.dp, bottom = 4.dp)
                                    )
                                }
                            }
                            if (hasPeriod) {
                                ClockPeriodBadge(
                                    periodLabel = clock.periodLabel,
                                    compact = true,
                                    modifier = Modifier
                                        .align(Alignment.Bottom)
                                        .padding(bottom = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = clock.fullDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        SlideGadgetOption.WEATHER_METRICS -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Métricas do Clima", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                if (weatherSnapshot != null) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth < 300.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MetricChip(Icons.Rounded.WaterDrop, "Umidade", "${weatherSnapshot.humidityPercent}%", Modifier.fillMaxWidth())
                                MetricChip(Icons.Rounded.Umbrella, "Chuva", "${weatherSnapshot.rainProbabilityNow}%", Modifier.fillMaxWidth())
                                MetricChip(Icons.Rounded.Air, "Vento", "${weatherSnapshot.windSpeedKmh.roundToInt()} km/h", Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricChip(Icons.Rounded.WaterDrop, "Umidade", "${weatherSnapshot.humidityPercent}%", Modifier.weight(1f))
                                MetricChip(Icons.Rounded.Umbrella, "Chuva", "${weatherSnapshot.rainProbabilityNow}%", Modifier.weight(1f))
                                MetricChip(Icons.Rounded.Air, "Vento", "${weatherSnapshot.windSpeedKmh.roundToInt()} km/h", Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    Text("Aguardando dados do clima...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.HOURLY_MINI -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Próximas Horas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                val points = weatherSnapshot?.hourly24?.take(5).orEmpty()
                if (points.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        points.forEach { pt ->
                            val hourText = DateTimeUtils.formatHmString(
                                hm24 = pt.hourLabel,
                                use24HourFormat = clock.use24HourFormat,
                                includePeriod = false
                            )
                            val hideBackdrop = LocalHideContentBackdrop.current
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = hourText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = "${pt.temperatureC.roundToInt()}°",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text("Sem previsão horária.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.SUN_UV -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Sol & Índice UV", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                if (weatherSnapshot != null) {
                    val riseFmt = DateTimeUtils.formatHmString(
                        weatherSnapshot.sunriseToday,
                        clock.use24HourFormat,
                        includePeriod = !clock.use24HourFormat
                    )
                    val setFmt = DateTimeUtils.formatHmString(
                        weatherSnapshot.sunsetToday,
                        clock.use24HourFormat,
                        includePeriod = !clock.use24HourFormat
                    )
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        if (maxWidth < 330.dp) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricChip(Icons.Rounded.WbSunny, "UV", "${weatherSnapshot.uvIndexNow.roundToInt()} (${WeatherMapper.uvCategory(weatherSnapshot.uvIndexNow)})", Modifier.fillMaxWidth())
                                MetricChip(Icons.Rounded.WbTwilight, "Sol", "$riseFmt / $setFmt", Modifier.fillMaxWidth())
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricChip(Icons.Rounded.WbSunny, "UV", "${weatherSnapshot.uvIndexNow.roundToInt()} (${WeatherMapper.uvCategory(weatherSnapshot.uvIndexNow)})", Modifier.weight(1f))
                                MetricChip(Icons.Rounded.WbTwilight, "Sol", "$riseFmt / $setFmt", Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    Text("Aguardando dados solares...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.CALENDAR_UPCOMING -> {
            val today = remember { SimpleDateKey.today() }
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CalendarEmblemIcon(dayNumber = today.dayOfMonth, size = 24.dp)
                    Text(
                        text = "Próximos Compromissos",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val todayStart = today.toEpochDayStartMillis()
                val upcoming = calendarEvents.filter { it.dateMillis >= todayStart }.take(2)
                if (upcoming.isEmpty()) {
                    Text("Agenda livre hoje.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    upcoming.forEach { ev ->
                        val formattedTime = DateTimeUtils.formatHmString(
                            hm24 = ev.startTime,
                            use24HourFormat = clock.use24HourFormat,
                            includePeriod = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ev.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        SlideGadgetOption.NEWS_TICKER -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NewsEmblemIcon(size = 24.dp)
                    Text("Notícia em Destaque", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                val safeIdx = if (newsArticles.isEmpty()) 0 else newsRotationIndex % newsArticles.size
                val item = newsArticles.getOrNull(safeIdx)
                if (item != null) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.source} · ${item.pubDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text("Sincronizando notícias locais...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.WEATHER_ANIMATION -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("gadget_weather_animation")) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    if (weatherSnapshot != null && !sleepModeActive) {
                        WeatherAmbientOverlay(
                            weatherCode = weatherSnapshot.weatherCode,
                            isDay = weatherSnapshot.isDay,
                            animated = true,
                            sleepModeActive = false,
                            emphasisMultiplier = 1.15f,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (weatherSnapshot != null) {
                            AnimatedWeatherIcon(
                                weatherCode = weatherSnapshot.weatherCode,
                                isDay = weatherSnapshot.isDay,
                                size = 40.dp,
                                animated = !sleepModeActive
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Atmosfera ao Vivo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${weatherSnapshot.currentTempC.roundToInt()}°C · ${WeatherMapper.describeDetailedStatus(weatherSnapshot)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Chuva ${weatherSnapshot.rainProbabilityNow}% · Vento ${weatherSnapshot.windSpeedKmh.roundToInt()} km/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = "Animação do Tempo aguardando previsão...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        SlideGadgetOption.CD_ALERT_MAP -> {
            val alert = weatherSnapshot?.alerts?.firstOrNull { it.isCivilDefense || it.severity != AlertSeverity.INFO }
            val tint = if (sleepModeActive) Color(0xFF991B1B) else Color(0xFFEF4444)
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("gadget_cd_alert_map")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Mapa do Aviso",
                        style = MaterialTheme.typography.labelLarge,
                        color = tint
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (sleepModeActive) Color(0xFF0A0D12) else Color(0xFF0B1424))
                ) {
                    val lat = weatherSnapshot?.latitude ?: -15.79
                    val lon = weatherSnapshot?.longitude ?: -47.88
                    val pts = alert?.polygonPoints.orEmpty()
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val gridCol = Color.White.copy(alpha = 0.08f)
                        for (i in 1..3) {
                            drawLine(gridCol, Offset(0f, h * i / 4f), Offset(w, h * i / 4f), 1f)
                            drawLine(gridCol, Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), 1f)
                        }
                        if (pts.size >= 3) {
                            val minLat = minOf(pts.minOf { it.first }, lat) - 0.15
                            val maxLat = maxOf(pts.maxOf { it.first }, lat) + 0.15
                            val minLon = minOf(pts.minOf { it.second }, lon) - 0.15
                            val maxLon = maxOf(pts.maxOf { it.second }, lon) + 0.15
                            val latSpan = (maxLat - minLat).coerceAtLeast(0.4)
                            val lonSpan = (maxLon - minLon).coerceAtLeast(0.4)
                            fun toOffset(pLat: Double, pLon: Double): Offset {
                                val x = (((pLon - minLon) / lonSpan) * w).toFloat().coerceIn(8f, w - 8f)
                                val y = (h - (((pLat - minLat) / latSpan) * h)).toFloat().coerceIn(8f, h - 8f)
                                return Offset(x, y)
                            }
                            val polyPath = Path().apply {
                                val first = toOffset(pts.first().first, pts.first().second)
                                moveTo(first.x, first.y)
                                pts.drop(1).forEach { (pLat, pLon) ->
                                    val pt = toOffset(pLat, pLon)
                                    lineTo(pt.x, pt.y)
                                }
                                close()
                            }
                            drawPath(polyPath, tint.copy(alpha = 0.34f))
                            drawPath(polyPath, tint.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
                            val cityOff = toOffset(lat, lon)
                            drawCircle(Color.White, radius = 5f, center = cityOff)
                            drawCircle(tint, radius = 3.5f, center = cityOff)
                        } else if (alert != null) {
                            drawCircle(tint.copy(alpha = 0.28f), radius = h * 0.36f, center = Offset(w / 2f, h / 2f))
                            drawCircle(tint.copy(alpha = 0.85f), radius = h * 0.36f, center = Offset(w / 2f, h / 2f), style = Stroke(width = 2f))
                            drawCircle(Color.White, radius = 4.5f, center = Offset(w / 2f, h / 2f))
                        } else {
                            drawCircle(Color(0xFF10B981).copy(alpha = 0.25f), radius = h * 0.28f, center = Offset(w / 2f, h / 2f))
                            drawCircle(Color(0xFF10B981), radius = 4.5f, center = Offset(w / 2f, h / 2f))
                        }
                    }
                    Text(
                        text = when {
                            alert != null && alert.affectedStatesLabel.isNotBlank() ->
                                "${weatherSnapshot?.cityName.orEmpty()} (${alert.affectedStatesLabel})"
                            alert != null -> "Área em alerta · ${weatherSnapshot?.cityName.orEmpty()}"
                            else -> "Região sem alertas · ${weatherSnapshot?.cityName.orEmpty()}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }

        SlideGadgetOption.CD_DURATION_DAYS -> {
            val alert = weatherSnapshot?.alerts?.firstOrNull { it.isCivilDefense || it.severity != AlertSeverity.INFO }
            val tint = if (sleepModeActive) Color(0xFFB45309) else Color(0xFFF59E0B)
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("gadget_cd_duration_days")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                    Text("Duração do Aviso", style = MaterialTheme.typography.labelLarge, color = tint)
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (alert != null) {
                    Text(
                        text = alert.durationDaysLabel.ifBlank { "Monitoramento contínuo" },
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val span = listOfNotNull(
                        alert.startedLabel.takeIf { it.isNotBlank() }?.let { "Início: $it" },
                        alert.expiresLabel.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    Text(
                        text = span.ifBlank { alert.source },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "0 dias · Tudo em ordem",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        SlideGadgetOption.CD_HIGHLIGHTS -> {
            val alert = weatherSnapshot?.alerts?.firstOrNull { it.isCivilDefense || it.severity != AlertSeverity.INFO }
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("gadget_cd_highlights")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFF97316), modifier = Modifier.size(20.dp))
                    Text("Destaques da Defesa Civil", style = MaterialTheme.typography.labelLarge, color = Color(0xFFF97316))
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (alert != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "• ${alert.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (alert.instruction.isNotBlank()) {
                            Text(
                                text = "• ${alert.instruction}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Nenhum destaque crítico na sua localidade no momento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        SlideGadgetOption.CD_ANIMATIONS -> {
            val alert = weatherSnapshot?.alerts?.firstOrNull { it.isCivilDefense || it.severity != AlertSeverity.INFO }
            val isSevere = alert?.severity == AlertSeverity.SEVERE
            val beacon = rememberInfiniteTransition(label = "cd_gadget_anim")
            val pulseScale by beacon.animateFloat(
                initialValue = 0.90f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = if (alert != null) 680 else 1800),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "cd_pulse"
            )
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("gadget_cd_animations")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .scale(if (!sleepModeActive) pulseScale else 1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (alert != null) {
                            CivilDefenseShieldIcon(isSevere = isSevere, size = 36.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = if (sleepModeActive) Color(0xFF15803D) else Color(0xFF10B981),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (alert != null) "Radar Defesa Civil Ativo" else "Monitoramento em Ordem",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (alert != null) Color(0xFFEF4444) else Color(0xFF10B981)
                        )
                        Text(
                            text = alert?.title ?: "Varredura automática ativa sem ocorrências.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoGifSlideContent(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    showSeconds: Boolean,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val gifLoader = remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }

    val mediaList = remember(slide.mediaUrls) {
        slide.mediaUrls.mapNotNull { raw ->
            val trimmed = raw.trim()
            when {
                trimmed.isEmpty() -> null
                trimmed.startsWith("/") -> File(trimmed).takeIf { it.exists() }
                else -> trimmed
            }
        }
    }

    var photoIndex by remember(mediaList) { mutableIntStateOf(0) }
    LaunchedEffect(mediaList, slide.durationSeconds) {
        if (mediaList.size > 1) {
            val stepMs = ((slide.durationSeconds * 1000L) / mediaList.size).coerceIn(5_000L, 20_000L)
            while (true) {
                delay(stepMs)
                photoIndex = (photoIndex + 1) % mediaList.size
            }
        }
    }

    val safePhotoIndex = if (mediaList.isEmpty()) 0 else photoIndex.coerceIn(0, mediaList.lastIndex)
    val scaleMode = if (slide.imageFitMode == ImageFitMode.CROP) ContentScale.Crop else ContentScale.Fit

    SmartGlassCard(modifier = modifier.fillMaxSize()) {
        if (mediaList.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
            ) {
                AnimatedContent(
                    targetState = mediaList[safePhotoIndex],
                    transitionSpec = { fadeIn(tween(900)) togetherWith fadeOut(tween(700)) },
                    label = "multi_photo_fade",
                    modifier = Modifier.fillMaxSize()
                ) { model ->
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(model)
                            .size(1920, 1080)
                            .crossfade(true)
                            .build(),
                        imageLoader = gifLoader,
                        contentDescription = "Foto ou GIF do painel",
                        contentScale = scaleMode,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("slide_photo_gif_image")
                    )
                }

                val timeStr = buildString {
                    append(if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm)
                    if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
                        append(" ${clock.periodLabel}")
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = clock.fullDate,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (mediaList.size > 1) {
                            Text(
                                text = "${safePhotoIndex + 1}/${mediaList.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compactHeight) 48.dp else 62.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Nenhuma Foto ou GIF configurada para esta tela",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Adicione uma ou mais fotos/GIF pela página Web LAN no computador ou celular.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextReminderSlideContent(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    compactHeight: Boolean,
    sleepModeActive: Boolean,
    modifier: Modifier = Modifier
) {
    val rawText = remember(slide.reminderText) {
        slide.reminderText.trim().ifBlank { "Tenha um ótimo dia!" }
    }
    val words = remember(rawText) {
        rawText.replace("\n", " \n ").split(Regex(" +")).filter { it.isNotEmpty() }
    }
    var visibleCount by remember(rawText, slide.reminderAnimStyle) { mutableIntStateOf(0) }

    LaunchedEffect(rawText, slide.reminderAnimStyle) {
        visibleCount = 0
        if (slide.reminderAnimStyle == TextAnimStyle.APPLE_WORDS) {
            for (i in 1..words.size) {
                delay(180L)
                visibleCount = i
            }
        } else {
            for (i in 1..rawText.length) {
                delay(40L)
                visibleCount = i
            }
        }
    }

    val ambient = rememberInfiniteTransition(label = "apple_glow")
    val orbShift by ambient.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_alpha"
    )

    val hideBackdrop = LocalHideContentBackdrop.current
    SmartGlassCard(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .let { base ->
                    if (hideBackdrop) {
                        base
                    } else {
                        base.background(
                            if (sleepModeActive) {
                                Brush.verticalGradient(listOf(Color.Black, Color(0xFF090705)))
                            } else {
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f * orbShift),
                                        Color.Transparent
                                    )
                                )
                            }
                        )
                    }
                }
                .padding(horizontal = if (compactHeight) 14.dp else 26.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val isLong = rawText.length > 75 || maxHeight < 300.dp || maxWidth < 360.dp
            val textStyle = when {
                compactHeight || maxHeight < 280.dp || maxWidth < 320.dp -> MaterialTheme.typography.titleLarge
                isLong -> MaterialTheme.typography.headlineSmall
                else -> MaterialTheme.typography.displaySmall
            }.copy(fontWeight = FontWeight.Bold)

            val clockHeader = buildString {
                append("Lembrete · ${clock.timeHm}")
                if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
                    append(" ${clock.periodLabel}")
                }
            }

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(clockHeader, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (slide.reminderAnimStyle == TextAnimStyle.APPLE_WORDS) {
                    FlowRow(
                        horizontalArrangement = Arrangement.Center,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        words.forEachIndexed { idx, token ->
                            if (token == "\n") {
                                Spacer(modifier = Modifier.fillMaxWidth())
                            } else {
                                val shown = idx < visibleCount
                                Text(
                                    text = "$token ",
                                    style = textStyle,
                                    color = if (shown) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    modifier = Modifier.alpha(if (shown) 1f else 0f)
                                )
                            }
                        }
                    }
                } else {
                    val typed = rawText.take(visibleCount.coerceIn(0, rawText.length))
                    val cursor = if (visibleCount < rawText.length) "|" else ""
                    Text(
                        text = "$typed$cursor",
                        style = textStyle,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Full Local News Block displaying the featured active news story (with photo + title + summary)
 * alongside all 5 articles in the block with persistent ViewModel-managed rotation.
 */
@Composable
fun NewsLocalSlideContent(
    newsArticles: List<NewsArticleEntity>,
    rotationIndex: Int,
    clock: ClockUiState,
    cityLabel: String,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val safeIndex = if (newsArticles.isEmpty()) 0 else rotationIndex % newsArticles.size
    val timeWithPeriod = buildString {
        append(clock.timeHm)
        if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
            append(" ${clock.periodLabel}")
        }
    }

    SmartGlassCard(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(if (compactHeight) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    NewsEmblemIcon(size = 28.dp)
                    Text(
                        text = "Notícias Locais · ${cityLabel.ifBlank { "Brasil" }}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (newsArticles.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Notícia ${safeIndex + 1} de ${newsArticles.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = timeWithPeriod,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (newsArticles.isNotEmpty()) {
                val activeArticle = newsArticles[safeIndex]
                BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val useTwoColumns = maxWidth > 540.dp
                    if (useTwoColumns) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            FeaturedNewsCard(
                                article = activeArticle,
                                compactHeight = compactHeight,
                                context = context,
                                modifier = Modifier.weight(1.25f).fillMaxHeight()
                            )
                            NewsBlockHeadlineList(
                                newsArticles = newsArticles,
                                activeIndex = safeIndex,
                                modifier = Modifier.weight(0.95f).fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FeaturedNewsCard(
                                article = activeArticle,
                                compactHeight = true,
                                context = context,
                                modifier = Modifier.weight(1.1f).fillMaxWidth()
                            )
                            NewsBlockHeadlineList(
                                newsArticles = newsArticles,
                                activeIndex = safeIndex,
                                modifier = Modifier.weight(0.9f).fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Buscando notícias locais com fotos e resumo...",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedNewsCard(
    article: NewsArticleEntity,
    compactHeight: Boolean,
    context: android.content.Context,
    modifier: Modifier = Modifier
) {
    val hideBackdrop = LocalHideContentBackdrop.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = if (hideBackdrop) null else BorderStroke(1.dp, LocalSmartDeckColors.current.glassBorder),
        modifier = modifier
    ) {
        AnimatedContent(
            targetState = article,
            transitionSpec = { fadeIn(tween(650)) togetherWith fadeOut(tween(450)) },
            label = "featured_news_story",
            modifier = Modifier.fillMaxSize()
        ) { item ->
            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                val imgHeight = (maxHeight * 0.36f).coerceIn(68.dp, 180.dp)
                val shortCard = maxHeight < 260.dp
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = item.source,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.pubDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (item.imageUrl.isNotBlank()) {
                        var imgFailed by remember(item.imageUrl) { mutableStateOf(false) }
                        if (!imgFailed) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(item.imageUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                onError = { imgFailed = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(imgHeight)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }

                    Text(
                        text = item.title,
                        style = if (compactHeight || shortCard) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )

                    val summary = item.description.ifBlank {
                        "Confira os detalhes atualizados desta cobertura em ${item.source}."
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun NewsBlockHeadlineList(
    newsArticles: List<NewsArticleEntity>,
    activeIndex: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = "Todas do Bloco (${newsArticles.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        val hideBackdrop = LocalHideContentBackdrop.current
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            items(newsArticles.size, key = { idx -> "${idx}_${newsArticles[idx].title}" }) { idx ->
                val art = newsArticles[idx]
                val isActive = idx == activeIndex
                val context = LocalContext.current
                val isNightDimmed = LocalSmartDeckColors.current.isNightDimmed
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isActive -> MaterialTheme.colorScheme.primary.copy(alpha = if (isNightDimmed) 0.10f else 0.18f)
                        hideBackdrop -> Color.Transparent
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isNightDimmed) 0.18f else 0.38f)
                    },
                    border = if (isActive) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (isNightDimmed) 0.35f else 0.65f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (art.imageUrl.isNotBlank()) {
                            var thumbFailed by remember(art.imageUrl) { mutableStateOf(false) }
                            if (!thumbFailed) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(art.imageUrl)
                                        .size(160, 160)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = art.title,
                                    contentScale = ContentScale.Crop,
                                    onError = { thumbFailed = true },
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .alpha(if (isNightDimmed) 0.62f else 1f)
                                        .testTag("news_headline_thumb_$idx")
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(26.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = art.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${art.source} · ${art.pubDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarSlideContent(
    clock: ClockUiState,
    showSeconds: Boolean,
    calendarEvents: List<CalendarEventEntity>,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    val today = remember { SimpleDateKey.today() }
    val monthCells = remember(today.year, today.month) {
        DateTimeUtils.buildMonthGrid(today.year, today.month)
    }
    val todayStart = remember { today.toEpochDayStartMillis() }
    val upcoming = remember(calendarEvents, todayStart) {
        calendarEvents.filter { it.dateMillis >= todayStart }.take(6)
    }
    val headerClockText = buildString {
        append(if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm)
        if (!clock.use24HourFormat && clock.periodLabel.isNotBlank()) {
            append(" ${clock.periodLabel}")
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useSideBySide = maxWidth >= 540.dp

        val monthCard: @Composable (Modifier) -> Unit = { cardMod ->
            SmartGlassCard(modifier = cardMod) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CalendarEmblemIcon(dayNumber = today.dayOfMonth, size = 32.dp)
                        Text(
                            text = DateTimeUtils.formatMonthYear(today.year, today.month),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = headerClockText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("D", "S", "T", "Q", "Q", "S", "S").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    monthCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                val isToday = cell == today
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isToday) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                        )
                                        .padding(vertical = if (compactHeight) 3.dp else 5.dp)
                                ) {
                                    Text(
                                        text = cell?.dayOfMonth?.toString() ?: "",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val agendaCard: @Composable (Modifier) -> Unit = { cardMod ->
            SmartGlassCard(modifier = cardMod) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalendarEmblemIcon(dayNumber = today.dayOfMonth, size = 28.dp)
                    Text("Compromissos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (upcoming.isEmpty()) {
                    Text(
                        text = "Nenhum evento agendado.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(upcoming, key = { it.id }) { ev ->
                            val eventTime = DateTimeUtils.formatHmString(
                                hm24 = ev.startTime,
                                use24HourFormat = clock.use24HourFormat,
                                includePeriod = true
                            )
                            val hideBackdrop = LocalHideContentBackdrop.current
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (hideBackdrop) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(DateTimeUtils.formatShortDate(ev.dateMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = eventTime,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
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

        if (useSideBySide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                monthCard(Modifier.weight(1.1f).fillMaxHeight())
                agendaCard(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                monthCard(Modifier.weight(1.15f).fillMaxWidth())
                agendaCard(Modifier.weight(0.85f).fillMaxWidth())
            }
        }
    }
}
