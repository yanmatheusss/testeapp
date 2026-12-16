package com.example.ui.viewmodel

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.FavoriteCityEntity
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.data.local.prefs.OrientationMode
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.ProfileScheduleEvaluator
import com.example.data.local.prefs.ThemeMode
import com.example.data.local.prefs.TimeProfileRule
import com.example.data.remote.server.LanServerState
import com.example.data.remote.weather.AlertSeverity
import com.example.data.remote.weather.GeocodingResultDto
import com.example.data.remote.weather.SatelliteSnapshot
import com.example.data.remote.weather.WeatherSnapshot
import com.example.system.AmbientLightReading
import com.example.system.BatteryStatus
import com.example.system.BatteryStatusMonitor
import com.example.ui.theme.isDynamicPaletteBright
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AppStartupPhase {
    SPLASH_BOOT,
    NO_INTERNET,
    READY
}

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val snapshot: WeatherSnapshot, val isRefreshing: Boolean = false) : WeatherUiState
    data class Error(val message: String, val cached: WeatherSnapshot? = null) : WeatherUiState
}

sealed interface SatelliteUiState {
    data object Loading : SatelliteUiState
    data class Success(val snapshot: SatelliteSnapshot, val isRefreshing: Boolean = false) : SatelliteUiState
    data class Error(val message: String, val cached: SatelliteSnapshot? = null) : SatelliteUiState
}

data class ClockUiState(
    val timeHm: String = DateTimeUtils.formatClockHm(),
    val seconds: String = DateTimeUtils.formatClockSeconds(),
    val fullDate: String = DateTimeUtils.formatFullDate(),
    val currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    val currentMinute: Int = Calendar.getInstance().get(Calendar.MINUTE),
    val use24HourFormat: Boolean = true,
    val periodLabel: String = "",
    val burnInOffsetX: Int = 0,
    val burnInOffsetY: Int = 0
)

enum class CalendarDisplayMode { MONTHLY, WEEKLY }

data class VisualAlertCue(
    val id: String,
    val title: String,
    val message: String,
    val isCivilDefense: Boolean
)

class SmartDeckViewModel(private val container: AppContainer) : ViewModel() {

    private val settingsDataStore = container.settingsDataStore
    private val weatherRepo = container.weatherRepository
    private val satelliteRepo = container.satelliteRepository
    private val calendarRepo = container.calendarRepository
    private val newsRepo = container.newsRepository
    private val lanWebServer = container.lanWebServer
    private val ambientLightMonitor = container.ambientLightMonitor
    private val batteryMonitor = container.batteryStatusMonitor
    private val alertSoundPlayer = container.alertSoundPlayer

    private val _isForeground = MutableStateFlow(true)
    private var lastWeatherSuccessMs = 0L
    private var lastSatelliteSuccessMs = 0L
    private val _burnInStepIndex = MutableStateFlow(0)
    private val announcedAlertKeys = mutableSetOf<String>()

    private val safeHandler = CoroutineExceptionHandler { _, _ ->
        // Prevent uncaught coroutine exceptions from closing the app
    }

    val lanServerState: StateFlow<LanServerState> = lanWebServer.state

    private val _hasInternet = MutableStateFlow(checkInternetNow())
    val hasInternet: StateFlow<Boolean> = _hasInternet.asStateFlow()

