package com.example.data.remote.weather

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

data class WindyPointForecastSample(
    val timestampMs: Long,
    val tempC: Double?,
    val dewPointC: Double?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val gustKmh: Double?,
    val humidityPercent: Int?,
    val pressureHpa: Double?,
    val precipPast3hMm: Double?,
    val cloudCoverPercent: Int?
)

data class WindyPointForecastResult(
    val modelUsed: String,
    val samples: List<WindyPointForecastSample>,
    val warning: String? = null
)

/**
 * Integrates with Windy Point Forecast API v2:
 * POST https://api.windy.com/api/point-forecast/v2
 */
class WindyPointForecastService(
    private val okHttpClient: OkHttpClient
) {
    suspend fun fetchPointForecast(
        latitude: Double,
        longitude: Double,
        model: String,
        apiKey: String
    ): Result<WindyPointForecastResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanKey = apiKey.trim()
            require(cleanKey.isNotBlank()) { "Chave da API Windy não informada." }

            val safeModel = model.trim().ifBlank { "gfs" }
            val safeLat = (latitude * 100.0).roundToInt() / 100.0
            val safeLon = (longitude * 100.0).roundToInt() / 100.0

            val bodyJson = JSONObject()
                .put("lat", safeLat)
                .put("lon", safeLon)
                .put("model", safeModel)
                .put(
                    "parameters",
                    JSONArray(
                        listOf(
                            "temp",
                            "dewpoint",
                            "wind",
                            "windGust",
                            "precip",
                            "rh",
                            "pressure",
                            "lclouds",
                            "mclouds",
                            "hclouds"
                        )
                    )
                )
                .put("levels", JSONArray(listOf("surface")))
                .put("key", cleanKey)

            val req = Request.Builder()
                .url(ENDPOINT_URL)
                .header("Accept", "application/json")
                .header("User-Agent", "SmartDeck/1.5.1 Android")
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            okHttpClient.newCall(req).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val hint = when (resp.code) {
                        400 -> "Parâmetros inválidos para o modelo Windy $safeModel"
                        401, 403 -> "Chave da API Windy inválida ou sem permissão Point Forecast"
                        204 -> "Modelo Windy sem dados para esta coordenada"
                        else -> "Erro Windy HTTP ${resp.code}"
                    }
                    throw IllegalStateException(hint)
                }
                if (rawBody.isBlank()) {
                    throw IllegalStateException("Resposta vazia da API Windy")
                }

                val root = JSONObject(rawBody)
                val tsArr = root.optJSONArray("ts") ?: JSONArray()
                val tempArr = root.optJSONArray("temp-surface")
                val dewArr = root.optJSONArray("dewpoint-surface")
                val windUArr = root.optJSONArray("wind_u-surface")
                val windVArr = root.optJSONArray("wind_v-surface")
                val gustArr = root.optJSONArray("gust-surface")
                val rhArr = root.optJSONArray("rh-surface")
                val pressureArr = root.optJSONArray("pressure-surface")
                val precipArr = root.optJSONArray("past3hprecip-surface")
                val lCloudsArr = root.optJSONArray("lclouds-surface")
                val mCloudsArr = root.optJSONArray("mclouds-surface")
                val hCloudsArr = root.optJSONArray("hclouds-surface")

                val samples = mutableListOf<WindyPointForecastSample>()
                for (i in 0 until tsArr.length()) {
                    val ts = tsArr.optLong(i, 0L)
                    if (ts <= 0L) continue

                    val tempK = tempArr?.optDoubleOrNull(i)
                    val tempC = tempK?.let { if (it > 150.0) it - 273.15 else it }

                    val dewK = dewArr?.optDoubleOrNull(i)
                    val dewC = dewK?.let { if (it > 150.0) it - 273.15 else it }

                    val u = windUArr?.optDoubleOrNull(i)
                    val v = windVArr?.optDoubleOrNull(i)
                    val windKmh = if (u != null && v != null) hypot(u, v) * 3.6 else null
                    val windDirDeg = if (u != null && v != null) {
                        val deg = (atan2(-u, -v) * 180.0 / PI + 360.0) % 360.0
                        deg.roundToInt()
                    } else null

                    val gustKmh = gustArr?.optDoubleOrNull(i)?.let { it * 3.6 }
                    val rh = rhArr?.optDoubleOrNull(i)?.roundToInt()?.coerceIn(0, 100)
                    val pressureHpa = pressureArr?.optDoubleOrNull(i)?.let {
                        if (it > 3000.0) it / 100.0 else it
                    }
                    val precipMm = precipArr?.optDoubleOrNull(i)
                    val lCloud = lCloudsArr?.optDoubleOrNull(i) ?: 0.0
                    val mCloud = mCloudsArr?.optDoubleOrNull(i) ?: 0.0
                    val hCloud = hCloudsArr?.optDoubleOrNull(i) ?: 0.0
                    val maxCloud = if (lCloudsArr != null || mCloudsArr != null || hCloudsArr != null) {
                        maxOf(lCloud, mCloud, hCloud).roundToInt().coerceIn(0, 100)
                    } else null

                    samples += WindyPointForecastSample(
                        timestampMs = ts,
                        tempC = tempC,
                        dewPointC = dewC,
                        windSpeedKmh = windKmh,
                        windDirectionDeg = windDirDeg,
                        gustKmh = gustKmh,
                        humidityPercent = rh,
                        pressureHpa = pressureHpa,
                        precipPast3hMm = precipMm,
                        cloudCoverPercent = maxCloud
                    )
                }

                WindyPointForecastResult(
                    modelUsed = safeModel,
                    samples = samples,
                    warning = root.optString("warning").takeIf { it.isNotBlank() && it != "null" }
                )
            }
        }
    }

    private fun JSONArray.optDoubleOrNull(index: Int): Double? {
        if (index !in 0 until length() || isNull(index)) return null
        val v = optDouble(index, Double.NaN)
        return if (v.isNaN() || v.isInfinite()) null else v
    }

    companion object {
        const val ENDPOINT_URL = "https://api.windy.com/api/point-forecast/v2"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
