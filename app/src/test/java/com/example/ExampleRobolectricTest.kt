package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.prefs.PanelSettings
import com.example.data.remote.server.LanServerPhase
import com.example.data.remote.server.LanServerState
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.SmartDeckTheme
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.WeatherUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Smart Deck", appName)
  }

  @Test
  fun `hidden top bar opens on single tap locks and unlocks on five taps`() {
    composeTestRule.setContent {
      var settings by remember { mutableStateOf(PanelSettings()) }
      SmartDeckTheme {
        DashboardScreen(
          clock = ClockUiState(timeHm = "14:30", seconds = "00", fullDate = "sexta-feira, 11 de dezembro"),
          settings = settings,
          sleepModeActive = false,
          weatherState = WeatherUiState.Loading,
          lanServerState = LanServerState(phase = LanServerPhase.RUNNING, ipAddress = "192.168.0.10", port = 8765),
          calendarEvents = emptyList(),
          newsArticles = emptyList(),
          newsRotationIndex = 0,
          onOpenIpGuide = {},
          onSetTouchLock = { locked -> settings = settings.copy(touchLockEnabled = locked) }
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hidden_sliding_top_bar").assertDoesNotExist()

    // 1 tap reveals the hidden bar with IP, Lock button, and Slide Name
    composeTestRule.onNodeWithTag("dashboard_touch_stage").performTouchInput { click() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hidden_sliding_top_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_discreet_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("touch_lock_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("top_bar_slide_name").assertIsDisplayed()

    // Activate lock -> bar hides immediately
    composeTestRule.onNodeWithTag("touch_lock_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hidden_sliding_top_bar").assertDoesNotExist()

    // Taps 1..4 do NOT reveal the bar while locked
    repeat(4) {
      composeTestRule.onNodeWithTag("dashboard_touch_stage").performTouchInput { click() }
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("hidden_sliding_top_bar").assertDoesNotExist()
    }

    // 5th tap unlocks and immediately slides down the top bar
    composeTestRule.onNodeWithTag("dashboard_touch_stage").performTouchInput { click() }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hidden_sliding_top_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("touch_lock_button").assertIsDisplayed()
  }

  @Test
  fun `weather slide shows google tabs and compact civil defense ticker with start date`() {
    val sampleHourly = (0 until 12).map { idx ->
      com.example.data.remote.weather.HourlyForecastPoint(
        isoTime = "2026-12-11T${(12 + idx).toString().padStart(2, '0')}:00",
        hourLabel = "${(12 + idx).toString().padStart(2, '0')}:00",
        temperatureC = 24.0 + (idx % 4),
        rainProbability = 30 + idx * 3,
        weatherCode = 2,
        uvIndex = 5.0,
        windSpeedKmh = 14.0 + idx
      )
    }
    val sampleDaily = (0 until 7).map { idx ->
      com.example.data.remote.weather.DailyForecastPoint(
        isoDate = "2026-12-${11 + idx}",
        dayLabel = if (idx == 0) "Hoje" else "Dia $idx",
        weatherCode = 2,
        maxTempC = 29.0,
        minTempC = 19.0,
        rainProbabilityMax = 40,
        uvIndexMax = 7.0,
        sunrise = "05:30",
        sunset = "18:45"
      )
    }
    val alert = com.example.data.remote.weather.WeatherAlert(
      title = "Defesa Civil / INMET · Chuvas Intensas",
      description = "Chuva forte e rajadas na região.",
      severity = com.example.data.remote.weather.AlertSeverity.WARNING,
      isCivilDefense = true,
      startedLabel = "11/12 14:00",
      expiresLabel = "Válido até 12/12 10:00",
      instruction = "Evite áreas de risco."
    )
    val snapshotWithAlert = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Curitiba",
      regionLabel = "PR, Brasil",
      latitude = -25.4,
      longitude = -49.2,
      currentTempC = 25.0,
      feelsLikeC = 26.0,
      humidityPercent = 70,
      windSpeedKmh = 18.0,
      windDirectionDeg = 135,
      pressureHpa = 1012.0,
      rainProbabilityNow = 45,
      uvIndexNow = 5.0,
      sunriseToday = "05:30",
      sunsetToday = "18:45",
      weatherCode = 2,
      isDay = true,
      hourly24 = sampleHourly,
      daily7 = sampleDaily,
      alerts = listOf(alert),
      updatedAtMillis = 1_765_480_000_000L
    )

    val weatherSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 1,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.WEATHER_ONLY
    )

    var showAlert by mutableStateOf(true)
    composeTestRule.setContent {
      val activeSnap = if (showAlert) snapshotWithAlert else snapshotWithAlert.copy(alerts = emptyList())
      SmartDeckTheme {
        DashboardScreen(
          clock = ClockUiState(timeHm = "17:00", seconds = "00", fullDate = "sexta-feira, 11 de dezembro"),
          settings = PanelSettings(slideConfigs = listOf(weatherSlide)),
          sleepModeActive = false,
          weatherState = WeatherUiState.Success(activeSnap),
          lanServerState = LanServerState(phase = LanServerPhase.RUNNING, ipAddress = "192.168.0.10", port = 8765),
          calendarEvents = emptyList(),
          newsArticles = emptyList(),
          newsRotationIndex = 0,
          onOpenIpGuide = {}
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("civil_defense_alert_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_start_date").assertIsDisplayed()
    composeTestRule.onNodeWithTag("weather_tab_temp").assertIsDisplayed()
    composeTestRule.onNodeWithTag("weather_tab_precip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("weather_tab_wind").assertIsDisplayed()

    // Clicking Google Weather metric tabs switches chart mode without popping down the hidden top bar
    composeTestRule.onNodeWithTag("weather_tab_precip").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hidden_sliding_top_bar").assertDoesNotExist()

    // When no Civil Defense alert is active, the ticker bar is omitted completely to maximize chart space
    showAlert = false
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("civil_defense_alert_card").assertDoesNotExist()
  }

  @Test
  fun `tela 6 computes real-time sunrise sunset and moon phase info`() {
    val defaultSlides = PanelSettings.defaultSlides()
    assertEquals(6, defaultSlides.size)
    assertEquals(com.example.data.local.prefs.SlideScreenType.SOLAR_LIVE, defaultSlides[5].screenType)
    assertEquals(true, defaultSlides[5].enabled)

    // Daytime at 12:00:00 between 06:00 and 18:00 -> Sun at 50% zenith
    val noonState = com.example.ui.screens.SolarCycleCalculator.compute(
      nowMillis = 1_765_480_000_000L, // ~Dec 2025/2026 valid epoch
      sunriseRaw = "06:00",
      sunsetRaw = "18:00",
      nowSecondsOfDayOverride = 12 * 3600
    )
    assertEquals(com.example.ui.screens.DaylightPhase.DAYTIME, noonState.phase)
    assertEquals(0.5f, noonState.sunProgress, 0.01f)
    assertEquals(90, noonState.elevationDeg)
    assertEquals("Já nasceu hoje", noonState.sunriseStatusLabel)
    assertEquals("Faltam 6h 00min", noonState.sunsetStatusLabel)

    // After sunset at 22:00:00 -> stays on today's sunset state & next sunrise countdown
    val afterSunsetState = com.example.ui.screens.SolarCycleCalculator.compute(
      nowMillis = 1_765_480_000_000L,
      sunriseRaw = "06:00",
      sunsetRaw = "18:00",
      nowSecondsOfDayOverride = 22 * 3600
    )
    assertEquals(com.example.ui.screens.DaylightPhase.AFTER_SUNSET, afterSunsetState.phase)
    assertEquals(1.0f, afterSunsetState.sunProgress, 0.01f)
    assertEquals("Já se pôs hoje", afterSunsetState.sunsetStatusLabel)
    assertEquals("Próximo em 8h 00min", afterSunsetState.sunriseStatusLabel)

    // Verify Moon Phase calculation at reference New Moon and +3 days (Lua Crescente) and +14.76 days (Lua Cheia)
    val refNewMoon = 947_182_440_000L
    val newMoon = com.example.ui.screens.SolarCycleCalculator.computeMoonPhase(refNewMoon)
    assertEquals("Lua Nova", newMoon.phaseName)

    val waxingCrescent = com.example.ui.screens.SolarCycleCalculator.computeMoonPhase(refNewMoon + 3L * 86_400_000L)
    assertEquals("Lua Crescente", waxingCrescent.phaseName)

    val fullMoon = com.example.ui.screens.SolarCycleCalculator.computeMoonPhase(refNewMoon + 15L * 86_400_000L)
    assertEquals("Lua Cheia", fullMoon.phaseName)
  }

  @Test
  fun `tela 6 renders sunrise sunset arc and daily moon phase card`() {
    val slide6 = PanelSettings.defaultSlides()[5]
    var testSecondsOfDay by mutableStateOf(15 * 3600)

    composeTestRule.setContent {
      SmartDeckTheme {
        com.example.ui.screens.SolarLiveSlideContent(
          slide = slide6,
          clock = ClockUiState(timeHm = "15:00", seconds = "00", fullDate = "sexta-feira, 11 de dezembro"),
          weatherSnapshot = null,
          sleepModeActive = false,
          compactHeight = false,
          nowSecondsOfDayOverride = testSecondsOfDay,
          nowMillisOverride = 947_182_440_000L + 3L * 86_400_000L // Lua Crescente
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("solar_live_slide").assertIsDisplayed()
    composeTestRule.onNodeWithTag("solar_live_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("solar_sunrise_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("solar_countdown_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("moon_phase_card").assertIsDisplayed()

    testSecondsOfDay = 21 * 3600 + 30 * 60
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("solar_live_canvas").assertIsDisplayed()
    composeTestRule.onNodeWithTag("moon_phase_card").assertIsDisplayed()
  }

  @Test
  fun `weather screen refreshes every 2 minutes and loops temperature precipitation wind smoothly`() {
    assertEquals(120_000L, com.example.ui.viewmodel.SmartDeckViewModel.WEATHER_REFRESH_INTERVAL_MS)
    assertEquals(2, PanelSettings().refreshIntervalMinutes)

    val sampleHourly = (0 until 8).map { idx ->
      com.example.data.remote.weather.HourlyForecastPoint(
        isoTime = "2026-12-11T${(12 + idx).toString().padStart(2, '0')}:00",
        hourLabel = "${(12 + idx).toString().padStart(2, '0')}:00",
        temperatureC = 22.0 + idx,
        rainProbability = 25 + idx * 5,
        weatherCode = 2,
        uvIndex = 4.0,
        windSpeedKmh = 12.0 + idx
      )
    }
    val snap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "São Paulo",
      regionLabel = "SP, Brasil",
      latitude = -23.55,
      longitude = -46.63,
      currentTempC = 24.0,
      feelsLikeC = 25.0,
      humidityPercent = 64,
      windSpeedKmh = 15.0,
      windDirectionDeg = 90,
      pressureHpa = 1014.0,
      rainProbabilityNow = 35,
      uvIndexNow = 5.0,
      sunriseToday = "05:15",
      sunsetToday = "18:45",
      weatherCode = 1,
      isDay = true,
      hourly24 = sampleHourly,
      daily7 = emptyList(),
      alerts = emptyList(),
      updatedAtMillis = 1_765_480_000_000L
    )
    val weatherSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 1,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.WEATHER_ONLY
    )

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      SmartDeckTheme {
        com.example.ui.screens.WeatherOnlySlideContent(
          slide = weatherSlide,
          clock = ClockUiState(timeHm = "17:26", seconds = "00", fullDate = "sexta-feira, 11 de dezembro"),
          weatherState = WeatherUiState.Success(snap),
          weatherSnapshot = snap,
          sleepModeActive = false,
          compactHeight = false,
          autoCycleIntervalMs = 2_000L
        )
      }
    }

    composeTestRule.mainClock.advanceTimeBy(1_300L)
    composeTestRule.onNodeWithTag("weather_chart_mode_temperature").assertIsDisplayed()

    composeTestRule.mainClock.advanceTimeBy(2_000L)
    composeTestRule.onNodeWithTag("weather_chart_mode_precipitation").assertIsDisplayed()

    composeTestRule.mainClock.advanceTimeBy(2_000L)
    composeTestRule.onNodeWithTag("weather_chart_mode_wind").assertIsDisplayed()

    composeTestRule.mainClock.advanceTimeBy(2_000L)
    composeTestRule.onNodeWithTag("weather_chart_mode_temperature").assertIsDisplayed()
  }

  @Test
  fun `12h format adds PT-BR period labels and converts hours cleanly`() {
    assertEquals("12:10 da madrugada", com.example.core.DateTimeUtils.formatHmString("00:10", use24HourFormat = false))
    assertEquals("03:15 da madrugada", com.example.core.DateTimeUtils.formatHmString("03:15", use24HourFormat = false))
    assertEquals("09:05 da manhã", com.example.core.DateTimeUtils.formatHmString("09:05", use24HourFormat = false))
    assertEquals("12:00 da tarde", com.example.core.DateTimeUtils.formatHmString("12:00", use24HourFormat = false))
    assertEquals("03:30 da tarde", com.example.core.DateTimeUtils.formatHmString("15:30", use24HourFormat = false))
    assertEquals("09:45 da noite", com.example.core.DateTimeUtils.formatHmString("21:45", use24HourFormat = false))
    assertEquals("21:45", com.example.core.DateTimeUtils.formatHmString("21:45", use24HourFormat = true))

    val solar12h = com.example.ui.screens.SolarCycleCalculator.compute(
      nowMillis = 1_765_480_000_000L,
      sunriseRaw = "06:00",
      sunsetRaw = "18:00",
      nowSecondsOfDayOverride = 15 * 3600,
      use24HourFormat = false
    )
    assertEquals("03:00:00", solar12h.liveTimeHms)
    assertEquals("da tarde", solar12h.periodLabel)
    assertEquals("06:00 da manhã", solar12h.sunriseHm)
    assertEquals("06:00 da noite", solar12h.sunsetHm)
  }

  @Test
  fun `clock and solar widgets display 12h period badges when 12h format is enabled`() {
    var use24h by mutableStateOf(false)
    val slide6 = PanelSettings.defaultSlides()[5]

    composeTestRule.setContent {
      SmartDeckTheme {
        val clock = if (use24h) {
          ClockUiState(
            timeHm = "20:15",
            seconds = "10",
            fullDate = "sexta-feira, 11 de dezembro",
            currentHour = 20,
            use24HourFormat = true,
            periodLabel = ""
          )
        } else {
          ClockUiState(
            timeHm = "08:15",
            seconds = "10",
            fullDate = "sexta-feira, 11 de dezembro",
            currentHour = 20,
            use24HourFormat = false,
            periodLabel = "da noite"
          )
        }
        androidx.compose.foundation.layout.Column {
          com.example.ui.components.StyledClockDisplay(
            clock = clock,
            style = com.example.data.local.prefs.ClockStyle.DIGITAL_CLASSIC,
            showSeconds = true,
            compactHeight = false
          )
          com.example.ui.screens.SolarLiveSlideContent(
            slide = slide6,
            clock = clock,
            weatherSnapshot = null,
            sleepModeActive = false,
            compactHeight = false,
            nowSecondsOfDayOverride = 20 * 3600 + 15 * 60,
            nowMillisOverride = 947_182_440_000L + 3L * 86_400_000L
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("clock_period_label").assertIsDisplayed()
    composeTestRule.onNodeWithTag("solar_live_period").assertIsDisplayed()

    use24h = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("clock_period_label").assertDoesNotExist()
    composeTestRule.onNodeWithTag("solar_live_period").assertDoesNotExist()
  }

  @Test
  fun `realearth infrared satellite tile math parses timestamps builds layered urls and normalizes legacy styles`() {
    val sampleJson = """
      [
        {
          "id": "G19-ABI-FD-BAND13-GRAD",
          "maxzoom": 10,
          "times": [
            "2026-12-12 17:40:00",
            "2026-12-12 17:50:00",
            "2026-12-12 18:00:00",
            "2026-12-12 18:10:00"
          ]
        }
      ]
    """.trimIndent()
    val candidates = com.example.data.remote.weather.SatelliteTileMath.candidateProductsFor("infra", -10.977, -61.995)
    assertEquals("G19-ABI-FD-BAND13-GRAD", candidates.first())

    val selection = com.example.data.remote.weather.SatelliteTileMath.parseRealEarthProductsOrTimes(sampleJson, candidates)
    org.junit.Assert.assertNotNull(selection)
    assertEquals("G19-ABI-FD-BAND13-GRAD", selection!!.productId)
    assertEquals(8, selection.maxSatZoom)
    assertEquals(4, selection.frames.size)
    assertEquals("20261212", selection.frames.last().dateYmd)
    assertEquals("181000", selection.frames.last().timeHms)

    val tileUrl = com.example.data.remote.weather.SatelliteTileMath.satelliteTileUrl(
      productId = selection.productId,
      dateYmd = selection.frames.last().dateYmd,
      timeHms = selection.frames.last().timeHms,
      zoom = 8,
      tileX = 83,
      tileY = 135
    )
    assertEquals("https://realearth.ssec.wisc.edu/tiles/G19-ABI-FD-BAND13-GRAD/20261212/181000/8/83/135.png", tileUrl)

    val baseUrl = com.example.data.remote.weather.SatelliteTileMath.baseMapTileUrl(10, 335, 542)
    assertEquals("https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/10/542/335", baseUrl)

    val labelUrl = com.example.data.remote.weather.SatelliteTileMath.labelOverlayTileUrl(10, 335, 542)
    assertEquals("https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Reference/MapServer/tile/10/542/335", labelUrl)

    assertEquals("infra", com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay("satellite"))
    assertEquals("infra", com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay("voyager"))
    assertEquals("ir_mono", com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay("clouds"))
    assertEquals("infra", com.example.data.local.prefs.PanelSettings().satelliteMapStyle)
    assertEquals(10, com.example.data.local.prefs.PanelSettings().satelliteZoomLevel)
    assertEquals(60_000L, com.example.ui.viewmodel.SmartDeckViewModel.SATELLITE_REFRESH_INTERVAL_MS)
  }

  @Test
  fun `four day temperature trend detects cooling warming and flat forecast`() {
    val baseHourly = listOf(
      com.example.data.remote.weather.HourlyForecastPoint(
        isoTime = "2026-12-12T12:00",
        hourLabel = "12:00",
        temperatureC = 25.0,
        rainProbability = 10,
        weatherCode = 1,
        uvIndex = 5.0,
        windSpeedKmh = 10.0
      )
    )
    fun makeSnap(todayMax: Double, todayMin: Double, nextMax: Double, nextMin: Double): com.example.data.remote.weather.WeatherSnapshot {
      val days = (0..6).map { idx ->
        com.example.data.remote.weather.DailyForecastPoint(
          isoDate = "2026-12-${12 + idx}",
          dayLabel = if (idx == 0) "Hoje" else "Dia $idx",
          weatherCode = 1,
          maxTempC = if (idx == 0) todayMax else nextMax,
          minTempC = if (idx == 0) todayMin else nextMin,
          rainProbabilityMax = 20,
          uvIndexMax = 6.0,
          sunrise = "05:30",
          sunset = "18:45"
        )
      }
      return com.example.data.remote.weather.WeatherSnapshot(
        cityName = "São Paulo",
        regionLabel = "SP, Brasil",
        latitude = -23.55,
        longitude = -46.63,
        currentTempC = 25.0,
        feelsLikeC = 25.0,
        humidityPercent = 60,
        windSpeedKmh = 12.0,
        windDirectionDeg = 90,
        pressureHpa = 1013.0,
        rainProbabilityNow = 10,
        uvIndexNow = 5.0,
        sunriseToday = "05:30",
        sunsetToday = "18:45",
        weatherCode = 1,
        isDay = true,
        hourly24 = baseHourly,
        daily7 = days,
        alerts = emptyList(),
        updatedAtMillis = 1_765_550_000_000L
      )
    }

    val cooling = com.example.data.remote.weather.WeatherMapper.computeFourDayTrend(makeSnap(28.0, 20.0, 26.0, 18.0))
    org.junit.Assert.assertNotNull(cooling)
    org.junit.Assert.assertTrue(cooling!!.isCooling)
    org.junit.Assert.assertTrue(cooling.message.contains("leve queda na temperatura"))

    val warming = com.example.data.remote.weather.WeatherMapper.computeFourDayTrend(makeSnap(22.0, 14.0, 25.0, 16.0))
    org.junit.Assert.assertNotNull(warming)
    org.junit.Assert.assertFalse(warming!!.isCooling)
    org.junit.Assert.assertTrue(warming.message.contains("alta nas temperaturas"))

    val flat = com.example.data.remote.weather.WeatherMapper.computeFourDayTrend(makeSnap(25.0, 17.0, 25.4, 17.2))
    org.junit.Assert.assertNull(flat)
  }

  @Test
  fun `weather trend banner shows once then slowly fades out and stays absent when flat`() {
    val sampleHourly = (0 until 6).map { idx ->
      com.example.data.remote.weather.HourlyForecastPoint(
        isoTime = "2026-12-12T${(12 + idx).toString().padStart(2, '0')}:00",
        hourLabel = "${(12 + idx).toString().padStart(2, '0')}:00",
        temperatureC = 24.0,
        rainProbability = 15,
        weatherCode = 1,
        uvIndex = 4.0,
        windSpeedKmh = 11.0
      )
    }
    val coolingDays = (0..6).map { idx ->
      com.example.data.remote.weather.DailyForecastPoint(
        isoDate = "2026-12-${12 + idx}",
        dayLabel = if (idx == 0) "Hoje" else "Dia $idx",
        weatherCode = 1,
        maxTempC = if (idx == 0) 29.0 else 26.0,
        minTempC = if (idx == 0) 20.0 else 18.0,
        rainProbabilityMax = 20,
        uvIndexMax = 6.0,
        sunrise = "05:30",
        sunset = "18:45"
      )
    }
    val coolingSnap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Curitiba",
      regionLabel = "PR, Brasil",
      latitude = -25.42,
      longitude = -49.27,
      currentTempC = 26.0,
      feelsLikeC = 26.0,
      humidityPercent = 65,
      windSpeedKmh = 14.0,
      windDirectionDeg = 120,
      pressureHpa = 1014.0,
      rainProbabilityNow = 15,
      uvIndexNow = 5.0,
      sunriseToday = "05:30",
      sunsetToday = "18:45",
      weatherCode = 1,
      isDay = true,
      hourly24 = sampleHourly,
      daily7 = coolingDays,
      alerts = emptyList(),
      updatedAtMillis = 1_765_550_000_000L
    )
    val weatherSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 1,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.WEATHER_ONLY
    )

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      SmartDeckTheme {
        com.example.ui.screens.WeatherOnlySlideContent(
          slide = weatherSlide,
          clock = ClockUiState(timeHm = "14:00", seconds = "00", fullDate = "sábado, 12 de dezembro"),
          weatherState = WeatherUiState.Success(coolingSnap),
          weatherSnapshot = coolingSnap,
          sleepModeActive = false,
          compactHeight = false,
          autoCycleIntervalMs = 0L
        )
      }
    }

    composeTestRule.mainClock.advanceTimeBy(1_000L)
    composeTestRule.onNodeWithTag("weather_temp_trend_banner").assertIsDisplayed()

    composeTestRule.mainClock.advanceTimeBy(9_000L)
    composeTestRule.onNodeWithTag("weather_temp_trend_banner").assertDoesNotExist()
  }

  @Test
  fun `satellite slide renders native layered infrared map animates frames and toggles playback`() {
    val baseTs = 1_765_550_000_000L
    val satSnapshot = com.example.data.remote.weather.SatelliteSnapshot(
      cityName = "São Paulo",
      latitude = -23.5505,
      longitude = -46.6333,
      zoom = 10,
      overlay = "infra",
      productId = "G19-ABI-FD-BAND13-GRAD",
      maxSatZoom = 8,
      windyModel = "gfs",
      frames = listOf(
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs - 20 * 60_000L,
          dateYmd = "20261212",
          timeHms = "140000",
          productId = "G19-ABI-FD-BAND13-GRAD"
        ),
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs - 10 * 60_000L,
          dateYmd = "20261212",
          timeHms = "141000",
          productId = "G19-ABI-FD-BAND13-GRAD"
        ),
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs,
          dateYmd = "20261212",
          timeHms = "142000",
          productId = "G19-ABI-FD-BAND13-GRAD"
        ),
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs + 10 * 60_000L,
          dateYmd = "20261212",
          timeHms = "143000",
          productId = "G19-ABI-FD-BAND13-GRAD"
        )
      ),
      currentCloudCoverPercent = 78,
      currentWindSpeedKmh = 14.0,
      currentTempC = 24.5,
      fetchedAtMillis = baseTs + 10 * 60_000L,
      sourceLabel = "Satélite Infra (INF) · GOES-19",
      windyApiConnected = true,
      hasLiveTimestamps = true
    )
    val satSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 2,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.SATELLITE_LIVE,
      hideCardBackdrop = true,
      weatherAnimated = true
    )

    composeTestRule.mainClock.autoAdvance = false
    composeTestRule.setContent {
      SmartDeckTheme {
        androidx.compose.runtime.CompositionLocalProvider(
          com.example.ui.components.LocalHideContentBackdrop provides true
        ) {
          com.example.ui.screens.SatelliteLiveSlideContent(
            slide = satSlide,
            clock = ClockUiState(timeHm = "14:30", seconds = "00", fullDate = "sábado, 12 de dezembro"),
            satelliteState = com.example.ui.viewmodel.SatelliteUiState.Success(satSnapshot),
            weatherSnapshot = null,
            sleepModeActive = false,
            compactHeight = false,
            frameCycleIntervalMs = 900L
          )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.onNodeWithTag("satellite_live_slide").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_live_map").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_live_pin").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_live_timestamp").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_active_frame_info").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_play_pause").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_range_1h").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_range_6h").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_range_24h").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_kelvin_legend").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_frame_dot_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_frame_dot_1").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_style_infra").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_style_ir_mono").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_zoom_in").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_zoom_out").assertIsDisplayed()

    // Advance clock to step through animated infrared cloud frames and toggle Play/Pause
    composeTestRule.mainClock.advanceTimeBy(1_000L)
    composeTestRule.onNodeWithTag("satellite_active_frame_info").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_play_pause").performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.onNodeWithTag("satellite_play_pause").assertIsDisplayed()
  }
}