    private val _splashFinished = MutableStateFlow(false)

    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    val settings: StateFlow<PanelSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, PanelSettings())

    val startupPhase: StateFlow<AppStartupPhase> = combine(
        _splashFinished,
        _hasInternet
    ) { splashDone, internetOk ->
        when {
            !splashDone -> AppStartupPhase.SPLASH_BOOT
            !internetOk -> AppStartupPhase.NO_INTERNET
            else -> AppStartupPhase.READY
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppStartupPhase.SPLASH_BOOT)

    private val _clockState = MutableStateFlow(ClockUiState())
    val clockState: StateFlow<ClockUiState> = _clockState.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _satelliteState = MutableStateFlow<SatelliteUiState>(SatelliteUiState.Loading)
    val satelliteState: StateFlow<SatelliteUiState> = _satelliteState.asStateFlow()

    val favoriteCities: StateFlow<List<FavoriteCityEntity>> = weatherRepo.favoriteCities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newsArticles: StateFlow<List<NewsArticleEntity>> = newsRepo.cachedNews
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _newsRotationIndex = MutableStateFlow(0)
    val newsRotationIndex: StateFlow<Int> = _newsRotationIndex.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<GeocodingResultDto>>(emptyList())
    val citySearchResults: StateFlow<List<GeocodingResultDto>> = _citySearchResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

    private val _locationDetectStatus = MutableStateFlow<String?>(null)
    val locationDetectStatus: StateFlow<String?> = _locationDetectStatus.asStateFlow()

    val calendarEvents: StateFlow<List<CalendarEventEntity>> = calendarRepo.allEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedDate = MutableStateFlow(SimpleDateKey.today())
    val selectedDate: StateFlow<SimpleDateKey> = _selectedDate.asStateFlow()

    private val _calendarDisplayMode = MutableStateFlow(CalendarDisplayMode.MONTHLY)
    val calendarDisplayMode: StateFlow<CalendarDisplayMode> = _calendarDisplayMode.asStateFlow()

    private val _calendarSyncMessage = MutableStateFlow<String?>(null)
    val calendarSyncMessage: StateFlow<String?> = _calendarSyncMessage.asStateFlow()

    val batteryStatus: StateFlow<BatteryStatus> = batteryMonitor.status

    val isPowerSavingActive: StateFlow<Boolean> = combine(
        settings,
        batteryStatus
    ) { cfg, batt ->
        BatteryStatusMonitor.isSmartBatterySaverActive(
            status = batt,
            enabled = cfg.batterySaverEnabled,
            thresholdPercent = cfg.batterySaverThresholdPercent
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _discreetVisualAlertCue = MutableStateFlow<VisualAlertCue?>(null)
    val discreetVisualAlertCue: StateFlow<VisualAlertCue?> = _discreetVisualAlertCue.asStateFlow()

    val isSleepModeCurrentlyActive: StateFlow<Boolean> = combine(settings, _clockState) { cfg, clock ->
        if (cfg.sleepModeManualActive) {
            true
        } else if (cfg.sleepScheduleEnabled) {
            isTimeInRangeHm(clock.currentHour, clock.currentMinute, cfg.sleepStartTime, cfg.sleepEndTime)
        } else {
            false
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val activeProfileRule: StateFlow<TimeProfileRule?> = combine(settings, _clockState) { cfg, _ ->
        ProfileScheduleEvaluator.resolveActiveProfile(cfg, Calendar.getInstance())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val effectiveSettings: StateFlow<PanelSettings> = combine(settings, activeProfileRule) { cfg, rule ->
        if (rule == null) {
            cfg
        } else {
            val resolvedLayout = DashboardLayoutStyle.entries.find { it.id == rule.dashboardLayout }
                ?: cfg.dashboardLayout
            val resolvedSlides = if (rule.enabledSlots.isNotEmpty()) {
                val updated = cfg.slideConfigs.map { s ->
                    s.copy(enabled = s.slot in rule.enabledSlots)
                }
                if (updated.any { it.enabled }) updated else cfg.slideConfigs
            } else {
                cfg.slideConfigs
            }
            cfg.copy(dashboardLayout = resolvedLayout, slideConfigs = resolvedSlides)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PanelSettings())

    val isNightModeCurrentlyActive: StateFlow<Boolean> = combine(
        effectiveSettings,
        _clockState,
        isSleepModeCurrentlyActive
    ) { cfg, clock, sleepActive ->
        if (sleepActive) return@combine true
        val autoNight = cfg.autoNightMode &&
            isTimeInRangeHm(clock.currentHour, clock.currentMinute, cfg.nightStartTime, cfg.nightEndTime)
        when (cfg.dashboardLayout) {
            DashboardLayoutStyle.CLARA -> false
            else -> autoNight
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ambientLightReading: StateFlow<AmbientLightReading> = ambientLightMonitor.reading

    val ambientBrightnessOverride: StateFlow<Float?> = combine(
        effectiveSettings,
        ambientLightReading,
        isSleepModeCurrentlyActive
    ) { cfg, reading, sleepActive ->
        // Paused only while Sleep Mode is active; resumes automatically once Sleep Mode ends
        if (cfg.autoAmbientLightingTest && !sleepActive && cfg.brightnessLevel < 0.05f) {
            reading.recommendedBrightness
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val useDarkTheme: StateFlow<Boolean> = combine(
        effectiveSettings,
        _clockState,
        isSleepModeCurrentlyActive,
        _weatherState,
        ambientLightReading
    ) { cfg, clock, sleepActive, wState, lightReading ->
        if (sleepActive) return@combine true
        val sensorSuggestion = if (cfg.autoAmbientLightingTest) {
            lightReading.suggestLightTheme
        } else {
            null
        }
        val weatherSnap = (wState as? WeatherUiState.Success)?.snapshot
            ?: (wState as? WeatherUiState.Error)?.cached

        when (cfg.dashboardLayout) {
            DashboardLayoutStyle.CLARA -> sensorSuggestion?.let { !it } ?: false
            DashboardLayoutStyle.ALEGRE -> sensorSuggestion?.let { !it } ?: false
            DashboardLayoutStyle.ESCURA, DashboardLayoutStyle.MODERNA -> sensorSuggestion?.let { !it } ?: true
            DashboardLayoutStyle.CLIMA_INTELIGENTE -> sensorSuggestion?.let { !it } ?: !(weatherSnap?.isDay ?: true)
            DashboardLayoutStyle.VIDRO_IPHONE -> !cfg.wallpaperIsLight
            DashboardLayoutStyle.CORES_DINAMICAS -> !isDynamicPaletteBright(cfg.dynamicBgColors)
            DashboardLayoutStyle.MODIFICADA -> sensorSuggestion?.let { !it } ?: when (cfg.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.AUTO -> isTimeInRangeHm(
                    clock.currentHour,
                    clock.currentMinute,
                    cfg.nightStartTime,
                    cfg.nightEndTime
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        batteryMonitor.start()
        initializeLanWebServer()
        registerNetworkMonitor()
        observeAmbientLightSensorLifecycle()
        startBurnInProtectionLoop()
        observeUrgentAlertsAndCalendarSounds()
        runOpeningSplashSequence()
        startClockLoop()
        initializeWeatherAndNews()
        observeNewsRegionChanges()
        observeSatellitePreferenceChanges()
        startNewsRotationLoop()
        startWeatherRefreshLoop()
        startSatelliteRefreshLoop()
        startAutoRefreshLoop()
    }

    private fun observeAmbientLightSensorLifecycle() {
        viewModelScope.launch(safeHandler) {
            combine(
                settings.map { it.autoAmbientLightingTest },
                isSleepModeCurrentlyActive,
                _isForeground
            ) { enabled, sleepActive, fg -> enabled && !sleepActive && fg }
                .distinctUntilChanged()
                .collect { shouldRun ->
                    if (shouldRun) ambientLightMonitor.start() else ambientLightMonitor.stop()
                }
        }
    }

    private fun startBurnInProtectionLoop() {
        viewModelScope.launch(safeHandler) {
            combine(settings.map { it.burnInProtection }, _isForeground) { enabled, fg -> enabled && fg }
                .distinctUntilChanged()
                .collectLatest { shouldShift ->
                    if (!shouldShift) {
                        _burnInStepIndex.value = 0
                        return@collectLatest
                    }
                    while (isActive) {
                        delay(BURN_IN_SHIFT_INTERVAL_MS)
                        _burnInStepIndex.value = (_burnInStepIndex.value + 1) % BURN_IN_OFFSETS.size
                    }
                }
        }
    }

    private fun observeUrgentAlertsAndCalendarSounds() {
        viewModelScope.launch(safeHandler) {
            _weatherState.collect { wState ->
                val snap = (wState as? WeatherUiState.Success)?.snapshot ?: return@collect
                val urgent = snap.alerts.firstOrNull {
                    it.isCivilDefense && (it.severity == AlertSeverity.SEVERE || it.severity == AlertSeverity.WARNING)
                } ?: return@collect
                val key = "cd|${urgent.title}|${urgent.startedLabel}"
                if (announcedAlertKeys.add(key)) {
                    val cfg = settings.value
                    val sleepActive = isSleepModeCurrentlyActive.value
                    alertSoundPlayer.playSoftChimeIfAllowed(
                        sleepActive = sleepActive,
                        masterEnabled = cfg.alertSoundsEnabled,
                        categoryEnabled = cfg.civilDefenseSoundEnabled
                    )
                    if (!sleepActive) {
                        showVisualAlertCue(
                            VisualAlertCue(
                                id = key,
                                title = urgent.title,
                                message = urgent.instruction.ifBlank { urgent.description },
                                isCivilDefense = true
                            )
                        )
                    }
                }
            }
        }
        viewModelScope.launch(safeHandler) {
            _clockState
                .map { "${it.currentHour}:${it.currentMinute}" }
                .distinctUntilChanged()
                .collect {
                    val todayKey = SimpleDateKey.today()
                    val cal = Calendar.getInstance()
                    val nowHm = String.format(
                        java.util.Locale.US,
                        "%02d:%02d",
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE)
                    )
                    val due = calendarEvents.value.firstOrNull { ev ->
                        SimpleDateKey.fromMillis(ev.dateMillis) == todayKey &&
                            ev.startTime.trim() == nowHm
                    } ?: return@collect
                    val key = "cal|${due.id}|$todayKey|$nowHm"
                    if (announcedAlertKeys.add(key)) {
                        val cfg = settings.value
                        val sleepActive = isSleepModeCurrentlyActive.value
                        alertSoundPlayer.playSoftChimeIfAllowed(
                            sleepActive = sleepActive,
                            masterEnabled = cfg.alertSoundsEnabled,
                            categoryEnabled = cfg.calendarSoundEnabled
                        )
                        if (!sleepActive) {
                            showVisualAlertCue(
                                VisualAlertCue(
                                    id = key,
                                    title = "Compromisso agora · $nowHm",
                                    message = due.title,
                                    isCivilDefense = false
                                )
                            )
                        }
                    }
                }
        }
    }

    private fun showVisualAlertCue(cue: VisualAlertCue) {
        _discreetVisualAlertCue.value = cue
        viewModelScope.launch(safeHandler) {
            delay(16_000L)
            if (_discreetVisualAlertCue.value?.id == cue.id) {
                _discreetVisualAlertCue.value = null
            }
        }
    }

    fun dismissVisualAlertCue() {
        _discreetVisualAlertCue.value = null
    }

    fun setForegroundActive(active: Boolean) {
        val wasForeground = _isForeground.value
        _isForeground.value = active
        if (active && !wasForeground && _hasInternet.value) {
            val now = System.currentTimeMillis()
            if (now - lastWeatherSuccessMs > WEATHER_REFRESH_INTERVAL_MS) {
                refreshWeather()
            }
            if (now - lastSatelliteSuccessMs > SATELLITE_REFRESH_INTERVAL_MS) {
                refreshSatellite(force = false)
            }
        }
    }

    private fun runOpeningSplashSequence() {
        viewModelScope.launch(safeHandler) {
            delay(2500L)
            _hasInternet.value = checkInternetNow()
            lanWebServer.refreshNetworkAddress()
            _splashFinished.value = true
        }
    }

    fun recheckInternetConnection() {
        _hasInternet.value = checkInternetNow()
        lanWebServer.refreshNetworkAddress()
        if (_hasInternet.value) {
            refreshWeather()
            refreshSatellite(force = true)
            refreshNewsIfDue(force = false)
        }
    }

    private fun checkInternetNow(): Boolean {
        return runCatching {
            val cm = container.appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
        }.getOrDefault(false)
    }

    private fun initializeLanWebServer() {
        lanWebServer.attachHooks(
            snapshotProvider = {
                (_weatherState.value as? WeatherUiState.Success)?.snapshot
                    ?: (_weatherState.value as? WeatherUiState.Error)?.cached
            },
            satelliteSnapshotProvider = {
                (_satelliteState.value as? SatelliteUiState.Success)?.snapshot
                    ?: (_satelliteState.value as? SatelliteUiState.Error)?.cached
            },
            onRefreshWeather = { refreshWeather() },
            onRefreshSatellite = { refreshSatellite(force = true) },
            onRefreshNews = { refreshNewsIfDue(force = true) },
            sleepStateProvider = { isSleepModeCurrentlyActive.value }
        )
        viewModelScope.launch(safeHandler) {
            val port = settingsDataStore.settingsFlow.first().lanServerPort
            lanWebServer.start(port)
        }
    }

    private fun registerNetworkMonitor() {
        runCatching {
            val cm = container.appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return
            connectivityManager = cm
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _hasInternet.value = true
                    lanWebServer.refreshNetworkAddress()
                    refreshWeather()
                    refreshSatellite(force = false)
                    refreshNewsIfDue(force = false)
                }

                override fun onLost(network: Network) {
                    _hasInternet.value = checkInternetNow()
                    lanWebServer.refreshNetworkAddress()
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    _hasInternet.value = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    lanWebServer.refreshNetworkAddress()
                }
            }
            networkCallback = callback
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                cm.registerDefaultNetworkCallback(callback)
            } else {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(request, callback)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        ambientLightMonitor.stop()
        batteryMonitor.stop()
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
    }

    fun restartLanServer() {
        viewModelScope.launch(safeHandler) {
            val port = settings.value.lanServerPort
            lanWebServer.restart(port)
        }
    }

    fun refreshLanServerAddress() {
        lanWebServer.refreshNetworkAddress()
    }

    private fun startClockLoop() {
        viewModelScope.launch(safeHandler) {
            combine(
                settings.map { it.showSecondsInClock },
                settings.map { it.use24HourFormat },
                settings.map { it.burnInProtection },
                _burnInStepIndex,
                _isForeground
            ) { showSec, use24h, burnIn, stepIdx, fg ->
                listOf(showSec, use24h, burnIn, stepIdx, fg)
            }
                .distinctUntilChanged()
                .collectLatest { vals ->
                    val showSeconds = vals[0] as Boolean
                    val use24h = vals[1] as Boolean
                    val burnIn = vals[2] as Boolean
                    val stepIdx = vals[3] as Int
                    val isFg = vals[4] as Boolean
                    if (!isFg) return@collectLatest
                    while (isActive) {
                        val now = System.currentTimeMillis()
                        val cal = Calendar.getInstance().apply { timeInMillis = now }
                        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
                        val offsetPair = if (burnIn) {
                            BURN_IN_OFFSETS[stepIdx % BURN_IN_OFFSETS.size]
                        } else {
                            0 to 0
                        }
                        _clockState.value = ClockUiState(
                            timeHm = DateTimeUtils.formatClockHm(now, use24h),
                            seconds = DateTimeUtils.formatClockSeconds(now),
                            fullDate = DateTimeUtils.formatFullDate(now),
                            currentHour = hour24,
                            currentMinute = cal.get(Calendar.MINUTE),
                            use24HourFormat = use24h,
                            periodLabel = if (use24h) "" else DateTimeUtils.formatPeriodPtBr(hour24),
                            burnInOffsetX = offsetPair.first,
                            burnInOffsetY = offsetPair.second
                        )
                        if (showSeconds) {
                            val ms = cal.get(Calendar.MILLISECOND)
                            delay((1000L - ms).coerceIn(200L, 1000L))
                        } else {
                            val sec = cal.get(Calendar.SECOND)
                            val ms = cal.get(Calendar.MILLISECOND)
                            val delayUntilNextMin = ((60 - sec) * 1000L - ms).coerceIn(1000L, 60_000L)
                            delay(delayUntilNextMin)
                        }
                    }
                }
        }
    }

    private fun startNewsRotationLoop() {
        viewModelScope.launch(safeHandler) {
            _isForeground.collectLatest { isFg ->
                if (!isFg) return@collectLatest
                while (isActive) {
                    delay(12_000L)
                    val count = newsArticles.value.size
                    if (count > 1) {
                        _newsRotationIndex.value = (_newsRotationIndex.value + 1) % count
                    } else {
                        _newsRotationIndex.value = 0
                    }
                }
            }
        }
    }

    private fun observeNewsRegionChanges() {
        viewModelScope.launch(safeHandler) {
            var firstEmission = true
            settings.map { it.newsRegionQuery.trim() }
                .distinctUntilChanged()
                .collect {
                    if (firstEmission) {
                        firstEmission = false
                    } else if (_hasInternet.value) {
                        _newsRotationIndex.value = 0
                        refreshNewsIfDue(force = true)
                    }
                }
        }
    }

    private fun observeSatellitePreferenceChanges() {
        viewModelScope.launch(safeHandler) {
            var firstEmission = true
            combine(
                settings.map { listOf(it.satelliteZoomLevel, it.satelliteMapStyle, it.windyModel, it.windyApiKey) },
                weatherRepo.selectedCity
            ) { satPrefs, city ->
                satPrefs + listOf(city?.id ?: -1L)
            }
                .distinctUntilChanged()
                .collect {
                    if (firstEmission) {
                        firstEmission = false
                    } else if (_hasInternet.value) {
                        refreshSatellite(force = true)
                    }
                }
        }
    }

    private fun initializeWeatherAndNews() {
        viewModelScope.launch(safeHandler) {
            weatherRepo.ensureDefaultCity()
            val cached = weatherRepo.getCachedSnapshot()
            if (cached != null) {
                _weatherState.value = WeatherUiState.Success(cached, isRefreshing = true)
            }
            refreshWeather()
            refreshSatellite(force = false)
            refreshNewsIfDue(force = false)
        }
    }

    private fun startWeatherRefreshLoop() {
        viewModelScope.launch(safeHandler) {
            _isForeground.collectLatest { isFg ->
                if (!isFg) return@collectLatest
                while (isActive) {
                    delay(WEATHER_REFRESH_INTERVAL_MS)
                    if (_hasInternet.value) {
                        refreshWeather()
                    }
                }
            }
        }
    }

    private fun startSatelliteRefreshLoop() {
        viewModelScope.launch(safeHandler) {
            _isForeground.collectLatest { isFg ->
                if (!isFg) return@collectLatest
                while (isActive) {
                    val delayMs = if (isPowerSavingActive.value) {
                        SATELLITE_BATTERY_SAVER_INTERVAL_MS
                    } else {
                        SATELLITE_REFRESH_INTERVAL_MS
                    }
                    delay(delayMs)
                    if (_hasInternet.value) {
                        refreshSatellite(force = true)
                    }
                }
            }
        }
    }

    private fun startAutoRefreshLoop() {
        viewModelScope.launch(safeHandler) {
            _isForeground.collectLatest { isFg ->
                if (!isFg) return@collectLatest
                while (isActive) {
                    val baseMin = settings.value.refreshIntervalMinutes.coerceAtLeast(2)
                    val effectiveMin = if (isPowerSavingActive.value) (baseMin * 2).coerceAtMost(60) else baseMin
                    delay(effectiveMin * 60_000L)
                    if (_hasInternet.value) {
                        refreshNewsIfDue(force = false)
                    }
                }
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch(safeHandler) {
            val existing = (_weatherState.value as? WeatherUiState.Success)?.snapshot
                ?: (_weatherState.value as? WeatherUiState.Error)?.cached
            if (existing != null) {
                _weatherState.value = WeatherUiState.Success(existing, isRefreshing = true)
            } else {
                _weatherState.value = WeatherUiState.Loading
            }
            weatherRepo.fetchForecastForSelectedCity()
                .onSuccess { snap ->
                    lastWeatherSuccessMs = System.currentTimeMillis()
                    _weatherState.value = WeatherUiState.Success(snap, isRefreshing = false)
                }
                .onFailure { err ->
                    _weatherState.value = WeatherUiState.Error(
                        message = err.localizedMessage ?: "Falha ao atualizar previsão do tempo.",
                        cached = existing
                    )
                }
        }
    }

    fun refreshSatellite(force: Boolean = false) {
        viewModelScope.launch(safeHandler) {
            val existing = (_satelliteState.value as? SatelliteUiState.Success)?.snapshot
                ?: (_satelliteState.value as? SatelliteUiState.Error)?.cached
            if (existing != null) {
                _satelliteState.value = SatelliteUiState.Success(existing, isRefreshing = true)
            } else {
                _satelliteState.value = SatelliteUiState.Loading
            }

            weatherRepo.ensureDefaultCity()
            val selected = weatherRepo.selectedCity.first()
            val lat = selected?.latitude ?: -23.5505
            val lon = selected?.longitude ?: -46.6333
            val cityName = selected?.name ?: "São Paulo"
            val cfg = settings.value

            satelliteRepo.fetchLiveSatellite(
                cityName = cityName,
                latitude = lat,
                longitude = lon,
                zoom = cfg.satelliteZoomLevel,
                mapStyle = cfg.satelliteMapStyle,
                windyModel = cfg.windyModel,
                forceRefresh = force
            ).onSuccess { snap ->
                lastSatelliteSuccessMs = System.currentTimeMillis()
                _satelliteState.value = SatelliteUiState.Success(snap, isRefreshing = false)
            }.onFailure { err ->
                _satelliteState.value = SatelliteUiState.Error(
                    message = err.localizedMessage ?: "Falha ao atualizar satélite infravermelho.",
                    cached = existing
                )
            }
        }
    }

    fun updateSatellitePreferences(
        mapStyle: String? = null,
        zoomLevel: Int? = null,
        showRadarOverlay: Boolean? = null
    ) {
        viewModelScope.launch(safeHandler) {
            settingsDataStore.updateSettings { current ->
                current.copy(
                    satelliteMapStyle = mapStyle ?: current.satelliteMapStyle,
                    satelliteZoomLevel = zoomLevel?.coerceIn(4, 13) ?: current.satelliteZoomLevel,
                    satelliteShowRadarOverlay = showRadarOverlay ?: current.satelliteShowRadarOverlay
                )
            }
        }
    }

    fun refreshNewsIfDue(force: Boolean = false) {
        viewModelScope.launch(safeHandler) {
            val customRegion = settings.value.newsRegionQuery.trim()
            val cityFallback = (_weatherState.value as? WeatherUiState.Success)?.snapshot?.cityName
                ?: (_weatherState.value as? WeatherUiState.Error)?.cached?.cityName
                ?: ""
            val query = customRegion.ifBlank { cityFallback }
            newsRepo.refreshIfDue(query, force = force)
        }
    }

    fun searchCities(query: String) {
        viewModelScope.launch(safeHandler) {
            _isSearchingCity.value = true
            weatherRepo.searchCities(query)
                .onSuccess { _citySearchResults.value = it }
                .onFailure { _citySearchResults.value = emptyList() }
            _isSearchingCity.value = false
        }
    }

    fun selectSearchResult(result: GeocodingResultDto) {
        viewModelScope.launch(safeHandler) {
            weatherRepo.addAndSelectCity(
                name = result.name,
                region = result.admin1.orEmpty(),
                country = result.country.orEmpty(),
                latitude = result.latitude,
                longitude = result.longitude
            )
            _citySearchResults.value = emptyList()
            refreshWeather()
            refreshSatellite(force = true)
            refreshNewsIfDue(force = true)
        }
    }

    fun selectFavoriteCity(city: FavoriteCityEntity) {
        viewModelScope.launch(safeHandler) {
            weatherRepo.selectCity(city.id)
            refreshWeather()
            refreshSatellite(force = true)
            refreshNewsIfDue(force = true)
        }
    }

    fun deleteFavoriteCity(city: FavoriteCityEntity) {
        viewModelScope.launch(safeHandler) {
            weatherRepo.deleteCity(city)
            refreshWeather()
            refreshSatellite(force = true)
        }
    }

    fun detectLocationAndSetCity() {
        viewModelScope.launch(safeHandler) {
            _locationDetectStatus.value = "Obtendo localização..."
            weatherRepo.detectCurrentLocationCity()
                .onSuccess { city ->
                    _locationDetectStatus.value = "Cidade atualizada: ${city.name}"
                    refreshWeather()
                    refreshSatellite(force = true)
                    refreshNewsIfDue(force = true)
                }
                .onFailure { err ->
                    _locationDetectStatus.value = err.localizedMessage ?: "Erro ao detectar localização."
                }
        }
    }

    fun clearLocationStatus() {
        _locationDetectStatus.value = null
    }

    fun selectDate(date: SimpleDateKey) {
        _selectedDate.value = date
    }

    fun setCalendarDisplayMode(mode: CalendarDisplayMode) {
        _calendarDisplayMode.value = mode
    }

    fun saveCalendarEvent(event: CalendarEventEntity) {
        viewModelScope.launch(safeHandler) { calendarRepo.saveEvent(event) }
    }

    fun deleteCalendarEvent(event: CalendarEventEntity) {
        viewModelScope.launch(safeHandler) { calendarRepo.deleteEvent(event) }
    }

    fun importDeviceCalendar() {
        viewModelScope.launch(safeHandler) {
            _calendarSyncMessage.value = "Sincronizando agenda do aparelho..."
            calendarRepo.importDeviceGoogleCalendarEvents()
                .onSuccess { count ->
                    _calendarSyncMessage.value = if (count > 0) {
                        "$count evento(s) importado(s) do Google Agenda / Calendário do dispositivo."
                    } else {
                        "Nenhum evento futuro encontrado no calendário do dispositivo."
                    }
                }
                .onFailure { err ->
                    _calendarSyncMessage.value = "Erro ao importar agenda: ${err.localizedMessage}"
                }
        }
    }

    fun clearCalendarSyncMessage() {
        _calendarSyncMessage.value = null
    }

    fun updateSettings(transform: (PanelSettings) -> PanelSettings) {
        viewModelScope.launch(safeHandler) { settingsDataStore.updateSettings(transform) }
    }

    fun setDashboardLayout(layout: DashboardLayoutStyle) {
        updateSettings { it.copy(dashboardLayout = layout) }
    }

    fun setActiveScreen(route: String) {
        updateSettings { it.copy(activeScreenRoute = route) }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun setAccentPalette(paletteId: String) {
        updateSettings { it.copy(accentPaletteId = paletteId) }
    }

    fun setOrientationMode(mode: OrientationMode) {
        updateSettings { it.copy(orientationMode = mode) }
    }

    fun setTouchLock(enabled: Boolean) {
        updateSettings { it.copy(touchLockEnabled = enabled) }
    }

    private fun isTimeInRangeHm(hour: Int, minute: Int, startHm: String, endHm: String): Boolean {
        val startMin = parseHmMinutes(startHm, 23 * 60)
        val endMin = parseHmMinutes(endHm, 6 * 60 + 30)
        val nowMin = hour * 60 + minute
        return if (startMin == endMin) {
            false
        } else if (startMin < endMin) {
            nowMin in startMin until endMin
        } else {
            nowMin >= startMin || nowMin < endMin
        }
    }

    private fun parseHmMinutes(hm: String, fallback: Int): Int {
        val parts = hm.split(":")
        if (parts.size != 2) return fallback
        val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return fallback
        val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return fallback
        return h * 60 + m
    }

    companion object {
        const val WEATHER_REFRESH_INTERVAL_MS = 2 * 60_000L
        const val SATELLITE_REFRESH_INTERVAL_MS = 60_000L
        const val SATELLITE_BATTERY_SAVER_INTERVAL_MS = 3 * 60_000L
        const val BURN_IN_SHIFT_INTERVAL_MS = 150_000L
        val BURN_IN_OFFSETS = listOf(
            0 to 0,
            2 to 1,
            -2 to 2,
            3 to -1,
            -3 to -2,
            1 to 3,
            -1 to -3
        )

        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SmartDeckViewModel(container) as T
                }
            }
    }
}
