package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_deck_prefs")

enum class DashboardLayoutStyle(val id: String, val label: String, val subtitle: String) {
    CLARA("clara", "Clara", "Visual claro, limpo e luminoso para o dia"),
    ESCURA("escura", "Escura", "OLED profundo para máxima economia de bateria"),
    MODERNA("moderna", "Moderna", "Painel vidro translúcido com brilho suave"),
    CORES_DINAMICAS("cores_dinamicas", "Cores em Movimento", "Fundo vivo animado com as cores que você escolher"),
    MODIFICADA("modificada", "Modificada", "Layout adaptável claro/escuro por horário")
}

enum class ThemeMode(val id: String, val label: String) {
    DARK("dark", "Escuro"),
    LIGHT("light", "Claro"),
    AUTO("auto", "Automático")
}

enum class OrientationMode(val id: String, val label: String) {
    AUTO("auto", "Automática"),
    LANDSCAPE("landscape", "Paisagem"),
    PORTRAIT("portrait", "Retrato")
}

enum class SlideScreenType(val id: String, val label: String) {
    CLOCK_WEATHER("clock_weather", "Relógio e Tempo"),
    WEATHER_ONLY("weather_only", "Clima (Previsão + Defesa Civil)"),
    SATELLITE_LIVE("satellite_live", "Satélite Ao Vivo (Infravermelho)"),
    PHOTO_GIF("photo_gif", "Fotos ou GIF"),
    CALENDAR("calendar", "Calendário e Agenda"),
    CLOCK_ONLY("clock_only", "Apenas Relógio"),
    TEXT_REMINDER("text_reminder", "Texto / Lembrete"),
    NEWS_LOCAL("news_local", "Notícias Locais"),
    SOLAR_LIVE("solar_live", "Nascer & Pôr do Sol + Lua")
}

enum class ClockStyle(val id: String, val label: String) {
    DIGITAL_CLASSIC("digital_classic", "Digital Clássico"),
    DIGITAL_MODERN("digital_modern", "Digital Moderno"),
    CLOCK_TOP_WEATHER_BOTTOM("clock_top_weather_bottom", "Relógio Topo + Tempo Abaixo"),
    ANALOG_MINIMAL("analog_minimal", "Analógico Ponteiros"),
    ANALOG_SWISS("analog_swiss", "Analógico Suíço"),
    FLIP_RETRO("flip_retro", "Blocos Flip"),
    COMPACT_INFO("compact_info", "Compacto Editorial")
}

enum class SlideTransitionStyle(val id: String, val label: String) {
    SMOOTH_SLIDE("smooth_slide", "Apresentação Inteligente"),
    CINEMATIC_FADE("cinematic_fade", "Fade Cinematográfico"),
    SOFT_ZOOM("soft_zoom", "Zoom Sutil"),
    VERTICAL_RISE("vertical_rise", "Elevação Vertical")
}

enum class ImageFitMode(val id: String, val label: String) {
    FIT("fit", "Inteira (Sem Cortes)"),
    CROP("crop", "Preencher Tela")
}

enum class TextAnimStyle(val id: String, val label: String) {
    APPLE_WORDS("apple_words", "Palavras (Estilo Apple)"),
    TYPEWRITER("typewriter", "Digitando Letra por Letra")
}

enum class GadgetPosition(val id: String, val label: String) {
    RIGHT("right", "Direita"),
    LEFT("left", "Esquerda"),
    BOTTOM("bottom", "Inferior"),
    TOP("top", "Superior")
}

enum class SlideGadgetOption(val id: String, val label: String) {
    CLOCK_MINI("clock_mini", "Hora / Relógio"),
    WEATHER_METRICS("weather_metrics", "Métricas Clima"),
    HOURLY_MINI("hourly_mini", "Previsão 6 Horas"),
    CALENDAR_UPCOMING("calendar_upcoming", "Próximos Eventos"),
    SUN_UV("sun_uv", "Sol & UV"),
    NEWS_TICKER("news_ticker", "Notícia Rápida")
}

