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
    CLARA("clara", "Clara", "Visual claro, limpo e luminoso"),
    ESCURA("escura", "Escura", "OLED profundo para máxima economia de bateria"),
    MODERNA("moderna", "Moderna", "Painel vidro translúcido com brilho neon"),
    MODIFICADA("modificada", "Modificada", "Layout personalizado com grade e posições livres")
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
    PHOTO_GIF("photo_gif", "Fotos ou GIF"),
    CALENDAR("calendar", "Calendário e Agenda"),
    CLOCK_ONLY("clock_only", "Relógio"),
    ALEXA_ACTIVE("alexa_active", "Alexa (Itens Ativos)")
}

enum class ClockStyle(val id: String, val label: String) {
    DIGITAL_CLASSIC("digital_classic", "Digital Clássico"),
    DIGITAL_MODERN("digital_modern", "Digital Moderno"),
    ANALOG_MINIMAL("analog_minimal", "Analógico Ponteiros"),
    FLIP_RETRO("flip_retro", "Blocos Flip"),
    COMPACT_INFO("compact_info", "Compacto Editorial")
}

enum class GadgetPosition(val id: String, val label: String) {
    RIGHT("right", "Direita"),
    LEFT("left", "Esquerda"),
    BOTTOM("bottom", "Inferior"),
    TOP("top", "Superior")
}

enum class SlideGadgetOption(val id: String, val label: String) {
    WEATHER_METRICS("weather_metrics", "Métricas Clima"),
    HOURLY_MINI("hourly_mini", "Previsão 6 Horas"),
    CALENDAR_UPCOMING("calendar_upcoming", "Próximos Eventos"),
    ALEXA_QUICK("alexa_quick", "Atalho Alexa"),
    SUN_UV("sun_uv", "Sol & UV")
}

data class PanelSlideConfig(
    val slot: Int,
    val enabled: Boolean = false,
    val screenType: SlideScreenType = SlideScreenType.CLOCK_WEATHER,
    val durationSeconds: Int = 60,
    val clockStyle: ClockStyle = ClockStyle.DIGITAL_MODERN,
    val gadgetIds: List<String> = emptyList(),
    val gadgetPosition: GadgetPosition = GadgetPosition.RIGHT,
    val mediaUrl: String = ""
)

enum class DashboardModuleId(val id: String, val label: String) {
    CLOCK_WEATHER("clock_weather", "Relógio e Clima Atual"),
    HOURLY_FORECAST("hourly_forecast", "Previsão por Hora"),
    WEEKLY_FORECAST("weekly_forecast", "Previsão 7 Dias e Métricas"),
    CALENDAR("calendar", "Calendário e Agenda"),
    ALEXA("alexa", "Casa Inteligente / Alexa")
}

enum class ModuleSize(val id: String, val label: String) {
    COMPACT("compact", "Compacto"),
    STANDARD("standard", "Padrão"),
    EXPANDED("expanded", "Expandido")
}

data class DashboardModuleConfig(
    val moduleId: DashboardModuleId,
    val enabled: Boolean = true,
    val size: ModuleSize = ModuleSize.STANDARD,
    val order: Int = 0
)

