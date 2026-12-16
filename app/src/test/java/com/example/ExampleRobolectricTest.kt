package com.example

import android.content.Context
import androidx.compose.foundation.layout.size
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
  fun `12h format uses standard AM and PM labels and converts hours cleanly`() {
    assertEquals("12:10 AM", com.example.core.DateTimeUtils.formatHmString("00:10", use24HourFormat = false))
    assertEquals("03:15 AM", com.example.core.DateTimeUtils.formatHmString("03:15", use24HourFormat = false))
    assertEquals("09:05 AM", com.example.core.DateTimeUtils.formatHmString("09:05", use24HourFormat = false))
    assertEquals("12:00 PM", com.example.core.DateTimeUtils.formatHmString("12:00", use24HourFormat = false))
    assertEquals("03:30 PM", com.example.core.DateTimeUtils.formatHmString("15:30", use24HourFormat = false))
    assertEquals("09:45 PM", com.example.core.DateTimeUtils.formatHmString("21:45", use24HourFormat = false))
    assertEquals("21:45", com.example.core.DateTimeUtils.formatHmString("21:45", use24HourFormat = true))

    val solar12h = com.example.ui.screens.SolarCycleCalculator.compute(
      nowMillis = 1_765_480_000_000L,
      sunriseRaw = "06:00",
      sunsetRaw = "18:00",
      nowSecondsOfDayOverride = 15 * 3600,
      use24HourFormat = false
    )
    assertEquals("03:00:00", solar12h.liveTimeHms)
    assertEquals("PM", solar12h.periodLabel)
    assertEquals("06:00 AM", solar12h.sunriseHm)
    assertEquals("06:00 PM", solar12h.sunsetHm)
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
            periodLabel = "PM"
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
    assertEquals(7, selection.maxSatZoom)
    assertEquals(4, selection.frames.size)
    assertEquals("20261212", selection.frames.last().dateYmd)
    assertEquals("181000", selection.frames.last().timeHms)

    val tileUrl = com.example.data.remote.weather.SatelliteTileMath.satelliteTileUrl(
      productId = selection.productId,
      dateYmd = selection.frames.last().dateYmd,
      timeHms = selection.frames.last().timeHms,
      zoom = 7,
      tileX = 41,
      tileY = 67
    )
    assertEquals("https://realearth.ssec.wisc.edu/tiles/G19-ABI-FD-BAND13-GRAD_20261212_181000/7/41/67.png", tileUrl)

    val mesonetUrl = com.example.data.remote.weather.SatelliteTileMath.satelliteTileUrl(
      productId = com.example.data.remote.weather.SatelliteTileMath.MESONET_GOES_IR_PRODUCT,
      dateYmd = "",
      timeHms = "",
      zoom = 7,
      tileX = 41,
      tileY = 68,
      isLatestFallback = true,
      isMesonetFallback = true
    )
    assertEquals("https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/goes-ir-4km/7/41/68.png", mesonetUrl)

    val baseUrl = com.example.data.remote.weather.SatelliteTileMath.baseMapTileUrl(7, 41, 68)
    assertEquals("https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/7/68/41", baseUrl)

    val labelUrl = com.example.data.remote.weather.SatelliteTileMath.labelOverlayTileUrl(7, 41, 68)
    assertEquals("https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Reference/MapServer/tile/7/68/41", labelUrl)

    assertEquals("infra", com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay("satellite"))
    assertEquals("infra", com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay("voyager"))
    assertEquals("ir_mono", com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay("clouds"))
    assertEquals("infra", com.example.data.local.prefs.PanelSettings().satelliteMapStyle)
    assertEquals(7, com.example.data.local.prefs.PanelSettings().satelliteZoomLevel)
    assertEquals(60_000L, com.example.ui.viewmodel.SmartDeckViewModel.SATELLITE_REFRESH_INTERVAL_MS)

    // Verify top-level timestamp array parsing and zoom 5 preservation
    val timesArrayJson = """["20261215.174000", "20261215.175000", "20261215.180000"]"""
    val singleProdSelection = com.example.data.remote.weather.SatelliteTileMath.parseRealEarthProductsOrTimes(
      timesArrayJson,
      listOf("globalir")
    )
    org.junit.Assert.assertNotNull(singleProdSelection)
    assertEquals(3, singleProdSelection!!.frames.size)
    assertEquals("180000", singleProdSelection.frames.last().timeHms)

    val zoom5Json = """[{"id": "globalir", "maxzoom": 5, "times": ["2026-12-15 18:00:00", "2026-12-15 18:10:00"]}]"""
    val zoom5Selection = com.example.data.remote.weather.SatelliteTileMath.parseRealEarthProductsOrTimes(
      zoom5Json,
      listOf("globalir")
    )
    assertEquals(5, zoom5Selection!!.maxSatZoom)

    // Verify RainViewer infrared multi-frame fallback parser & URL builder
    val rvJson = """
      {
        "host": "https://tilecache.rainviewer.com",
        "satellite": {
          "infrared": [
            { "time": 1765820400, "path": "/v2/satellite/1765820400" },
            { "time": 1765821000, "path": "/v2/satellite/1765821000" }
          ]
        }
      }
    """.trimIndent()
    val rvFrames = com.example.data.remote.weather.SatelliteTileMath.parseRainViewerInfraredJson(rvJson)
    assertEquals(2, rvFrames.size)
    val rvUrl = com.example.data.remote.weather.SatelliteTileMath.satelliteTileUrl(
      productId = rvFrames.last().productId,
      dateYmd = rvFrames.last().dateYmd,
      timeHms = rvFrames.last().timeHms,
      zoom = 7,
      tileX = 41,
      tileY = 67,
      rainViewerHost = rvFrames.last().rainViewerHost,
      rainViewerPath = rvFrames.last().rainViewerPath
    )
    assertEquals("https://tilecache.rainviewer.com/v2/satellite/1765821000/256/7/41/67/0/0_0.png", rvUrl)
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

    // Rainy days ahead while temperatures stay steady
    val rainyAheadDays = (0..6).map { idx ->
      com.example.data.remote.weather.DailyForecastPoint(
        isoDate = "2026-12-${12 + idx}",
        dayLabel = if (idx == 0) "Hoje" else "Dia $idx",
        weatherCode = if (idx == 0) 1 else 63,
        maxTempC = 26.0,
        minTempC = 18.0,
        rainProbabilityMax = if (idx == 0) 15 else 85,
        uvIndexMax = 5.0,
        sunrise = "05:30",
        sunset = "18:45"
      )
    }
    val rainySnap = makeSnap(26.0, 18.0, 26.0, 18.0).copy(daily7 = rainyAheadDays)
    val rainyTrend = com.example.data.remote.weather.WeatherMapper.computeFourDayTrend(rainySnap)
    org.junit.Assert.assertNotNull(rainyTrend)
    assertEquals(com.example.data.remote.weather.WeatherAheadKind.RAINY, rainyTrend!!.kind)
    org.junit.Assert.assertTrue(rainyTrend.message.contains("dias mais chuvosos"))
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
  fun `satellite slide renders read-only layered infrared map and animates frames without interactive controls`() {
    val baseTs = 1_765_550_000_000L
    val satSnapshot = com.example.data.remote.weather.SatelliteSnapshot(
      cityName = "São Paulo",
      latitude = -23.5505,
      longitude = -46.6333,
      zoom = 7,
      overlay = "infra",
      productId = "G19-ABI-FD-BAND13",
      maxSatZoom = 8,
      windyModel = "gfs",
      frames = listOf(
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs - 20 * 60_000L,
          dateYmd = "20261212",
          timeHms = "140000",
          productId = "G19-ABI-FD-BAND13"
        ),
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs - 10 * 60_000L,
          dateYmd = "20261212",
          timeHms = "141000",
          productId = "G19-ABI-FD-BAND13"
        ),
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs,
          dateYmd = "20261212",
          timeHms = "142000",
          productId = "G19-ABI-FD-BAND13"
        ),
        com.example.data.remote.weather.SatelliteFrame(
          timestampMs = baseTs + 10 * 60_000L,
          dateYmd = "20261212",
          timeHms = "143000",
          productId = "G19-ABI-FD-BAND13"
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
      weatherAnimated = false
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
            frameCycleIntervalMs = 550L
          )
        }
      }
    }

    composeTestRule.mainClock.advanceTimeBy(150L)
    composeTestRule.onNodeWithTag("satellite_live_slide").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_live_map").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_live_pin").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_live_timestamp").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_active_frame_info").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_kelvin_legend").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_frame_dot_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("satellite_frame_dot_1").assertIsDisplayed()
    val dot0WidthBefore = composeTestRule.onNodeWithTag("satellite_frame_dot_0").fetchSemanticsNode().boundsInRoot.width
    val dot1WidthBefore = composeTestRule.onNodeWithTag("satellite_frame_dot_1").fetchSemanticsNode().boundsInRoot.width
    org.junit.Assert.assertTrue(dot0WidthBefore > dot1WidthBefore)

    // Ensure satellite slide stays strictly read-only with no interactive buttons
    composeTestRule.onNodeWithTag("satellite_play_pause").assertDoesNotExist()
    composeTestRule.onNodeWithTag("satellite_range_1h").assertDoesNotExist()
    composeTestRule.onNodeWithTag("satellite_style_infra").assertDoesNotExist()
    composeTestRule.onNodeWithTag("satellite_zoom_in").assertDoesNotExist()

    // Advance clock to step through animated infrared cloud frames even with weatherAnimated = false
    composeTestRule.mainClock.advanceTimeBy(600L)
    composeTestRule.onNodeWithTag("satellite_active_frame_info").assertIsDisplayed()
    val dot0WidthAfter = composeTestRule.onNodeWithTag("satellite_frame_dot_0").fetchSemanticsNode().boundsInRoot.width
    val dot1WidthAfter = composeTestRule.onNodeWithTag("satellite_frame_dot_1").fetchSemanticsNode().boundsInRoot.width
    org.junit.Assert.assertTrue("Expected dot 1 to become active after advancing 600ms", dot1WidthAfter > dot0WidthAfter)
  }

  @Test
  fun `civil defense slide displays breaking news on alert and all clear when empty`() {
    val alert = com.example.data.remote.weather.WeatherAlert(
      title = "Alerta Severo de Tempestade",
      description = "Chuva intensa com risco de alagamento nas próximas horas.",
      severity = com.example.data.remote.weather.AlertSeverity.SEVERE,
      isCivilDefense = true,
      startedLabel = "15/12 14:00",
      expiresLabel = "Válido até 15/12 22:00",
      instruction = "Procure abrigo seguro."
    )
    val baseSnap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Curitiba",
      regionLabel = "PR, Brasil",
      latitude = -25.42,
      longitude = -49.27,
      currentTempC = 22.0,
      feelsLikeC = 22.0,
      humidityPercent = 82,
      windSpeedKmh = 28.0,
      windDirectionDeg = 180,
      pressureHpa = 1006.0,
      rainProbabilityNow = 90,
      uvIndexNow = 2.0,
      sunriseToday = "05:25",
      sunsetToday = "18:55",
      weatherCode = 95,
      isDay = true,
      hourly24 = emptyList(),
      daily7 = emptyList(),
      alerts = listOf(alert),
      updatedAtMillis = 1_765_800_000_000L
    )
    val cdSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 3,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.CIVIL_DEFENSE,
      weatherAnimated = true
    )

    var showAlert by mutableStateOf(true)
    composeTestRule.setContent {
      val snap = if (showAlert) baseSnap else baseSnap.copy(alerts = emptyList())
      SmartDeckTheme {
        com.example.ui.screens.CivilDefenseSlideContent(
          slide = cdSlide,
          clock = ClockUiState(timeHm = "14:20", seconds = "00", fullDate = "terça-feira, 15 de dezembro"),
          weatherState = WeatherUiState.Success(snap),
          weatherSnapshot = snap,
          sleepModeActive = false,
          compactHeight = false
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("civil_defense_slide").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_alert_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_exclamation_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_breaking_marquee").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_all_clear").assertDoesNotExist()

    showAlert = false
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("civil_defense_all_clear").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_alert_active").assertDoesNotExist()
  }

  @Test
  fun `weather ambient overlay and clima vivo sky adapt to conditions and hide in sleep mode`() {
    var sleepActive by mutableStateOf(false)
    var wCode by mutableStateOf(95) // thunderstorm

    composeTestRule.setContent {
      SmartDeckTheme {
        androidx.compose.foundation.layout.Box {
          com.example.ui.components.ClimaVivoSkyBackground(
            weatherCode = wCode,
            isDay = true,
            sleepModeActive = sleepActive
          )
          com.example.ui.components.WeatherAmbientOverlay(
            weatherCode = wCode,
            isDay = true,
            animated = true,
            sleepModeActive = sleepActive
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("clima_vivo_sky_bg").assertIsDisplayed()
    composeTestRule.onNodeWithTag("weather_ambient_overlay_storm").assertIsDisplayed()

    wCode = 61 // rain
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("weather_ambient_overlay_rain").assertIsDisplayed()

    sleepActive = true
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("weather_ambient_overlay_rain").assertDoesNotExist()
  }

  @Test
  fun `news repository extracts article images from meta tags and figure html`() {
    val app = ApplicationProvider.getApplicationContext<SmartDeckApplication>()
    val repo = app.container.newsRepository

    val ogHtml = """
      <html><head>
        <meta content="https://cdn.example.com/news/hero-photo.jpg" property="og:image" />
      </head><body></body></html>
    """.trimIndent()
    assertEquals("https://cdn.example.com/news/hero-photo.jpg", repo.extractBestImageFromHtml(ogHtml, "https://example.com/a"))

    val figureHtml = """
      <html><head>
        <meta property="og:image" content="https://lh3.googleusercontent.com/j6_cofbog-logo.png" />
      </head><body>
        <figure><img data-src="/media/local-flood.webp" alt="Chuva" /></figure>
      </body></html>
    """.trimIndent()
    assertEquals("https://portal.example.com.br/media/local-flood.webp", repo.extractBestImageFromHtml(figureHtml, "https://portal.example.com.br/post"))
  }

  @Test
  fun `wallpaper palette analyzer detects light vs dark surfaces and vivid accent`() {
    val brightBitmap = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888)
    brightBitmap.eraseColor(android.graphics.Color.rgb(240, 245, 250))
    val lightResult = com.example.core.WallpaperPaletteAnalyzer.analyzeBitmap(brightBitmap)
    org.junit.Assert.assertTrue(lightResult.isLight)
    org.junit.Assert.assertTrue(lightResult.dominantHex.startsWith("#"))
    brightBitmap.recycle()

    val darkBitmap = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888)
    darkBitmap.eraseColor(android.graphics.Color.rgb(18, 82, 168))
    val darkResult = com.example.core.WallpaperPaletteAnalyzer.analyzeBitmap(darkBitmap)
    org.junit.Assert.assertFalse(darkResult.isLight)
    org.junit.Assert.assertTrue(darkResult.dominantHex.startsWith("#"))
    darkBitmap.recycle()
  }

  @Test
  fun `beta 150 settings rename slide labels and web html includes all 150 controls and backup`() {
    assertEquals("Relógio", com.example.data.local.prefs.SlideScreenType.CLOCK_ONLY.label)
    assertEquals("Clima", com.example.data.local.prefs.SlideScreenType.WEATHER_ONLY.label)
    assertEquals("Satélite", com.example.data.local.prefs.SlideScreenType.SATELLITE_LIVE.label)
    assertEquals("Lembrete", com.example.data.local.prefs.SlideScreenType.TEXT_REMINDER.label)
    assertEquals("Pôr do Sol", com.example.data.local.prefs.SlideScreenType.SOLAR_LIVE.label)
    assertEquals("Defesa Civil", com.example.data.local.prefs.SlideScreenType.CIVIL_DEFENSE.label)
    assertEquals("Índices do tempo", com.example.data.local.prefs.SlideScreenType.WEATHER_INDICES.label)
    assertEquals("weather_anim", com.example.data.local.prefs.SlideGadgetOption.WEATHER_ANIMATION.id)
    org.junit.Assert.assertTrue(com.example.data.local.prefs.SlideGadgetOption.CD_ALERT_MAP.civilDefenseOnly)
    org.junit.Assert.assertTrue(com.example.data.local.prefs.SlideGadgetOption.CD_DURATION_DAYS.civilDefenseOnly)
    org.junit.Assert.assertTrue(com.example.data.local.prefs.SlideGadgetOption.CD_HIGHLIGHTS.civilDefenseOnly)
    org.junit.Assert.assertTrue(com.example.data.local.prefs.SlideGadgetOption.CD_ANIMATIONS.civilDefenseOnly)
    org.junit.Assert.assertFalse(com.example.data.local.prefs.SlideGadgetOption.CLOCK_MINI.civilDefenseOnly)

    val lanHtml = com.example.data.remote.server.LanWebPageHtml.buildHtml()
    org.junit.Assert.assertTrue(lanHtml.contains("Beta 1.5.1"))
    org.junit.Assert.assertFalse(lanHtml.contains("Beta 1.5.0"))
    org.junit.Assert.assertTrue(lanHtml.contains("syncSlideBackdropLock"))
    org.junit.Assert.assertFalse(lanHtml.contains("ambientWeatherOverlayEnabled"))
    org.junit.Assert.assertFalse(lanHtml.contains("Nuvens e efeitos do tempo no fundo"))
    org.junit.Assert.assertTrue(lanHtml.contains("autoAmbientLightingTest"))
    org.junit.Assert.assertTrue(lanHtml.contains("wallpaperGlassCard"))
    org.junit.Assert.assertTrue(lanHtml.contains("remoteHostingTestEnabled"))
    org.junit.Assert.assertTrue(lanHtml.contains("burnInProtection"))
    org.junit.Assert.assertTrue(lanHtml.contains("alertSoundsEnabled"))
    org.junit.Assert.assertTrue(lanHtml.contains("batterySaverEnabled"))
    org.junit.Assert.assertTrue(lanHtml.contains("profilesEnabled"))
    org.junit.Assert.assertTrue(lanHtml.contains("remotePinCode"))
    org.junit.Assert.assertTrue(lanHtml.contains("exportBackupJson"))
    org.junit.Assert.assertTrue(lanHtml.contains("importBackupJson"))
    org.junit.Assert.assertTrue(lanHtml.contains("civil_defense"))
    org.junit.Assert.assertTrue(lanHtml.contains("AM"))
    org.junit.Assert.assertTrue(lanHtml.contains("PM"))

    val remoteHtml = com.example.data.remote.server.LanWebPageHtml.buildRemoteClientHtml()
    org.junit.Assert.assertTrue(remoteHtml.contains("Smart Deck Beta 1.5.1"))
    org.junit.Assert.assertFalse(remoteHtml.contains("Beta 1.5.0"))
    org.junit.Assert.assertTrue(remoteHtml.contains("ntfy.sh"))
    org.junit.Assert.assertTrue(remoteHtml.contains("connectRemote"))
    org.junit.Assert.assertTrue(remoteHtml.contains("id=\"pin\""))
    org.junit.Assert.assertTrue(remoteHtml.contains("inner.error"))
  }

  @Test
  fun `backup codec roundtrips full settings cities profiles and enforces civil defense gadget gating`() {
    val originalSettings = PanelSettings(
      dashboardLayout = com.example.data.local.prefs.DashboardLayoutStyle.VIDRO_IPHONE,
      burnInProtection = true,
      autoAmbientLightingTest = true,
      remotePinCode = "2468",
      alertSoundsEnabled = true,
      civilDefenseSoundEnabled = false,
      calendarSoundEnabled = true,
      batterySaverEnabled = true,
      batterySaverThresholdPercent = 25,
      profilesEnabled = true,
      slideConfigs = listOf(
        com.example.data.local.prefs.PanelSlideConfig(
          slot = 1,
          enabled = true,
          screenType = com.example.data.local.prefs.SlideScreenType.WEATHER_INDICES,
          gadgetIds = listOf("clock_mini", "cd_alert_map")
        ),
        com.example.data.local.prefs.PanelSlideConfig(
          slot = 2,
          enabled = true,
          screenType = com.example.data.local.prefs.SlideScreenType.CIVIL_DEFENSE,
          gadgetIds = listOf("cd_alert_map", "cd_duration_days", "cd_highlights")
        )
      )
    )
    val cities = listOf(
      com.example.data.local.prefs.BackupCityRecord("Curitiba", "PR", "Brasil", -25.42, -49.27, isSelected = true),
      com.example.data.local.prefs.BackupCityRecord("São Paulo", "SP", "Brasil", -23.55, -46.63, isSelected = false)
    )

    val json = com.example.data.local.prefs.SettingsBackupCodec.encodeBackupJson(originalSettings, cities)
    org.junit.Assert.assertTrue(json.contains("smart_deck_backup_v1"))
    org.junit.Assert.assertTrue(json.contains("Beta 1.5.1"))

    val restored = com.example.data.local.prefs.SettingsBackupCodec.parseBackupPayload(json)
    assertEquals(com.example.data.local.prefs.DashboardLayoutStyle.VIDRO_IPHONE, restored.settings.dashboardLayout)
    assertEquals(true, restored.settings.burnInProtection)
    assertEquals(true, restored.settings.autoAmbientLightingTest)
    assertEquals("2468", restored.settings.remotePinCode)
    assertEquals(false, restored.settings.civilDefenseSoundEnabled)
    assertEquals(25, restored.settings.batterySaverThresholdPercent)
    assertEquals(true, restored.settings.profilesEnabled)
    assertEquals(2, restored.cities.size)
    assertEquals("Curitiba", restored.cities.first().name)
    assertEquals(com.example.data.local.prefs.SlideScreenType.WEATHER_INDICES, restored.settings.slideConfigs[0].screenType)
    // cd_alert_map must be stripped from non-CIVIL_DEFENSE slide, preserved on CIVIL_DEFENSE slide
    assertEquals(listOf("clock_mini"), restored.settings.slideConfigs[0].gadgetIds)
    assertEquals(listOf("cd_alert_map", "cd_duration_days", "cd_highlights"), restored.settings.slideConfigs[1].gadgetIds)
  }

  @Test
  fun `time profiles evaluator matches weekday and overnight windows only when enabled`() {
    val cal = java.util.Calendar.getInstance().apply {
      set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
      set(java.util.Calendar.HOUR_OF_DAY, 8)
      set(java.util.Calendar.MINUTE, 30)
    }
    val morningRule = com.example.data.local.prefs.TimeProfileRule(
      id = "morning",
      name = "Manhã Útil",
      enabled = true,
      daysOfWeek = listOf(java.util.Calendar.MONDAY, java.util.Calendar.TUESDAY),
      startTime = "06:00",
      endTime = "12:00",
      dashboardLayout = "clara",
      enabledSlots = listOf(1, 2)
    )
    val disabledSettings = PanelSettings(profilesEnabled = false, timeProfiles = listOf(morningRule))
    org.junit.Assert.assertNull(com.example.data.local.prefs.ProfileScheduleEvaluator.resolveActiveProfile(disabledSettings, cal))

    val activeSettings = PanelSettings(profilesEnabled = true, timeProfiles = listOf(morningRule))
    val resolved = com.example.data.local.prefs.ProfileScheduleEvaluator.resolveActiveProfile(activeSettings, cal)
    assertEquals("morning", resolved?.id)

    // Overnight window check (22:00 to 06:00)
    org.junit.Assert.assertTrue(com.example.data.local.prefs.ProfileScheduleEvaluator.isMinuteInWindow(23 * 60 + 30, "22:00", "06:00"))
    org.junit.Assert.assertTrue(com.example.data.local.prefs.ProfileScheduleEvaluator.isMinuteInWindow(3 * 60, "22:00", "06:00"))
    org.junit.Assert.assertFalse(com.example.data.local.prefs.ProfileScheduleEvaluator.isMinuteInWindow(14 * 60, "22:00", "06:00"))
  }

  @Test
  fun `battery saver sound silencer and remote pin guard enforce safety rules`() {
    // Battery saver active only when enabled, unplugged, and percent <= threshold
    org.junit.Assert.assertTrue(
      com.example.system.BatteryStatusMonitor.isSmartBatterySaverActive(
        status = com.example.system.BatteryStatus(percent = 18, isCharging = false),
        enabled = true,
        thresholdPercent = 20
      )
    )
    org.junit.Assert.assertFalse(
      com.example.system.BatteryStatusMonitor.isSmartBatterySaverActive(
        status = com.example.system.BatteryStatus(percent = 18, isCharging = true),
        enabled = true,
        thresholdPercent = 20
      )
    )
    org.junit.Assert.assertFalse(
      com.example.system.BatteryStatusMonitor.isSmartBatterySaverActive(
        status = com.example.system.BatteryStatus(percent = 25, isCharging = false),
        enabled = true,
        thresholdPercent = 20
      )
    )

    // Alert sound strictly silenced during Sleep Mode
    org.junit.Assert.assertFalse(com.example.system.AlertSoundPlayer.shouldPlayAlertSound(sleepActive = true, masterEnabled = true, categoryEnabled = true))
    org.junit.Assert.assertFalse(com.example.system.AlertSoundPlayer.shouldPlayAlertSound(sleepActive = false, masterEnabled = false, categoryEnabled = true))
    org.junit.Assert.assertTrue(com.example.system.AlertSoundPlayer.shouldPlayAlertSound(sleepActive = false, masterEnabled = true, categoryEnabled = true))

    // Remote PIN guard locks for 5 minutes after 5 bad guesses
    val guard = com.example.data.remote.server.RemotePinGuard()
    val t0 = 1_765_800_000_000L
    repeat(4) { attempt ->
      val r = guard.verify("4321", "0000", nowMs = t0 + attempt * 1000L)
      org.junit.Assert.assertFalse(r.allowed)
      org.junit.Assert.assertFalse(r.locked)
      assertEquals(4 - attempt, r.attemptsLeft)
    }
    val fifth = guard.verify("4321", "0000", nowMs = t0 + 5000L)
    org.junit.Assert.assertFalse(fifth.allowed)
    org.junit.Assert.assertTrue(fifth.locked)
    org.junit.Assert.assertTrue(fifth.remainingSeconds >= 299)

    // Even valid PIN is blocked during lockout window
    val blockedRightAfter = guard.verify("4321", "4321", nowMs = t0 + 10_000L)
    org.junit.Assert.assertFalse(blockedRightAfter.allowed)
    org.junit.Assert.assertTrue(blockedRightAfter.locked)

    // After 5+ minutes lockout expires and valid PIN succeeds
    val afterUnlock = guard.verify("4321", "4321", nowMs = t0 + 5000L + 5 * 60_000L + 10L)
    org.junit.Assert.assertTrue(afterUnlock.allowed)
    org.junit.Assert.assertFalse(afterUnlock.locked)
  }

  @Test
  fun `environmental indices computation builds all 6 daily local risk metrics`() {
    val indices = com.example.data.remote.weather.WeatherMapper.computeEnvironmentalIndices(
      tempC = 29.0,
      humidityPercent = 80,
      windSpeedKmh = 8.0,
      rainProbabilityNow = 70,
      rainProbabilityMaxToday = 85,
      uvIndexMaxToday = 9.5,
      weatherCode = 95,
      dewPointC = 22.0,
      visibilityKm = 4.0,
      capeJkg = 1900.0,
      europeanAqi = 18,
      pm25UgM3 = 8.0,
      pm10UgM3 = 14.0,
      ozoneUgM3 = 42.0
    )
    assertEquals(listOf("mosquito", "uv", "air_quality", "lightning", "fire", "fog"), indices.map { it.id })
    assertEquals("Muito alto", indices.first { it.id == "uv" }.levelLabel)
    assertEquals("Bom", indices.first { it.id == "air_quality" }.levelLabel)
    org.junit.Assert.assertTrue(indices.first { it.id == "mosquito" }.score0To100 >= 75)
    org.junit.Assert.assertTrue(indices.first { it.id == "lightning" }.score0To100 >= 75)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w720dp-h400dp-land")
  fun `weather indices slide renders all 6 graphical cards`() {
    val indices = com.example.data.remote.weather.WeatherMapper.computeEnvironmentalIndices(
      tempC = 27.0,
      humidityPercent = 76,
      windSpeedKmh = 10.0,
      rainProbabilityNow = 40,
      rainProbabilityMaxToday = 65,
      uvIndexMaxToday = 8.5,
      weatherCode = 2,
      dewPointC = 20.0,
      visibilityKm = 16.0,
      capeJkg = 900.0,
      europeanAqi = 20,
      pm25UgM3 = 9.0,
      pm10UgM3 = 16.0,
      ozoneUgM3 = 40.0
    )
    val snap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Ji-Paraná",
      regionLabel = "RO, Brasil",
      latitude = -10.88,
      longitude = -61.95,
      currentTempC = 27.0,
      feelsLikeC = 29.0,
      humidityPercent = 76,
      windSpeedKmh = 10.0,
      windDirectionDeg = 90,
      pressureHpa = 1011.0,
      rainProbabilityNow = 40,
      uvIndexNow = 8.5,
      sunriseToday = "05:50",
      sunsetToday = "18:20",
      weatherCode = 2,
      isDay = true,
      hourly24 = emptyList(),
      daily7 = emptyList(),
      alerts = emptyList(),
      updatedAtMillis = 1_765_800_000_000L,
      environmentalIndices = indices,
      indicesUpdatedDateLabel = "16/12"
    )
    composeTestRule.setContent {
      SmartDeckTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(
            width = androidx.compose.ui.unit.Dp(720f),
            height = androidx.compose.ui.unit.Dp(400f)
          )
        ) {
          com.example.ui.screens.WeatherIndicesSlideContent(
            clock = ClockUiState(timeHm = "14:00", seconds = "00", fullDate = "quarta-feira, 16 de dezembro"),
            weatherState = WeatherUiState.Success(snap),
            weatherSnapshot = snap,
            sleepModeActive = false,
            compactHeight = false
          )
        }
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("weather_indices_slide").assertIsDisplayed()
    listOf("mosquito", "uv", "air_quality", "lightning", "fire", "fog").forEach { id ->
      composeTestRule.onNodeWithTag("weather_index_card_$id").assertIsDisplayed()
    }
  }

  @Test
  fun `civil defense slide removes reading mode button and renders duration chip and exclusive gadgets`() {
    val alert = com.example.data.remote.weather.WeatherAlert(
      title = "Tempestade Severa com Ventania",
      description = "Risco de rajadas acima de 80 km/h e queda de granizo.",
      severity = com.example.data.remote.weather.AlertSeverity.SEVERE,
      isCivilDefense = true,
      startedLabel = "16/12 14:00",
      expiresLabel = "Válido até 18/12 14:00",
      instruction = "Permaneça em local abrigado.",
      durationDaysLabel = "2 dias",
      durationDaysCount = 2,
      affectedStatesLabel = "PR, SC",
      polygonPoints = listOf(-25.3 to -49.4, -25.3 to -49.1, -25.6 to -49.1, -25.6 to -49.4)
    )
    val snap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Curitiba",
      regionLabel = "PR, Brasil",
      latitude = -25.42,
      longitude = -49.27,
      currentTempC = 22.0,
      feelsLikeC = 22.0,
      humidityPercent = 85,
      windSpeedKmh = 35.0,
      windDirectionDeg = 180,
      pressureHpa = 1004.0,
      rainProbabilityNow = 95,
      uvIndexNow = 2.0,
      sunriseToday = "05:25",
      sunsetToday = "18:55",
      weatherCode = 99,
      isDay = true,
      hourly24 = emptyList(),
      daily7 = emptyList(),
      alerts = listOf(alert),
      updatedAtMillis = 1_765_800_000_000L
    )
    val cdSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 3,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.CIVIL_DEFENSE,
      weatherAnimated = true
    )

    composeTestRule.setContent {
      SmartDeckTheme {
        androidx.compose.foundation.layout.Column {
          androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.weight(1f)) {
            com.example.ui.screens.CivilDefenseSlideContent(
              slide = cdSlide,
              clock = ClockUiState(timeHm = "14:20", seconds = "00", fullDate = "quarta-feira, 16 de dezembro"),
              weatherState = WeatherUiState.Success(snap),
              weatherSnapshot = snap,
              sleepModeActive = false,
              compactHeight = false
            )
          }
          com.example.ui.screens.SlideGadgetRack(
            gadgets = listOf(
              com.example.data.local.prefs.SlideGadgetOption.CD_ALERT_MAP,
              com.example.data.local.prefs.SlideGadgetOption.CD_DURATION_DAYS,
              com.example.data.local.prefs.SlideGadgetOption.CD_HIGHLIGHTS,
              com.example.data.local.prefs.SlideGadgetOption.CD_ANIMATIONS
            ),
            horizontal = true,
            clock = ClockUiState(timeHm = "14:20", seconds = "00", fullDate = "quarta-feira, 16 de dezembro"),
            showSeconds = false,
            weatherSnapshot = snap,
            calendarEvents = emptyList(),
            newsArticles = emptyList(),
            newsRotationIndex = 0,
            sleepModeActive = false
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("civil_defense_alert_active").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_duration_chip").assertIsDisplayed()
    composeTestRule.onNodeWithTag("civil_defense_reading_mode_toggle").assertDoesNotExist()
    composeTestRule.onNodeWithTag("civil_defense_reading_spotlight").assertDoesNotExist()

    composeTestRule.onNodeWithTag("gadget_cd_alert_map").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gadget_cd_duration_days").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gadget_cd_highlights").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gadget_cd_animations").assertIsDisplayed()
  }

  @Test
  fun `lan server screen shows qr code and beta 150 badge and top bar displays battery pill`() {
    composeTestRule.setContent {
      SmartDeckTheme {
        androidx.compose.foundation.layout.Column {
          com.example.ui.components.HiddenSlidingTopBar(
            visible = true,
            lanServerState = LanServerState(phase = LanServerPhase.RUNNING, ipAddress = "192.168.0.15", port = 8765),
            activeSlideLabel = "Clima",
            sleepModeActive = false,
            touchLockEnabled = false,
            onOpenIpGuide = {},
            onToggleTouchLock = {},
            batteryStatus = com.example.system.BatteryStatus(percent = 17, isCharging = false),
            isPowerSavingActive = true
          )
          androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.weight(1f)) {
            com.example.ui.screens.LanServerScreen(
              lanServerState = LanServerState(phase = LanServerPhase.RUNNING, ipAddress = "192.168.0.15", port = 8765),
              onRefreshIp = {},
              onBackToDashboard = {}
            )
          }
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("top_bar_battery_pill").assertIsDisplayed()
    composeTestRule.onNodeWithTag("lan_qr_code").assertIsDisplayed()
    composeTestRule.onNodeWithTag("lan_server_url_text").assertIsDisplayed()
  }

  @Test
  fun `dashboard does not render background passing clouds overlay on slides`() {
    val snap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Curitiba",
      regionLabel = "PR, Brasil",
      latitude = -25.42,
      longitude = -49.27,
      currentTempC = 20.0,
      feelsLikeC = 20.0,
      humidityPercent = 78,
      windSpeedKmh = 12.0,
      windDirectionDeg = 90,
      pressureHpa = 1012.0,
      rainProbabilityNow = 25,
      uvIndexNow = 3.0,
      sunriseToday = "05:30",
      sunsetToday = "18:45",
      weatherCode = 3,
      isDay = true,
      hourly24 = emptyList(),
      daily7 = emptyList(),
      alerts = emptyList(),
      updatedAtMillis = 1_765_800_000_000L
    )
    val clockSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 1,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.CLOCK_ONLY,
      weatherAnimated = true
    )
    composeTestRule.setContent {
      SmartDeckTheme {
        DashboardScreen(
          clock = ClockUiState(timeHm = "14:00", seconds = "00", fullDate = "terça-feira, 15 de dezembro"),
          settings = PanelSettings(slideConfigs = listOf(clockSlide)),
          sleepModeActive = false,
          weatherState = WeatherUiState.Success(snap),
          lanServerState = LanServerState(phase = LanServerPhase.RUNNING, ipAddress = "192.168.0.10", port = 8765),
          calendarEvents = emptyList(),
          newsArticles = emptyList(),
          newsRotationIndex = 0,
          onOpenIpGuide = {}
        )
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("weather_ambient_overlay_overcast").assertDoesNotExist()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w720dp-h360dp-land")
  fun `clima chart hourly labels stay unclipped across all modes when civil defense alert bar is active on compact screen`() {
    val sampleHourly = (0 until 12).map { idx ->
      com.example.data.remote.weather.HourlyForecastPoint(
        isoTime = "2026-12-15T${(12 + idx).toString().padStart(2, '0')}:00",
        hourLabel = "${(12 + idx).toString().padStart(2, '0')}:00",
        temperatureC = 23.0 + (idx % 5),
        rainProbability = 40 + idx * 4,
        weatherCode = 95,
        uvIndex = 4.0,
        windSpeedKmh = 16.0 + idx
      )
    }
    val sampleDaily = (0..6).map { idx ->
      com.example.data.remote.weather.DailyForecastPoint(
        isoDate = "2026-12-${15 + idx}",
        dayLabel = if (idx == 0) "Hoje" else "Dia $idx",
        weatherCode = if (idx == 0) 95 else 61,
        maxTempC = if (idx == 0) 29.0 else 25.0,
        minTempC = if (idx == 0) 20.0 else 17.0,
        rainProbabilityMax = 75,
        uvIndexMax = 6.0,
        sunrise = "05:25",
        sunset = "18:55"
      )
    }
    val alert = com.example.data.remote.weather.WeatherAlert(
      title = "Defesa Civil · Tempestade Severa",
      description = "Chuva intensa e ventos fortes na cidade.",
      severity = com.example.data.remote.weather.AlertSeverity.SEVERE,
      isCivilDefense = true,
      startedLabel = "15/12 14:00",
      expiresLabel = "Válido até 15/12 23:00",
      instruction = "Mantenha-se em local seguro."
    )
    val snap = com.example.data.remote.weather.WeatherSnapshot(
      cityName = "Curitiba",
      regionLabel = "PR, Brasil",
      latitude = -25.42,
      longitude = -49.27,
      currentTempC = 25.0,
      feelsLikeC = 26.0,
      humidityPercent = 84,
      windSpeedKmh = 24.0,
      windDirectionDeg = 160,
      pressureHpa = 1007.0,
      rainProbabilityNow = 80,
      uvIndexNow = 3.0,
      sunriseToday = "05:25",
      sunsetToday = "18:55",
      weatherCode = 95,
      isDay = true,
      hourly24 = sampleHourly,
      daily7 = sampleDaily,
      alerts = listOf(alert),
      updatedAtMillis = 1_765_800_000_000L
    )
    val weatherSlide = com.example.data.local.prefs.PanelSlideConfig(
      slot = 1,
      enabled = true,
      screenType = com.example.data.local.prefs.SlideScreenType.WEATHER_ONLY
    )

    composeTestRule.setContent {
      SmartDeckTheme {
        androidx.compose.foundation.layout.Box(
          modifier = androidx.compose.ui.Modifier.size(
            width = androidx.compose.ui.unit.Dp(720f),
            height = androidx.compose.ui.unit.Dp(360f)
          )
        ) {
          com.example.ui.screens.WeatherOnlySlideContent(
            slide = weatherSlide,
            clock = ClockUiState(timeHm = "14:30", seconds = "00", fullDate = "terça-feira, 15 de dezembro"),
            weatherState = WeatherUiState.Success(snap),
            weatherSnapshot = snap,
            sleepModeActive = false,
            compactHeight = true,
            autoCycleIntervalMs = 0L
          )
        }
      }
    }

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("civil_defense_alert_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("weather_chart_card").assertIsDisplayed()

    val modesAndTabs = listOf(
      "weather_tab_temp" to "weather_chart_mode_temperature",
      "weather_tab_precip" to "weather_chart_mode_precipitation",
      "weather_tab_wind" to "weather_chart_mode_wind"
    )
    modesAndTabs.forEach { (tabTag, chartTag) ->
      composeTestRule.onNodeWithTag(tabTag).performClick()
      composeTestRule.waitForIdle()
      val alertBounds = composeTestRule.onNodeWithTag("civil_defense_alert_card").fetchSemanticsNode().boundsInRoot
      val day0Bounds = composeTestRule.onNodeWithTag("weather_day_card_0").fetchSemanticsNode().boundsInRoot
      val cardBounds = composeTestRule.onNodeWithTag("weather_chart_card").fetchSemanticsNode().boundsInRoot
      val chartNode = composeTestRule.onNodeWithTag(chartTag)
      val chartBounds = chartNode.fetchSemanticsNode().boundsInRoot
      val tabBounds = composeTestRule.onNodeWithTag(tabTag).fetchSemanticsNode().boundsInRoot
      val hoursNode = composeTestRule.onNodeWithTag("weather_chart_hours_row")
      val hoursBounds = hoursNode.fetchSemanticsNode().boundsInRoot
      org.junit.Assert.assertTrue(
        "Chart height must be > 20f for $chartTag (chart=$chartBounds, hours=$hoursBounds, card=$cardBounds, tab=$tabBounds, alert=$alertBounds, day0=$day0Bounds)",
        chartBounds.height > 20f
      )
      org.junit.Assert.assertTrue(
        "Hourly row height must be > 10f for $chartTag (hours=$hoursBounds, chart=$chartBounds, card=$cardBounds, tab=$tabBounds)",
        hoursBounds.height > 10f
      )
      org.junit.Assert.assertTrue(
        "Hourly row top (${hoursBounds.top}) should be below tab bottom (${tabBounds.bottom}) for $chartTag (hours=$hoursBounds, chart=$chartBounds, card=$cardBounds)",
        hoursBounds.top >= tabBounds.bottom - 1f
      )
      org.junit.Assert.assertTrue(
        "Hourly row bottom (${hoursBounds.bottom}) must stay inside chart card bottom (${cardBounds.bottom}) for $chartTag (hours=$hoursBounds, chart=$chartBounds, card=$cardBounds)",
        hoursBounds.bottom <= cardBounds.bottom + 1f
      )
      chartNode.assertIsDisplayed()
      hoursNode.assertIsDisplayed()
    }
  }
}
