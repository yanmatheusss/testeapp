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
    val instruction: String = "",
    val durationDaysLabel: String = "",
    val durationDaysCount: Int = 0,
    val affectedStatesLabel: String = "",
    val polygonPoints: List<Pair<Double, Double>> = emptyList()
)

enum class EnvironmentalSeverity(val label: String) {
    LOW("Bom / Baixo"),
    MODERATE("Moderado"),
    HIGH("Alto"),
    VERY_HIGH("Muito Alto"),
    EXTREME("Extremo")
}

data class EnvironmentalIndexItem(
    val id: String,
    val label: String,
    val score0To100: Int,
    val levelLabel: String,
    val severity: EnvironmentalSeverity,
    val metricValueText: String,
    val detailText: String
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

enum class WeatherAheadKind { COOLER, WARMER, RAINY }

data class TemperatureTrendInfo(
    val message: String,
    val isCooling: Boolean,
    val deltaAvgC: Double,
    val kind: WeatherAheadKind = if (isCooling) WeatherAheadKind.COOLER else WeatherAheadKind.WARMER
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
    val cloudCoverPercent: Int? = null,
    val dewPointC: Double? = null,
    val visibilityKm: Double? = null,
    val capeJkg: Double? = null,
    val europeanAqi: Int? = null,
    val pm25UgM3: Double? = null,
    val pm10UgM3: Double? = null,
    val ozoneUgM3: Double? = null,
    val nitrogenDioxideUgM3: Double? = null,
    val environmentalIndices: List<EnvironmentalIndexItem> = emptyList(),
    val indicesUpdatedDateLabel: String = ""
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
     * Detects meaningful cooling, warming, or rainier trend over the next 4 days compared to today.
     * Returns null when weather ahead remains stable so the banner only appears when relevant.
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

        val tempTrend = when {
            deltaAvg <= -3.5 -> TemperatureTrendInfo(
                message = "Previsão de queda acentuada na temperatura para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = true,
                deltaAvgC = deltaAvg,
                kind = WeatherAheadKind.COOLER
            )
            deltaAvg <= -1.2 -> TemperatureTrendInfo(
                message = "Previsão de leve queda na temperatura para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = true,
                deltaAvgC = deltaAvg,
                kind = WeatherAheadKind.COOLER
            )
            deltaAvg >= 3.5 -> TemperatureTrendInfo(
                message = "Previsão de forte alta nas temperaturas para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = false,
                deltaAvgC = deltaAvg,
                kind = WeatherAheadKind.WARMER
            )
            deltaAvg >= 1.2 -> TemperatureTrendInfo(
                message = "Previsão de alta nas temperaturas para os próximos 4 dias (${minNext}° a ${maxNext}°C)",
                isCooling = false,
                deltaAvgC = deltaAvg,
                kind = WeatherAheadKind.WARMER
            )
            else -> null
        }
        if (tempTrend != null) return tempTrend

        val rainyDays = next4.count { it.rainProbabilityMax >= 65 || it.weatherCode in 51..99 }
        val nextRainAvg = next4.map { it.rainProbabilityMax }.average()
        val todayDry = today.rainProbabilityMax < 55 && today.weatherCode < 51
        if (todayDry && (rainyDays >= 2 || nextRainAvg >= 60.0)) {
            return TemperatureTrendInfo(
                message = "Previsão de dias mais chuvosos à frente ($rainyDays dias com chance de chuva)",
                isCooling = false,
                deltaAvgC = deltaAvg,
                kind = WeatherAheadKind.RAINY
            )
        }
        return null
    }

    /**
     * Computes real daily local environmental & weather risk indices from
     * Open-Meteo Forecast + Open-Meteo Air Quality live parameters.
     */
    fun computeEnvironmentalIndices(
        tempC: Double,
        humidityPercent: Int,
        windSpeedKmh: Double,
        rainProbabilityNow: Int,
        rainProbabilityMaxToday: Int,
        uvIndexMaxToday: Double,
        weatherCode: Int,
        dewPointC: Double?,
        visibilityKm: Double?,
        capeJkg: Double?,
        europeanAqi: Int?,
        pm25UgM3: Double?,
        pm10UgM3: Double?,
        ozoneUgM3: Double?
    ): List<EnvironmentalIndexItem> {
        val items = mutableListOf<EnvironmentalIndexItem>()

        // 1. Mosquitos (calor + umidade + pouco vento + ponto de orvalho)
        val tempScore = when {
            tempC in 22.0..32.0 -> 35
            tempC in 18.0..35.0 -> 22
            else -> 8
        }
        val humScore = when {
            humidityPercent >= 75 -> 35
            humidityPercent >= 60 -> 24
            humidityPercent >= 45 -> 12
            else -> 4
        }
        val windPenalty = if (windSpeedKmh <= 12.0) 20 else if (windSpeedKmh <= 22.0) 10 else 0
        val wetBonus = if (maxOf(rainProbabilityNow, rainProbabilityMaxToday) >= 35 || (dewPointC ?: 0.0) >= 16.0) 10 else 0
        val mosquitoScore = (tempScore + humScore + windPenalty + wetBonus).coerceIn(5, 100)
        val mosquitoSev = severityFromRiskScore(mosquitoScore)
        items += EnvironmentalIndexItem(
            id = "mosquito",
            label = "Mosquitos",
            score0To100 = mosquitoScore,
            levelLabel = riskWordLabel(mosquitoSev),
            severity = mosquitoSev,
            metricValueText = "${tempC.toInt()}°C · ${humidityPercent}% UR",
            detailText = if (mosquitoScore >= 60) {
                "Calor e umidade favorecem proliferação; vento de ${windSpeedKmh.toInt()} km/h"
            } else {
                "Condições moderadas ou vento reduzindo circulação"
            }
        )

        // 2. Índice UV
        val uvPeak = uvIndexMaxToday.coerceAtLeast(0.0)
        val uvScore = ((uvPeak / 12.0) * 100.0).toInt().coerceIn(5, 100)
        val uvSev = when {
            uvPeak < 3.0 -> EnvironmentalSeverity.LOW
            uvPeak < 6.0 -> EnvironmentalSeverity.MODERATE
            uvPeak < 8.0 -> EnvironmentalSeverity.HIGH
            uvPeak < 11.0 -> EnvironmentalSeverity.VERY_HIGH
            else -> EnvironmentalSeverity.EXTREME
        }
        items += EnvironmentalIndexItem(
            id = "uv",
            label = "Índice UV",
            score0To100 = uvScore,
            levelLabel = uvCategory(uvPeak),
            severity = uvSev,
            metricValueText = String.format(java.util.Locale("pt", "BR"), "UV %.1f", uvPeak),
            detailText = when (uvSev) {
                EnvironmentalSeverity.LOW -> "Baixa radiação solar ao longo do dia"
                EnvironmentalSeverity.MODERATE -> "Protetor solar recomendado no meio-dia"
                EnvironmentalSeverity.HIGH -> "Evite sol direto entre 10h e 16h"
                EnvironmentalSeverity.VERY_HIGH, EnvironmentalSeverity.EXTREME ->
                    "Proteção máxima obrigatória (FPS 50+, chapéu e óculos)"
            }
        )

        // 3. Qualidade do Ar (EAQI + PM2.5 + PM10 + Ozônio)
        val effectiveAqi = europeanAqi ?: when {
            (pm25UgM3 ?: 0.0) > 50.0 -> 85
            (pm25UgM3 ?: 0.0) > 25.0 -> 55
            (pm25UgM3 ?: 0.0) > 12.0 -> 30
            else -> 18
        }
        val aqiSev = when {
            effectiveAqi <= 25 -> EnvironmentalSeverity.LOW
            effectiveAqi <= 50 -> EnvironmentalSeverity.MODERATE
            effectiveAqi <= 75 -> EnvironmentalSeverity.HIGH
            effectiveAqi <= 100 -> EnvironmentalSeverity.VERY_HIGH
            else -> EnvironmentalSeverity.EXTREME
        }
        val aqiLabel = when (aqiSev) {
            EnvironmentalSeverity.LOW -> "Bom"
            EnvironmentalSeverity.MODERATE -> "Moderado"
            EnvironmentalSeverity.HIGH -> "Ruim"
            EnvironmentalSeverity.VERY_HIGH -> "Muito Ruim"
            EnvironmentalSeverity.EXTREME -> "Crítico"
        }
        val aqiScore = ((effectiveAqi / 100.0) * 100.0).toInt().coerceIn(10, 100)
        val pmText = pm25UgM3?.let { String.format(java.util.Locale.US, " · PM2.5 %.0f", it) }.orEmpty()
        val o3Text = ozoneUgM3?.let { String.format(java.util.Locale.US, " · O3 %.0f", it) }.orEmpty()
        items += EnvironmentalIndexItem(
            id = "air_quality",
            label = "Qualidade do Ar",
            score0To100 = aqiScore,
            levelLabel = aqiLabel,
            severity = aqiSev,
            metricValueText = "EAQI $effectiveAqi$pmText",
            detailText = if (europeanAqi != null) {
                "Monitoramento atmosférico diário (EAQI $effectiveAqi$pmText$o3Text)"
            } else {
                "Estimativa atmosférica local para sua cidade"
            }
        )

        // 4. Raios (CAPE J/kg + código de tempestade + chuva)
        val cape = capeJkg ?: if (weatherCode in listOf(95, 96, 99)) 1800.0 else if (rainProbabilityNow >= 65) 550.0 else 120.0
        val stormBonus = when (weatherCode) {
            99 -> 45
            95, 96 -> 35
            80, 81, 82 -> 18
            else -> 0
        }
        val lightningScore = ((cape / 24.0).toInt() + stormBonus + (rainProbabilityMaxToday / 5)).coerceIn(5, 100)
        val lightningSev = severityFromRiskScore(lightningScore)
        items += EnvironmentalIndexItem(
            id = "lightning",
            label = "Raios",
            score0To100 = lightningScore,
            levelLabel = riskWordLabel(lightningSev),
            severity = lightningSev,
            metricValueText = "CAPE ${cape.toInt()} J/kg",
            detailText = if (lightningScore >= 55) {
                "Instabilidade convectiva com potencial para descargas elétricas"
            } else {
                "Baixa energia convectiva para trovoadas na região"
            }
        )

        // 5. Queimadas (baixa umidade + calor + vento seco + baixa chuva)
        val dryness = (100 - humidityPercent).coerceIn(0, 100)
        val heatFactor = ((tempC - 18.0) * 2.2).toInt().coerceIn(0, 35)
        val rainSuppression = if (rainProbabilityMaxToday >= 55) -30 else if (rainProbabilityMaxToday >= 30) -12 else 10
        val windFactor = (windSpeedKmh * 0.6).toInt().coerceIn(0, 22)
        val fireScore = ((dryness * 0.45).toInt() + heatFactor + windFactor + rainSuppression).coerceIn(5, 100)
        val fireSev = severityFromRiskScore(fireScore)
        items += EnvironmentalIndexItem(
            id = "fire",
            label = "Queimadas",
            score0To100 = fireScore,
            levelLabel = riskWordLabel(fireSev),
            severity = fireSev,
            metricValueText = "${humidityPercent}% UR · ${windSpeedKmh.toInt()} km/h",
            detailText = if (fireScore >= 60) {
                "Ar seco e vento aumentam risco de focos de incêndio na vegetação"
            } else {
                "Umidade ou chuva prevista ajudam a conter propagação de fogo"
            }
        )

        // 6. Nevoeiro (visibilidade em km + proximidade ponto de orvalho + WMO 45/48)
        val visKm = visibilityKm ?: if (weatherCode in listOf(45, 48)) 0.8 else 18.0
        val dewSpread = dewPointC?.let { (tempC - it).coerceAtLeast(0.0) } ?: if (humidityPercent >= 92) 1.5 else 7.0
        val fogCodeBoost = if (weatherCode in listOf(45, 48)) 40 else 0
        val visFactor = when {
            visKm < 1.0 -> 55
            visKm < 3.0 -> 40
            visKm < 6.0 -> 26
            visKm < 10.0 -> 14
            else -> 4
        }
        val spreadFactor = if (dewSpread <= 2.0) 28 else if (dewSpread <= 4.0) 14 else 0
        val fogScore = (fogCodeBoost + visFactor + spreadFactor).coerceIn(5, 100)
        val fogSev = severityFromRiskScore(fogScore)
        val fogLabel = if (fogSev == EnvironmentalSeverity.LOW) "Bom" else riskWordLabel(fogSev)
        items += EnvironmentalIndexItem(
            id = "fog",
            label = "Nevoeiro",
            score0To100 = fogScore,
            levelLabel = fogLabel,
            severity = fogSev,
            metricValueText = String.format(java.util.Locale.US, "Vis %.1f km", visKm),
            detailText = if (fogScore >= 55) {
                "Visibilidade reduzida em rodovias e baixadas; atenção ao dirigir"
            } else {
                "Boa visibilidade horizontal na maior parte do dia"
            }
        )

        return items
    }

    private fun severityFromRiskScore(score: Int): EnvironmentalSeverity = when {
        score < 32 -> EnvironmentalSeverity.LOW
        score < 56 -> EnvironmentalSeverity.MODERATE
        score < 76 -> EnvironmentalSeverity.HIGH
        score < 90 -> EnvironmentalSeverity.VERY_HIGH
        else -> EnvironmentalSeverity.EXTREME
    }

    private fun riskWordLabel(sev: EnvironmentalSeverity): String = when (sev) {
        EnvironmentalSeverity.LOW -> "Baixo"
        EnvironmentalSeverity.MODERATE -> "Moderado"
        EnvironmentalSeverity.HIGH -> "Alto"
        EnvironmentalSeverity.VERY_HIGH -> "Muito Alto"
        EnvironmentalSeverity.EXTREME -> "Extremo"
    }
}