data class PanelSettings(
    val dashboardLayout: DashboardLayoutStyle = DashboardLayoutStyle.ESCURA,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPaletteId: String = "cyan",
    val keepScreenOn: Boolean = true,
    val hideSystemBars: Boolean = true,
    val orientationMode: OrientationMode = OrientationMode.LANDSCAPE,
    val brightnessLevel: Float = -1f,
    val autoNightMode: Boolean = true,
    val nightStartHour: Int = 22,
    val nightEndHour: Int = 6,
    val burnInProtection: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val crashRecoveryEnabled: Boolean = true,
    val refreshIntervalMinutes: Int = 1,
    val showSecondsInClock: Boolean = false,
    val isPermanentPanelMode: Boolean = true,
    val alexaClientId: String = "",
    val alexaApiBaseUrl: String = "",
    val alexaAccessToken: String = "",
    val alexaUserLabel: String = "",
    val amazonAccountName: String = "",
    val amazonAccountEmail: String = "",
    val amazonUserId: String = "",
    val lanServerPort: Int = 8765,
    val activeScreenRoute: String = "dashboard",
    val slideshowAutoRotate: Boolean = true,
    val webSetupConfirmedOnce: Boolean = false,
    val slideConfigs: List<PanelSlideConfig> = defaultSlides(),
    val moduleConfigs: List<DashboardModuleConfig> = defaultModules()
) {
    companion object {
        const val MAX_SLIDES = 5
        const val MAX_GADGETS_PER_SLIDE = 3

        fun defaultModules(): List<DashboardModuleConfig> =
            DashboardModuleId.entries.mapIndexed { index, id ->
                DashboardModuleConfig(
                    moduleId = id,
                    enabled = id == DashboardModuleId.CLOCK_WEATHER,
                    size = if (id == DashboardModuleId.CLOCK_WEATHER) ModuleSize.EXPANDED else ModuleSize.STANDARD,
                    order = index
                )
            }

        fun defaultSlides(): List<PanelSlideConfig> = listOf(
            PanelSlideConfig(
                slot = 1,
                enabled = true,
                screenType = SlideScreenType.CLOCK_WEATHER,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_MODERN,
                gadgetIds = listOf(SlideGadgetOption.WEATHER_METRICS.id),
                gadgetPosition = GadgetPosition.RIGHT
            ),
            PanelSlideConfig(
                slot = 2,
                enabled = false,
                screenType = SlideScreenType.PHOTO_GIF,
                durationSeconds = 60,
                clockStyle = ClockStyle.COMPACT_INFO,
                gadgetIds = emptyList(),
                gadgetPosition = GadgetPosition.BOTTOM
            ),
            PanelSlideConfig(
                slot = 3,
                enabled = true,
                screenType = SlideScreenType.CALENDAR,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_CLASSIC,
                gadgetIds = listOf(SlideGadgetOption.CALENDAR_UPCOMING.id),
                gadgetPosition = GadgetPosition.RIGHT
            ),
            PanelSlideConfig(
                slot = 4,
                enabled = true,
                screenType = SlideScreenType.CLOCK_ONLY,
                durationSeconds = 60,
                clockStyle = ClockStyle.ANALOG_MINIMAL,
                gadgetIds = emptyList(),
                gadgetPosition = GadgetPosition.BOTTOM
            ),
            PanelSlideConfig(
                slot = 5,
                enabled = false,
                screenType = SlideScreenType.ALEXA_ACTIVE,
                durationSeconds = 60,
                clockStyle = ClockStyle.DIGITAL_CLASSIC,
                gadgetIds = listOf(SlideGadgetOption.ALEXA_QUICK.id),
                gadgetPosition = GadgetPosition.BOTTOM
            )
        )
    }
}

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val DASHBOARD_LAYOUT = stringPreferencesKey("dashboard_layout")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val HIDE_SYSTEM_BARS = booleanPreferencesKey("hide_system_bars")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val BRIGHTNESS_LEVEL = floatPreferencesKey("brightness_level")
        val AUTO_NIGHT_MODE = booleanPreferencesKey("auto_night_mode")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val BURN_IN_PROTECTION = booleanPreferencesKey("burn_in_protection")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val CRASH_RECOVERY = booleanPreferencesKey("crash_recovery")
        val REFRESH_INTERVAL = intPreferencesKey("refresh_interval_minutes")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val PERMANENT_PANEL_MODE = booleanPreferencesKey("permanent_panel_mode")
        val ALEXA_CLIENT_ID = stringPreferencesKey("alexa_client_id")
        val ALEXA_API_BASE_URL = stringPreferencesKey("alexa_api_base_url")
        val ALEXA_ACCESS_TOKEN = stringPreferencesKey("alexa_access_token")
        val ALEXA_USER_LABEL = stringPreferencesKey("alexa_user_label")
        val AMAZON_ACCOUNT_NAME = stringPreferencesKey("amazon_account_name")
        val AMAZON_ACCOUNT_EMAIL = stringPreferencesKey("amazon_account_email")
        val AMAZON_USER_ID = stringPreferencesKey("amazon_user_id")
        val LAN_SERVER_PORT = intPreferencesKey("lan_server_port")
        val ACTIVE_SCREEN_ROUTE = stringPreferencesKey("active_screen_route")
        val SLIDESHOW_AUTO_ROTATE = booleanPreferencesKey("slideshow_auto_rotate")
        val WEB_SETUP_CONFIRMED_ONCE = booleanPreferencesKey("web_setup_confirmed_once")
        val BETA_V0001_MIGRATED = booleanPreferencesKey("beta_v0001_migrated")
        val SLIDE_CONFIGS_JSON = stringPreferencesKey("slide_configs_json")
        val MODULE_CONFIGS = stringPreferencesKey("module_configs")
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
            prefs[Keys.DASHBOARD_LAYOUT] = updated.dashboardLayout.id
            prefs[Keys.THEME_MODE] = updated.themeMode.id
            prefs[Keys.ACCENT_PALETTE] = updated.accentPaletteId
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.HIDE_SYSTEM_BARS] = updated.hideSystemBars
            prefs[Keys.ORIENTATION_MODE] = updated.orientationMode.id
            prefs[Keys.BRIGHTNESS_LEVEL] = updated.brightnessLevel
            prefs[Keys.AUTO_NIGHT_MODE] = updated.autoNightMode
            prefs[Keys.NIGHT_START_HOUR] = updated.nightStartHour
            prefs[Keys.NIGHT_END_HOUR] = updated.nightEndHour
            prefs[Keys.BURN_IN_PROTECTION] = updated.burnInProtection
            prefs[Keys.AUTO_START_ON_BOOT] = updated.autoStartOnBoot
            prefs[Keys.CRASH_RECOVERY] = updated.crashRecoveryEnabled
            prefs[Keys.REFRESH_INTERVAL] = updated.refreshIntervalMinutes.coerceIn(1, 60)
            prefs[Keys.SHOW_SECONDS] = updated.showSecondsInClock
            prefs[Keys.PERMANENT_PANEL_MODE] = updated.isPermanentPanelMode
            prefs[Keys.ALEXA_CLIENT_ID] = updated.alexaClientId
            prefs[Keys.ALEXA_API_BASE_URL] = updated.alexaApiBaseUrl
            prefs[Keys.ALEXA_ACCESS_TOKEN] = updated.alexaAccessToken
            prefs[Keys.ALEXA_USER_LABEL] = updated.alexaUserLabel
            prefs[Keys.AMAZON_ACCOUNT_NAME] = updated.amazonAccountName
            prefs[Keys.AMAZON_ACCOUNT_EMAIL] = updated.amazonAccountEmail
            prefs[Keys.AMAZON_USER_ID] = updated.amazonUserId
            prefs[Keys.LAN_SERVER_PORT] = updated.lanServerPort
            prefs[Keys.ACTIVE_SCREEN_ROUTE] = sanitizeScreenRoute(updated.activeScreenRoute)
            prefs[Keys.SLIDESHOW_AUTO_ROTATE] = updated.slideshowAutoRotate
            prefs[Keys.WEB_SETUP_CONFIRMED_ONCE] = updated.webSetupConfirmedOnce
            prefs[Keys.BETA_V0001_MIGRATED] = true
            prefs[Keys.SLIDE_CONFIGS_JSON] = encodeSlidesJson(clampedSlides)
            prefs[Keys.MODULE_CONFIGS] = encodeModuleConfigs(updated.moduleConfigs)
        }
    }

    private fun buildPanelSettingsFromPrefs(prefs: Preferences): PanelSettings {
        val migrated = prefs[Keys.BETA_V0001_MIGRATED] ?: false
        return PanelSettings(
            dashboardLayout = DashboardLayoutStyle.entries.find {
                it.id == prefs[Keys.DASHBOARD_LAYOUT]
            } ?: DashboardLayoutStyle.ESCURA,
            themeMode = ThemeMode.entries.find {
                it.id == prefs[Keys.THEME_MODE]
            } ?: ThemeMode.DARK,
            accentPaletteId = prefs[Keys.ACCENT_PALETTE] ?: "cyan",
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            hideSystemBars = prefs[Keys.HIDE_SYSTEM_BARS] ?: true,
            orientationMode = OrientationMode.entries.find {
                it.id == prefs[Keys.ORIENTATION_MODE]
            } ?: OrientationMode.LANDSCAPE,
            brightnessLevel = prefs[Keys.BRIGHTNESS_LEVEL] ?: -1f,
            autoNightMode = prefs[Keys.AUTO_NIGHT_MODE] ?: true,
            nightStartHour = prefs[Keys.NIGHT_START_HOUR] ?: 22,
            nightEndHour = prefs[Keys.NIGHT_END_HOUR] ?: 6,
            burnInProtection = prefs[Keys.BURN_IN_PROTECTION] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            crashRecoveryEnabled = prefs[Keys.CRASH_RECOVERY] ?: true,
            refreshIntervalMinutes = if (migrated) (prefs[Keys.REFRESH_INTERVAL] ?: 1) else 1,
            showSecondsInClock = prefs[Keys.SHOW_SECONDS] ?: false,
            isPermanentPanelMode = prefs[Keys.PERMANENT_PANEL_MODE] ?: true,
            alexaClientId = prefs[Keys.ALEXA_CLIENT_ID] ?: "",
            alexaApiBaseUrl = prefs[Keys.ALEXA_API_BASE_URL] ?: "",
            alexaAccessToken = prefs[Keys.ALEXA_ACCESS_TOKEN] ?: "",
            alexaUserLabel = prefs[Keys.ALEXA_USER_LABEL] ?: "",
            amazonAccountName = prefs[Keys.AMAZON_ACCOUNT_NAME] ?: "",
            amazonAccountEmail = prefs[Keys.AMAZON_ACCOUNT_EMAIL] ?: "",
            amazonUserId = prefs[Keys.AMAZON_USER_ID] ?: "",
            lanServerPort = prefs[Keys.LAN_SERVER_PORT] ?: 8765,
            activeScreenRoute = sanitizeScreenRoute(prefs[Keys.ACTIVE_SCREEN_ROUTE]),
            slideshowAutoRotate = prefs[Keys.SLIDESHOW_AUTO_ROTATE] ?: true,
            webSetupConfirmedOnce = prefs[Keys.WEB_SETUP_CONFIRMED_ONCE] ?: false,
            slideConfigs = if (migrated) decodeSlidesJson(prefs[Keys.SLIDE_CONFIGS_JSON]) else PanelSettings.defaultSlides(),
            moduleConfigs = if (migrated) decodeModuleConfigs(prefs[Keys.MODULE_CONFIGS]) else PanelSettings.defaultModules()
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
                parsed.add(
                    PanelSlideConfig(
                        slot = obj.optInt("slot", i + 1).coerceIn(1, PanelSettings.MAX_SLIDES),
                        enabled = obj.optBoolean("enabled", i == 0),
                        screenType = SlideScreenType.entries.find { it.id == obj.optString("screenType") }
                            ?: SlideScreenType.CLOCK_WEATHER,
                        durationSeconds = obj.optInt("durationSeconds", 60).coerceIn(10, 3600),
                        clockStyle = ClockStyle.entries.find { it.id == obj.optString("clockStyle") }
                            ?: ClockStyle.DIGITAL_MODERN,
                        gadgetIds = gadgets,
                        gadgetPosition = GadgetPosition.entries.find { it.id == obj.optString("gadgetPosition") }
                            ?: GadgetPosition.RIGHT,
                        mediaUrl = obj.optString("mediaUrl", "")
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
                    .take(PanelSettings.MAX_GADGETS_PER_SLIDE)
            )
        }
        return if (normalized.none { it.enabled }) {
            normalized.mapIndexed { idx, s -> if (idx == 0) s.copy(enabled = true) else s }
        } else {
            normalized
        }
    }

    private fun encodeModuleConfigs(list: List<DashboardModuleConfig>): String {
        return list.sortedBy { it.order }.joinToString(";") { cfg ->
            "${cfg.moduleId.id}|${cfg.enabled}|${cfg.size.id}|${cfg.order}"
        }
    }

    private fun decodeModuleConfigs(raw: String?): List<DashboardModuleConfig> {
        if (raw.isNullOrBlank()) return PanelSettings.defaultModules()
        val parsed = raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size != 4) return@mapNotNull null
            val id = DashboardModuleId.entries.find { it.id == parts[0] } ?: return@mapNotNull null
            val enabled = parts[1].toBooleanStrictOrNull() ?: true
            val size = ModuleSize.entries.find { it.id == parts[2] } ?: ModuleSize.STANDARD
            val order = parts[3].toIntOrNull() ?: 0
            DashboardModuleConfig(id, enabled, size, order)
        }
        if (parsed.isEmpty()) return PanelSettings.defaultModules()
        val existingIds = parsed.map { it.moduleId }.toSet()
        val missing = DashboardModuleId.entries.filterNot { it in existingIds }
            .mapIndexed { idx, id -> DashboardModuleConfig(id, false, ModuleSize.STANDARD, parsed.size + idx) }
        return (parsed + missing).sortedBy { it.order }
    }

    private fun sanitizeScreenRoute(raw: String?): String {
        return if (raw in VALID_SCREEN_ROUTES) raw!! else "dashboard"
    }

    companion object {
        val VALID_SCREEN_ROUTES = setOf(
            "dashboard",
            "lan_server"
        )
    }
}
