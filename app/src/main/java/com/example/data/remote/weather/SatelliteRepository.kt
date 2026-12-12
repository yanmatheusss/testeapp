package com.example.data.remote.weather

import android.content.Context
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.data.local.prefs.SatelliteMapStyle
import com.example.data.local.prefs.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

data class SatelliteFrame(
    val timestampMs: Long,
    val dateYmd: String,
    val timeHms: String,
    val productId: String,
    val isLatestFallback: Boolean = false
)

data class SatelliteSnapshot(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val zoom: Int,
    val overlay: String,
    val productId: String,
    val maxSatZoom: Int,
    val windyModel: String,
    val frames: List<SatelliteFrame>,
    val currentCloudCoverPercent: Int?,
    val currentWindSpeedKmh: Double?,
    val currentTempC: Double?,
    val fetchedAtMillis: Long,
    val sourceLabel: String,
    val windyApiConnected: Boolean = false,
    val hasLiveTimestamps: Boolean = true
)

data class ParsedRealEarthTime(
    val timestampMs: Long,
    val dateYmd: String,
    val timeHms: String
)

data class RealEarthProductSelection(
    val productId: String,
    val maxSatZoom: Int,
    val frames: List<SatelliteFrame>
)

object SatelliteTileMath {
    private val VALID_OVERLAYS = setOf(SatelliteMapStyle.INFRA.id, SatelliteMapStyle.IR_MONO.id)

    fun normalizeOverlay(overlay: String?): String {
        val clean = overlay?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when (clean) {
            SatelliteMapStyle.IR_MONO.id, "clouds" -> SatelliteMapStyle.IR_MONO.id
            SatelliteMapStyle.INFRA.id -> SatelliteMapStyle.INFRA.id
            else -> SatelliteMapStyle.INFRA.id
        }
    }

    fun overlayDisplayLabel(overlay: String, productId: String): String {
        val satName = when {
            productId.startsWith("G19", ignoreCase = true) -> "GOES-19"
            productId.startsWith("G16", ignoreCase = true) -> "GOES-16"
            else -> "Global IR"
        }
        return when (normalizeOverlay(overlay)) {
            SatelliteMapStyle.IR_MONO.id -> "Satélite Nuvens IR · $satName"
            else -> "Satélite Infra (INF) · $satName"
        }
    }

    fun candidateProductsFor(overlay: String, latitude: Double, longitude: Double): List<String> {
        val inAmericas = longitude in -155.0..-5.0 && latitude in -65.0..65.0
        return when (normalizeOverlay(overlay)) {
            SatelliteMapStyle.IR_MONO.id -> if (inAmericas) {
                listOf("G19-ABI-FD-BAND13", "G16-ABI-FD-BAND13", "globalir")
            } else {
                listOf("globalir")
            }

            else -> if (inAmericas) {
                listOf("G19-ABI-FD-BAND13-GRAD", "G16-ABI-FD-BAND13-GRAD", "globalir-avn", "globalir")
            } else {
                listOf("globalir-avn", "globalir")
            }
        }
    }

    fun defaultMaxZoomForProduct(productId: String): Int {
        return if (productId.startsWith("globalir", ignoreCase = true)) 7 else 8
    }

