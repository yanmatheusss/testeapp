package com.example.data.remote.weather

enum class WeatherConditionType {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    HEAVY_RAIN,
    STORM,
    SNOW
}

data class WeatherAlert(
    val title: String,
    val description: String,
    val severity: AlertSeverity
)

enum class AlertSeverity { INFO, WARNING, SEVERE }

data class HourlyForecastPoint(
    val isoTime: String,
    val hourLabel: String,
    val temperatureC: Double,
    val rainProbability: Int,
    val weatherCode: Int,
    val uvIndex: Double
)

data class DailyForecastPoint(
    val isoDate: String,
    val dayLabel: String,
    val weatherCode: Int,
    val maxTempC: Double,
    val minTempC: Double,
    val rainProbabilityMax: Int,
    val uvIndexMax: Double,
    val sunrise: String,
    val sunset: String
)

data class WeatherSnapshot(
    val cityName: String,
    val regionLabel: String,
    val latitude: Double,
    val longitude: Double,
    val currentTempC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windSpeedKmh: Double,
    val windDirectionDeg: Int,
    val pressureHpa: Double,
    val rainProbabilityNow: Int,
    val uvIndexNow: Double,
    val sunriseToday: String,
    val sunsetToday: String,
    val weatherCode: Int,
    val isDay: Boolean,
    val hourly24: List<HourlyForecastPoint>,
    val daily7: List<DailyForecastPoint>,
    val alerts: List<WeatherAlert>,
    val updatedAtMillis: Long
)

object WeatherMapper {
    fun describeWmoCode(code: Int): String = when (code) {
        0 -> "Céu limpo"
        1 -> "Predominantemente limpo"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Nevoeiro"
        51, 53, 55 -> "Garoa"
        56, 57 -> "Garoa congelante"
        61 -> "Chuva leve"
        63 -> "Chuva moderada"
        65 -> "Chuva forte"
        66, 67 -> "Chuva congelante"
        71, 73, 75, 77 -> "Neve"
        80, 81 -> "Pancadas de chuva"
        82 -> "Pancadas intensas"
        85, 86 -> "Pancadas de neve"
        95 -> "Trovoada"
        96, 99 -> "Tempestade com granizo"
        else -> "Condição variável"
    }

    fun conditionType(code: Int, isDay: Boolean): WeatherConditionType = when (code) {
        0, 1 -> if (isDay) WeatherConditionType.CLEAR_DAY else WeatherConditionType.CLEAR_NIGHT
        2 -> WeatherConditionType.PARTLY_CLOUDY
        3 -> WeatherConditionType.CLOUDY
        45, 48 -> WeatherConditionType.FOG
        51, 53, 55, 56, 57 -> WeatherConditionType.DRIZZLE
        61, 63, 80, 81 -> WeatherConditionType.RAIN
        65, 66, 67, 82 -> WeatherConditionType.HEAVY_RAIN
        71, 73, 75, 77, 85, 86 -> WeatherConditionType.SNOW
        95, 96, 99 -> WeatherConditionType.STORM
        else -> WeatherConditionType.PARTLY_CLOUDY
    }

    fun windCardinal(degrees: Int): String {
        val normalized = ((degrees % 360) + 360) % 360
        val dirs = listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")
        val index = ((normalized + 22.5) / 45.0).toInt() % 8
        return dirs[index]
    }

    fun uvCategory(uv: Double): String = when {
        uv < 3.0 -> "Baixo"
        uv < 6.0 -> "Moderado"
        uv < 8.0 -> "Alto"
        uv < 11.0 -> "Muito alto"
        else -> "Extremo"
    }

    fun buildAlerts(
        currentCode: Int,
        windKmh: Double,
        uvNow: Double,
        uvMaxToday: Double,
        rainProbMaxToday: Int
    ): List<WeatherAlert> {
        val alerts = mutableListOf<WeatherAlert>()
        if (currentCode in listOf(95, 96, 99)) {
            alerts += WeatherAlert(
                title = "Alerta de Tempestade Elétrica",
                description = "Raios e rajadas fortes detectados nas condições atuais.",
                severity = AlertSeverity.SEVERE
            )
        } else if (currentCode in listOf(65, 82)) {
            alerts += WeatherAlert(
                title = "Chuva Intensa",
                description = "Volume elevado de precipitação previsto para esta região.",
                severity = AlertSeverity.WARNING
            )
        }
        if (windKmh >= 45.0) {
            alerts += WeatherAlert(
                title = "Ventos Fortes (${windKmh.toInt()} km/h)",
                description = "Rajadas de vento acima de 45 km/h registradas.",
                severity = AlertSeverity.WARNING
            )
        }
        val maxUv = maxOf(uvNow, uvMaxToday)
        if (maxUv >= 8.0) {
            alerts += WeatherAlert(
                title = "Índice UV Muito Alto (${String.format("%.1f", maxUv)})",
                description = "Recomenda-se proteção solar nos horários de pico.",
                severity = AlertSeverity.INFO
            )
        }
        if (rainProbMaxToday >= 80 && currentCode !in listOf(65, 82, 95, 96, 99)) {
            alerts += WeatherAlert(
                title = "Alta Probabilidade de Chuva ($rainProbMaxToday%)",
                description = "Chuva provável ao longo das próximas horas.",
                severity = AlertSeverity.INFO
            )
        }
        return alerts
    }
}
