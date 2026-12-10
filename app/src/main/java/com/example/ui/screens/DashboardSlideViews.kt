package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SlideGadgetOption
import com.example.data.remote.alexa.SmartDeviceType
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.data.repository.AlexaConnectionState
import com.example.ui.components.MetricChip
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.ClockUiState
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SlideGadgetRack(
    gadgetIds: List<String>,
    horizontal: Boolean,
    weatherSnapshot: WeatherSnapshot?,
    calendarEvents: List<CalendarEventEntity>,
    alexaState: AlexaConnectionState,
    modifier: Modifier = Modifier
) {
    val activeGadgets = remember(gadgetIds) {
        gadgetIds.mapNotNull { id -> SlideGadgetOption.entries.find { it.id == id } }
            .take(PanelSettings.MAX_GADGETS_PER_SLIDE)
    }
    if (activeGadgets.isEmpty()) return

    if (horizontal) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            activeGadgets.forEach { gadget ->
                Box(modifier = Modifier.weight(1f)) {
                    SingleGadgetCard(
                        gadget = gadget,
                        weatherSnapshot = weatherSnapshot,
                        calendarEvents = calendarEvents,
                        alexaState = alexaState
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            activeGadgets.forEach { gadget ->
                SingleGadgetCard(
                    gadget = gadget,
                    weatherSnapshot = weatherSnapshot,
                    calendarEvents = calendarEvents,
                    alexaState = alexaState
                )
            }
        }
    }
}

@Composable
private fun SingleGadgetCard(
    gadget: SlideGadgetOption,
    weatherSnapshot: WeatherSnapshot?,
    calendarEvents: List<CalendarEventEntity>,
    alexaState: AlexaConnectionState
) {
    when (gadget) {
        SlideGadgetOption.WEATHER_METRICS -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Métricas do Clima", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                if (weatherSnapshot != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricChip(Icons.Rounded.WaterDrop, "Umidade", "${weatherSnapshot.humidityPercent}%", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.Umbrella, "Chuva", "${weatherSnapshot.rainProbabilityNow}%", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.Air, "Vento", "${weatherSnapshot.windSpeedKmh.roundToInt()} km/h", Modifier.weight(1f))
                    }
                } else {
                    Text("Aguardando dados do clima...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.HOURLY_MINI -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Próximas Horas", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                val points = weatherSnapshot?.hourly24?.take(5).orEmpty()
                if (points.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        points.forEach { pt ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                ) {
                                    Text(pt.hourLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("${pt.temperatureC.roundToInt()}°", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    Text("Sem previsão horária.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.SUN_UV -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Sol & Índice UV", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(6.dp))
                if (weatherSnapshot != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricChip(Icons.Rounded.WbSunny, "UV", "${weatherSnapshot.uvIndexNow.roundToInt()} (${WeatherMapper.uvCategory(weatherSnapshot.uvIndexNow)})", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.WbTwilight, "Sol", "${weatherSnapshot.sunriseToday} / ${weatherSnapshot.sunsetToday}", Modifier.weight(1f))
                    }
                } else {
                    Text("Aguardando dados solares...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SlideGadgetOption.CALENDAR_UPCOMING -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text("Próximos Compromissos", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                val todayStart = SimpleDateKey.today().toEpochDayStartMillis()
                val upcoming = calendarEvents.filter { it.dateMillis >= todayStart }.take(2)
                if (upcoming.isEmpty()) {
                    Text("Agenda livre hoje.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    upcoming.forEach { ev ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ev.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(ev.startTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        SlideGadgetOption.ALEXA_QUICK -> {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Text("Status Alexa", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                when (alexaState) {
                    is AlexaConnectionState.Connected -> {
                        val list = alexaState.devices.take(2)
                        if (list.isEmpty()) {
                            Text("Sem dispositivos listados.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            list.forEach { dev ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(dev.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Text(
                                        text = if (dev.isOn) "LIGADO" else "DESLIGADO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (dev.isOn) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    is AlexaConnectionState.AccountReadyNoEndpoint -> {
                        val label = alexaState.profile?.name?.ifBlank { "Amazon Conectada" } ?: "Amazon Conectada"
                        Text("$label · Configure pela Web", style = MaterialTheme.typography.bodySmall, color = StatusWarning)
                    }
                    else -> {
                        Text("Configure sua conta Amazon pela Web LAN", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    val mediaModel: Any? = remember(slide.mediaUrl) {
        val raw = slide.mediaUrl.trim()
        when {
            raw.isEmpty() -> null
            raw.startsWith("/") -> File(raw).takeIf { it.exists() }
            else -> raw
        }
    }

    SmartGlassCard(modifier = modifier.fillMaxSize()) {
        if (mediaModel != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(mediaModel)
                        .crossfade(true)
                        .build(),
                    imageLoader = gifLoader,
                    contentDescription = "Foto ou GIF do painel",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("slide_photo_gif_image")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = clock.fullDate,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (compactHeight) 42.dp else 56.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Nenhuma Foto ou GIF configurada para esta tela",
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Envie uma imagem ou GIF pela página Web LAN no computador.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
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
        calendarEvents.filter { it.dateMillis >= todayStart }.take(5)
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SmartGlassCard(modifier = Modifier.weight(1.1f).fillMaxHeight()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = DateTimeUtils.formatMonthYear(today.year, today.month),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (showSeconds) "${clock.timeHm}:${clock.seconds}" else clock.timeHm,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("D", "S", "T", "Q", "Q", "S", "S").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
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
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        SmartGlassCard(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Compromissos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (upcoming.isEmpty()) {
                Text(
                    text = "Nenhum evento agendado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(upcoming, key = { it.id }) { ev ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(DateTimeUtils.formatShortDate(ev.dateMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(ev.startTime, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlexaActiveSlideContent(
    settings: PanelSettings,
    alexaState: AlexaConnectionState,
    compactHeight: Boolean,
    modifier: Modifier = Modifier
) {
    SmartGlassCard(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Column {
                    Text("Alexa · Itens Ativos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val accountLabel = when {
                        settings.amazonAccountName.isNotBlank() ->
                            "Conta Amazon: ${settings.amazonAccountName} (${settings.amazonAccountEmail})"
                        else -> "Vincule sua conta Amazon na página Web LAN"
                    }
                    Text(accountLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (alexaState) {
            is AlexaConnectionState.Connected -> {
                if (alexaState.devices.isEmpty()) {
                    Text(
                        text = "Conta conectada! Nenhum dispositivo ativo retornado pelo endpoint Alexa.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val activeFirst = alexaState.devices.sortedByDescending { it.isOn }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(activeFirst, key = { it.id }) { dev ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (dev.isOn) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (dev.isOn) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else LocalSmartDeckColors.current.glassBorder
                                ),
                                modifier = Modifier.width(if (compactHeight) 190.dp else 220.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = when (dev.type) {
                                                SmartDeviceType.LIGHT -> Icons.Rounded.Lightbulb
                                                SmartDeviceType.THERMOSTAT, SmartDeviceType.SENSOR -> Icons.Rounded.Thermostat
                                                else -> Icons.Rounded.Power
                                            },
                                            contentDescription = null,
                                            tint = if (dev.isOn) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = if (dev.isOn) "ATIVO" else "DESLIGADO",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (dev.isOn) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(dev.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${dev.room} · Controle pela Web LAN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is AlexaConnectionState.AccountReadyNoEndpoint -> {
                Text(
                    text = "Conta Amazon puxada (${alexaState.profile?.name ?: settings.amazonAccountName}). Adicione a URL do endpoint Smart Home pela página Web LAN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusWarning
                )
            }

            is AlexaConnectionState.Error -> {
                Text(
                    text = alexaState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            else -> {
                Text(
                    text = "Conecte sua conta Amazon pela página Web LAN para visualizar aqui os itens ativos da Alexa.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
