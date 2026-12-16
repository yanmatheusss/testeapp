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
    ALEGRE("alegre", "Alegre", "Cores vibrantes, alegres e solares para animar o ambiente"),
    CLIMA_INTELIGENTE("clima_inteligente", "Clima Vivo (Dinâmico)", "Fundo sutil e gradual que muda conforme sol, chuva, noite ou tempestade"),
    VIDRO_IPHONE("vidro_iphone", "Vidro (Estilo iPhone)", "Cartões em vidro fosco sobre sua foto com cores e ícones adaptativos"),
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
    WEATHER_ONLY("weather_only", "Clima"),
    CIVIL_DEFENSE("civil_defense", "Defesa Civil"),
    SATELLITE_LIVE("satellite_live", "Satélite"),
    PHOTO_GIF("photo_gif", "Fotos ou GIF"),
    CALENDAR("calendar", "Calendário e Agenda"),
    CLOCK_ONLY("clock_only", "Relógio"),
    TEXT_REMINDER("text_reminder", "Lembrete"),
    NEWS_LOCAL("news_local", "Notícias Locais"),
    SOLAR_LIVE("solar_live", "Pôr do Sol"),
    WEATHER_INDICES("weather_indices", "Índices do tempo")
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

enum class SlideGadgetOption(
    val id: String,
    val label: String,
    val civilDefenseOnly: Boolean = false
) {
    CLOCK_MINI("clock_mini", "Hora / Relógio"),
    WEATHER_METRICS("weather_metrics", "Métricas Clima"),
    HOURLY_MINI("hourly_mini", "Previsão 6 Horas"),
    CALENDAR_UPCOMING("calendar_upcoming", "Próximos Eventos"),
    SUN_UV("sun_uv", "Sol & UV"),
    NEWS_TICKER("news_ticker", "Notícia Rápida"),
    WEATHER_ANIMATION("weather_anim", "Animação do Tempo"),
    CD_ALERT_MAP("cd_alert_map", "Mapa do Aviso", civilDefenseOnly = true),
    CD_DURATION_DAYS("cd_duration_days", "Duração em Dias", civilDefenseOnly = true),
    CD_HIGHLIGHTS("cd_highlights", "Destaques do Alerta", civilDefenseOnly = true),
    CD_ANIMATIONS("cd_animations", "Animações Defesa Civil", civilDefenseOnly = true)
}

data class TimeProfileRule(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val startTime: String = "07:00",
    val endTime: String = "18:00",
    val dashboardLayout: String = "",
    val enabledSlots: List<Int> = emptyList()
)

data class BackupCityRecord(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isSelected: Boolean
)

data class BackupRestorePayload(
    val settings: PanelSettings,
    val cities: List<BackupCityRecord>
)

