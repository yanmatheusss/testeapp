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
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.data.local.prefs.DashboardModuleConfig
import com.example.data.local.prefs.DashboardModuleId
import com.example.data.local.prefs.ModuleSize
import com.example.data.local.prefs.OrientationMode
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.ThemeMode
import com.example.data.remote.alexa.SmartHomeDevice
import com.example.data.remote.server.LanServerPhase
import com.example.data.remote.server.LanServerState
import com.example.data.remote.weather.GeocodingResultDto
import com.example.data.remote.weather.WeatherSnapshot
import com.example.data.repository.AlexaConnectionState
import com.example.data.repository.AmazonAccountProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class AppStartupPhase {
    SPLASH_BOOT,
    NO_INTERNET,
    WAITING_PC_CONFIRM,
    READY
}

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(val snapshot: WeatherSnapshot, val isRefreshing: Boolean = false) : WeatherUiState
    data class Error(val message: String, val cached: WeatherSnapshot? = null) : WeatherUiState
}

data class ClockUiState(
    val timeHm: String = DateTimeUtils.formatClockHm(),
    val seconds: String = DateTimeUtils.formatClockSeconds(),
    val fullDate: String = DateTimeUtils.formatFullDate(),
    val currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    val burnInOffsetX: Int = 0,
    val burnInOffsetY: Int = 0
)

enum class CalendarDisplayMode { MONTHLY, WEEKLY }

class SmartDeckViewModel(private val container: AppContainer) : ViewModel() {

