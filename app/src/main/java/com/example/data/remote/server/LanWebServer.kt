package com.example.data.remote.server

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Base64
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.core.WallpaperPaletteAnalyzer
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.prefs.BackupCityRecord
import com.example.data.local.prefs.ClockStyle
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.data.local.prefs.GadgetPosition
import com.example.data.local.prefs.ImageFitMode
import com.example.data.local.prefs.OrientationMode
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SatelliteMapStyle
import com.example.data.local.prefs.SettingsBackupCodec
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.local.prefs.SlideGadgetOption
import com.example.data.local.prefs.SlideScreenType
import com.example.data.local.prefs.SlideTransitionStyle
import com.example.data.local.prefs.TextAnimStyle
import com.example.data.local.prefs.ThemeMode
import com.example.data.remote.weather.SatelliteSnapshot
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.data.repository.CalendarRepository
import com.example.data.repository.NewsRepository
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class LanServerPhase {
    STARTING,
    RUNNING,
    NO_WIFI,
    ERROR
}

data class LanServerState(
    val phase: LanServerPhase = LanServerPhase.STARTING,
    val ipAddress: String = "",
    val port: Int = 8765,
    val statusText: String = "Carregando página web e montando IP...",
    val requestsServed: Int = 0,
    val lastSyncFromPcMs: Long? = null,
    val lastSyncMessage: String? = null,
    val webSessionConfirmed: Boolean = true,
    val requestedSlideSlot: Int? = null,
    val slideFocusNonce: Long = 0L,
    val remotePublicUrl: String = "",
    val remoteRelayUrl: String = "",
    val remoteClientUrl: String = "",
    val remoteAccessToken: String = "",
    val remoteStatusText: String = "",
    val remoteConnected: Boolean = false,
    val remotePinProtected: Boolean = false
) {
    val webUrl: String
        get() = if (ipAddress.isNotBlank()) "http://$ipAddress:$port" else "http://127.0.0.1:$port"
}