object ProfileScheduleEvaluator {
    fun resolveActiveProfile(
        settings: PanelSettings,
        calendar: java.util.Calendar = java.util.Calendar.getInstance()
    ): TimeProfileRule? {
        if (!settings.profilesEnabled) return null
        val day = calendar.get(java.util.Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
        val nowMinutes = calendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 +
            calendar.get(java.util.Calendar.MINUTE)
        return settings.timeProfiles.firstOrNull { rule ->
            rule.enabled &&
                (rule.daysOfWeek.isEmpty() || day in rule.daysOfWeek) &&
                isMinuteInWindow(nowMinutes, rule.startTime, rule.endTime)
        }
    }

    fun isMinuteInWindow(nowMinutes: Int, startHm: String, endHm: String): Boolean {
        val start = parseHmMinutes(startHm) ?: return false
        val end = parseHmMinutes(endHm) ?: return false
        return if (start <= end) {
            nowMinutes in start..end
        } else {
            nowMinutes >= start || nowMinutes <= end
        }
    }

    private fun parseHmMinutes(hm: String): Int? {
        val parts = hm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull()?.takeIf { it in 0..23 } ?: return null
        val m = parts[1].toIntOrNull()?.takeIf { it in 0..59 } ?: return null
        return h * 60 + m
    }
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
    val burnInProtection: Boolean = true,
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
    val satelliteZoomLevel: Int = 7,
    val satelliteMapStyle: String = SatelliteMapStyle.INFRA.id,
    val autoAmbientLightingTest: Boolean = false,
    val wallpaperPhotoPath: String = "",
    val wallpaperDominantHex: String = "#38BDF8",
    val wallpaperIsLight: Boolean = false,
    val remoteHostingTestEnabled: Boolean = false,
    val remoteRelayTopic: String = "",
    val remoteAccessToken: String = "",
    val remoteUpnpEnabled: Boolean = true,
    val remotePinCode: String = "",
    val alertSoundsEnabled: Boolean = true,
    val civilDefenseSoundEnabled: Boolean = true,
    val calendarSoundEnabled: Boolean = true,
    val batterySaverEnabled: Boolean = true,
    val batterySaverThresholdPercent: Int = 20,
    val profilesEnabled: Boolean = false,
    val timeProfiles: List<TimeProfileRule> = defaultTimeProfiles(),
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

        fun defaultTimeProfiles(): List<TimeProfileRule> = listOf(
            TimeProfileRule(
                id = "workday_morning",
                name = "Dias úteis · Manhã",
                enabled = true,
                daysOfWeek = listOf(2, 3, 4, 5, 6),
                startTime = "06:30",
                endTime = "12:00",
                dashboardLayout = "",
                enabledSlots = listOf(1, 3, 5)
            ),
            TimeProfileRule(
                id = "weekend_night",
                name = "Fim de semana / Madrugada",
                enabled = true,
                daysOfWeek = listOf(1, 7),
                startTime = "22:00",
                endTime = "08:00",
                dashboardLayout = "",
                enabledSlots = listOf(4, 6)
            )
        )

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
        val AUTO_AMBIENT_LIGHT_TEST = booleanPreferencesKey("auto_ambient_light_test")
        val WALLPAPER_PHOTO_PATH = stringPreferencesKey("wallpaper_photo_path")
        val WALLPAPER_DOMINANT_HEX = stringPreferencesKey("wallpaper_dominant_hex")
        val WALLPAPER_IS_LIGHT = booleanPreferencesKey("wallpaper_is_light")
        val REMOTE_HOSTING_TEST_ENABLED = booleanPreferencesKey("remote_hosting_test_enabled")
        val REMOTE_RELAY_TOPIC = stringPreferencesKey("remote_relay_topic")
        val REMOTE_ACCESS_TOKEN = stringPreferencesKey("remote_access_token")
        val REMOTE_UPNP_ENABLED = booleanPreferencesKey("remote_upnp_enabled")
        val REMOTE_PIN_CODE = stringPreferencesKey("remote_pin_code")
        val ALERT_SOUNDS_ENABLED = booleanPreferencesKey("alert_sounds_enabled")
        val CIVIL_DEFENSE_SOUND_ENABLED = booleanPreferencesKey("civil_defense_sound_enabled")
        val CALENDAR_SOUND_ENABLED = booleanPreferencesKey("calendar_sound_enabled")
        val BATTERY_SAVER_ENABLED = booleanPreferencesKey("battery_saver_enabled")
        val BATTERY_SAVER_THRESHOLD = intPreferencesKey("battery_saver_threshold")
        val PROFILES_ENABLED = booleanPreferencesKey("profiles_enabled")
        val TIME_PROFILES_JSON = stringPreferencesKey("time_profiles_json")
        val LAN_SERVER_PORT = intPreferencesKey("lan_server_port")
        val ACTIVE_SCREEN_ROUTE = stringPreferencesKey("active_screen_route")
        val SLIDESHOW_AUTO_ROTATE = booleanPreferencesKey("slideshow_auto_rotate")
        val TOUCH_LOCK_ENABLED = booleanPreferencesKey("touch_lock_enabled")
        val WEB_SETUP_CONFIRMED_ONCE = booleanPreferencesKey("web_setup_confirmed_once")
        val BETA_V0001_MIGRATED = booleanPreferencesKey("beta_v0001_migrated")
        val BETA_V1002_MIGRATED = booleanPreferencesKey("beta_v1002_migrated")
        val BETA_V103_MIGRATED = booleanPreferencesKey("beta_v103_migrated")
        val BETA_V135_SAT_ZOOM_MIGRATED = booleanPreferencesKey("beta_v135_sat_zoom_migrated")
        val BETA_V140_MIGRATED = booleanPreferencesKey("beta_v140_migrated")
        val BETA_V150_MIGRATED = booleanPreferencesKey("beta_v150_migrated")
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
            prefs[Keys.BURN_IN_PROTECTION] = updated.burnInProtection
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
            prefs[Keys.AUTO_AMBIENT_LIGHT_TEST] = updated.autoAmbientLightingTest
            prefs[Keys.WALLPAPER_PHOTO_PATH] = updated.wallpaperPhotoPath.trim()
            prefs[Keys.WALLPAPER_DOMINANT_HEX] = sanitizeSingleHex(updated.wallpaperDominantHex, "#38BDF8")
            prefs[Keys.WALLPAPER_IS_LIGHT] = updated.wallpaperIsLight
            prefs[Keys.REMOTE_HOSTING_TEST_ENABLED] = updated.remoteHostingTestEnabled
            prefs[Keys.REMOTE_RELAY_TOPIC] = updated.remoteRelayTopic.trim()
            prefs[Keys.REMOTE_ACCESS_TOKEN] = updated.remoteAccessToken.trim()
            prefs[Keys.REMOTE_UPNP_ENABLED] = updated.remoteUpnpEnabled
            prefs[Keys.REMOTE_PIN_CODE] = sanitizePin(updated.remotePinCode)
            prefs[Keys.ALERT_SOUNDS_ENABLED] = updated.alertSoundsEnabled
            prefs[Keys.CIVIL_DEFENSE_SOUND_ENABLED] = updated.civilDefenseSoundEnabled
            prefs[Keys.CALENDAR_SOUND_ENABLED] = updated.calendarSoundEnabled
            prefs[Keys.BATTERY_SAVER_ENABLED] = updated.batterySaverEnabled
            prefs[Keys.BATTERY_SAVER_THRESHOLD] = updated.batterySaverThresholdPercent.coerceIn(5, 50)
            prefs[Keys.PROFILES_ENABLED] = updated.profilesEnabled
            prefs[Keys.TIME_PROFILES_JSON] = encodeProfilesJson(updated.timeProfiles)
            prefs[Keys.LAN_SERVER_PORT] = updated.lanServerPort
            prefs[Keys.ACTIVE_SCREEN_ROUTE] = sanitizeScreenRoute(updated.activeScreenRoute)
            prefs[Keys.SLIDESHOW_AUTO_ROTATE] = updated.slideshowAutoRotate
            prefs[Keys.TOUCH_LOCK_ENABLED] = updated.touchLockEnabled
            prefs[Keys.WEB_SETUP_CONFIRMED_ONCE] = true
            prefs[Keys.BETA_V0001_MIGRATED] = true
            prefs[Keys.BETA_V1002_MIGRATED] = true
            prefs[Keys.BETA_V103_MIGRATED] = true
            prefs[Keys.BETA_V135_SAT_ZOOM_MIGRATED] = true
            prefs[Keys.BETA_V140_MIGRATED] = true
            prefs[Keys.BETA_V150_MIGRATED] = true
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
            burnInProtection = if (prefs[Keys.BETA_V150_MIGRATED] == true) {
                prefs[Keys.BURN_IN_PROTECTION] ?: true
            } else {
                true
            },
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
                val migrated140 = prefs[Keys.BETA_V140_MIGRATED] ?: false
                val effective = if (!migrated140 && (rawZoom == null || rawZoom == 10 || rawZoom == 5 || rawZoom == 8)) 7 else (rawZoom ?: 7)
                effective.coerceIn(4, 13)
            },
            satelliteMapStyle = sanitizeSatelliteStyle(prefs[Keys.SAT_MAP_STYLE]),
            autoAmbientLightingTest = prefs[Keys.AUTO_AMBIENT_LIGHT_TEST] ?: false,
            wallpaperPhotoPath = prefs[Keys.WALLPAPER_PHOTO_PATH] ?: "",
            wallpaperDominantHex = sanitizeSingleHex(prefs[Keys.WALLPAPER_DOMINANT_HEX], "#38BDF8"),
            wallpaperIsLight = prefs[Keys.WALLPAPER_IS_LIGHT] ?: false,
            remoteHostingTestEnabled = prefs[Keys.REMOTE_HOSTING_TEST_ENABLED] ?: false,
            remoteRelayTopic = prefs[Keys.REMOTE_RELAY_TOPIC] ?: "",
            remoteAccessToken = prefs[Keys.REMOTE_ACCESS_TOKEN] ?: "",
            remoteUpnpEnabled = prefs[Keys.REMOTE_UPNP_ENABLED] ?: true,
            remotePinCode = sanitizePin(prefs[Keys.REMOTE_PIN_CODE]),
            alertSoundsEnabled = prefs[Keys.ALERT_SOUNDS_ENABLED] ?: true,
            civilDefenseSoundEnabled = prefs[Keys.CIVIL_DEFENSE_SOUND_ENABLED] ?: true,
            calendarSoundEnabled = prefs[Keys.CALENDAR_SOUND_ENABLED] ?: true,
            batterySaverEnabled = prefs[Keys.BATTERY_SAVER_ENABLED] ?: true,
            batterySaverThresholdPercent = (prefs[Keys.BATTERY_SAVER_THRESHOLD] ?: 20).coerceIn(5, 50),
            profilesEnabled = prefs[Keys.PROFILES_ENABLED] ?: false,
            timeProfiles = decodeProfilesJson(prefs[Keys.TIME_PROFILES_JSON]),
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