    private val settingsDataStore = container.settingsDataStore
    private val weatherRepo = container.weatherRepository
    private val calendarRepo = container.calendarRepository
    private val smartHomeRepo = container.smartHomeRepository
    private val lanWebServer = container.lanWebServer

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
        _hasInternet,
        lanServerState
    ) { splashDone, internetOk, lanState ->
        when {
            !splashDone -> AppStartupPhase.SPLASH_BOOT
            !internetOk -> AppStartupPhase.NO_INTERNET
            lanState.webSessionConfirmed -> AppStartupPhase.READY
            else -> AppStartupPhase.WAITING_PC_CONFIRM
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppStartupPhase.SPLASH_BOOT)

    private val _clockState = MutableStateFlow(ClockUiState())
    val clockState: StateFlow<ClockUiState> = _clockState.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    val favoriteCities: StateFlow<List<FavoriteCityEntity>> = weatherRepo.favoriteCities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    private val _alexaState = MutableStateFlow<AlexaConnectionState>(AlexaConnectionState.Disconnected)
    val alexaState: StateFlow<AlexaConnectionState> = _alexaState.asStateFlow()

    val isNightModeCurrentlyActive: StateFlow<Boolean> = combine(settings, _clockState) { cfg, clock ->
        val autoNight = cfg.autoNightMode &&
            DateTimeUtils.isHourInNightRange(clock.currentHour, cfg.nightStartHour, cfg.nightEndHour)
        when (cfg.dashboardLayout) {
            DashboardLayoutStyle.CLARA -> false
            else -> autoNight
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val useDarkTheme: StateFlow<Boolean> = combine(settings, _clockState) { cfg, clock ->
        when (cfg.dashboardLayout) {
            DashboardLayoutStyle.CLARA -> false
            DashboardLayoutStyle.ESCURA, DashboardLayoutStyle.MODERNA -> true
            DashboardLayoutStyle.MODIFICADA -> when (cfg.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.AUTO -> DateTimeUtils.isHourInNightRange(
                    clock.currentHour,
                    cfg.nightStartHour,
                    cfg.nightEndHour
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        initializeLanWebServer()
        registerNetworkMonitor()
        runOpeningSplashSequence()
        startClockAndBurnInLoop()
        initializeWeather()
        startAutoRefreshLoop()
        refreshAlexaIfConfigured()
    }

    private fun runOpeningSplashSequence() {
        viewModelScope.launch {
            delay(2300L)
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
            refreshAlexaIfConfigured()
        }
    }

    fun enterSavedPanelIfAlreadyConfigured() {
        if (settings.value.webSetupConfirmedOnce) {
            lanWebServer.markSessionConfirmed()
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
            onRefreshWeather = { refreshWeather() },
            onRefreshAlexa = { refreshAlexaIfConfigured() },
            alexaDevicesListProvider = {
                (_alexaState.value as? AlexaConnectionState.Connected)?.devices.orEmpty()
            },
            onToggleAlexaDevice = { device -> toggleSmartDevicePower(device) }
        )
        viewModelScope.launch {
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
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            runCatching { cm.unregisterNetworkCallback(cb) }
        }
    }

    fun restartLanServer() {
        viewModelScope.launch {
            val port = settings.value.lanServerPort
            lanWebServer.restart(port)
        }
    }

    fun refreshLanServerAddress() {
        lanWebServer.refreshNetworkAddress()
    }

    /**
     * Battery-optimized clock & OLED burn-in loop:
     * - When seconds are hidden (default), wakes only once per minute boundary instead of every second.
     * - When seconds are enabled, updates every 1000ms.
     */
    private fun startClockAndBurnInLoop() {
        viewModelScope.launch {
            var tick = 0L
            while (isActive) {
                val now = System.currentTimeMillis()
                val cal = Calendar.getInstance().apply { timeInMillis = now }
                val cfg = settings.value
                val (dx, dy) = if (cfg.burnInProtection && cfg.isPermanentPanelMode) {
                    val phase = (tick / 2L) * 0.65
                    (sin(phase) * 4.0).roundToInt() to (cos(phase * 0.7) * 3.0).roundToInt()
                } else {
                    0 to 0
                }
                _clockState.value = ClockUiState(
                    timeHm = DateTimeUtils.formatClockHm(now),
                    seconds = DateTimeUtils.formatClockSeconds(now),
                    fullDate = DateTimeUtils.formatFullDate(now),
                    currentHour = cal.get(Calendar.HOUR_OF_DAY),
                    burnInOffsetX = dx,
                    burnInOffsetY = dy
                )
                tick++
                if (cfg.showSecondsInClock) {
                    delay(1000L)
                } else {
                    val sec = cal.get(Calendar.SECOND)
                    val ms = cal.get(Calendar.MILLISECOND)
                    val delayUntilNextMin = ((60 - sec) * 1000L - ms).coerceIn(1000L, 60_000L)
                    delay(delayUntilNextMin)
                }
            }
        }
    }

    private fun initializeWeather() {
        viewModelScope.launch {
            weatherRepo.ensureDefaultCity()
            val cached = weatherRepo.getCachedSnapshot()
            if (cached != null) {
                _weatherState.value = WeatherUiState.Success(cached, isRefreshing = true)
            }
            refreshWeather()
        }
    }

    private fun startAutoRefreshLoop() {
        viewModelScope.launch {
            while (isActive) {
                val minutes = settings.value.refreshIntervalMinutes.coerceAtLeast(1)
                delay(minutes * 60_000L)
                if (_hasInternet.value) {
                    refreshWeather()
                    refreshAlexaIfConfigured()
                }
            }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            val existing = (_weatherState.value as? WeatherUiState.Success)?.snapshot
                ?: (_weatherState.value as? WeatherUiState.Error)?.cached
            if (existing != null) {
                _weatherState.value = WeatherUiState.Success(existing, isRefreshing = true)
            } else {
                _weatherState.value = WeatherUiState.Loading
            }
            weatherRepo.fetchForecastForSelectedCity()
                .onSuccess { snap -> _weatherState.value = WeatherUiState.Success(snap, isRefreshing = false) }
                .onFailure { err ->
                    _weatherState.value = WeatherUiState.Error(
                        message = err.localizedMessage ?: "Falha ao atualizar previsão do tempo.",
                        cached = existing
                    )
                }
        }
    }

    fun searchCities(query: String) {
        viewModelScope.launch {
            _isSearchingCity.value = true
            weatherRepo.searchCities(query)
                .onSuccess { _citySearchResults.value = it }
                .onFailure { _citySearchResults.value = emptyList() }
            _isSearchingCity.value = false
        }
    }

    fun selectSearchResult(result: GeocodingResultDto) {
        viewModelScope.launch {
            weatherRepo.addAndSelectCity(
                name = result.name,
                region = result.admin1.orEmpty(),
                country = result.country.orEmpty(),
                latitude = result.latitude,
                longitude = result.longitude
            )
            _citySearchResults.value = emptyList()
            refreshWeather()
        }
    }

    fun selectFavoriteCity(city: FavoriteCityEntity) {
        viewModelScope.launch {
            weatherRepo.selectCity(city.id)
            refreshWeather()
        }
    }

    fun deleteFavoriteCity(city: FavoriteCityEntity) {
        viewModelScope.launch {
            weatherRepo.deleteCity(city)
            refreshWeather()
        }
    }

    fun detectLocationAndSetCity() {
        viewModelScope.launch {
            _locationDetectStatus.value = "Obtendo localização..."
            weatherRepo.detectCurrentLocationCity()
                .onSuccess { city ->
                    _locationDetectStatus.value = "Cidade atualizada: ${city.name}"
                    refreshWeather()
                }
                .onFailure { err ->
                    _locationDetectStatus.value = err.localizedMessage ?: "Erro ao detectar localização."
                }
        }
    }

    fun clearLocationStatus() {
        _locationDetectStatus.value = null
    }

    // Calendar
    fun selectDate(date: SimpleDateKey) {
        _selectedDate.value = date
    }

    fun setCalendarDisplayMode(mode: CalendarDisplayMode) {
        _calendarDisplayMode.value = mode
    }

    fun saveCalendarEvent(event: CalendarEventEntity) {
        viewModelScope.launch { calendarRepo.saveEvent(event) }
    }

    fun deleteCalendarEvent(event: CalendarEventEntity) {
        viewModelScope.launch { calendarRepo.deleteEvent(event) }
    }

    fun importDeviceCalendar() {
        viewModelScope.launch {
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

    // Smarter Alexa & Amazon Account Integration
    fun refreshAlexaIfConfigured() {
        viewModelScope.launch {
            val cfg = settingsDataStore.settingsFlow.first()
            if (cfg.alexaAccessToken.isBlank()) {
                _alexaState.value = AlexaConnectionState.Disconnected
                return@launch
            }

            _alexaState.value = AlexaConnectionState.Loading

            var profile: AmazonAccountProfile? = if (cfg.amazonAccountName.isNotBlank()) {
                AmazonAccountProfile(cfg.amazonUserId, cfg.amazonAccountName, cfg.amazonAccountEmail)
            } else null

            if (profile == null) {
                val fetched = smartHomeRepo.fetchAmazonProfile(cfg.alexaAccessToken).getOrNull()
                if (fetched != null) {
                    profile = fetched
                    settingsDataStore.updateSettings {
                        it.copy(
                            amazonUserId = fetched.userId,
                            amazonAccountName = fetched.name,
                            amazonAccountEmail = fetched.email,
                            alexaUserLabel = fetched.name.ifBlank { it.alexaUserLabel }
                        )
                    }
                }
            }

            if (cfg.alexaApiBaseUrl.isBlank()) {
                _alexaState.value = AlexaConnectionState.AccountReadyNoEndpoint(profile)
                return@launch
            }

            smartHomeRepo.fetchDevices(cfg.alexaApiBaseUrl, cfg.alexaAccessToken)
                .onSuccess { devices ->
                    _alexaState.value = AlexaConnectionState.Connected(
                        devices = devices,
                        syncedAtMillis = System.currentTimeMillis(),
                        profile = profile
                    )
                }
                .onFailure { err ->
                    _alexaState.value = AlexaConnectionState.Error(
                        message = err.localizedMessage ?: "Falha ao consultar dispositivos Alexa.",
                        profile = profile
                    )
                }
        }
    }

    fun saveAlexaConfig(clientId: String, apiBaseUrl: String, accessToken: String, userLabel: String) {
        viewModelScope.launch {
            val trimmedToken = accessToken.trim()
            val profile = if (trimmedToken.isNotBlank()) {
                smartHomeRepo.fetchAmazonProfile(trimmedToken).getOrNull()
            } else null

            settingsDataStore.updateSettings {
                it.copy(
                    alexaClientId = clientId.trim(),
                    alexaApiBaseUrl = apiBaseUrl.trim(),
                    alexaAccessToken = trimmedToken,
                    amazonUserId = profile?.userId ?: it.amazonUserId,
                    amazonAccountName = profile?.name ?: it.amazonAccountName,
                    amazonAccountEmail = profile?.email ?: it.amazonAccountEmail,
                    alexaUserLabel = profile?.name?.takeIf { n -> n.isNotBlank() }
                        ?: userLabel.trim()
                )
            }
            refreshAlexaIfConfigured()
        }
    }

    fun disconnectAlexa() {
        viewModelScope.launch {
            settingsDataStore.updateSettings {
                it.copy(
                    alexaAccessToken = "",
                    alexaUserLabel = "",
                    amazonAccountName = "",
                    amazonAccountEmail = "",
                    amazonUserId = ""
                )
            }
            _alexaState.value = AlexaConnectionState.Disconnected
        }
    }

    fun handleAlexaOAuthRedirect(fragmentOrQuery: String) {
        val tokenMatch = Regex("access_token=([^&]+)").find(fragmentOrQuery)
        val token = tokenMatch?.groupValues?.getOrNull(1)?.let {
            java.net.URLDecoder.decode(it, "UTF-8")
        }
        if (!token.isNullOrBlank()) {
            viewModelScope.launch {
                val profile = smartHomeRepo.fetchAmazonProfile(token).getOrNull()
                settingsDataStore.updateSettings {
                    it.copy(
                        alexaAccessToken = token,
                        amazonUserId = profile?.userId.orEmpty(),
                        amazonAccountName = profile?.name.orEmpty(),
                        amazonAccountEmail = profile?.email.orEmpty(),
                        alexaUserLabel = profile?.name?.takeIf { n -> n.isNotBlank() }
                            ?: "Amazon LWA Conectado"
                    )
                }
                refreshAlexaIfConfigured()
            }
        }
    }

    fun buildAlexaLwaUrl(clientId: String): String = smartHomeRepo.buildLwaAuthorizationUrl(clientId)

    fun toggleSmartDevicePower(device: SmartHomeDevice) {
        viewModelScope.launch {
            val cfg = settings.value
            val currentConn = _alexaState.value as? AlexaConnectionState.Connected ?: return@launch
            smartHomeRepo.togglePower(cfg.alexaApiBaseUrl, cfg.alexaAccessToken, device, !device.isOn)
                .onSuccess { updatedDevice ->
                    val nextList = currentConn.devices.map { item ->
                        if (item.id == device.id) updatedDevice ?: item.copy(isOn = !device.isOn) else item
                    }
                    _alexaState.value = currentConn.copy(
                        devices = nextList,
                        syncedAtMillis = System.currentTimeMillis()
                    )
                }
                .onFailure { err ->
                    _alexaState.value = AlexaConnectionState.Error(
                        message = err.localizedMessage ?: "Erro ao enviar comando ao dispositivo.",
                        profile = currentConn.profile
                    )
                }
        }
    }

    fun setSmartDeviceBrightness(device: SmartHomeDevice, brightness: Int) {
        viewModelScope.launch {
            val cfg = settings.value
            val currentConn = _alexaState.value as? AlexaConnectionState.Connected ?: return@launch
            smartHomeRepo.setBrightness(cfg.alexaApiBaseUrl, cfg.alexaAccessToken, device, brightness)
                .onSuccess { updatedDevice ->
                    val nextList = currentConn.devices.map { item ->
                        if (item.id == device.id) updatedDevice ?: item.copy(brightness = brightness, isOn = brightness > 0) else item
                    }
                    _alexaState.value = currentConn.copy(
                        devices = nextList,
                        syncedAtMillis = System.currentTimeMillis()
                    )
                }
        }
    }

    // Settings & Customization
    fun updateSettings(transform: (PanelSettings) -> PanelSettings) {
        viewModelScope.launch { settingsDataStore.updateSettings(transform) }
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

    fun toggleModuleEnabled(moduleId: DashboardModuleId) {
        updateSettings { cfg ->
            val next = cfg.moduleConfigs.map {
                if (it.moduleId == moduleId) it.copy(enabled = !it.enabled) else it
            }
            cfg.copy(moduleConfigs = next)
        }
    }

    fun setModuleSize(moduleId: DashboardModuleId, size: ModuleSize) {
        updateSettings { cfg ->
            val next = cfg.moduleConfigs.map {
                if (it.moduleId == moduleId) it.copy(size = size) else it
            }
            cfg.copy(moduleConfigs = next)
        }
    }

    fun moveModule(fromIndex: Int, toIndex: Int) {
        updateSettings { cfg ->
            val list = cfg.moduleConfigs.sortedBy { it.order }.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@updateSettings cfg
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            val reindexed = list.mapIndexed { idx, mod -> mod.copy(order = idx) }
            cfg.copy(moduleConfigs = reindexed)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SmartDeckViewModel(container) as T
                }
            }
    }
}