enum class SatelliteMapStyle(val id: String, val label: String) {
    INFRA("infra", "Satélite Infra (Nuvens Colorizadas)"),
    IR_MONO("ir_mono", "Nuvens IR (Escala Cinza)")
}

data class PanelSlideConfig(
    val slot: Int,
    val enabled: Boolean = false,
    val screenType: SlideScreenType = SlideScreenType.CLOCK_WEATHER,
    val durationSeconds: Int = 60,
    val clockStyle: ClockStyle = ClockStyle.DIGITAL_MODERN,
    val gadgetIds: List<String> = emptyList(),
    val gadgetPosition: GadgetPosition = GadgetPosition.RIGHT,
    val mediaUrls: List<String> = emptyList(),
    val imageFitMode: ImageFitMode = ImageFitMode.FIT,
    val weatherAnimated: Boolean = true,
    val transitionStyle: SlideTransitionStyle = SlideTransitionStyle.SMOOTH_SLIDE,
    val reminderText: String = "Tenha um ótimo dia!\nMantenha o foco no que importa.",
    val reminderAnimStyle: TextAnimStyle = TextAnimStyle.APPLE_WORDS,
    val hideCardBackdrop: Boolean = false
) {
    val mediaUrl: String
        get() = mediaUrls.firstOrNull().orEmpty()
}