class LanWebServer(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val weatherRepository: WeatherRepository,
    private val calendarRepository: CalendarRepository,
    private val newsRepository: NewsRepository,
    private val remoteHostingManager: RemoteHostingManager? = null
) {
    private val screenOptions = listOf(
        "dashboard" to "Painel Rotativo (Tela Cheia)",
        "lan_server" to "Tela IP & Guia"
    )

    private val exceptionHandler = CoroutineExceptionHandler { _, _ ->
        // Never allow socket/request exceptions to terminate app process
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var networkWatchJob: Job? = null
    private var remoteSyncJob: Job? = null
    private var remoteStateCollectJob: Job? = null

    @Volatile
    private var latestWeatherProvider: () -> WeatherSnapshot? = { null }

    @Volatile
    private var latestSatelliteProvider: () -> SatelliteSnapshot? = { null }

    @Volatile
    private var weatherRefreshCallback: () -> Unit = {}

    @Volatile
    private var satelliteRefreshCallback: () -> Unit = {}

    @Volatile
    private var newsRefreshCallback: () -> Unit = {}

    @Volatile
    private var sleepStateProvider: () -> Boolean = { false }

    private val _state = MutableStateFlow(LanServerState())
    val state: StateFlow<LanServerState> = _state.asStateFlow()

    fun attachHooks(
        snapshotProvider: () -> WeatherSnapshot?,
        satelliteSnapshotProvider: () -> SatelliteSnapshot? = { null },
        onRefreshWeather: () -> Unit,
        onRefreshSatellite: () -> Unit = {},
        onRefreshNews: () -> Unit = {},
        sleepStateProvider: () -> Boolean = { false }
    ) {
        latestWeatherProvider = snapshotProvider
        latestSatelliteProvider = satelliteSnapshotProvider
        weatherRefreshCallback = onRefreshWeather
        satelliteRefreshCallback = onRefreshSatellite
        newsRefreshCallback = onRefreshNews
        this.sleepStateProvider = sleepStateProvider
    }

    fun start(preferredPort: Int = 8765) {
        if (acceptJob?.isActive == true && serverSocket?.isClosed == false) {
            refreshNetworkAddress()
            return
        }

        _state.value = _state.value.copy(
            phase = LanServerPhase.STARTING,
            port = preferredPort,
            statusText = "Carregando página web e abrindo porta $preferredPort..."
        )

        acceptJob?.cancel()
        networkWatchJob?.cancel()

        acceptJob = scope.launch(exceptionHandler) {
            delay(350L)
            var boundSocket: ServerSocket? = null
            var chosenPort = preferredPort
            for (candidate in preferredPort..(preferredPort + 10)) {
                try {
                    boundSocket = ServerSocket(candidate, 50, InetAddress.getByName("0.0.0.0"))
                    chosenPort = candidate
                    break
                } catch (_: Exception) {
                    // Port busy, try next
                }
            }

            if (boundSocket == null) {
                _state.value = _state.value.copy(
                    phase = LanServerPhase.ERROR,
                    port = preferredPort,
                    statusText = "Não foi possível abrir porta local ($preferredPort..${preferredPort + 10})."
                )
                return@launch
            }

            serverSocket = boundSocket
            updateStateWithDetectedIp(chosenPort)

            while (isActive && !boundSocket.isClosed) {
                try {
                    val client = boundSocket.accept()
                    launch(exceptionHandler) {
                        runCatching { handleClient(client) }
                    }
                } catch (_: Exception) {
                    if (!isActive || boundSocket.isClosed) break
                }
            }
        }

        remoteSyncJob?.cancel()
        remoteStateCollectJob?.cancel()

        val remoteMgr = remoteHostingManager
        if (remoteMgr != null) {
            remoteStateCollectJob = scope.launch(exceptionHandler) {
                remoteMgr.state.collectLatest { rState ->
                    val current = _state.value
                    _state.value = current.copy(
                        remotePublicUrl = rState.publicUrl,
                        remoteRelayUrl = rState.relayUrl,
                        remoteClientUrl = if (rState.enabled) "${current.webUrl}/remote-client.html" else "",
                        remoteStatusText = if (rState.enabled) rState.statusText else "",
                        remoteConnected = rState.connected
                    )
                }
            }
            remoteSyncJob = scope.launch(exceptionHandler) {
                settingsDataStore.settingsFlow
                    .map { cfg ->
                        listOf(
                            cfg.remoteHostingTestEnabled,
                            cfg.remoteRelayTopic,
                            cfg.remoteAccessToken,
                            cfg.remoteUpnpEnabled,
                            cfg.remotePinCode,
                            cfg.lanServerPort
                        )
                    }
                    .distinctUntilChanged()
                    .collectLatest {
                        val cfg = settingsDataStore.settingsFlow.first()
                        val boundPort = serverSocket?.localPort ?: cfg.lanServerPort
                        _state.value = _state.value.copy(
                            remoteAccessToken = cfg.remoteAccessToken,
                            remotePinProtected = cfg.remotePinCode.isNotBlank()
                        )
                        remoteMgr.syncConfig(
                            enabled = cfg.remoteHostingTestEnabled,
                            topic = cfg.remoteRelayTopic,
                            token = cfg.remoteAccessToken,
                            pinCode = cfg.remotePinCode,
                            upnpEnabled = cfg.remoteUpnpEnabled,
                            lanPort = boundPort,
                            onRemoteCommand = { action, payload ->
                                handleRemoteCommand(action, payload)
                            }
                        )
                    }
            }
        }

        networkWatchJob = scope.launch(exceptionHandler) {
            while (isActive) {
                delay(60_000L)
                val sock = serverSocket
                if (sock != null && !sock.isClosed) {
                    updateStateWithDetectedIp(sock.localPort)
                }
            }
        }
    }

    fun restart(preferredPort: Int = 8765) {
        stop()
        start(preferredPort)
    }

    fun stop() {
        acceptJob?.cancel()
        networkWatchJob?.cancel()
        remoteSyncJob?.cancel()
        remoteStateCollectJob?.cancel()
        remoteHostingManager?.stop()
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    fun refreshNetworkAddress() {
        val port = serverSocket?.localPort ?: _state.value.port
        if (serverSocket != null && serverSocket?.isClosed == false) {
            updateStateWithDetectedIp(port)
        }
    }

    private fun updateStateWithDetectedIp(port: Int) {
        val ip = detectLocalLanIpv4()
        val prev = _state.value
        _state.value = if (!ip.isNullOrBlank()) {
            prev.copy(
                phase = LanServerPhase.RUNNING,
                ipAddress = ip,
                port = port,
                statusText = "Online · http://$ip:$port"
            )
        } else {
            prev.copy(
                phase = LanServerPhase.NO_WIFI,
                ipAddress = "",
                port = port,
                statusText = "Porta $port pronta · Conecte no Wi-Fi para ver o IP"
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun detectLocalLanIpv4(): String? {
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            val prioritized = interfaces.sortedByDescending { iface ->
                val n = iface.name.lowercase(Locale.ROOT)
                when {
                    n.startsWith("wlan") || n.startsWith("wifi") -> 3
                    n.startsWith("eth") || n.startsWith("en") -> 2
                    else -> 1
                }
            }
            for (iface in prioritized) {
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && addr.isSiteLocalAddress && !addr.isLoopbackAddress) {
                        val host = addr.hostAddress
                        if (!host.isNullOrBlank()) return host
                    }
                }
            }
        }

        return runCatching {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val ipInt = wm?.connectionInfo?.ipAddress ?: 0
            if (ipInt != 0) {
                "${ipInt and 0xff}.${ipInt shr 8 and 0xff}.${ipInt shr 16 and 0xff}.${ipInt shr 24 and 0xff}"
            } else null
        }.getOrNull()
    }

    private suspend fun handleClient(socket: Socket) {
        socket.use { sock ->
            sock.soTimeout = 15_000
            val input = BufferedInputStream(sock.getInputStream())
            val output = sock.getOutputStream()

            val request = readHttpRequest(input) ?: return
            if (request.method == "OPTIONS") {
                sendResponse(output, 204, "text/plain; charset=utf-8", ByteArray(0))
                return
            }

            _state.value = _state.value.copy(requestsServed = _state.value.requestsServed + 1)

            val path = request.path.substringBefore("?")
            val query = request.path.substringAfter("?", "")

            when {
                request.method == "GET" && (path == "/" || path == "/index.html") -> {
                    val html = LanWebPageHtml.buildHtml().toByteArray(Charsets.UTF_8)
                    sendResponse(output, 200, "text/html; charset=utf-8", html)
                }

                request.method == "GET" && path == "/remote-client.html" -> {
                    val html = LanWebPageHtml.buildRemoteClientHtml().toByteArray(Charsets.UTF_8)
                    sendResponse(output, 200, "text/html; charset=utf-8", html)
                }

                request.method == "GET" && path == "/api/state" -> {
                    val json = buildStateJson().toString()
                    sendResponse(output, 200, "application/json; charset=utf-8", json.toByteArray(Charsets.UTF_8))
                }

                request.method == "GET" && path == "/api/remote/status" -> {
                    val cfg = settingsDataStore.settingsFlow.first()
                    val rState = remoteHostingManager?.state?.value ?: RemoteHostingState()
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("enabled", cfg.remoteHostingTestEnabled)
                        .put("connected", rState.connected)
                        .put("upnpMapped", rState.upnpMapped)
                        .put("publicUrl", rState.publicUrl)
                        .put("relayUrl", rState.relayUrl)
                        .put("clientUrl", "${_state.value.webUrl}/remote-client.html")
                        .put("topic", cfg.remoteRelayTopic)
                        .put("token", cfg.remoteAccessToken)
                        .put("statusText", rState.statusText)
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/remote/regenerate" -> {
                    val nextTopic = "smartdeck-${randomHex(8)}"
                    val nextToken = randomHex(16)
                    settingsDataStore.updateSettings { current ->
                        current.copy(
                            remoteRelayTopic = nextTopic,
                            remoteAccessToken = nextToken
                        )
                    }
                    recordSync("Novo token remoto gerado pela Web")
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("topic", nextTopic)
                        .put("token", nextToken)
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "GET" && path == "/api/backup" -> {
                    val cfg = settingsDataStore.settingsFlow.first()
                    val cities = weatherRepository.favoriteCities.first().map {
                        BackupCityRecord(
                            name = it.name,
                            region = it.region,
                            country = it.country,
                            latitude = it.latitude,
                            longitude = it.longitude,
                            isSelected = it.isSelected
                        )
                    }
                    val backupJson = SettingsBackupCodec.encodeBackupJson(cfg, cities)
                    sendResponse(output, 200, "application/json; charset=utf-8", backupJson.toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/restore" -> {
                    val current = settingsDataStore.settingsFlow.first()
                    val payload = SettingsBackupCodec.parseBackupPayload(request.body, current)
                    if (payload == null) {
                        sendResponse(
                            output,
                            200,
                            "application/json; charset=utf-8",
                            """{"ok":false,"error":"Arquivo de backup JSON inválido ou corrompido."}""".toByteArray(Charsets.UTF_8)
                        )
                    } else {
                        settingsDataStore.updateSettings { prev ->
                            payload.settings.copy(activeScreenRoute = prev.activeScreenRoute)
                        }
                        if (payload.cities.isNotEmpty()) {
                            weatherRepository.replaceCitiesFromBackup(payload.cities)
                        }
                        weatherRefreshCallback()
                        satelliteRefreshCallback()
                        newsRefreshCallback()
                        recordSync("Backup JSON restaurado pela Web")
                        publishRemoteStateIfActive()
                        sendResponse(
                            output,
                            200,
                            "application/json; charset=utf-8",
                            """{"ok":true,"message":"Backup restaurado com sucesso no aparelho!"}""".toByteArray(Charsets.UTF_8)
                        )
                    }
                }

                request.method == "POST" && path == "/api/apply" -> {
                    val resultJson = applySettingsFromWeb(request.body)
                    publishRemoteStateIfActive()
                    sendResponse(output, 200, "application/json; charset=utf-8", resultJson.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/sleep/toggle" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    var nextState = false
                    settingsDataStore.updateSettings { current ->
                        nextState = if (body != null && body.has("active")) {
                            body.optBoolean("active")
                        } else {
                            !current.sleepModeManualActive
                        }
                        current.copy(sleepModeManualActive = nextState)
                    }
                    recordSync(if (nextState) "Modo Dormir ativado pela Web" else "Modo Dormir manual desativado")
                    publishRemoteStateIfActive()
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("sleepModeManualActive", nextState)
                        .put("message", if (nextState) "Modo Dormir ativado! Tela escurecida." else "Modo Dormir manual desligado.")
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/touch-lock/toggle" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    var nextLock = false
                    settingsDataStore.updateSettings { current ->
                        nextLock = if (body != null && body.has("enabled")) {
                            body.optBoolean("enabled")
                        } else {
                            !current.touchLockEnabled
                        }
                        current.copy(touchLockEnabled = nextLock)
                    }
                    recordSync(if (nextLock) "Cadeado da barra ativado pela Web" else "Cadeado da barra desbloqueado pela Web")
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("touchLockEnabled", nextLock)
                        .put("message", if (nextLock) "Toques bloqueados! Dê 5 toques na tela para abrir a barra." else "Barra desbloqueada!")
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/media/upload" -> {
                    val resp = handleMediaUpload(request.body)
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/media/remove" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val slot = body?.optInt("slot", 2)?.coerceIn(1, PanelSettings.MAX_SLIDES) ?: 2
                    val mediaUrl = body?.optString("mediaUrl").orEmpty()
                    var updatedList: List<String> = emptyList()
                    var stillReferenced = false
                    settingsDataStore.updateSettings { current ->
                        val nextSlides = current.slideConfigs.map { s ->
                            if (s.slot == slot) {
                                updatedList = s.mediaUrls.filterNot { it == mediaUrl }
                                s.copy(mediaUrls = updatedList)
                            } else s
                        }
                        stillReferenced = nextSlides.any { mediaUrl in it.mediaUrls }
                        current.copy(slideConfigs = nextSlides)
                    }
                    if (!stillReferenced && mediaUrl.isNotBlank()) {
                        val mediaDir = File(context.filesDir, "slide_media")
                        val target = File(mediaUrl)
                        if (target.parentFile?.canonicalPath == mediaDir.canonicalPath && target.exists()) {
                            runCatching { target.delete() }
                        }
                    }
                    recordSync("Imagem removida da Tela $slot")
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("mediaUrls", JSONArray(updatedList))
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/wallpaper/upload" -> {
                    val resp = handleWallpaperUpload(request.body)
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/wallpaper/clear" -> {
                    val wpDir = File(context.filesDir, "wallpapers").canonicalFile
                    val oldPath = settingsDataStore.settingsFlow.first().wallpaperPhotoPath
                    settingsDataStore.updateSettings { current ->
                        current.copy(
                            wallpaperPhotoPath = "",
                            wallpaperDominantHex = "#38BDF8",
                            wallpaperIsLight = false
                        )
                    }
                    if (oldPath.isNotBlank()) {
                        val target = File(oldPath).canonicalFile
                        if (target.path.startsWith(wpDir.path + File.separator) && target.exists()) {
                            runCatching { target.delete() }
                        }
                    }
                    recordSync("Foto de fundo removida pela Web")
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "GET" && path.startsWith("/wallpaper/") -> {
                    val rawName = path.removePrefix("/wallpaper/")
                    val wpDir = File(context.filesDir, "wallpapers").canonicalFile
                    val file = File(wpDir, rawName).canonicalFile
                    val contained = file.path.startsWith(wpDir.path + File.separator)
                    if (contained && file.exists() && file.isFile) {
                        val contentType = when (file.extension.lowercase(Locale.ROOT)) {
                            "png" -> "image/png"
                            "webp" -> "image/webp"
                            else -> "image/jpeg"
                        }
                        sendResponse(output, 200, contentType, file.readBytes())
                    } else {
                        sendResponse(output, 404, "text/plain; charset=utf-8", ByteArray(0))
                    }
                }

                request.method == "GET" && path.startsWith("/media/") -> {
                    val rawName = path.removePrefix("/media/")
                    val mediaDir = File(context.filesDir, "slide_media").canonicalFile
                    val file = File(mediaDir, rawName).canonicalFile
                    val contained = file.path.startsWith(mediaDir.path + File.separator)
                    if (contained && file.exists() && file.isFile) {
                        val contentType = when (file.extension.lowercase(Locale.ROOT)) {
                            "gif" -> "image/gif"
                            "png" -> "image/png"
                            "webp" -> "image/webp"
                            else -> "image/jpeg"
                        }
                        sendResponse(output, 200, contentType, file.readBytes())
                    } else {
                        sendResponse(output, 404, "text/plain; charset=utf-8", ByteArray(0))
                    }
                }

                request.method == "POST" && path == "/api/weather/refresh" -> {
                    weatherRefreshCallback()
                    satelliteRefreshCallback()
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/satellite/refresh" -> {
                    satelliteRefreshCallback()
                    recordSync("Satélite Infravermelho atualizado")
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true,"message":"Atualizando satélite infravermelho..."}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/news/refresh" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    if (body != null && body.has("regionQuery")) {
                        val q = body.optString("regionQuery").trim()
                        settingsDataStore.updateSettings { it.copy(newsRegionQuery = q) }
                    }
                    newsRefreshCallback()
                    recordSync("Notícias locais atualizadas pelo navegador")
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true,"message":"Buscando as 5 notícias mais recentes..."}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "GET" && path == "/api/weather/search" -> {
                    val q = parseQueryParam(query, "q")
                    val results = weatherRepository.searchCities(q).getOrDefault(emptyList())
                    val arr = JSONArray()
                    results.forEach { r ->
                        arr.put(
                            JSONObject()
                                .put("name", r.name)
                                .put("admin1", r.admin1.orEmpty())
                                .put("country", r.country.orEmpty())
                                .put("latitude", r.latitude)
                                .put("longitude", r.longitude)
                        )
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", arr.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/weather/city" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    if (body != null) {
                        weatherRepository.addAndSelectCity(
                            name = body.optString("name", "Cidade"),
                            region = body.optString("admin1", ""),
                            country = body.optString("country", ""),
                            latitude = body.optDouble("latitude", -23.5505),
                            longitude = body.optDouble("longitude", -46.6333)
                        )
                        weatherRefreshCallback()
                        satelliteRefreshCallback()
                        newsRefreshCallback()
                        recordSync("Cidade alterada pelo navegador: ${body.optString("name")}")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/weather/coords" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val lat = body?.optDouble("latitude", Double.NaN) ?: Double.NaN
                    val lon = body?.optDouble("longitude", Double.NaN) ?: Double.NaN
                    if (!lat.isNaN() && !lon.isNaN()) {
                        val label = body?.optString("name", "").orEmpty()
                        weatherRepository.setCustomCoordinateLocation(label, lat, lon)
                        weatherRefreshCallback()
                        satelliteRefreshCallback()
                        recordSync("Coordenadas exatas definidas ($lat, $lon)")
                        sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true,"message":"Localização exata aplicada ao clima e satélite!"}""".toByteArray(Charsets.UTF_8))
                    } else {
                        sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":false,"error":"Coordenadas inválidas"}""".toByteArray(Charsets.UTF_8))
                    }
                }

                request.method == "POST" && path == "/api/weather/select" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val cityId = body?.optLong("id", -1L) ?: -1L
                    if (cityId > 0) {
                        weatherRepository.selectCity(cityId)
                        weatherRefreshCallback()
                        satelliteRefreshCallback()
                        newsRefreshCallback()
                        recordSync("Cidade favorita ativada pela Web")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/weather/delete" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val cityId = body?.optLong("id", -1L) ?: -1L
                    val list = weatherRepository.favoriteCities.first()
                    list.find { it.id == cityId }?.let { city ->
                        weatherRepository.deleteCity(city)
                        weatherRefreshCallback()
                        satelliteRefreshCallback()
                        recordSync("Cidade removida pela Web")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/slide/focus" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val slot = body?.optInt("slot", 1)?.coerceIn(1, PanelSettings.MAX_SLIDES) ?: 1
                    settingsDataStore.updateSettings { current ->
                        val ensuredSlides = current.slideConfigs.map { s ->
                            if (s.slot == slot && !s.enabled) s.copy(enabled = true) else s
                        }
                        current.copy(activeScreenRoute = "dashboard", slideConfigs = ensuredSlides)
                    }
                    _state.value = _state.value.copy(
                        requestedSlideSlot = slot,
                        slideFocusNonce = System.currentTimeMillis()
                    )
                    recordSync("Exibindo Tela $slot no celular")
                    sendResponse(output, 200, "application/json; charset=utf-8", JSONObject().put("ok", true).put("slot", slot).toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/calendar" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    if (body != null) {
                        val title = body.optString("title").trim()
                        if (title.isNotBlank()) {
                            val dateStr = body.optString("date").trim()
                            val start = body.optString("startTime", "09:00").ifBlank { "09:00" }
                            val dateMillis = parseIsoDateToDayStart(dateStr)
                            calendarRepository.saveEvent(
                                CalendarEventEntity(
                                    title = title,
                                    description = body.optString("description").trim(),
                                    dateMillis = dateMillis,
                                    startTime = start,
                                    endTime = body.optString("endTime", start).ifBlank { start },
                                    reminderMinutesBefore = body.optInt("reminderMinutesBefore", 10),
                                    colorHex = 0xFF38BDF8L
                                )
                            )
                            recordSync("Evento adicionado pela Web: $title")
                        }
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/calendar/delete" -> {
                    val id = runCatching { JSONObject(request.body).optLong("id", -1L) }.getOrDefault(-1L)
                    val list = calendarRepository.allEvents.first()
                    list.find { it.id == id }?.let { ev ->
                        calendarRepository.deleteEvent(ev)
                        recordSync("Evento removido pela Web")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                else -> {
                    sendResponse(
                        output,
                        404,
                        "application/json; charset=utf-8",
                        """{"ok":false,"error":"Rota não encontrada"}""".toByteArray(Charsets.UTF_8)
                    )
                }
            }
        }
    }

    private suspend fun handleMediaUpload(rawBody: String): JSONObject {
        return try {
            val json = JSONObject(rawBody)
            val fileName = json.optString("fileName", "midia.jpg").lowercase(Locale.ROOT)
            val base64Data = json.optString("dataBase64", "").substringAfter("base64,")
            val slot = json.optInt("slot", 2).coerceIn(1, PanelSettings.MAX_SLIDES)
            if (base64Data.isBlank()) {
                return JSONObject().put("ok", false).put("error", "Arquivo vazio")
            }
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            if (bytes.size > 6 * 1024 * 1024) {
                return JSONObject().put("ok", false).put("error", "Arquivo acima de 6 MB")
            }
            val ext = when {
                fileName.endsWith(".gif") -> "gif"
                fileName.endsWith(".png") -> "png"
                fileName.endsWith(".webp") -> "webp"
                else -> "jpg"
            }
            val dir = File(context.filesDir, "slide_media").apply { mkdirs() }
            val outFile = File(dir, "slide_${slot}_${System.currentTimeMillis()}.$ext")
            outFile.writeBytes(bytes)

            val savedPath = outFile.absolutePath
            var updatedUrls: List<String> = emptyList()
            settingsDataStore.updateSettings { current ->
                val nextSlides = current.slideConfigs.map { s ->
                    if (s.slot == slot) {
                        updatedUrls = (s.mediaUrls + savedPath).distinct().take(12)
                        s.copy(mediaUrls = updatedUrls)
                    } else s
                }
                current.copy(slideConfigs = nextSlides)
            }
            recordSync("Foto/GIF adicionada na Tela $slot")
            JSONObject()
                .put("ok", true)
                .put("mediaUrl", savedPath)
                .put("mediaUrls", JSONArray(updatedUrls))
                .put("message", "Mídia adicionada à Tela $slot (${updatedUrls.size} no total)!")
        } catch (e: Exception) {
            JSONObject().put("ok", false).put("error", e.localizedMessage ?: "Falha no envio da mídia")
        }
    }

    private suspend fun buildStateJson(): JSONObject {
        val settings = settingsDataStore.settingsFlow.first()
        val cities = weatherRepository.favoriteCities.first()
        val events = calendarRepository.allEvents.first()
        val news = newsRepository.getTop5Once()
        val weather = latestWeatherProvider() ?: weatherRepository.getCachedSnapshot()
        val satellite = latestSatelliteProvider()

        val nowMs = System.currentTimeMillis()
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val nowHour24 = nowCal.get(Calendar.HOUR_OF_DAY)
        val use24h = settings.use24HourFormat

        val root = JSONObject()
        root.put("appVersion", "Beta 1.5.1")
        root.put("serverUrl", _state.value.webUrl)
        root.put("activeScreen", settings.activeScreenRoute)
        root.put("sleepModeActiveNow", sleepStateProvider())
        root.put("windyStatus", weatherRepository.lastWindyStatusMessage ?: "")
        val rState = remoteHostingManager?.state?.value ?: RemoteHostingState()
        root.put(
            "remote",
            JSONObject()
                .put("enabled", settings.remoteHostingTestEnabled)
                .put("connected", rState.connected)
                .put("upnpMapped", rState.upnpMapped)
                .put("publicUrl", rState.publicUrl)
                .put("relayUrl", rState.relayUrl)
                .put("clientUrl", "${_state.value.webUrl}/remote-client.html")
                .put("statusText", rState.statusText)
                .put("pinProtected", settings.remotePinCode.isNotBlank())
                .put("lockedUntilMs", rState.pinLockedUntilMs)
        )

        root.put(
            "screenOptions",
            JSONArray().apply {
                screenOptions.forEach { (id, label) ->
                    put(JSONObject().put("id", id).put("label", label))
                }
            }
        )

        root.put(
            "clock",
            JSONObject()
                .put("timeHm", DateTimeUtils.formatClockHm(nowMs, use24h))
                .put("seconds", DateTimeUtils.formatClockSeconds(nowMs))
                .put("periodLabel", if (use24h) "" else DateTimeUtils.formatPeriodPtBr(nowHour24))
                .put("fullDate", DateTimeUtils.formatFullDate(nowMs))
        )

        if (weather != null) {
            val primaryAlert = weather.alerts.firstOrNull { it.isCivilDefense || it.severity != com.example.data.remote.weather.AlertSeverity.INFO }
            root.put(
                "weather",
                JSONObject()
                    .put("cityName", weather.cityName)
                    .put("latitude", weather.latitude)
                    .put("longitude", weather.longitude)
                    .put("currentTempC", weather.currentTempC)
                    .put("feelsLikeC", weather.feelsLikeC)
                    .put("humidityPercent", weather.humidityPercent)
                    .put("windSpeedKmh", weather.windSpeedKmh)
                    .put("weatherCode", weather.weatherCode)
                    .put("isDay", weather.isDay)
                    .put("condition", WeatherMapper.describeDetailedStatus(weather))
                    .put("dataSourceLabel", weather.dataSourceLabel)
                    .put("alertCount", weather.alerts.size)
                    .put("civilDefenseAlertTitle", primaryAlert?.title.orEmpty())
                    .put("civilDefenseStartedLabel", primaryAlert?.startedLabel.orEmpty())
                    .put("updatedAtLabel", DateTimeUtils.formatClockWithPeriod(weather.updatedAtMillis, use24h, showSeconds = true))
            )
        }

        if (satellite != null) {
            root.put(
                "satellite",
                JSONObject()
                    .put("cityName", satellite.cityName)
                    .put("latitude", satellite.latitude)
                    .put("longitude", satellite.longitude)
                    .put("frameCount", satellite.frames.size)
                    .put("zoom", satellite.zoom)
                    .put("overlay", satellite.overlay)
                    .put("productId", satellite.productId)
                    .put("windyModel", satellite.windyModel)
                    .put("windyApiConnected", satellite.windyApiConnected)
                    .put("currentCloudCoverPercent", satellite.currentCloudCoverPercent ?: JSONObject.NULL)
                    .put("updatedAtLabel", DateTimeUtils.formatClockWithPeriod(satellite.fetchedAtMillis, use24h, showSeconds = true))
            )
        }

        val slidesArr = JSONArray()
        settings.slideConfigs.sortedBy { it.slot }.forEach { s ->
            slidesArr.put(
                JSONObject()
                    .put("slot", s.slot)
                    .put("enabled", s.enabled)
                    .put("screenType", s.screenType.id)
                    .put("durationSeconds", s.durationSeconds)
                    .put("clockStyle", s.clockStyle.id)
                    .put("gadgetIds", JSONArray(s.gadgetIds))
                    .put("gadgetPosition", s.gadgetPosition.id)
                    .put("mediaUrl", s.mediaUrl)
                    .put("mediaUrls", JSONArray(s.mediaUrls))
                    .put("imageFitMode", s.imageFitMode.id)
                    .put("weatherAnimated", s.weatherAnimated)
                    .put("transitionStyle", s.transitionStyle.id)
                    .put("reminderText", s.reminderText)
                    .put("reminderAnimStyle", s.reminderAnimStyle.id)
                    .put("hideCardBackdrop", s.hideCardBackdrop)
            )
        }

        root.put(
            "settings",
            JSONObject()
                .put("activeScreenRoute", settings.activeScreenRoute)
                .put("dashboardLayout", settings.dashboardLayout.id)
                .put("themeMode", settings.themeMode.id)
                .put("accentPaletteId", settings.accentPaletteId)
                .put("dynamicBgColors", JSONArray(settings.dynamicBgColors))
                .put("dynamicBgSpeed", settings.dynamicBgSpeed)
                .put("orientationMode", settings.orientationMode.id)
                .put("brightnessLevel", settings.brightnessLevel.toDouble())
                .put("refreshIntervalMinutes", settings.refreshIntervalMinutes)
                .put("showSecondsInClock", settings.showSecondsInClock)
                .put("keepScreenOn", settings.keepScreenOn)
                .put("hideSystemBars", settings.hideSystemBars)
                .put("hideAllCardBackdrops", settings.hideAllCardBackdrops)
                .put("autoNightMode", settings.autoNightMode)
                .put("nightStartTime", settings.nightStartTime)
                .put("nightEndTime", settings.nightEndTime)
                .put("use24HourFormat", settings.use24HourFormat)
                .put("slideshowAutoRotate", settings.slideshowAutoRotate)
                .put("touchLockEnabled", settings.touchLockEnabled)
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
                .put(
                    "wallpaperUrl",
                    settings.wallpaperPhotoPath.takeIf { it.isNotBlank() }
                        ?.let { "/wallpaper/${File(it).name}" }
                        .orEmpty()
                )
                .put("wallpaperDominantHex", settings.wallpaperDominantHex)
                .put("wallpaperIsLight", settings.wallpaperIsLight)
                .put("remoteHostingTestEnabled", settings.remoteHostingTestEnabled)
                .put("remoteRelayTopic", settings.remoteRelayTopic)
                .put("remoteAccessToken", settings.remoteAccessToken)
                .put("remoteUpnpEnabled", settings.remoteUpnpEnabled)
                .put("remotePinCode", settings.remotePinCode)
                .put("burnInProtection", settings.burnInProtection)
                .put("alertSoundsEnabled", settings.alertSoundsEnabled)
                .put("civilDefenseSoundEnabled", settings.civilDefenseSoundEnabled)
                .put("calendarSoundEnabled", settings.calendarSoundEnabled)
                .put("batterySaverEnabled", settings.batterySaverEnabled)
                .put("batterySaverThresholdPercent", settings.batterySaverThresholdPercent)
                .put("profilesEnabled", settings.profilesEnabled)
                .put("timeProfiles", JSONArray(SettingsBackupCodec.encodeProfilesJson(settings.timeProfiles)))
                .put("slideConfigs", slidesArr)
        )

        root.put("layoutOptions", JSONArray().apply { DashboardLayoutStyle.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label).put("subtitle", it.subtitle)) } })
        root.put("slideScreenTypes", JSONArray().apply { SlideScreenType.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("clockStyles", JSONArray().apply { ClockStyle.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("transitionStyles", JSONArray().apply { SlideTransitionStyle.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("imageFitModes", JSONArray().apply { ImageFitMode.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("textAnimStyles", JSONArray().apply { TextAnimStyle.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("gadgetPositions", JSONArray().apply { GadgetPosition.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("gadgetOptions", JSONArray().apply { SlideGadgetOption.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label).put("civilDefenseOnly", it.civilDefenseOnly)) } })
        root.put("satelliteMapStyles", JSONArray().apply { SatelliteMapStyle.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })
        root.put("orientationOptions", JSONArray().apply { OrientationMode.entries.forEach { put(JSONObject().put("id", it.id).put("label", it.label)) } })

        root.put(
            "cities",
            JSONArray().apply {
                cities.forEach { c ->
                    put(
                        JSONObject()
                            .put("id", c.id)
                            .put("name", c.name)
                            .put("latitude", c.latitude)
                            .put("longitude", c.longitude)
                            .put("isSelected", c.isSelected)
                    )
                }
            }
        )

        root.put(
            "newsArticles",
            JSONArray().apply {
                news.forEach { art ->
                    put(
                        JSONObject()
                            .put("id", art.id)
                            .put("title", art.title)
                            .put("description", art.description)
                            .put("imageUrl", art.imageUrl)
                            .put("source", art.source)
                            .put("pubDate", art.pubDate)
                    )
                }
            }
        )

        root.put(
            "events",
            JSONArray().apply {
                events.take(20).forEach { ev ->
                    put(
                        JSONObject()
                            .put("id", ev.id)
                            .put("title", ev.title)
                            .put("dateLabel", DateTimeUtils.formatShortDate(ev.dateMillis))
                            .put("startTime", ev.startTime)
                            .put("displayTime", DateTimeUtils.formatHmString(ev.startTime, use24h, includePeriod = true))
                    )
                }
            }
        )

        return root
    }

    private suspend fun applySettingsFromWeb(rawBody: String): JSONObject {
        return try {
            val json = JSONObject(rawBody)
            val parsedSlides = mutableListOf<PanelSlideConfig>()
            val slidesArr = json.optJSONArray("slideConfigs")
            if (slidesArr != null) {
                for (i in 0 until minOf(slidesArr.length(), PanelSettings.MAX_SLIDES)) {
                    val obj = slidesArr.optJSONObject(i) ?: continue
                    val screenType = SlideScreenType.entries.find { it.id == obj.optString("screenType") }
                        ?: SlideScreenType.CLOCK_WEATHER
                    val gArr = obj.optJSONArray("gadgetIds")
                    val gadgets = mutableListOf<String>()
                    if (gArr != null) {
                        for (g in 0 until minOf(gArr.length(), PanelSettings.MAX_GADGETS_PER_SLIDE)) {
                            val id = gArr.optString(g)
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
                            val url = mArr.optString(m).trim()
                            if (url.isNotBlank() && url !in mediaList) mediaList.add(url)
                        }
                    }
                    val singleMedia = obj.optString("mediaUrl", "").trim()
                    if (singleMedia.isNotBlank() && singleMedia !in mediaList) {
                        mediaList.add(0, singleMedia)
                    }

                    parsedSlides.add(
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
            }

            val parsedDynColors = mutableListOf<String>()
            val cArr = json.optJSONArray("dynamicBgColors")
            if (cArr != null) {
                for (c in 0 until cArr.length()) {
                    val col = cArr.optString(c).trim()
                    if (col.isNotBlank()) parsedDynColors.add(col)
                }
            }

            var newsRegionChanged = false
            var windyChanged = false
            var satelliteChanged = false
            var savedUse24h = true
            settingsDataStore.updateSettings { current ->
                val layout = DashboardLayoutStyle.entries.find { it.id == json.optString("dashboardLayout") }
                    ?: current.dashboardLayout
                val orientation = OrientationMode.entries.find { it.id == json.optString("orientationMode") }
                    ?: current.orientationMode
                val reqScreen = json.optString("activeScreen", current.activeScreenRoute)
                val nextScreen = if (screenOptions.any { it.first == reqScreen }) reqScreen else current.activeScreenRoute
                val derivedTheme = if (layout == DashboardLayoutStyle.CLARA) ThemeMode.LIGHT else ThemeMode.DARK
                val nextRegion = json.optString("newsRegionQuery", current.newsRegionQuery).trim()
                newsRegionChanged = !nextRegion.equals(current.newsRegionQuery.trim(), ignoreCase = true)
                savedUse24h = json.optBoolean("use24HourFormat", current.use24HourFormat)

                val nextWindyKey = json.optString("windyApiKey", current.windyApiKey).trim()
                val nextWindyModel = json.optString("windyModel", current.windyModel).trim().ifBlank { "gfs" }
                windyChanged = nextWindyKey != current.windyApiKey || nextWindyModel != current.windyModel

                val nextSatRadar = json.optBoolean("satelliteShowRadarOverlay", current.satelliteShowRadarOverlay)
                val nextSatZoom = json.optInt("satelliteZoomLevel", current.satelliteZoomLevel).coerceIn(4, 13)
                val rawSatStyle = json.optString("satelliteMapStyle", current.satelliteMapStyle)
                val nextSatStyle = com.example.data.remote.weather.SatelliteTileMath.normalizeOverlay(rawSatStyle)
                satelliteChanged = nextSatZoom != current.satelliteZoomLevel ||
                    nextSatStyle != current.satelliteMapStyle ||
                    windyChanged

                val nextSleepEnabled = json.optBoolean("sleepScheduleEnabled", current.sleepScheduleEnabled)
                val nextSleepStart = json.optString("sleepStartTime", current.sleepStartTime)
                val nextSleepEnd = json.optString("sleepEndTime", current.sleepEndTime)
                val nextSleepManual = json.optBoolean("sleepModeManualActive", current.sleepModeManualActive)
                // Always keep user's Auto Ambient Lighting preference intact; paused automatically while sleep is active
                val nextAmbientLighting = json.optBoolean("autoAmbientLightingTest", current.autoAmbientLightingTest)

                val nextRemoteEnabled = json.optBoolean("remoteHostingTestEnabled", current.remoteHostingTestEnabled)
                val nextRemoteUpnp = json.optBoolean("remoteUpnpEnabled", current.remoteUpnpEnabled)
                val nextRemoteTopic = if (nextRemoteEnabled && current.remoteRelayTopic.isBlank()) {
                    "smartdeck-${randomHex(8)}"
                } else {
                    current.remoteRelayTopic
                }
                val nextRemoteToken = if (nextRemoteEnabled && current.remoteAccessToken.isBlank()) {
                    randomHex(16)
                } else {
                    current.remoteAccessToken
                }
                val nextRemotePin = if (json.has("remotePinCode")) {
                    SettingsBackupCodec.sanitizePin(json.optString("remotePinCode"))
                } else {
                    current.remotePinCode
                }
                val parsedProfiles = json.optJSONArray("timeProfiles")?.let {
                    SettingsBackupCodec.decodeProfilesJson(it.toString())
                } ?: current.timeProfiles

                current.copy(
                    activeScreenRoute = nextScreen,
                    dashboardLayout = layout,
                    themeMode = derivedTheme,
                    accentPaletteId = json.optString("accentPaletteId", current.accentPaletteId),
                    dynamicBgColors = if (parsedDynColors.size >= 2) parsedDynColors else current.dynamicBgColors,
                    dynamicBgSpeed = json.optString("dynamicBgSpeed", current.dynamicBgSpeed),
                    orientationMode = orientation,
                    brightnessLevel = json.optDouble("brightnessLevel", current.brightnessLevel.toDouble()).toFloat(),
                    refreshIntervalMinutes = json.optInt("refreshIntervalMinutes", current.refreshIntervalMinutes).coerceIn(1, 60),
                    showSecondsInClock = json.optBoolean("showSecondsInClock", current.showSecondsInClock),
                    keepScreenOn = json.optBoolean("keepScreenOn", current.keepScreenOn),
                    hideSystemBars = json.optBoolean("hideSystemBars", current.hideSystemBars),
                    hideAllCardBackdrops = json.optBoolean("hideAllCardBackdrops", current.hideAllCardBackdrops),
                    autoNightMode = json.optBoolean("autoNightMode", nextSleepEnabled),
                    nightStartTime = json.optString("nightStartTime", nextSleepStart),
                    nightEndTime = json.optString("nightEndTime", nextSleepEnd),
                    use24HourFormat = savedUse24h,
                    burnInProtection = json.optBoolean("burnInProtection", current.burnInProtection),
                    slideshowAutoRotate = json.optBoolean("slideshowAutoRotate", current.slideshowAutoRotate),
                    touchLockEnabled = json.optBoolean("touchLockEnabled", current.touchLockEnabled),
                    sleepModeManualActive = nextSleepManual,
                    sleepScheduleEnabled = nextSleepEnabled,
                    sleepStartTime = nextSleepStart,
                    sleepEndTime = nextSleepEnd,
                    sleepBrightness = json.optDouble("sleepBrightness", current.sleepBrightness.toDouble()).toFloat().coerceIn(0.01f, 0.35f),
                    newsRegionQuery = nextRegion,
                    windyApiKey = nextWindyKey,
                    windyModel = nextWindyModel,
                    satelliteShowRadarOverlay = nextSatRadar,
                    satelliteZoomLevel = nextSatZoom,
                    satelliteMapStyle = nextSatStyle,
                    autoAmbientLightingTest = nextAmbientLighting,
                    remoteHostingTestEnabled = nextRemoteEnabled,
                    remoteRelayTopic = nextRemoteTopic,
                    remoteAccessToken = nextRemoteToken,
                    remoteUpnpEnabled = nextRemoteUpnp,
                    remotePinCode = nextRemotePin,
                    alertSoundsEnabled = json.optBoolean("alertSoundsEnabled", current.alertSoundsEnabled),
                    civilDefenseSoundEnabled = json.optBoolean("civilDefenseSoundEnabled", current.civilDefenseSoundEnabled),
                    calendarSoundEnabled = json.optBoolean("calendarSoundEnabled", current.calendarSoundEnabled),
                    batterySaverEnabled = json.optBoolean("batterySaverEnabled", current.batterySaverEnabled),
                    batterySaverThresholdPercent = json.optInt("batterySaverThresholdPercent", current.batterySaverThresholdPercent).coerceIn(5, 50),
                    profilesEnabled = json.optBoolean("profilesEnabled", current.profilesEnabled),
                    timeProfiles = parsedProfiles,
                    slideConfigs = if (parsedSlides.isNotEmpty()) parsedSlides else current.slideConfigs
                )
            }

            if (newsRegionChanged) {
                newsRefreshCallback()
            }
            if (windyChanged) {
                weatherRefreshCallback()
            }
            if (satelliteChanged) {
                satelliteRefreshCallback()
            }

            val timeLabel = DateTimeUtils.formatClockWithPeriod(System.currentTimeMillis(), savedUse24h, showSeconds = true)
            recordSync("Configurações salvas no celular às $timeLabel")
            JSONObject()
                .put("ok", true)
                .put("message", "Dados salvos no celular às $timeLabel!")
        } catch (e: Exception) {
            JSONObject()
                .put("ok", false)
                .put("error", e.localizedMessage ?: "JSON inválido")
        }
    }

    private fun parseIsoDateToDayStart(isoDate: String): Long {
        return runCatching {
            if (isoDate.length >= 10) {
                val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate)
                if (parsed != null) {
                    return@runCatching SimpleDateKey.fromMillis(parsed.time).toEpochDayStartMillis()
                }
            }
            SimpleDateKey.today().toEpochDayStartMillis()
        }.getOrDefault(SimpleDateKey.today().toEpochDayStartMillis())
    }

    private suspend fun handleWallpaperUpload(rawBody: String): JSONObject {
        return try {
            val json = JSONObject(rawBody)
            val fileName = json.optString("fileName", "wallpaper.jpg").lowercase(Locale.ROOT)
            val base64Data = json.optString("dataBase64", "").substringAfter("base64,")
            if (base64Data.isBlank()) {
                return JSONObject().put("ok", false).put("error", "Arquivo vazio")
            }
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            if (bytes.size > 6 * 1024 * 1024) {
                return JSONObject().put("ok", false).put("error", "Imagem acima de 6 MB")
            }
            val ext = when {
                fileName.endsWith(".png") -> "png"
                fileName.endsWith(".webp") -> "webp"
                else -> "jpg"
            }
            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            dir.listFiles()?.forEach { old -> runCatching { old.delete() } }

            val outFile = File(dir, "wallpaper_${System.currentTimeMillis()}.$ext")
            outFile.writeBytes(bytes)

            val palette = WallpaperPaletteAnalyzer.analyzeFile(outFile)
            val savedPath = outFile.absolutePath
            settingsDataStore.updateSettings { current ->
                current.copy(
                    wallpaperPhotoPath = savedPath,
                    wallpaperDominantHex = palette.dominantHex,
                    wallpaperIsLight = palette.isLight
                )
            }
            recordSync("Foto de fundo Vidro iPhone aplicada")
            JSONObject()
                .put("ok", true)
                .put("wallpaperPhotoPath", savedPath)
                .put("wallpaperUrl", "/wallpaper/${outFile.name}")
                .put("wallpaperDominantHex", palette.dominantHex)
                .put("wallpaperIsLight", palette.isLight)
                .put("message", "Foto aplicada e cores adaptadas (${palette.dominantHex})!")
        } catch (e: Exception) {
            JSONObject().put("ok", false).put("error", e.localizedMessage ?: "Falha no envio da foto")
        }
    }

    private fun handleRemoteCommand(action: String, payload: JSONObject): JSONObject {
        return runBlocking {
            when (action) {
                "get_state" -> buildStateJson().put("ok", true)
                "sleep_toggle" -> {
                    var next = false
                    settingsDataStore.updateSettings { current ->
                        next = if (payload.has("active")) payload.optBoolean("active") else !current.sleepModeManualActive
                        current.copy(sleepModeManualActive = next)
                    }
                    recordSync(if (next) "Modo Dormir ativado remotamente" else "Modo Dormir desativado remotamente")
                    publishRemoteStateIfActive()
                    JSONObject().put("ok", true).put("sleepModeManualActive", next)
                }
                "touch_lock_toggle" -> {
                    var next = false
                    settingsDataStore.updateSettings { current ->
                        next = if (payload.has("enabled")) payload.optBoolean("enabled") else !current.touchLockEnabled
                        current.copy(touchLockEnabled = next)
                    }
                    recordSync(if (next) "Cadeado ativado remotamente" else "Cadeado desbloqueado remotamente")
                    publishRemoteStateIfActive()
                    JSONObject().put("ok", true).put("touchLockEnabled", next)
                }
                "slide_focus" -> {
                    val slot = payload.optInt("slot", 1).coerceIn(1, PanelSettings.MAX_SLIDES)
                    settingsDataStore.updateSettings { current ->
                        val ensured = current.slideConfigs.map { s ->
                            if (s.slot == slot && !s.enabled) s.copy(enabled = true) else s
                        }
                        current.copy(activeScreenRoute = "dashboard", slideConfigs = ensured)
                    }
                    _state.value = _state.value.copy(requestedSlideSlot = slot, slideFocusNonce = System.currentTimeMillis())
                    recordSync("Tela $slot focada remotamente")
                    publishRemoteStateIfActive()
                    JSONObject().put("ok", true).put("slot", slot)
                }
                "refresh_weather" -> {
                    weatherRefreshCallback()
                    satelliteRefreshCallback()
                    JSONObject().put("ok", true)
                }
                "refresh_news" -> {
                    newsRefreshCallback()
                    JSONObject().put("ok", true)
                }
                "apply" -> {
                    val res = applySettingsFromWeb(payload.toString())
                    publishRemoteStateIfActive()
                    res
                }
                else -> JSONObject().put("ok", false).put("error", "Ação desconhecida")
            }
        }
    }

    private fun publishRemoteStateIfActive() {
        val mgr = remoteHostingManager ?: return
        if (!mgr.state.value.enabled) return
        scope.launch(exceptionHandler) {
            runCatching { mgr.publishState(buildStateJson().toString()) }
        }
    }

    private fun randomHex(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun recordSync(msg: String) {
        _state.value = _state.value.copy(
            lastSyncFromPcMs = System.currentTimeMillis(),
            lastSyncMessage = msg
        )
    }

    private data class HttpRequest(
        val method: String,
        val path: String,
        val headers: Map<String, String>,
        val body: String
    )

    private fun readHttpRequest(input: BufferedInputStream): HttpRequest? {
        val headerBytes = ByteArrayOutputStream()
        var state = 0
        while (true) {
            val b = input.read()
            if (b == -1) return null
            headerBytes.write(b)
            if (headerBytes.size() > 65_536) return null
            when {
                state == 0 && b == '\r'.code -> state = 1
                state == 1 && b == '\n'.code -> state = 2
                state == 2 && b == '\r'.code -> state = 3
                state == 3 && b == '\n'.code -> break
                else -> state = 0
            }
        }

        val headerText = headerBytes.toString(Charsets.UTF_8.name())
        val lines = headerText.split("\r\n").filter { it.isNotEmpty() }
        if (lines.isEmpty()) return null

        val requestLineParts = lines.first().split(" ")
        if (requestLineParts.size < 2) return null
        val method = requestLineParts[0].uppercase(Locale.ROOT)
        val path = requestLineParts[1]

        val headers = mutableMapOf<String, String>()
        for (i in 1 until lines.size) {
            val idx = lines[i].indexOf(":")
            if (idx > 0) {
                headers[lines[i].substring(0, idx).trim().lowercase(Locale.ROOT)] =
                    lines[i].substring(idx + 1).trim()
            }
        }

        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 10 * 1024 * 1024) ?: 0
        val bodyStr = if (contentLength > 0) {
            val buf = ByteArray(contentLength)
            var totalRead = 0
            while (totalRead < contentLength) {
                val read = input.read(buf, totalRead, contentLength - totalRead)
                if (read == -1) break
                totalRead += read
            }
            String(buf, 0, totalRead, Charsets.UTF_8)
        } else ""

        return HttpRequest(method, path, headers, bodyStr)
    }

    private fun sendResponse(output: OutputStream, statusCode: Int, contentType: String, body: ByteArray) {
        val statusText = when (statusCode) {
            200 -> "OK"
            204 -> "No Content"
            404 -> "Not Found"
            else -> "Error"
        }
        val headers = buildString {
            append("HTTP/1.1 $statusCode $statusText\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${body.size}\r\n")
            append("Access-Control-Allow-Origin: *\r\n")
            append("Access-Control-Allow-Methods: GET, POST, OPTIONS\r\n")
            append("Access-Control-Allow-Headers: Content-Type\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n\r\n")
        }
        output.write(headers.toByteArray(Charsets.UTF_8))
        if (body.isNotEmpty()) {
            output.write(body)
        }
        output.flush()
    }

    private fun parseQueryParam(query: String, key: String): String {
        if (query.isBlank()) return ""
        return query.split("&").firstNotNullOfOrNull { pair ->
            val idx = pair.indexOf("=")
            if (idx > 0 && pair.substring(0, idx) == key) {
                runCatching { URLDecoder.decode(pair.substring(idx + 1), "UTF-8") }.getOrNull()
            } else null
        }.orEmpty()
    }
}
