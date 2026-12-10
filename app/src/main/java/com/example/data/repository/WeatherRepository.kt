package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.example.core.DateTimeUtils
import com.example.data.local.dao.FavoriteCityDao
import com.example.data.local.entity.FavoriteCityEntity
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.remote.weather.DailyForecastPoint
import com.example.data.remote.weather.GeocodingResultDto
import com.example.data.remote.weather.HourlyForecastPoint
import com.example.data.remote.weather.OpenMeteoForecastApi
import com.example.data.remote.weather.OpenMeteoForecastResponse
import com.example.data.remote.weather.OpenMeteoGeocodingApi
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

class WeatherRepository(
    private val context: Context,
    private val cityDao: FavoriteCityDao,
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val settingsDataStore: SettingsDataStore,
    private val moshi: Moshi
) {
    val favoriteCities: Flow<List<FavoriteCityEntity>> = cityDao.observeCities()
    val selectedCity: Flow<FavoriteCityEntity?> = cityDao.observeSelectedCity()

    private val forecastAdapter = moshi.adapter(OpenMeteoForecastResponse::class.java)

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
            updatedAtMillis = updatedMs ?: System.currentTimeMillis()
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
            mapResponseToSnapshot(response, city.name, regionLabel, fetchedAt)
        }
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
    }

    suspend fun selectCity(cityId: Long) {
        cityDao.clearSelection()
        cityDao.selectCity(cityId)
    }

    suspend fun deleteCity(city: FavoriteCityEntity) {
        val wasSelected = city.isSelected
        cityDao.deleteCity(city)
        if (wasSelected) {
            val remaining = cityDao.observeCities().first()
            remaining.firstOrNull()?.let { cityDao.selectCity(it.id) }
        }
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
        updatedAtMillis: Long = System.currentTimeMillis()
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
                uvIndex = hourly?.uvIndex?.getOrNull(idx) ?: 0.0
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

        val currentUv = hourlyList.firstOrNull()?.uvIndex ?: 0.0
        val currentRainProb = hourlyList.firstOrNull()?.rainProbability ?: dailyList.firstOrNull()?.rainProbabilityMax ?: 0
        val currentCode = current?.weatherCode ?: 0
        val windSpeed = current?.windSpeed10m ?: 0.0
        val todayUvMax = dailyList.firstOrNull()?.uvIndexMax ?: currentUv
        val todayRainMax = dailyList.firstOrNull()?.rainProbabilityMax ?: currentRainProb

        return WeatherSnapshot(
            cityName = cityName,
            regionLabel = regionLabel,
            latitude = response.latitude,
            longitude = response.longitude,
            currentTempC = current?.temperature2m ?: 0.0,
            feelsLikeC = current?.apparentTemperature ?: 0.0,
            humidityPercent = current?.relativeHumidity2m ?: 0,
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
            alerts = WeatherMapper.buildAlerts(
                currentCode = currentCode,
                windKmh = windSpeed,
                uvNow = currentUv,
                uvMaxToday = todayUvMax,
                rainProbMaxToday = todayRainMax
            ),
            updatedAtMillis = updatedAtMillis
        )
    }
}
