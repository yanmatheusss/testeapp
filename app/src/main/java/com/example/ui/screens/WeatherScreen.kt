package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.LocationSearching
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.entity.FavoriteCityEntity
import com.example.data.remote.weather.AlertSeverity
import com.example.data.remote.weather.GeocodingResultDto
import com.example.data.remote.weather.WeatherMapper
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.MetricChip
import com.example.ui.components.ModuleCardHeader
import com.example.ui.components.SmartGlassCard
import com.example.ui.components.Temperature24hChart
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.WeatherUiState
import kotlin.math.roundToInt

@Composable
fun WeatherScreen(
    weatherState: WeatherUiState,
    favoriteCities: List<FavoriteCityEntity>,
    searchResults: List<GeocodingResultDto>,
    isSearchingCity: Boolean,
    locationDetectStatus: String?,
    onRefresh: () -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectSearchResult: (GeocodingResultDto) -> Unit,
    onSelectFavoriteCity: (FavoriteCityEntity) -> Unit,
    onDeleteFavoriteCity: (FavoriteCityEntity) -> Unit,
    onDetectLocation: () -> Unit,
    onClearLocationStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onDetectLocation()
        } else {
            permissionDeniedNote = true
        }
    }

    val snapshot = when (weatherState) {
        is WeatherUiState.Success -> weatherState.snapshot
        is WeatherUiState.Error -> weatherState.cached
        else -> null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // City Search & GPS Card
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(
                    title = "Localização e Cidades Favoritas",
                    icon = Icons.Rounded.LocationSearching,
                    actionLabel = "Atualizar",
                    onActionClick = onRefresh
                )
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar cidade (ex: Curitiba, Lisboa)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("weather_city_search_input")
                    )
                    Button(
                        onClick = { onSearchCity(searchQuery) },
                        enabled = searchQuery.trim().length >= 2 && !isSearchingCity,
                        modifier = Modifier.testTag("weather_city_search_button")
                    ) {
                        if (isSearchingCity) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Search, contentDescription = "Buscar cidade")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onDetectLocation()
                            } else {
                                locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        },
                        modifier = Modifier.testTag("weather_gps_button")
                    ) {
                        Icon(Icons.Rounded.LocationSearching, contentDescription = "Detectar GPS")
                    }
                }

                if (permissionDeniedNote) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Permissão de localização negada. Você pode buscar qualquer cidade manualmente acima.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning
                    )
                }

                if (!locationDetectStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = locationDetectStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Fechar",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clickable(onClick = onClearLocationStatus)
                        )
                    }
                }

                if (searchResults.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        searchResults.forEach { res ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectSearchResult(res)
                                        searchQuery = ""
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(res.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            listOfNotNull(res.admin1, res.country).joinToString(", "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "Selecionar",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                if (favoriteCities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(favoriteCities, key = { it.id }) { city ->
                            FilterChip(
                                selected = city.isSelected,
                                onClick = { onSelectFavoriteCity(city) },
                                label = { Text(city.name) },
                                leadingIcon = {
                                    if (city.isSelected) {
                                        Icon(
                                            Icons.Rounded.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                },
                                trailingIcon = if (favoriteCities.size > 1) {
                                    {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remover ${city.name}",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeleteFavoriteCity(city) }
                                        )
                                    }
                                } else null
                            )
                        }
                    }
                }
            }
        }

        // Error banner if applicable
        if (weatherState is WeatherUiState.Error) {
            item {
                SmartGlassCard(accentBorder = StatusDanger, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Erro de conexão Open-Meteo", style = MaterialTheme.typography.titleSmall, color = StatusDanger)
                            Text(weatherState.message, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Tentar novamente")
                        }
                    }
                }
            }
        }

        if (snapshot == null && weatherState is WeatherUiState.Loading) {
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Text("Consultando Open-Meteo...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (snapshot != null) {
            // Alerts
            if (snapshot.alerts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        snapshot.alerts.forEach { alert ->
                            val color = when (alert.severity) {
                                AlertSeverity.SEVERE -> StatusDanger
                                AlertSeverity.WARNING -> StatusWarning
                                AlertSeverity.INFO -> StatusInfo
                            }
                            SmartGlassCard(accentBorder = color, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = color)
                                    Column {
                                        Text(alert.title, style = MaterialTheme.typography.titleSmall, color = color)
                                        Text(alert.description, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Current Weather Summary & Metrics
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = snapshot.cityName,
                                style = MaterialTheme.typography.headlineMedium
                            )
                            if (snapshot.regionLabel.isNotBlank()) {
                                Text(
                                    text = snapshot.regionLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = WeatherMapper.describeWmoCode(snapshot.weatherCode),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedWeatherIcon(
                                weatherCode = snapshot.weatherCode,
                                isDay = snapshot.isDay,
                                size = 72.dp
                            )
                            Text(
                                text = "${snapshot.currentTempC.roundToInt()}°C",
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFamily)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricChip(Icons.Rounded.Thermostat, "Sensação", "${snapshot.feelsLikeC.roundToInt()}°C", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.WaterDrop, "Umidade", "${snapshot.humidityPercent}%", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.Umbrella, "Chuva", "${snapshot.rainProbabilityNow}%", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricChip(Icons.Rounded.Air, "Vento", "${snapshot.windSpeedKmh.roundToInt()} km/h ${WeatherMapper.windCardinal(snapshot.windDirectionDeg)}", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.Compress, "Pressão", "${snapshot.pressureHpa.roundToInt()} hPa", Modifier.weight(1f))
                        MetricChip(Icons.Rounded.WbSunny, "Índice UV", "${String.format("%.1f", snapshot.uvIndexNow)} (${WeatherMapper.uvCategory(snapshot.uvIndexNow)})", Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricChip(Icons.Rounded.WbTwilight, "Nascer do sol", snapshot.sunriseToday, Modifier.weight(1f))
                        MetricChip(Icons.Rounded.NightsStay, "Pôr do sol", snapshot.sunsetToday, Modifier.weight(1f))
                    }
                }
            }

            // 24h Temperature & Rain Chart
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    ModuleCardHeader(
                        title = "Gráfico 24 Horas (Temperatura e Chuva)",
                        icon = Icons.Rounded.Thermostat
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Temperature24hChart(points = snapshot.hourly24)
                }
            }

            // Hourly cards
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    ModuleCardHeader(
                        title = "Previsão Hora a Hora",
                        icon = Icons.Rounded.Umbrella
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(snapshot.hourly24) { hour ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(hour.hourLabel, style = MaterialTheme.typography.labelMedium)
                                    AnimatedWeatherIcon(hour.weatherCode, isDay = true, size = 32.dp)
                                    Text(
                                        "${hour.temperatureC.roundToInt()}°",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${hour.rainProbability}% chuva",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusInfo
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7-Day Forecast
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    ModuleCardHeader(
                        title = "Previsão para 7 Dias",
                        icon = Icons.Rounded.WbSunny
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        snapshot.daily7.forEach { day ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(day.dayLabel, style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(68.dp))
                                AnimatedWeatherIcon(day.weatherCode, isDay = true, size = 28.dp)
                                Text(
                                    "${day.rainProbabilityMax}% chuva",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusInfo
                                )
                                Text(
                                    "UV ${day.uvIndexMax.roundToInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${day.minTempC.roundToInt()}° / ${day.maxTempC.roundToInt()}°",
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
