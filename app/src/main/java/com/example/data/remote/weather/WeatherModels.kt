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
    val severity: AlertSeverity,
    val isCivilDefense: Boolean = false,
    val source: String = "Monitoramento Climático",
    val startedLabel: String = "",
    val expiresLabel: String = "",
    val instruction: String = ""
)

enum class AlertSeverity { INFO, WARNING, SEVERE }

data class HourlyForecastPoint(
    val isoTime: String,
    val hourLabel: String,
    val temperatureC: Double,
    val rainProbability: Int,
    val weatherCode: Int,
    val uvIndex: Double,
    val windSpeedKmh: Double = 0.0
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

data class TemperatureTrendInfo(
    val message: String,
    val isCooling: Boolean,
    val deltaAvgC: Double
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
    val updatedAtMillis: Long,
    val dataSourceLabel: String = "Open-Meteo",
    val windGustKmh: Double? = null,
    val cloudCoverPercent: Int? = null
)

object WeatherMapper {
    fun describeWmoCode(code: Int, isDay: Boolean = true): String = when (code) {
        0 -> if (isDay) "Limpo (Dia · Sol)" else "Limpo (Noite · Lua)"
        1 -> if (isDay) "Tempo abrindo (Sol)" else "Noite limpa (Lua)"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        51, 53, 55 -> "Chuva leve / Garoa"
        56, 57 -> "Garoa congelante"
        61 -> "Chuva leve"
        63 -> "Chuva moderada"
        65 -> "Chuva forte"
        66, 67 -> "Chuva congelante"
        71, 73, 75, 77 -> "Neve"
        80 -> "Pancadas de chuva leve"
        81 -> "Pancadas de chuva"
        82 -> "Chuva intensa / Tempo severo"
        85, 86 -> "Pancadas de neve"
        95 -> "Trovoadas"
        96 -> "Relâmpagos por perto"
        99 -> "Tempestade · Tempo severo"
        else -> "Condição variável"
    }

    fun describeDetailedStatus(snapshot: WeatherSnapshot): String {
        val code = snapshot.weatherCode
        val next1 = snapshot.hourly24.getOrNull(1)
        val next2 = snapshot.hourly24.getOrNull(2)
        val upcomingRain = maxOf(next1?.rainProbability ?: 0, next2?.rainProbability ?: 0)
        val upcomingCode = next1?.weatherCode ?: code

        return when {
            code == 99 || snapshot.windSpeedKmh >= 60.0 -> "Tempestade · Tempo severo"
            code == 96 -> "Relâmpagos por perto"
            code == 95 -> "Trovoadas"
            code in listOf(65, 82) -> "Chuva forte"
            code in listOf(61, 63, 80, 81) && (next1?.rainProbability ?: 100) < 25 && upcomingCode <= 2 ->
                "Chuva passando · Tempo abrindo"
            code in listOf(51, 53, 55, 61, 80) -> "Chuva leve"
            code in listOf(63, 81) -> "Chuva moderada"
            code in listOf(45, 48) -> "Neblina"
            upcomingCode in listOf(95, 96, 99) -> "Relâmpagos por perto em breve"
            code <= 3 && (upcomingRain >= 65 || upcomingCode in 51..99) -> "Chuva em breve"
            code == 3 && upcomingCode in 0..2 -> "Tempo abrindo"
            code == 3 -> "Nublado"
            code == 2 -> "Parcialmente nublado"
            code == 0 || code == 1 -> if (snapshot.isDay) "Limpo (Dia · Sol)" else "Limpo (Noite · Lua)"
            else -> describeWmoCode(code, snapshot.isDay)
        }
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
        rainProbMaxToday: Int,
        startedLabel: String = ""
    ): List<WeatherAlert> {
        val alerts = mutableListOf<WeatherAlert>()
        if (currentCode in listOf(95, 96, 99) || windKmh >= 65.0) {
            alerts += WeatherAlert(
                title = "Alerta Defesa Civil · Tempestade Severa",
                description = "Risco de raios, ventos intensos e alagamentos pontuais na região.",
                severity = AlertSeverity.SEVERE,
                isCivilDefense = true,
                source = "Defesa Civil · Monitoramento",
                startedLabel = startedLabel,
                instruction = "Evite áreas abertas, árvores e locais alagados. Emergência: 199."
            )
        } else if (currentCode in listOf(65, 82) || windKmh >= 50.0) {
            alerts += WeatherAlert(
                title = "Aviso Defesa Civil · Chuva Forte / Rajadas",
                description = "Volume elevado de precipitação ou ventos de ${windKmh.toInt()} km/h.",
                severity = AlertSeverity.WARNING,
                isCivilDefense = true,
                source = "Defesa Civil · Monitoramento",
                startedLabel = startedLabel,
                instruction = "Redobre atenção no trânsito e acompanhe comunicados locais (199)."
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

    /**
     * Detects meaningful cooling or warming trend over the next 4 days compared to today.
     * Returns null when temperatures remain stable.
     */
    fun computeFourDayTrend(snapshot: WeatherSnapshot): TemperatureTrendInfo? {
        val daily = snapshot.daily7
        if (daily.size < 3) return null
        val today = daily.first()
        val next4 = daily.drop(1).take(4)
        if (next4.isEmpty()) return null

        val todayMean = (today.maxTempC + today.minTempC) / 2.0
        val next4Mean = next4.map { (it.maxTempC + it.minTempC) / 2.0 }.average()
        val deltaAvg = next4Mean - todayMean

        val minNext = next4.minOf { it.minTempC }.toInt()
        val maxNext = next4.maxOf { it.maxTempC }.toInt()

        return when {
            deltaAvg <= -3.5 -> TemperatureTrendInfo(
                message = "Previsão de queda acentuada na temperatura para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = true,
                deltaAvgC = deltaAvg
            )
            deltaAvg <= -1.2 -> TemperatureTrendInfo(
                message = "Previsão de leve queda na temperatura para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = true,
                deltaAvgC = deltaAvg
            )
            deltaAvg >= 3.5 -> TemperatureTrendInfo(
                message = "Previsão de forte alta nas temperaturas para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = false,
                deltaAvgC = deltaAvg
            )
            deltaAvg >= 1.2 -> TemperatureTrendInfo(
                message = "Previsão de alta nas temperaturas para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = false,
                deltaAvgC = deltaAvg
            )
            else -> null
        }
    }
}