    fun encodeSlidesJson(slides: List<PanelSlideConfig>): String =
        SettingsBackupCodec.encodeSlidesJson(normalizeSlides(slides))

    fun decodeSlidesJson(raw: String?): List<PanelSlideConfig> =
        normalizeSlides(SettingsBackupCodec.decodeSlidesJson(raw))

    fun encodeProfilesJson(profiles: List<TimeProfileRule>): String =
        SettingsBackupCodec.encodeProfilesJson(profiles)

    fun decodeProfilesJson(raw: String?): List<TimeProfileRule> =
        SettingsBackupCodec.decodeProfilesJson(raw)

    private fun normalizeSlides(list: List<PanelSlideConfig>): List<PanelSlideConfig> =
        SettingsBackupCodec.normalizeSlides(list)

    private fun sanitizeHexColors(raw: List<String>): List<String> =
        SettingsBackupCodec.sanitizeHexColors(raw)

    private fun decodeHexColors(raw: String?): List<String> =
        SettingsBackupCodec.decodeHexColors(raw)

    private fun sanitizeSingleHex(raw: String?, fallback: String): String =
        SettingsBackupCodec.sanitizeSingleHex(raw, fallback)

    private fun sanitizeScreenRoute(raw: String?): String {
        return if (raw in VALID_SCREEN_ROUTES) raw!! else "dashboard"
    }