data class PanelSettings(
    val dashboardLayout: DashboardLayoutStyle = DashboardLayoutStyle.ESCURA,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPaletteId: String = "cyan",
    val dynamicBgColors: List<String> = DEFAULT_DYNAMIC_COLORS,
    val dynamicBgSpeed: String = "suave",
    val keepScreenOn: Boolean = true,
    val hideSystemBars: Boolean = true,
    val orientationMode: OrientationMode = OrientationMode.LANDSCAPE,
    val brightnessLevel: Float = -1f,
    val autoNightMode: Boolean = true,
    val nightStartHour: Int = 22,
    val nightEndHour: Int = 6,
    val nightStartTime: String = "22:00",
    val nightEndTime: String = "06:00",
    val use24HourFormat: Boolean = true,
    val hideAllCardBackdrops: Boolean = false,
    val burnInProtection: Boolean = false,
    val autoStartOnBoot: Boolean = false,
    val crashRecoveryEnabled: Boolean = true,
    val refreshIntervalMinutes: Int = 2,
    val showSecondsInClock: Boolean = false,
    val isPermanentPanelMode: Boolean = true,
    val sleepModeManualActive: Boolean = false,
    val sleepScheduleEnabled: Boolean = true,
    val sleepStartTime: String = "23:00",
    val sleepEndTime: String = "06:30",
    val sleepBrightness: Float = 0.02f,
    val newsRegionQuery: String = "",
    val windyApiKey: String = "",
    val windyModel: String = "gfs",
    val satelliteShowRadarOverlay: Boolean = true,
    val satelliteZoomLevel: Int = 10,
    val satelliteMapStyle: String = SatelliteMapStyle.INFRA.id,
    val lanServerPort: Int = 8765,
    val activeScreenRoute: String = "dashboard",
    val slideshowAutoRotate: Boolean = true,
    val touchLockEnabled: Boolean = false,
    val webSetupConfirmedOnce: Boolean = true,
    val slideConfigs: List<PanelSlideConfig> = defaultSlides()
) {
    companion object {
        const val MAX_SLIDES = 6
        const val MAX_GADGETS_PER_SLIDE = 3
        val DEFAULT_DYNAMIC_COLORS = listOf("#0EA5E9", "#7C3AED", "#EC4899")

        fun defaultSlides(): List<PanelSlideConfig> = listOf(
            PanelSlideConfig(
                slot = 1,
                enabled = true,
                screenType = SlideScreenType.WEATHER_ONLY,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_MODERN,
                gadgetIds = listOf(SlideGadgetOption.CLOCK_MINI.id),
                gadgetPosition = GadgetPosition.RIGHT,
                weatherAnimated = true,
                transitionStyle = SlideTransitionStyle.SMOOTH_SLIDE
            ),
            PanelSlideConfig(
                slot = 2,
                enabled = false,
                screenType = SlideScreenType.PHOTO_GIF,
                durationSeconds = 60,
                clockStyle = ClockStyle.COMPACT_INFO,
                gadgetIds = emptyList(),
                gadgetPosition = GadgetPosition.BOTTOM,
                imageFitMode = ImageFitMode.FIT,
                transitionStyle = SlideTransitionStyle.CINEMATIC_FADE
            ),
            PanelSlideConfig(
                slot = 3,
                enabled = true,
                screenType = SlideScreenType.CALENDAR,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_CLASSIC,
                gadgetIds = listOf(SlideGadgetOption.WEATHER_METRICS.id),
                gadgetPosition = GadgetPosition.BOTTOM,
                transitionStyle = SlideTransitionStyle.SOFT_ZOOM
            ),
            PanelSlideConfig(
                slot = 4,
                enabled = true,
                screenType = SlideScreenType.CLOCK_ONLY,
                durationSeconds = 60,
                clockStyle = ClockStyle.ANALOG_SWISS,
                gadgetIds = emptyList(),
                gadgetPosition = GadgetPosition.BOTTOM,
                transitionStyle = SlideTransitionStyle.VERTICAL_RISE
            ),
            PanelSlideConfig(
                slot = 5,
                enabled = true,
                screenType = SlideScreenType.NEWS_LOCAL,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_MODERN,
                gadgetIds = emptyList(),
                gadgetPosition = GadgetPosition.BOTTOM,
                transitionStyle = SlideTransitionStyle.SMOOTH_SLIDE
            ),
            PanelSlideConfig(
                slot = 6,
                enabled = true,
                screenType = SlideScreenType.SOLAR_LIVE,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_MODERN,
                gadgetIds = emptyList(),
                gadgetPosition = GadgetPosition.BOTTOM,
                weatherAnimated = true,
                transitionStyle = SlideTransitionStyle.CINEMATIC_FADE
            )
        )
    }
}

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DASHBOARD_LAYOUT = stringPreferencesKey("dashboard_layout")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val DYNAMIC_BG_COLORS = stringPreferencesKey("dynamic_bg_colors")
        val DYNAMIC_BG_SPEED = stringPreferencesKey("dynamic_bg_speed")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val HIDE_SYSTEM_BARS = booleanPreferencesKey("hide_system_bars")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val BRIGHTNESS_LEVEL = floatPreferencesKey("brightness_level")
        val AUTO_NIGHT_MODE = booleanPreferencesKey("auto_night_mode")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val NIGHT_START_TIME = stringPreferencesKey("night_start_time")
        val NIGHT_END_TIME = stringPreferencesKey("night_end_time")
        val USE_24H_FORMAT = booleanPreferencesKey("use_24h_format")
        val HIDE_ALL_CARD_BACKDROPS = booleanPreferencesKey("hide_all_card_backdrops")
        val BURN_IN_PROTECTION = booleanPreferencesKey("burn_in_protection")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val CRASH_RECOVERY = booleanPreferencesKey("crash_recovery")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_minutes")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val PERMANENT_PANEL_MODE = booleanPreferencesKey("permanent_panel_mode")
        val SLEEP_MODE_MANUAL = booleanPreferencesKey("sleep_mode_manual")
        val SLEEP_SCHEDULE_ENABLED = booleanPreferencesKey("sleep_schedule_enabled")
        val SLEEP_START_TIME = stringPreferencesKey("sleep_start_time")
        val SLEEP_END_TIME = stringPreferencesKey("sleep_end_time")
        val SLEEP_BRIGHTNESS = floatPreferencesKey("sleep_brightness")
        val NEWS_REGION_QUERY = stringPreferencesKey("news_region_query")
        val WINDY_API_KEY = stringPreferencesKey("windy_api_key")
        val WINDY_MODEL = stringPreferencesKey("windy_model")
        val SAT_RADAR_OVERLAY = booleanPreferencesKey("sat_radar_overlay")
        val SAT_ZOOM_LEVEL = intPreferencesKey("sat_zoom_level")
        val SAT_MAP_STYLE = stringPreferencesKey("sat_map_style")
        val LAN_SERVER_PORT = intPreferencesKey("lan_server_port")
        val ACTIVE_SCREEN_ROUTE = stringPreferencesKey("active_screen_route")
        val SLIDESHOW_AUTO_ROTATE = booleanPreferencesKey("slideshow_auto_rotate")
        val TOUCH_LOCK_ENABLED = booleanPreferencesKey("touch_lock_enabled")
        val WEB_SETUP_CONFIRMED_ONCE = booleanPreferencesKey("web_setup_confirmed_once")
        val BETA_V0001_MIGRATED = booleanPreferencesKey("beta_v0001_migrated")
        val BETA_V1002_MIGRATED = booleanPreferencesKey("beta_v1002_migrated")
        val BETA_V103_MIGRATED = booleanPreferencesKey("beta_v103_migrated")
        val BETA_V135_SAT_ZOOM_MIGRATED = booleanPreferencesKey("beta_v135_sat_zoom_migrated")
        val SLIDE_CONFIGS_JSON = stringPreferencesKey("slide_configs_json")
        val CACHED_WEATHER_JSON = stringPreferencesKey("cached_weather_json")
        val CACHED_WEATHER_CITY = stringPreferencesKey("cached_weather_city")
        val CACHED_WEATHER_UPDATED_MS = stringPreferencesKey("cached_weather_updated_ms")
    }

    val settingsFlow: Flow<PanelSettings> = context.dataStore.data.map { prefs ->
        buildPanelSettingsFromPrefs(prefs)
    }

    val cachedWeatherJsonFlow: Flow<Triple<String?, String?, Long?>> = context.dataStore.data.map { prefs ->
        Triple(
            prefs[Keys.CACHED_WEATHER_CITY],
            prefs[Keys.CACHED_WEATHER_JSON],
            prefs[Keys.CACHED_WEATHER_UPDATED_MS]?.toLongOrNull()
        )
    }

    suspend fun updateSettings(transform: (PanelSettings) -> PanelSettings) {
        context.dataStore.edit { prefs ->
            val current = buildPanelSettingsFromPrefs(prefs)
            val updated = transform(current)
            val clampedSlides = normalizeSlides(updated.slideConfigs)
            val validColors = sanitizeHexColors(updated.dynamicBgColors)

            prefs[Keys.DASHBOARD_LAYOUT] = updated.dashboardLayout.id
            prefs[Keys.THEME_MODE] = updated.themeMode.id
            prefs[Keys.ACCENT_PALETTE] = updated.accentPaletteId
            prefs[Keys.DYNAMIC_BG_COLORS] = JSONArray(validColors).toString()
            prefs[Keys.DYNAMIC_BG_SPEED] = updated.dynamicBgSpeed.takeIf { it in setOf("lenta", "suave", "vibrante") } ?: "suave"
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.HIDE_SYSTEM_BARS] = updated.hideSystemBars
            prefs[Keys.ORIENTATION_MODE] = updated.orientationMode.id
            prefs[Keys.BRIGHTNESS_LEVEL] = updated.brightnessLevel
            val safeNightStart = sanitizeHm(updated.nightStartTime, "22:00")
            val safeNightEnd = sanitizeHm(updated.nightEndTime, "06:00")
            val derivedNightStartHour = safeNightStart.substringBefore(":").toIntOrNull()?.coerceIn(0, 23)
                ?: updated.nightStartHour.coerceIn(0, 23)
            val derivedNightEndHour = safeNightEnd.substringBefore(":").toIntOrNull()?.coerceIn(0, 23)
                ?: updated.nightEndHour.coerceIn(0, 23)

            prefs[Keys.AUTO_NIGHT_MODE] = updated.autoNightMode
            prefs[Keys.NIGHT_START_HOUR] = derivedNightStartHour
            prefs[Keys.NIGHT_END_HOUR] = derivedNightEndHour
            prefs[Keys.NIGHT_START_TIME] = safeNightStart
            prefs[Keys.NIGHT_END_TIME] = safeNightEnd
            prefs[Keys.USE_24H_FORMAT] = updated.use24HourFormat
            prefs[Keys.HIDE_ALL_CARD_BACKDROPS] = updated.hideAllCardBackdrops
            prefs[Keys.BURN_IN_PROTECTION] = false
            prefs[Keys.AUTO_START_ON_BOOT] = updated.autoStartOnBoot
            prefs[Keys.CRASH_RECOVERY] = updated.crashRecoveryEnabled
            prefs[Keys.REFRESH_INTERVAL] = updated.refreshIntervalMinutes.coerceIn(1, 60)
            prefs[Keys.SHOW_SECONDS] = updated.showSecondsInClock
            prefs[Keys.PERMANENT_PANEL_MODE] = updated.isPermanentPanelMode
            prefs[Keys.SLEEP_MODE_MANUAL] = updated.sleepModeManualActive
            prefs[Keys.SLEEP_SCHEDULE_ENABLED] = updated.sleepScheduleEnabled
            prefs[Keys.SLEEP_START_TIME] = sanitizeHm(updated.sleepStartTime, "23:00")
            prefs[Keys.SLEEP_END_TIME] = sanitizeHm(updated.sleepEndTime, "06:30")
            prefs[Keys.SLEEP_BRIGHTNESS] = updated.sleepBrightness.coerceIn(0.01f, 0.35f)
            prefs[Keys.NEWS_REGION_QUERY] = updated.newsRegionQuery.trim()
            prefs[Keys.WINDY_API_KEY] = updated.windyApiKey.trim()
            prefs[Keys.WINDY_MODEL] = updated.windyModel.trim().ifBlank { "gfs" }
            prefs[Keys.SAT_RADAR_OVERLAY] = updated.satelliteShowRadarOverlay
            prefs[Keys.SAT_ZOOM_LEVEL] = updated.satelliteZoomLevel.coerceIn(4, 13)
            prefs[Keys.SAT_MAP_STYLE] = sanitizeSatelliteStyle(updated.satelliteMapStyle)
            prefs[Keys.LAN_SERVER_PORT] = updated.lanServerPort
            prefs[Keys.ACTIVE_SCREEN_ROUTE] = sanitizeScreenRoute(updated.activeScreenRoute)
            prefs[Keys.SLIDESHOW_AUTO_ROTATE] = updated.slideshowAutoRotate
            prefs[Keys.TOUCH_LOCK_ENABLED] = updated.touchLockEnabled
            prefs[Keys.WEB_SETUP_CONFIRMED_ONCE] = true
            prefs[Keys.BETA_V0001_MIGRATED] = true
            prefs[Keys.BETA_V1002_MIGRATED] = true
            prefs[Keys.BETA_V103_MIGRATED] = true
            prefs[Keys.BETA_V135_SAT_ZOOM_MIGRATED] = true
            prefs[Keys.SLIDE_CONFIGS_JSON] = encodeSlidesJson(clampedSlides)
        }
    }

    private fun buildPanelSettingsFromPrefs(prefs: Preferences): PanelSettings {
        val migrated = prefs[Keys.BETA_V0001_MIGRATED] ?: false
        val migrated103 = prefs[Keys.BETA_V103_MIGRATED] ?: false
        val rawSlides = if (migrated) decodeSlidesJson(prefs[Keys.SLIDE_CONFIGS_JSON]) else PanelSettings.defaultSlides()
        val finalSlides = if (!migrated103 && rawSlides.getOrNull(4)?.enabled == false && rawSlides.getOrNull(4)?.screenType == SlideScreenType.NEWS_LOCAL) {
            // Ensure local news slide is active on upgrade so news block is immediately accessible
            rawSlides.map { if (it.slot == 5) it.copy(enabled = true) else it }
        } else {
            rawSlides
        }

        val storedNightStartHour = (prefs[Keys.NIGHT_START_HOUR] ?: 22).coerceIn(0, 23)
        val storedNightEndHour = (prefs[Keys.NIGHT_END_HOUR] ?: 6).coerceIn(0, 23)
        val storedNightStartTime = sanitizeHm(
            prefs[Keys.NIGHT_START_TIME],
            "${storedNightStartHour.toString().padStart(2, '0')}:00"
        )
        val storedNightEndTime = sanitizeHm(
            prefs[Keys.NIGHT_END_TIME],
            "${storedNightEndHour.toString().padStart(2, '0')}:00"
        )

        return PanelSettings(
            dashboardLayout = DashboardLayoutStyle.entries.find {
                it.id == prefs[Keys.DASHBOARD_LAYOUT]
            } ?: DashboardLayoutStyle.ESCURA,
            themeMode = ThemeMode.entries.find {
                it.id == prefs[Keys.THEME_MODE]
            } ?: ThemeMode.DARK,
            accentPaletteId = prefs[Keys.ACCENT_PALETTE] ?: "cyan",
            dynamicBgColors = decodeHexColors(prefs[Keys.DYNAMIC_BG_COLORS]),
            dynamicBgSpeed = prefs[Keys.DYNAMIC_BG_SPEED]?.takeIf { it in setOf("lenta", "suave", "vibrante") } ?: "suave",
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            hideSystemBars = prefs[Keys.HIDE_SYSTEM_BARS] ?: true,
            orientationMode = OrientationMode.entries.find {
                it.id == prefs[Keys.ORIENTATION_MODE]
            } ?: OrientationMode.LANDSCAPE,
            brightnessLevel = prefs[Keys.BRIGHTNESS_LEVEL] ?: -1f,
            autoNightMode = prefs[Keys.AUTO_NIGHT_MODE] ?: true,
            nightStartHour = storedNightStartTime.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: storedNightStartHour,
            nightEndHour = storedNightEndTime.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: storedNightEndHour,
            nightStartTime = storedNightStartTime,
            nightEndTime = storedNightEndTime,
            use24HourFormat = prefs[Keys.USE_24H_FORMAT] ?: true,
            hideAllCardBackdrops = prefs[Keys.HIDE_ALL_CARD_BACKDROPS] ?: false,
            burnInProtection = false,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            crashRecoveryEnabled = prefs[Keys.CRASH_RECOVERY] ?: true,
            refreshIntervalMinutes = if (migrated) (prefs[Keys.REFRESH_INTERVAL] ?: 2) else 2,
            showSecondsInClock = prefs[Keys.SHOW_SECONDS] ?: false,
            isPermanentPanelMode = prefs[Keys.PERMANENT_PANEL_MODE] ?: true,
            sleepModeManualActive = prefs[Keys.SLEEP_MODE_MANUAL] ?: false,
            sleepScheduleEnabled = prefs[Keys.SLEEP_SCHEDULE_ENABLED] ?: true,
            sleepStartTime = sanitizeHm(prefs[Keys.SLEEP_START_TIME], "23:00"),
            sleepEndTime = sanitizeHm(prefs[Keys.SLEEP_END_TIME], "06:30"),
            sleepBrightness = (prefs[Keys.SLEEP_BRIGHTNESS] ?: 0.02f).coerceIn(0.01f, 0.35f),
            newsRegionQuery = prefs[Keys.NEWS_REGION_QUERY] ?: "",
            windyApiKey = prefs[Keys.WINDY_API_KEY] ?: "",
            windyModel = prefs[Keys.WINDY_MODEL] ?: "gfs",
            satelliteShowRadarOverlay = prefs[Keys.SAT_RADAR_OVERLAY] ?: true,
            satelliteZoomLevel = run {
                val rawZoom = prefs[Keys.SAT_ZOOM_LEVEL]
                val satZoomMigrated = prefs[Keys.BETA_V135_SAT_ZOOM_MIGRATED] ?: false
                val effective = if (!satZoomMigrated && (rawZoom == null || rawZoom == 5 || rawZoom == 8)) 10 else (rawZoom ?: 10)
                effective.coerceIn(4, 13)
            },
            satelliteMapStyle = sanitizeSatelliteStyle(prefs[Keys.SAT_MAP_STYLE]),
            lanServerPort = prefs[Keys.LAN_SERVER_PORT] ?: 8765,
            activeScreenRoute = sanitizeScreenRoute(prefs[Keys.ACTIVE_SCREEN_ROUTE]),
            slideshowAutoRotate = prefs[Keys.SLIDESHOW_AUTO_ROTATE] ?: true,
            touchLockEnabled = prefs[Keys.TOUCH_LOCK_ENABLED] ?: false,
            webSetupConfirmedOnce = true,
            slideConfigs = finalSlides
        )
    }

    suspend fun saveCachedWeather(cityName: String, json: String, updatedAtMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CACHED_WEATHER_CITY] = cityName
            prefs[Keys.CACHED_WEATHER_JSON] = json
            prefs[Keys.CACHED_WEATHER_UPDATED_MS] = updatedAtMs.toString()
        }
    }

    private fun encodeSlidesJson(slides: List<PanelSlideConfig>): String {
        val arr = JSONArray()
        normalizeSlides(slides).forEach { s ->
            val gadgets = JSONArray()
            s.gadgetIds.take(PanelSettings.MAX_GADGETS_PER_SLIDE).forEach { gadgets.put(it) }
            val mediaArr = JSONArray()
            s.mediaUrls.filter { it.isNotBlank() }.forEach { mediaArr.put(it) }
            arr.put(
                JSONObject()
                    .put("slot", s.slot)
                    .put("enabled", s.enabled)
                    .put("screenType", s.screenType.id)
                    .put("durationSeconds", s.durationSeconds)
                    .put("clockStyle", s.clockStyle.id)
                    .put("gadgetIds", gadgets)
                    .put("gadgetPosition", s.gadgetPosition.id)
                    .put("mediaUrl", s.mediaUrl)
                    .put("mediaUrls", mediaArr)
                    .put("imageFitMode", s.imageFitMode.id)
                    .put("weatherAnimated", s.weatherAnimated)
                    .put("transitionStyle", s.transitionStyle.id)
                    .put("reminderText", s.reminderText)
                    .put("reminderAnimStyle", s.reminderAnimStyle.id)
                    .put("hideCardBackdrop", s.hideCardBackdrop)
            )
        }
        return arr.toString()
    }

    private fun decodeSlidesJson(raw: String?): List<PanelSlideConfig> {
        if (raw.isNullOrBlank()) return PanelSettings.defaultSlides()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<PanelSlideConfig>()
            for (i in 0 until minOf(arr.length(), PanelSettings.MAX_SLIDES)) {
                val obj = arr.optJSONObject(i) ?: continue
                val gadgetsArr = obj.optJSONArray("gadgetIds")
                val gadgets = mutableListOf<String>()
                if (gadgetsArr != null) {
                    for (g in 0 until minOf(gadgetsArr.length(), PanelSettings.MAX_GADGETS_PER_SLIDE)) {
                        val id = gadgetsArr.optString(g)
                        if (SlideGadgetOption.entries.any { it.id == id } && id !in gadgets) {
                            gadgets.add(id)
                        }
                    }
                }
                val mediaList = mutableListOf<String>()
                val mArr = obj.optJSONArray("mediaUrls")
                if (mArr != null) {
                    for (m in 0 until mArr.length()) {
                        val item = mArr.optString(m).trim()
                        if (item.isNotBlank() && item !in mediaList) mediaList.add(item)
                    }
                }
                val legacyMedia = obj.optString("mediaUrl", "").trim()
                if (legacyMedia.isNotBlank() && legacyMedia !in mediaList) {
                    mediaList.add(0, legacyMedia)
                }

                val rawType = obj.optString("screenType")
                val screenType = SlideScreenType.entries.find { it.id == rawType }
                    ?: if (rawType == "alexa_active") SlideScreenType.NEWS_LOCAL else SlideScreenType.CLOCK_WEATHER

                parsed.add(
                    PanelSlideConfig(
                        slot = obj.optInt("slot", i + 1).coerceIn(1, PanelSettings.MAX_SLIDES),
                        enabled = obj.optBoolean("enabled", i == 0),
                        screenType = screenType,
                        durationSeconds = obj.optInt("durationSeconds", 60).coerceIn(10, 3600),
                        clockStyle = ClockStyle.entries.find { it.id == obj.optString("clockStyle") }
                            ?: ClockStyle.DIGITAL_MODERN,
                        gadgetIds = gadgets,
                        gadgetPosition = GadgetPosition.entries.find { it.id == obj.optString("gadgetPosition") }
                            ?: GadgetPosition.RIGHT,
                        mediaUrls = mediaList,
                        imageFitMode = ImageFitMode.entries.find { it.id == obj.optString("imageFitMode") }
                            ?: ImageFitMode.FIT,
                        weatherAnimated = obj.optBoolean("weatherAnimated", true),
                        transitionStyle = SlideTransitionStyle.entries.find { it.id == obj.optString("transitionStyle") }
                            ?: SlideTransitionStyle.SMOOTH_SLIDE,
                        reminderText = obj.optString("reminderText", "Tenha um ótimo dia!\nMantenha o foco no que importa."),
                        reminderAnimStyle = TextAnimStyle.entries.find { it.id == obj.optString("reminderAnimStyle") }
                            ?: TextAnimStyle.APPLE_WORDS,
                        hideCardBackdrop = obj.optBoolean("hideCardBackdrop", false)
                    )
                )
            }
            normalizeSlides(parsed)
        }.getOrElse { PanelSettings.defaultSlides() }
    }

    private fun normalizeSlides(list: List<PanelSlideConfig>): List<PanelSlideConfig> {
        val defaults = PanelSettings.defaultSlides()
        val bySlot = list.associateBy { it.slot }
        val normalized = (1..PanelSettings.MAX_SLIDES).map { slot ->
            val found = bySlot[slot] ?: defaults[slot - 1]
            found.copy(
                slot = slot,
                durationSeconds = found.durationSeconds.coerceIn(10, 3600),
                gadgetIds = found.gadgetIds.filter { gid -> SlideGadgetOption.entries.any { it.id == gid } }
                    .distinct()
                    .take(PanelSettings.MAX_GADGETS_PER_SLIDE),
                mediaUrls = found.mediaUrls.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(12)
            )
        }
        return if (normalized.none { it.enabled }) {
            normalized.mapIndexed { idx, s -> if (idx == 0) s.copy(enabled = true) else s }
        } else {
            normalized
        }
    }

    private fun decodeHexColors(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return PanelSettings.DEFAULT_DYNAMIC_COLORS
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optString(it) }
            sanitizeHexColors(list)
        }.getOrElse { PanelSettings.DEFAULT_DYNAMIC_COLORS }
    }

    private fun sanitizeHexColors(raw: List<String>): List<String> {
        val valid = raw.map { it.trim().uppercase() }
            .filter { Regex("^#[0-9A-F]{6}$").matches(it) }
            .distinct()
            .take(4)
        return if (valid.size >= 2) valid else PanelSettings.DEFAULT_DYNAMIC_COLORS
    }

    private fun sanitizeScreenRoute(raw: String?): String {
        return if (raw in VALID_SCREEN_ROUTES) raw!! else "dashboard"
    }

    private fun sanitizeHm(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(trimmed)) trimmed else fallback
    }

    private fun sanitizeSatelliteStyle(raw: String?): String {
        val clean = raw?.trim()?.lowercase().orEmpty()
        return when (clean) {
            SatelliteMapStyle.IR_MONO.id, "clouds" -> SatelliteMapStyle.IR_MONO.id
            SatelliteMapStyle.INFRA.id -> SatelliteMapStyle.INFRA.id
            else -> SatelliteMapStyle.INFRA.id
        }
    }

    companion object {
        val VALID_SCREEN_ROUTES = setOf(
            "dashboard",
            "lan_server"
        )
    }
}
