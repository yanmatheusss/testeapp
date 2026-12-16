package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.core.DateTimeUtils
import com.example.data.local.dao.FavoriteCityDao
import com.example.data.local.entity.FavoriteCityEntity
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.remote.weather.AlertSeverity
import com.example.data.remote.weather.DailyForecastPoint
import com.example.data.remote.weather.GeocodingResultDto
import com.example.data.remote.weather.HourlyForecastPoint
import com.example.data.remote.weather.OpenMeteoAirQualityApi
import com.example.data.remote.weather.OpenMeteoAirQualityResponse
import com.example.data.remote.weather.OpenMeteoForecastApi
import com.example.data.remote.weather.OpenMeteoForecastResponse
import com.example.data.remote.weather.OpenMeteoGeocodingApi
import com.example.data.remote.weather.WeatherAlert
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.data.remote.weather.WindyPointForecastService
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class WeatherRepository(
    private val context: Context,
    private val cityDao: FavoriteCityDao,
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val windyService: WindyPointForecastService,
    private val settingsDataStore: SettingsDataStore,
    private val moshi: Moshi,
    private val airQualityApi: OpenMeteoAirQualityApi? = null
) {
    val favoriteCities: Flow<List<FavoriteCityEntity>> = cityDao.observeCities()
    val selectedCity: Flow<FavoriteCityEntity?> = cityDao.observeSelectedCity()

    private val forecastAdapter = moshi.adapter(OpenMeteoForecastResponse::class.java)

    private val alertHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedInmetAlerts: Triple<String, Long, List<WeatherAlert>>? = null

    @Volatile
    private var cachedAirQuality: Triple<String, Long, OpenMeteoAirQualityResponse>? = null

    @Volatile
    var lastWindyStatusMessage: String? = null
        private set

    suspend fun ensureDefaultCity() {
        if (cityDao.countCities() == 0) {
            cityDao.insertCity(
                FavoriteCityEntity(
                    name = "São Paulo",
                    region = "SP",
                    country = "Brasil",
                    latitude = -23.5505,
                    longitude = -46.6333,
                    isSelected = true
                )
            )
        }
    }

    suspend fun getCachedSnapshot(): WeatherSnapshot? = withContext(Dispatchers.IO) {
        val (cityLabel, json, updatedMs) = settingsDataStore.cachedWeatherJsonFlow.first()
        if (json.isNullOrBlank()) return@withContext null
        val parsed = runCatching { forecastAdapter.fromJson(json) }.getOrNull() ?: return@withContext null
        val city = cityDao.getSelectedCityOnce()
        mapResponseToSnapshot(
            response = parsed,
            cityName = city?.name ?: cityLabel ?: "Local",
            regionLabel = listOfNotNull(city?.region?.takeIf { it.isNotBlank() }, city?.country?.takeIf { it.isNotBlank() }).joinToString(", "),
            updatedAtMillis = updatedMs ?: System.currentTimeMillis(),
            civilDefenseAlerts = cachedInmetAlerts?.third.orEmpty()
        )
    }

    suspend fun fetchForecastForSelectedCity(): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            ensureDefaultCity()
            val city = cityDao.getSelectedCityOnce()
                ?: FavoriteCityEntity(
                    name = "São Paulo",
                    region = "SP",
                    country = "Brasil",
                    latitude = -23.5505,
                    longitude = -46.6333,
                    isSelected = true
                )
            val response = forecastApi.getForecast(
                latitude = city.latitude,
                longitude = city.longitude
            )
            val fetchedAt = System.currentTimeMillis()
            forecastAdapter.toJson(response)?.let { json ->
                settingsDataStore.saveCachedWeather(city.name, json, fetchedAt)
            }
            val regionLabel = listOfNotNull(
                city.region.takeIf { it.isNotBlank() },
                city.country.takeIf { it.isNotBlank() }
            ).joinToString(", ")

            val civilDefenseAlerts = fetchInmetCivilDefenseAlerts(
                cityName = city.name,
                region = city.region,
                lat = city.latitude,
                lon = city.longitude
            )

            val airQuality = fetchAirQualitySafe(city.latitude, city.longitude)

            val baseSnapshot = mapResponseToSnapshot(
                response = response,
                cityName = city.name,
                regionLabel = regionLabel,
                updatedAtMillis = fetchedAt,
                civilDefenseAlerts = civilDefenseAlerts,
                airQuality = airQuality
            )

            val currentSettings = settingsDataStore.settingsFlow.first()
            val secretWindy = com.example.BuildConfig.WINDY_API_KEY.trim()
                .takeIf { it.isNotBlank() && it != "MY_WINDY_API_KEY" }
                .orEmpty()
            val windyKey = currentSettings.windyApiKey.trim().ifBlank { secretWindy }
            if (windyKey.isNotBlank()) {
                val windyModel = currentSettings.windyModel.trim().ifBlank { "gfs" }
                val windyRes = windyService.fetchPointForecast(
                    latitude = city.latitude,
                    longitude = city.longitude,
                    model = windyModel,
                    apiKey = windyKey
                )
                windyRes.fold(
                    onSuccess = { wr ->
                        lastWindyStatusMessage = "Windy (${wr.modelUsed.uppercase()}) conectado"
                        blendWindyIntoSnapshot(baseSnapshot, wr)
                    },
                    onFailure = { err ->
                        lastWindyStatusMessage = err.localizedMessage ?: "Erro na API Windy"
                        baseSnapshot
                    }
                )
            } else {
                lastWindyStatusMessage = null
                baseSnapshot
            }
        }
    }

    private fun blendWindyIntoSnapshot(
        base: WeatherSnapshot,
        windy: com.example.data.remote.weather.WindyPointForecastResult
    ): WeatherSnapshot {
        val nowMs = System.currentTimeMillis()
        val nearest = windy.samples.minByOrNull { kotlin.math.abs(it.timestampMs - nowMs) } ?: return base
        return base.copy(
            currentTempC = nearest.tempC ?: base.currentTempC,
            humidityPercent = nearest.humidityPercent ?: base.humidityPercent,
            windSpeedKmh = nearest.windSpeedKmh ?: base.windSpeedKmh,
            windDirectionDeg = nearest.windDirectionDeg ?: base.windDirectionDeg,
            pressureHpa = nearest.pressureHpa ?: base.pressureHpa,
            dataSourceLabel = "Windy ${windy.modelUsed.uppercase()} + INMET",
            windGustKmh = nearest.gustKmh,
            cloudCoverPercent = nearest.cloudCoverPercent
        )
    }

    /**
     * Queries Brazil's official INMET Alert-AS endpoint (apiprevmet3.inmet.gov.br/avisos/ativos)
     * and matches active alerts against the selected city/state/coordinates.
     */
    private fun fetchInmetCivilDefenseAlerts(
        cityName: String,
        region: String,
        lat: Double,
        lon: Double
    ): List<WeatherAlert> {
        val now = System.currentTimeMillis()
        val normCity = normalizeText(cityName)
        val normRegion = normalizeText(region)
        val cityKey = "$normCity|$normRegion"
        val cached = cachedInmetAlerts
        val rawBody: String = if (cached != null && cached.first == cityKey && now - cached.second < 2 * 60_000L) {
            return cached.third
        } else {
            runCatching {
                val req = Request.Builder()
                    .url("https://apiprevmet3.inmet.gov.br/avisos/ativos")
                    .header("User-Agent", "SmartDeck/1.5.1 Android")
                    .get()
                    .build()
                alertHttpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
            }.getOrDefault("")
        }

        if (rawBody.isBlank()) return emptyList()

        val matched = mutableListOf<WeatherAlert>()

        runCatching {
            val items = mutableListOf<JSONObject>()
            val trimmed = rawBody.trim()
            if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                listOf("hoje", "futuro", "avisos").forEach { key ->
                    val arr = root.optJSONArray(key)
                    if (arr != null) {
                        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { items.add(it) }
                    }
                }
            } else if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { items.add(it) }
            }

            for (obj in items) {
                val municipios = normalizeText(obj.optString("municipios"))
                val estados = normalizeText(obj.optString("estados"))
                val area = normalizeText(obj.optString("regiao"))
                val poly = obj.optString("poligono")

                val cityHit = normCity.length >= 3 && municipios.contains(normCity)
                val polyHit = isPointInsidePolygonString(lat, lon, poly)
                val stateHit = normRegion.length >= 2 && (estados.contains(normRegion) || area.contains(normRegion))

                if (cityHit || polyHit || (municipios.isBlank() && stateHit)) {
                    val sevRaw = obj.optString("severidade").lowercase(Locale.ROOT)
                    val severity = when {
                        sevRaw.contains("grande") -> AlertSeverity.SEVERE
                        sevRaw.contains("perigo") && !sevRaw.contains("potencial") -> AlertSeverity.WARNING
                        else -> AlertSeverity.INFO
                    }
                    val title = obj.optString("descricao").ifBlank { "Aviso Meteorológico" }
                    val severidadeLabel = obj.optString("severidade").ifBlank { "Atenção" }
                    val inicioRaw = obj.optString("inicio").ifBlank { obj.optString("data_inicio") }
                    val fimRaw = obj.optString("fim").ifBlank { obj.optString("data_fim") }
                    val inicioLabel = formatInmetDateLabel(inicioRaw)
                    val fimLabel = formatInmetDateLabel(fimRaw)
                    val (durationDaysCount, durationDaysLabel) = computeDurationDays(inicioRaw, fimRaw)
                    val polygonPts = extractPolygonPoints(poly)
                    val statesLabel = obj.optString("estados").ifBlank { obj.optString("regiao") }.trim()
                    val risks = parseStringArrayText(obj.opt("riscos"))
                    val instructions = parseStringArrayText(obj.opt("instrucoes"))

                    matched += WeatherAlert(
                        title = "Defesa Civil / INMET · $title ($severidadeLabel)",
                        description = risks.ifBlank { "Alerta oficial ativo para $cityName e região." },
                        severity = severity,
                        isCivilDefense = true,
                        source = "Defesa Civil / INMET",
                        startedLabel = inicioLabel,
                        expiresLabel = if (fimLabel.isNotBlank()) "Válido até $fimLabel" else "",
                        instruction = instructions.ifBlank { "Em emergência acione a Defesa Civil (199) ou Bombeiros (193)." },
                        durationDaysLabel = durationDaysLabel,
                        durationDaysCount = durationDaysCount,
                        affectedStatesLabel = statesLabel,
                        polygonPoints = polygonPts
                    )
                }
            }
        }

        val finalAlerts = matched.distinctBy { it.title }.take(3)
        cachedInmetAlerts = Triple(cityKey, now, finalAlerts)
        return finalAlerts
    }

    private suspend fun fetchAirQualitySafe(lat: Double, lon: Double): OpenMeteoAirQualityResponse? {
        val api = airQualityApi ?: return null
        val key = String.format(Locale.US, "%.2f,%.2f", lat, lon)
        val now = System.currentTimeMillis()
        val cached = cachedAirQuality
        if (cached != null && cached.first == key && (now - cached.second) < 15 * 60_000L) {
            return cached.third
        }
        val fresh = runCatching { api.getAirQuality(latitude = lat, longitude = lon) }.getOrNull()
        if (fresh != null) {
            cachedAirQuality = Triple(key, now, fresh)
        }
        return fresh ?: cached?.takeIf { it.first == key }?.third
    }

    private fun parseInmetTimestampMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm"
        )
        val normalized = clean.take(19)
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = true }.parse(normalized)
            }.getOrNull()
            if (parsed != null) return parsed.time
        }
        return null
    }

    private fun computeDurationDays(startRaw: String, endRaw: String): Pair<Int, String> {
        val startMs = parseInmetTimestampMs(startRaw) ?: return 1 to "1 dia"
        val endMs = parseInmetTimestampMs(endRaw) ?: return 1 to "1 dia"
        val diffMs = (endMs - startMs).coerceAtLeast(3_600_000L)
        val hours = (diffMs / 3_600_000L).toInt().coerceAtLeast(1)
        val days = kotlin.math.ceil(hours / 24.0).toInt().coerceAtLeast(1)
        val label = when {
            hours < 24 -> "1 dia (${hours}h)"
            days == 1 -> "1 dia (24h)"
            else -> "$days dias (${hours}h)"
        }
        return days to label
    }

    private fun extractPolygonPoints(polyRaw: String): List<Pair<Double, Double>> {
        if (polyRaw.isBlank()) return emptyList()
        return runCatching {
            val coords = mutableListOf<Pair<Double, Double>>()
            val arr = JSONArray(polyRaw)
            val ring = if (arr.length() > 0 && arr.opt(0) is JSONArray && (arr.optJSONArray(0)?.opt(0) is JSONArray)) {
                arr.optJSONArray(0) ?: return emptyList()
            } else arr
            for (i in 0 until ring.length()) {
                val pt = ring.optJSONArray(i) ?: continue
                if (pt.length() >= 2) {
                    val pLon = pt.optDouble(0)
                    val pLat = pt.optDouble(1)
                    if (!pLon.isNaN() && !pLat.isNaN()) {
                        coords.add(pLat to pLon)
                    }
                }
            }
            coords
        }.getOrDefault(emptyList())
    }

    private fun formatInmetDateLabel(raw: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return ""
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "dd/MM/yyyy HH:mm:ss",
            "dd/MM/yyyy HH:mm"
        )
        val outFmt = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR"))
        val normalized = clean.take(19)
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = true }.parse(normalized)
            }.getOrNull()
            if (parsed != null) return outFmt.format(parsed)
        }
        return clean.take(16).replace("T", " ")
    }

    private fun parseStringArrayText(raw: Any?): String {
        return when (raw) {
            is JSONArray -> (0 until raw.length()).mapNotNull { raw.optString(it).takeIf { s -> s.isNotBlank() } }
                .take(2)
                .joinToString(" ")
            is String -> raw.trim()
            else -> ""
        }
    }

    private fun isPointInsidePolygonString(lat: Double, lon: Double, polyRaw: String): Boolean {
        if (polyRaw.isBlank()) return false
        return runCatching {
            val coords = mutableListOf<Pair<Double, Double>>()
            val arr = JSONArray(polyRaw)
            val ring = if (arr.length() > 0 && arr.opt(0) is JSONArray && (arr.optJSONArray(0)?.opt(0) is JSONArray)) {
                arr.optJSONArray(0) ?: return false
            } else arr
            for (i in 0 until ring.length()) {
                val pt = ring.optJSONArray(i) ?: continue
                if (pt.length() >= 2) {
                    val pLon = pt.optDouble(0)
                    val pLat = pt.optDouble(1)
                    coords.add(pLat to pLon)
                }
            }
            if (coords.size < 3) return false
            var inside = false
            var j = coords.lastIndex
            for (i in coords.indices) {
                val xi = coords[i].first
                val yi = coords[i].second
                val xj = coords[j].first
                val yj = coords[j].second
                val intersect = ((yi > lon) != (yj > lon)) &&
                    (lat < (xj - xi) * (lon - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-9) + xi)
                if (intersect) inside = !inside
                j = i
            }
            inside
        }.getOrDefault(false)
    }

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return Regex("\\p{InCombiningDiacriticalMarks}+").replace(decomposed, "").lowercase(Locale.ROOT)
    }

    suspend fun searchCities(query: String): Result<List<GeocodingResultDto>> = withContext(Dispatchers.IO) {
        runCatching {
            if (query.trim().length < 2) return@runCatching emptyList()
            geocodingApi.searchCity(name = query.trim()).results.orEmpty()
        }
    }

    suspend fun addAndSelectCity(
        name: String,
        region: String,
        country: String,
        latitude: Double,
        longitude: Double
    ) {
        cityDao.clearSelection()
        val id = cityDao.insertCity(
            FavoriteCityEntity(
                name = name,
                region = region,
                country = country,
                latitude = latitude,
                longitude = longitude,
                isSelected = true
            )
        )
        cityDao.selectCity(id)
        cachedInmetAlerts = null
    }

    suspend fun setCustomCoordinateLocation(label: String, latitude: Double, longitude: Double) {
        val cleanName = label.trim().ifBlank {
            String.format(Locale.US, "Ponto %.2f, %.2f", latitude, longitude)
        }
        addAndSelectCity(
            name = cleanName,
            region = "Coordenada Exata",
            country = "",
            latitude = latitude.coerceIn(-85.0, 85.0),
            longitude = longitude.coerceIn(-180.0, 180.0)
        )
    }

    suspend fun selectCity(cityId: Long) {
        cityDao.clearSelection()
        cityDao.selectCity(cityId)
        cachedInmetAlerts = null
    }

    suspend fun deleteCity(city: FavoriteCityEntity) {
        val wasSelected = city.isSelected
        cityDao.deleteCity(city)
        if (wasSelected) {
            val remaining = cityDao.observeCities().first()
            remaining.firstOrNull()?.let { cityDao.selectCity(it.id) }
        }
        cachedInmetAlerts = null
    }

    suspend fun replaceCitiesFromBackup(records: List<com.example.data.local.prefs.BackupCityRecord>) {
        if (records.isEmpty()) return
        val existing = cityDao.observeCities().first()
        existing.forEach { cityDao.deleteCity(it) }
        val hasSelected = records.any { it.isSelected }
        records.forEachIndexed { idx, rec ->
            cityDao.insertCity(
                FavoriteCityEntity(
                    name = rec.name,
                    region = rec.region,
                    country = rec.country,
                    latitude = rec.latitude,
                    longitude = rec.longitude,
                    isSelected = if (hasSelected) rec.isSelected else idx == 0
                )
            )
        }
        cachedInmetAlerts = null
        cachedAirQuality = null
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocationCity(): Result<FavoriteCityEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val location = suspendCancellableCoroutine<android.location.Location?> { cont ->
                val cts = CancellationTokenSource()
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc -> cont.resume(loc) }
                    .addOnFailureListener { cont.resume(null) }
                cont.invokeOnCancellation { cts.cancel() }
            } ?: throw IllegalStateException("Não foi possível obter a localização atual do dispositivo.")

            val resolved = reverseGeocode(location.latitude, location.longitude)
            cityDao.clearSelection()
            val entity = FavoriteCityEntity(
                name = resolved.first,
                region = resolved.second,
                country = resolved.third,
                latitude = location.latitude,
                longitude = location.longitude,
                isSelected = true
            )
            val id = cityDao.insertCity(entity)
            cachedInmetAlerts = null
            entity.copy(id = id)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(lat: Double, lon: Double): Triple<String, String, String> {
        return try {
            val geocoder = Geocoder(context, Locale("pt", "BR"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val city = addr?.locality ?: addr?.subAdminArea ?: "Localização Atual"
                        val region = addr?.adminArea ?: ""
                        val country = addr?.countryName ?: ""
                        cont.resume(Triple(city, region, country))
                    }
                }
            } else {
                val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                Triple(
                    addr?.locality ?: addr?.subAdminArea ?: "Localização Atual",
                    addr?.adminArea ?: "",
                    addr?.countryName ?: ""
                )
            }
        } catch (_: Exception) {
            Triple("Localização Atual", "", "")
        }
    }

    private fun mapResponseToSnapshot(
        response: OpenMeteoForecastResponse,
        cityName: String,
        regionLabel: String,
        updatedAtMillis: Long = System.currentTimeMillis(),
        civilDefenseAlerts: List<WeatherAlert> = emptyList(),
        airQuality: OpenMeteoAirQualityResponse? = cachedAirQuality?.third
    ): WeatherSnapshot {
        val current = response.current
        val hourly = response.hourly
        val daily = response.daily

        val nowIsoHourPrefix = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
        val times = hourly?.time.orEmpty()
        val startIndex = times.indexOfFirst { it.startsWith(nowIsoHourPrefix) }.let { if (it >= 0) it else 0 }
        val endIndex = (startIndex + 24).coerceAtMost(times.size)

        val hourlyList = (startIndex until endIndex).map { idx ->
            val iso = times[idx]
            HourlyForecastPoint(
                isoTime = iso,
                hourLabel = DateTimeUtils.formatHourLabel(iso),
                temperatureC = hourly?.temperature2m?.getOrNull(idx) ?: 0.0,
                rainProbability = hourly?.precipitationProbability?.getOrNull(idx) ?: 0,
                weatherCode = hourly?.weatherCode?.getOrNull(idx) ?: 0,
                uvIndex = hourly?.uvIndex?.getOrNull(idx) ?: 0.0,
                windSpeedKmh = hourly?.windSpeed10m?.getOrNull(idx) ?: (current?.windSpeed10m ?: 0.0)
            )
        }

        val dailyTimes = daily?.time.orEmpty()
        val dailyList = dailyTimes.indices.map { idx ->
            val iso = dailyTimes[idx]
            DailyForecastPoint(
                isoDate = iso,
                dayLabel = DateTimeUtils.formatDayOfWeekShort(iso),
                weatherCode = daily?.weatherCode?.getOrNull(idx) ?: 0,
                maxTempC = daily?.temperature2mMax?.getOrNull(idx) ?: 0.0,
                minTempC = daily?.temperature2mMin?.getOrNull(idx) ?: 0.0,
                rainProbabilityMax = daily?.precipitationProbabilityMax?.getOrNull(idx) ?: 0,
                uvIndexMax = daily?.uvIndexMax?.getOrNull(idx) ?: 0.0,
                sunrise = DateTimeUtils.formatSunTime(daily?.sunrise?.getOrNull(idx).orEmpty()),
                sunset = DateTimeUtils.formatSunTime(daily?.sunset?.getOrNull(idx).orEmpty())
            )
        }

        val currentUv = hourlyList.firstOrNull()?.uvIndex ?: airQuality?.current?.uvIndex ?: 0.0
        val currentRainProb = hourlyList.firstOrNull()?.rainProbability ?: dailyList.firstOrNull()?.rainProbabilityMax ?: 0
        val currentCode = current?.weatherCode ?: 0
        val windSpeed = current?.windSpeed10m ?: 0.0
        val todayUvMax = maxOf(dailyList.firstOrNull()?.uvIndexMax ?: currentUv, currentUv)
        val todayRainMax = dailyList.firstOrNull()?.rainProbabilityMax ?: currentRainProb
        val fallbackStartedLabel = SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")).format(Date(updatedAtMillis))

        val localWeatherAlerts = WeatherMapper.buildAlerts(
            currentCode = currentCode,
            windKmh = windSpeed,
            uvNow = currentUv,
            uvMaxToday = todayUvMax,
            rainProbMaxToday = todayRainMax,
            startedLabel = fallbackStartedLabel
        )
        val combinedAlerts = (civilDefenseAlerts + localWeatherAlerts).distinctBy { it.title }

        val tempNow = current?.temperature2m ?: 0.0
        val humNow = current?.relativeHumidity2m ?: 0
        val dewPointNow = current?.dewPoint2m ?: hourly?.dewPoint2m?.getOrNull(startIndex)
        val visibilityKmNow = hourly?.visibility?.getOrNull(startIndex)?.let { (it / 1000.0).coerceIn(0.05, 50.0) }
        val capeNow = hourly?.cape?.getOrNull(startIndex)
        val aqCurrent = airQuality?.current

        val indices = WeatherMapper.computeEnvironmentalIndices(
            tempC = tempNow,
            humidityPercent = humNow,
            windSpeedKmh = windSpeed,
            rainProbabilityNow = currentRainProb,
            rainProbabilityMaxToday = todayRainMax,
            uvIndexMaxToday = todayUvMax,
            weatherCode = currentCode,
            dewPointC = dewPointNow,
            visibilityKm = visibilityKmNow,
            capeJkg = capeNow,
            europeanAqi = aqCurrent?.europeanAqi,
            pm25UgM3 = aqCurrent?.pm25,
            pm10UgM3 = aqCurrent?.pm10,
            ozoneUgM3 = aqCurrent?.ozone
        )
        val indicesDate = SimpleDateFormat("dd/MM 'às' HH:mm", Locale("pt", "BR")).format(Date(updatedAtMillis))

        return WeatherSnapshot(
            cityName = cityName,
            regionLabel = regionLabel,
            latitude = response.latitude,
            longitude = response.longitude,
            currentTempC = tempNow,
            feelsLikeC = current?.apparentTemperature ?: 0.0,
            humidityPercent = humNow,
            windSpeedKmh = windSpeed,
            windDirectionDeg = current?.windDirection10m ?: 0,
            pressureHpa = current?.surfacePressure ?: 1013.0,
            rainProbabilityNow = currentRainProb,
            uvIndexNow = currentUv,
            sunriseToday = dailyList.firstOrNull()?.sunrise ?: "--:--",
            sunsetToday = dailyList.firstOrNull()?.sunset ?: "--:--",
            weatherCode = currentCode,
            isDay = (current?.isDay ?: 1) == 1,
            hourly24 = hourlyList,
            daily7 = dailyList,
            alerts = combinedAlerts,
            updatedAtMillis = updatedAtMillis,
            windGustKmh = current?.windGusts10m,
            cloudCoverPercent = current?.cloudCover ?: hourly?.cloudCover?.getOrNull(startIndex),
            dewPointC = dewPointNow,
            visibilityKm = visibilityKmNow,
            capeJkg = capeNow,
            europeanAqi = aqCurrent?.europeanAqi,
            pm25UgM3 = aqCurrent?.pm25,
            pm10UgM3 = aqCurrent?.pm10,
            ozoneUgM3 = aqCurrent?.ozone,
            nitrogenDioxideUgM3 = aqCurrent?.nitrogenDioxide,
            environmentalIndices = indices,
            indicesUpdatedDateLabel = indicesDate
        )
    }
}