    private fun sanitizeHm(raw: String?, fallback: String): String =
        SettingsBackupCodec.sanitizeHm(raw, fallback)

    private fun sanitizePin(raw: String?): String =
        SettingsBackupCodec.sanitizePin(raw)

    private fun sanitizeSatelliteStyle(raw: String?): String =
        SettingsBackupCodec.sanitizeSatelliteStyle(raw)

    companion object {
        val VALID_SCREEN_ROUTES = setOf(
            "dashboard",
            "lan_server"
        )
    }
}

object SettingsBackupCodec {
    fun encodeBackupJson(
        settings: PanelSettings,
        cities: List<BackupCityRecord>
    ): String {
        val root = JSONObject()
        root.put("backupFormat", "smart_deck_backup_v1")
        root.put("appVersion", "Beta 1.5.1")
        root.put("exportedAtMs", System.currentTimeMillis())

        val s = JSONObject()
            .put("dashboardLayout", settings.dashboardLayout.id)
            .put("themeMode", settings.themeMode.id)
            .put("accentPaletteId", settings.accentPaletteId)
            .put("dynamicBgColors", JSONArray(sanitizeHexColors(settings.dynamicBgColors)))
            .put("dynamicBgSpeed", settings.dynamicBgSpeed)
            .put("keepScreenOn", settings.keepScreenOn)
            .put("hideSystemBars", settings.hideSystemBars)
            .put("orientationMode", settings.orientationMode.id)
            .put("brightnessLevel", settings.brightnessLevel.toDouble())
            .put("autoNightMode", settings.autoNightMode)
            .put("nightStartTime", settings.nightStartTime)
            .put("nightEndTime", settings.nightEndTime)
            .put("use24HourFormat", settings.use24HourFormat)
            .put("hideAllCardBackdrops", settings.hideAllCardBackdrops)
            .put("burnInProtection", settings.burnInProtection)
            .put("autoStartOnBoot", settings.autoStartOnBoot)
            .put("crashRecoveryEnabled", settings.crashRecoveryEnabled)
            .put("refreshIntervalMinutes", settings.refreshIntervalMinutes)
            .put("showSecondsInClock", settings.showSecondsInClock)
            .put("isPermanentPanelMode", settings.isPermanentPanelMode)
            .put("sleepModeManualActive", settings.sleepModeManualActive)
            .put("sleepScheduleEnabled", settings.sleepScheduleEnabled)
            .put("sleepStartTime", settings.sleepStartTime)
            .put("sleepEndTime", settings.sleepEndTime)
            .put("sleepBrightness", settings.sleepBrightness.toDouble())
            .put("newsRegionQuery", settings.newsRegionQuery)
            .put("windyApiKey", settings.windyApiKey)
            .put("windyModel", settings.windyModel)
            .put("satelliteShowRadarOverlay", settings.satelliteShowRadarOverlay)
            .put("satelliteZoomLevel", settings.satelliteZoomLevel)
            .put("satelliteMapStyle", settings.satelliteMapStyle)
            .put("autoAmbientLightingTest", settings.autoAmbientLightingTest)
            .put("wallpaperPhotoPath", settings.wallpaperPhotoPath)
            .put("wallpaperDominantHex", settings.wallpaperDominantHex)
            .put("wallpaperIsLight", settings.wallpaperIsLight)
            .put("remoteHostingTestEnabled", settings.remoteHostingTestEnabled)
            .put("remoteRelayTopic", settings.remoteRelayTopic)
            .put("remoteAccessToken", settings.remoteAccessToken)
            .put("remoteUpnpEnabled", settings.remoteUpnpEnabled)
            .put("remotePinCode", settings.remotePinCode)
            .put("alertSoundsEnabled", settings.alertSoundsEnabled)
            .put("civilDefenseSoundEnabled", settings.civilDefenseSoundEnabled)
            .put("calendarSoundEnabled", settings.calendarSoundEnabled)
            .put("batterySaverEnabled", settings.batterySaverEnabled)
            .put("batterySaverThresholdPercent", settings.batterySaverThresholdPercent)
            .put("profilesEnabled", settings.profilesEnabled)
            .put("timeProfiles", JSONArray(encodeProfilesJson(settings.timeProfiles)))
            .put("lanServerPort", settings.lanServerPort)
            .put("slideshowAutoRotate", settings.slideshowAutoRotate)
            .put("slides", JSONArray(encodeSlidesJson(settings.slideConfigs)))
        root.put("settings", s)

        val citiesArr = JSONArray()
        cities.forEach { c ->
            citiesArr.put(
                JSONObject()
                    .put("name", c.name)
                    .put("region", c.region)
                    .put("country", c.country)
                    .put("latitude", c.latitude)
                    .put("longitude", c.longitude)
                    .put("isSelected", c.isSelected)
            )
        }
        root.put("cities", citiesArr)
        return root.toString(2)
    }