    fun exactMercatorTileCoords(latitude: Double, longitude: Double, zoom: Int): Pair<Double, Double> {
        val safeZoom = zoom.coerceIn(2, 16)
        val n = (1 shl safeZoom).toDouble()
        val latRad = Math.toRadians(latitude.coerceIn(-85.05112878, 85.05112878))
        val x = ((longitude.coerceIn(-180.0, 180.0) + 180.0) / 360.0) * n
        val y = ((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0) * n
        return x to y
    }

    /**
     * Esri ArcGIS Dark Gray Canvas base map uses /{z}/{y}/{x} order.
     */
    fun baseMapTileUrl(zoom: Int, tileX: Int, tileY: Int): String {
        val safeZoom = zoom.coerceIn(2, 13)
        val n = 1 shl safeZoom
        val wrappedX = ((tileX % n) + n) % n
        val safeY = tileY.coerceIn(0, n - 1)
        return "https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/$safeZoom/$safeY/$wrappedX"
    }

    /**
     * Esri ArcGIS Dark Gray Reference (cities, highways, borders) rendered crisp ABOVE cloud tiles.
     */
    fun labelOverlayTileUrl(zoom: Int, tileX: Int, tileY: Int): String {
        val safeZoom = zoom.coerceIn(2, 13)
        val n = 1 shl safeZoom
        val wrappedX = ((tileX % n) + n) % n
        val safeY = tileY.coerceIn(0, n - 1)
        return "https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Reference/MapServer/tile/$safeZoom/$safeY/$wrappedX"
    }

    /**
     * SSEC RealEarth direct tile pyramid URL:
     * - Timestamped: /tiles/{productId}/{YYYYMMDD}/{HHMMSS}/{z}/{x}/{y}.png
     * - Latest fallback: /tiles/{productId}/{z}/{x}/{y}.png
     */
    fun satelliteTileUrl(
        productId: String,
        dateYmd: String,
        timeHms: String,
        zoom: Int,
        tileX: Int,
        tileY: Int,
        isLatestFallback: Boolean = false
    ): String {
        val safeZoom = zoom.coerceIn(2, 10)
        val n = 1 shl safeZoom
        val wrappedX = ((tileX % n) + n) % n
        val safeY = tileY.coerceIn(0, n - 1)
        return if (!isLatestFallback && dateYmd.isNotBlank() && timeHms.isNotBlank()) {
            "https://realearth.ssec.wisc.edu/tiles/$productId/$dateYmd/$timeHms/$safeZoom/$wrappedX/$safeY.png"
        } else {
            "https://realearth.ssec.wisc.edu/tiles/$productId/$safeZoom/$wrappedX/$safeY.png"
        }
    }

    fun parseRealEarthTimestamp(raw: String): ParsedRealEarthTime? {
        val digits = raw.filter { it.isDigit() }
        if (digits.length < 14) return null
        val ymd = digits.substring(0, 8)
        val hms = digits.substring(8, 14)
        return runCatching {
            val sdf = SimpleDateFormat("yyyyMMddHHmmss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val ms = sdf.parse("$ymd$hms")?.time ?: return null
            ParsedRealEarthTime(timestampMs = ms, dateYmd = ymd, timeHms = hms)
        }.getOrNull()
    }

    fun parseRealEarthProductsOrTimes(
        jsonBody: String,
        preferredOrder: List<String>
    ): RealEarthProductSelection? {
        val trimmed = jsonBody.trim()
        if (trimmed.isEmpty()) return null

        val extracted = mutableMapOf<String, Pair<Int, List<ParsedRealEarthTime>>>()
        runCatching {
            val tokener = JSONTokener(trimmed).nextValue()
            when (tokener) {
                is JSONArray -> {
                    for (i in 0 until tokener.length()) {
                        val obj = tokener.optJSONObject(i) ?: continue
                        val prodId = obj.optString("id").ifBlank { obj.optString("prod") }.trim()
                        if (prodId.isBlank()) continue
                        val maxZoom = obj.optInt("maxzoom", defaultMaxZoomForProduct(prodId))
                            .coerceIn(6, defaultMaxZoomForProduct(prodId))
                        val timesArr = obj.optJSONArray("times") ?: continue
                        val parsedTimes = parseTimesArray(timesArr)
                        if (parsedTimes.isNotEmpty()) {
                            extracted[prodId] = maxZoom to parsedTimes
                        }
                    }
                }

                is JSONObject -> {
                    // Handle { "G19-...": { "times": [...] } } or { "G19-...": ["..."] } or { "times": [...] }
                    val directTimes = tokener.optJSONArray("times")
                    if (directTimes != null) {
                        val prodId = tokener.optString("id").ifBlank { tokener.optString("prod") }
                            .ifBlank { preferredOrder.firstOrNull().orEmpty() }
                        if (prodId.isNotBlank()) {
                            val maxZoom = tokener.optInt("maxzoom", defaultMaxZoomForProduct(prodId))
                                .coerceIn(6, defaultMaxZoomForProduct(prodId))
                            val parsedTimes = parseTimesArray(directTimes)
                            if (parsedTimes.isNotEmpty()) extracted[prodId] = maxZoom to parsedTimes
                        }
                    } else {
                        val keys = tokener.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val child = tokener.opt(key)
                            when (child) {
                                is JSONObject -> {
                                    val maxZoom = child.optInt("maxzoom", defaultMaxZoomForProduct(key))
                                        .coerceIn(6, defaultMaxZoomForProduct(key))
                                    val arr = child.optJSONArray("times") ?: continue
                                    val parsed = parseTimesArray(arr)
                                    if (parsed.isNotEmpty()) extracted[key] = maxZoom to parsed
                                }

                                is JSONArray -> {
                                    val parsed = parseTimesArray(child)
                                    if (parsed.isNotEmpty()) {
                                        extracted[key] = defaultMaxZoomForProduct(key) to parsed
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val chosenId = preferredOrder.firstOrNull { extracted[it]?.second?.isNotEmpty() == true }
            ?: extracted.keys.firstOrNull { extracted[it]?.second?.isNotEmpty() == true }
            ?: return null

        val (maxZoom, rawTimes) = extracted[chosenId] ?: return null
        val sorted = rawTimes
            .distinctBy { "${it.dateYmd}${it.timeHms}" }
            .sortedBy { it.timestampMs }

        if (sorted.isEmpty()) return null
        val latestMs = sorted.last().timestampMs
        val cutoff24h = latestMs - 24L * 3_600_000L
        val last24h = sorted.filter { it.timestampMs >= cutoff24h }.ifEmpty { sorted }

        // Keep full resolution in the recent 2h window for smooth 1h loop, and evenly sample earlier 24h frames
        val recentCutoff = latestMs - 2L * 3_600_000L
        val olderFrames = last24h.filter { it.timestampMs < recentCutoff }
        val recentFrames = last24h.filter { it.timestampMs >= recentCutoff }.takeLast(12)

        val sampledOlder = if (olderFrames.size <= 10) {
            olderFrames
        } else {
            val step = (olderFrames.size.toDouble() / 10.0).coerceAtLeast(1.0)
            (0 until 10).mapNotNull { idx ->
                olderFrames.getOrNull((idx * step).toInt().coerceIn(0, olderFrames.lastIndex))
            }
        }

        val finalFrames = (sampledOlder + recentFrames)
            .distinctBy { "${it.dateYmd}${it.timeHms}" }
            .sortedBy { it.timestampMs }
            .map {
                SatelliteFrame(
                    timestampMs = it.timestampMs,
                    dateYmd = it.dateYmd,
                    timeHms = it.timeHms,
                    productId = chosenId,
                    isLatestFallback = false
                )
            }

        return RealEarthProductSelection(
            productId = chosenId,
            maxSatZoom = maxZoom,
            frames = finalFrames
        )
    }

    private fun parseTimesArray(arr: JSONArray): List<ParsedRealEarthTime> {
        val list = mutableListOf<ParsedRealEarthTime>()
        for (i in 0 until arr.length()) {
            val str = arr.optString(i).trim()
            if (str.isNotBlank()) {
                parseRealEarthTimestamp(str)?.let { list.add(it) }
            }
        }
        return list
    }
}

/**
 * Fetches live geostationary Infrared satellite captures from SSEC RealEarth (GOES-East / Global IR)
 * with real historical frame timestamps so cloud animations stay synced with real capture minutes,
 * plus optional Windy Point Forecast v2 telemetry for cloud %, wind, and temperature.
 */
class SatelliteRepository(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val windyService: WindyPointForecastService,
    private val settingsDataStore: SettingsDataStore
) {
    @Volatile
    private var cachedRealEarth: Triple<String, Long, RealEarthProductSelection>? = null

    @Volatile
    private var cachedWindy: Triple<String, Long, WindyPointForecastResult>? = null

    suspend fun fetchLiveSatellite(
        cityName: String,
        latitude: Double,
        longitude: Double,
        zoom: Int,
        mapStyle: String = SatelliteMapStyle.INFRA.id,
        windyModel: String? = null,
        forceRefresh: Boolean = false
    ): Result<SatelliteSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val safeZoom = zoom.coerceIn(4, 13)
            val safeOverlay = SatelliteTileMath.normalizeOverlay(mapStyle)
            val settings = settingsDataStore.settingsFlow.first()

            val candidates = SatelliteTileMath.candidateProductsFor(safeOverlay, latitude, longitude)
            val satCacheKey = "${safeOverlay}|${candidates.joinToString(",")}"
            val cachedSat = cachedRealEarth

            val realEarthSelection = if (
                !forceRefresh &&
                cachedSat != null &&
                cachedSat.first == satCacheKey &&
                (now - cachedSat.second) < CACHE_TTL_MS
            ) {
                cachedSat.third
            } else {
                fetchRealEarthSelection(candidates)?.also { fresh ->
                    cachedRealEarth = Triple(satCacheKey, now, fresh)
                } ?: cachedSat?.takeIf { it.first == satCacheKey }?.third
            }

            val fallbackProduct = candidates.first()
            val chosenProduct = realEarthSelection?.productId ?: fallbackProduct
            val maxSatZoom = realEarthSelection?.maxSatZoom ?: SatelliteTileMath.defaultMaxZoomForProduct(chosenProduct)
            val hasLiveTimestamps = realEarthSelection != null && realEarthSelection.frames.isNotEmpty()
            val frames = if (realEarthSelection != null && realEarthSelection.frames.isNotEmpty()) {
                realEarthSelection.frames
            } else {
                listOf(
                    SatelliteFrame(
                        timestampMs = now,
                        dateYmd = "",
                        timeHms = "",
                        productId = chosenProduct,
                        isLatestFallback = true
                    )
                )
            }

            // Optional Windy Point Forecast telemetry enrichment
            val effectiveModel = (windyModel ?: settings.windyModel).trim().ifBlank { "gfs" }
            val secretWindy = BuildConfig.WINDY_API_KEY.trim()
                .takeIf { it.isNotBlank() && it != "MY_WINDY_API_KEY" }
                .orEmpty()
            val windyKey = settings.windyApiKey.trim().ifBlank { secretWindy }

            var windyResult: WindyPointForecastResult? = null
            if (windyKey.isNotBlank()) {
                val windyKeyCache = String.format(Locale.US, "%.2f,%.2f|%s", latitude, longitude, effectiveModel)
                val prevWindy = cachedWindy
                windyResult = if (!forceRefresh && prevWindy != null && prevWindy.first == windyKeyCache && (now - prevWindy.second) < CACHE_TTL_MS) {
                    prevWindy.third
                } else {
                    windyService.fetchPointForecast(
                        latitude = latitude,
                        longitude = longitude,
                        model = effectiveModel,
                        apiKey = windyKey
                    ).getOrNull()?.also { fresh ->
                        cachedWindy = Triple(windyKeyCache, now, fresh)
                    } ?: prevWindy?.takeIf { it.first == windyKeyCache }?.third
                }
            }

            val nearestWindy = windyResult?.samples.orEmpty().minByOrNull { abs(it.timestampMs - now) }

            // Pre-warm base map + latest animation loop tiles into Coil memory/disk cache so frames animate seamlessly
            prewarmViewportTiles(
                latitude = latitude,
                longitude = longitude,
                displayZoom = safeZoom,
                maxSatZoom = maxSatZoom,
                frames = frames.takeLast(8)
            )

            SatelliteSnapshot(
                cityName = cityName,
                latitude = latitude,
                longitude = longitude,
                zoom = safeZoom,
                overlay = safeOverlay,
                productId = chosenProduct,
                maxSatZoom = maxSatZoom,
                windyModel = effectiveModel,
                frames = frames,
                currentCloudCoverPercent = nearestWindy?.cloudCoverPercent,
                currentWindSpeedKmh = nearestWindy?.windSpeedKmh,
                currentTempC = nearestWindy?.tempC,
                fetchedAtMillis = now,
                sourceLabel = SatelliteTileMath.overlayDisplayLabel(safeOverlay, chosenProduct),
                windyApiConnected = windyResult != null,
                hasLiveTimestamps = hasLiveTimestamps
            )
        }
    }

    private fun fetchRealEarthSelection(candidates: List<String>): RealEarthProductSelection? {
        val joined = candidates.joinToString(",")
        val endpoints = listOf(
            "https://realearth.ssec.wisc.edu/api/products?products=$joined",
            "https://realearth.ssec.wisc.edu/api/times?products=$joined"
        )
        for (url in endpoints) {
            val parsed = runCatching {
                val req = Request.Builder().url(url).get().build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string().orEmpty()
                    SatelliteTileMath.parseRealEarthProductsOrTimes(body, candidates)
                }
            }.getOrNull()
            if (parsed != null && parsed.frames.isNotEmpty()) {
                return parsed
            }
        }
        return null
    }

    private fun prewarmViewportTiles(
        latitude: Double,
        longitude: Double,
        displayZoom: Int,
        maxSatZoom: Int,
        frames: List<SatelliteFrame>
    ) {
        runCatching {
            val loader = Coil.imageLoader(context)
            val satZoom = displayZoom.coerceAtMost(maxSatZoom)
            val (satCx, satCy) = SatelliteTileMath.exactMercatorTileCoords(latitude, longitude, satZoom)
            val centerSatX = floor(satCx).toInt()
            val centerSatY = floor(satCy).toInt()

            val (baseCx, baseCy) = SatelliteTileMath.exactMercatorTileCoords(latitude, longitude, displayZoom)
            val centerBaseX = floor(baseCx).toInt()
            val centerBaseY = floor(baseCy).toInt()

            for (dx in -1..1) {
                for (dy in -1..1) {
                    val baseReq = ImageRequest.Builder(context)
                        .data(SatelliteTileMath.baseMapTileUrl(displayZoom, centerBaseX + dx, centerBaseY + dy))
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                    val labelReq = ImageRequest.Builder(context)
                        .data(SatelliteTileMath.labelOverlayTileUrl(displayZoom, centerBaseX + dx, centerBaseY + dy))
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .build()
                    loader.enqueue(baseReq)
                    loader.enqueue(labelReq)
                }
            }

            // Enqueue the 2x2 nearest satellite tiles for the active animation loop frames
            val satXRange = if (satCx - centerSatX < 0.5) (centerSatX - 1)..centerSatX else centerSatX..(centerSatX + 1)
            val satYRange = if (satCy - centerSatY < 0.5) (centerSatY - 1)..centerSatY else centerSatY..(centerSatY + 1)
            frames.forEach { frame ->
                for (tx in satXRange) {
                    for (ty in satYRange) {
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
    }

    companion object {
        private const val CACHE_TTL_MS = 50_000L
    }
}