    fun parseBackupPayload(rawJson: String, fallback: PanelSettings = PanelSettings()): BackupRestorePayload {
        val root = JSONObject(rawJson.trim())
        val s = root.optJSONObject("settings") ?: root

        val nightStart = sanitizeHm(s.optString("nightStartTime"), fallback.nightStartTime)
        val nightEnd = sanitizeHm(s.optString("nightEndTime"), fallback.nightEndTime)
        val slidesRaw = s.optJSONArray("slides")?.toString()
        val profilesRaw = s.optJSONArray("timeProfiles")?.toString()
        val dynArr = s.optJSONArray("dynamicBgColors")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optString(it) }
        } ?: fallback.dynamicBgColors

        val parsedSettings = fallback.copy(
            dashboardLayout = DashboardLayoutStyle.entries.find { it.id == s.optString("dashboardLayout") }
                ?: fallback.dashboardLayout,
            themeMode = ThemeMode.entries.find { it.id == s.optString("themeMode") }
                ?: fallback.themeMode,
            accentPaletteId = s.optString("accentPaletteId").ifBlank { fallback.accentPaletteId },
            dynamicBgColors = sanitizeHexColors(dynArr),
            dynamicBgSpeed = s.optString("dynamicBgSpeed").takeIf { it in setOf("lenta", "suave", "vibrante") }
                ?: fallback.dynamicBgSpeed,
            keepScreenOn = s.optBoolean("keepScreenOn", fallback.keepScreenOn),
            hideSystemBars = s.optBoolean("hideSystemBars", fallback.hideSystemBars),
            orientationMode = OrientationMode.entries.find { it.id == s.optString("orientationMode") }
                ?: fallback.orientationMode,
            brightnessLevel = s.optDouble("brightnessLevel", fallback.brightnessLevel.toDouble()).toFloat(),
            autoNightMode = s.optBoolean("autoNightMode", fallback.autoNightMode),
            nightStartTime = nightStart,
            nightEndTime = nightEnd,
            nightStartHour = nightStart.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: fallback.nightStartHour,
            nightEndHour = nightEnd.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: fallback.nightEndHour,
            use24HourFormat = s.optBoolean("use24HourFormat", fallback.use24HourFormat),
            hideAllCardBackdrops = s.optBoolean("hideAllCardBackdrops", fallback.hideAllCardBackdrops),
            burnInProtection = s.optBoolean("burnInProtection", fallback.burnInProtection),
            autoStartOnBoot = s.optBoolean("autoStartOnBoot", fallback.autoStartOnBoot),
            crashRecoveryEnabled = s.optBoolean("crashRecoveryEnabled", fallback.crashRecoveryEnabled),
            refreshIntervalMinutes = s.optInt("refreshIntervalMinutes", fallback.refreshIntervalMinutes).coerceIn(1, 60),
            showSecondsInClock = s.optBoolean("showSecondsInClock", fallback.showSecondsInClock),
            isPermanentPanelMode = s.optBoolean("isPermanentPanelMode", fallback.isPermanentPanelMode),
            sleepModeManualActive = s.optBoolean("sleepModeManualActive", fallback.sleepModeManualActive),
            sleepScheduleEnabled = s.optBoolean("sleepScheduleEnabled", fallback.sleepScheduleEnabled),
            sleepStartTime = sanitizeHm(s.optString("sleepStartTime"), fallback.sleepStartTime),
            sleepEndTime = sanitizeHm(s.optString("sleepEndTime"), fallback.sleepEndTime),
            sleepBrightness = s.optDouble("sleepBrightness", fallback.sleepBrightness.toDouble()).toFloat().coerceIn(0.01f, 0.35f),
            newsRegionQuery = s.optString("newsRegionQuery", fallback.newsRegionQuery).trim(),
            windyApiKey = s.optString("windyApiKey", fallback.windyApiKey).trim(),
            windyModel = s.optString("windyModel", fallback.windyModel).trim().ifBlank { "gfs" },
            satelliteShowRadarOverlay = s.optBoolean("satelliteShowRadarOverlay", fallback.satelliteShowRadarOverlay),
            satelliteZoomLevel = s.optInt("satelliteZoomLevel", fallback.satelliteZoomLevel).coerceIn(4, 13),
            satelliteMapStyle = sanitizeSatelliteStyle(s.optString("satelliteMapStyle", fallback.satelliteMapStyle)),
            autoAmbientLightingTest = s.optBoolean("autoAmbientLightingTest", fallback.autoAmbientLightingTest),
            wallpaperPhotoPath = s.optString("wallpaperPhotoPath", fallback.wallpaperPhotoPath).trim(),
            wallpaperDominantHex = sanitizeSingleHex(s.optString("wallpaperDominantHex"), fallback.wallpaperDominantHex),
            wallpaperIsLight = s.optBoolean("wallpaperIsLight", fallback.wallpaperIsLight),
            remoteHostingTestEnabled = s.optBoolean("remoteHostingTestEnabled", fallback.remoteHostingTestEnabled),
            remoteRelayTopic = s.optString("remoteRelayTopic", fallback.remoteRelayTopic).trim(),
            remoteAccessToken = s.optString("remoteAccessToken", fallback.remoteAccessToken).trim(),
            remoteUpnpEnabled = s.optBoolean("remoteUpnpEnabled", fallback.remoteUpnpEnabled),
            remotePinCode = sanitizePin(s.optString("remotePinCode", fallback.remotePinCode)),
            alertSoundsEnabled = s.optBoolean("alertSoundsEnabled", fallback.alertSoundsEnabled),
            civilDefenseSoundEnabled = s.optBoolean("civilDefenseSoundEnabled", fallback.civilDefenseSoundEnabled),
            calendarSoundEnabled = s.optBoolean("calendarSoundEnabled", fallback.calendarSoundEnabled),
            batterySaverEnabled = s.optBoolean("batterySaverEnabled", fallback.batterySaverEnabled),
            batterySaverThresholdPercent = s.optInt("batterySaverThresholdPercent", fallback.batterySaverThresholdPercent).coerceIn(5, 50),
            profilesEnabled = s.optBoolean("profilesEnabled", fallback.profilesEnabled),
            timeProfiles = if (profilesRaw != null) decodeProfilesJson(profilesRaw) else fallback.timeProfiles,
            lanServerPort = s.optInt("lanServerPort", fallback.lanServerPort).coerceIn(1024, 65535),
            slideshowAutoRotate = s.optBoolean("slideshowAutoRotate", fallback.slideshowAutoRotate),
            slideConfigs = if (slidesRaw != null) normalizeSlides(decodeSlidesJson(slidesRaw)) else fallback.slideConfigs
        )

        val citiesArr = root.optJSONArray("cities")
        val cities = mutableListOf<BackupCityRecord>()
        if (citiesArr != null) {
            for (i in 0 until citiesArr.length()) {
                val c = citiesArr.optJSONObject(i) ?: continue
                val name = c.optString("name").trim()
                val lat = c.optDouble("latitude", Double.NaN)
                val lon = c.optDouble("longitude", Double.NaN)
                if (name.isNotBlank() && !lat.isNaN() && !lon.isNaN()) {
                    cities += BackupCityRecord(
                        name = name,
                        region = c.optString("region").trim(),
                        country = c.optString("country").trim(),
                        latitude = lat.coerceIn(-85.0, 85.0),
                        longitude = lon.coerceIn(-180.0, 180.0),
                        isSelected = c.optBoolean("isSelected", false)
                    )
                }
            }
        }
        return BackupRestorePayload(settings = parsedSettings, cities = cities)
    }

    fun encodeSlidesJson(slides: List<PanelSlideConfig>): String {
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

    fun decodeSlidesJson(raw: String?): List<PanelSlideConfig> {
        if (raw.isNullOrBlank()) return PanelSettings.defaultSlides()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<PanelSlideConfig>()
            for (i in 0 until minOf(arr.length(), PanelSettings.MAX_SLIDES)) {
                val obj = arr.optJSONObject(i) ?: continue
                val rawType = obj.optString("screenType")
                val screenType = SlideScreenType.entries.find { it.id == rawType }
                    ?: if (rawType == "alexa_active") SlideScreenType.NEWS_LOCAL else SlideScreenType.CLOCK_WEATHER

                val gadgetsArr = obj.optJSONArray("gadgetIds")
                val gadgets = mutableListOf<String>()
                if (gadgetsArr != null) {
                    for (g in 0 until minOf(gadgetsArr.length(), PanelSettings.MAX_GADGETS_PER_SLIDE)) {
                        val id = gadgetsArr.optString(g)
                        val opt = SlideGadgetOption.entries.find { it.id == id }
                        if (opt != null && (!opt.civilDefenseOnly || screenType == SlideScreenType.CIVIL_DEFENSE) && id !in gadgets) {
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

    fun normalizeSlides(list: List<PanelSlideConfig>): List<PanelSlideConfig> {
        val defaults = PanelSettings.defaultSlides()
        val bySlot = list.associateBy { it.slot }
        val normalized = (1..PanelSettings.MAX_SLIDES).map { slot ->
            val found = bySlot[slot] ?: defaults[slot - 1]
            found.copy(
                slot = slot,
                durationSeconds = found.durationSeconds.coerceIn(10, 3600),
                gadgetIds = found.gadgetIds.filter { gid ->
                    val opt = SlideGadgetOption.entries.find { it.id == gid }
                    opt != null && (!opt.civilDefenseOnly || found.screenType == SlideScreenType.CIVIL_DEFENSE)
                }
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

    fun encodeProfilesJson(profiles: List<TimeProfileRule>): String {
        val arr = JSONArray()
        profiles.take(8).forEachIndexed { index, p ->
            val daysArr = JSONArray()
            p.daysOfWeek.filter { it in 1..7 }.distinct().forEach { daysArr.put(it) }
            val slotsArr = JSONArray()
            p.enabledSlots.filter { it in 1..PanelSettings.MAX_SLIDES }.distinct().forEach { slotsArr.put(it) }
            arr.put(
                JSONObject()
                    .put("id", p.id.ifBlank { "profile_${index + 1}" })
                    .put("name", p.name.ifBlank { "Perfil ${index + 1}" })
                    .put("enabled", p.enabled)
                    .put("daysOfWeek", daysArr)
                    .put("startTime", sanitizeHm(p.startTime, "07:00"))
                    .put("endTime", sanitizeHm(p.endTime, "18:00"))
                    .put("dashboardLayout", p.dashboardLayout)
                    .put("enabledSlots", slotsArr)
            )
        }
        return arr.toString()
    }

    fun decodeProfilesJson(raw: String?): List<TimeProfileRule> {
        if (raw.isNullOrBlank()) return PanelSettings.defaultTimeProfiles()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<TimeProfileRule>()
            for (i in 0 until minOf(arr.length(), 8)) {
                val obj = arr.optJSONObject(i) ?: continue
                val dArr = obj.optJSONArray("daysOfWeek")
                val days = if (dArr != null) {
                    (0 until dArr.length()).mapNotNull { idx -> dArr.optInt(idx, -1).takeIf { it in 1..7 } }.distinct()
                } else listOf(1, 2, 3, 4, 5, 6, 7)
                val sArr = obj.optJSONArray("enabledSlots")
                val slots = if (sArr != null) {
                    (0 until sArr.length()).mapNotNull { idx -> sArr.optInt(idx, -1).takeIf { it in 1..PanelSettings.MAX_SLIDES } }.distinct()
                } else emptyList()
                parsed += TimeProfileRule(
                    id = obj.optString("id").ifBlank { "profile_${i + 1}" },
                    name = obj.optString("name").ifBlank { "Perfil ${i + 1}" },
                    enabled = obj.optBoolean("enabled", true),
                    daysOfWeek = days.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) },
                    startTime = sanitizeHm(obj.optString("startTime"), "07:00"),
                    endTime = sanitizeHm(obj.optString("endTime"), "18:00"),
                    dashboardLayout = obj.optString("dashboardLayout").trim(),
                    enabledSlots = slots
                )
            }
            if (parsed.isEmpty()) PanelSettings.defaultTimeProfiles() else parsed
        }.getOrElse { PanelSettings.defaultTimeProfiles() }
    }

    fun decodeHexColors(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return PanelSettings.DEFAULT_DYNAMIC_COLORS
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optString(it) }
            sanitizeHexColors(list)
        }.getOrElse { PanelSettings.DEFAULT_DYNAMIC_COLORS }
    }

    fun sanitizeHexColors(raw: List<String>): List<String> {
        val valid = raw.map { it.trim().uppercase() }
            .filter { Regex("^#[0-9A-F]{6}$").matches(it) }
            .distinct()
            .take(4)
        return if (valid.size >= 2) valid else PanelSettings.DEFAULT_DYNAMIC_COLORS
    }

    fun sanitizeSingleHex(raw: String?, fallback: String): String {
        val clean = raw?.trim()?.uppercase().orEmpty()
        return if (Regex("^#[0-9A-F]{6}$").matches(clean)) clean else fallback
    }

    fun sanitizeHm(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(trimmed)) trimmed else fallback
    }

    fun sanitizePin(raw: String?): String {
        return raw?.filter { it.isDigit() }?.take(8).orEmpty()
    }

    fun sanitizeSatelliteStyle(raw: String?): String {
        val clean = raw?.trim()?.lowercase().orEmpty()
        return when (clean) {
            SatelliteMapStyle.IR_MONO.id, "clouds" -> SatelliteMapStyle.IR_MONO.id
            SatelliteMapStyle.INFRA.id -> SatelliteMapStyle.INFRA.id
            else -> SatelliteMapStyle.INFRA.id
        }
    }
}
