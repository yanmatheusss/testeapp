package com.example.data.remote.server

import android.content.Context
import android.net.wifi.WifiManager
import android.util.Base64
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.prefs.ClockStyle
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.data.local.prefs.GadgetPosition
import com.example.data.local.prefs.OrientationMode
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.local.prefs.SlideGadgetOption
import com.example.data.local.prefs.SlideScreenType
import com.example.data.local.prefs.ThemeMode
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.data.repository.CalendarRepository
import com.example.data.repository.SmartHomeRepository
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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
import java.text.SimpleDateFormat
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
    val statusText: String = "Abrindo porta e criando rede local...",
    val requestsServed: Int = 0,
    val lastSyncFromPcMs: Long? = null,
    val lastSyncMessage: String? = null,
    val webSessionConfirmed: Boolean = false,
    val requestedSlideSlot: Int? = null,
    val slideFocusNonce: Long = 0L
) {
    val webUrl: String
        get() = if (ipAddress.isNotBlank()) "http://$ipAddress:$port" else "http://127.0.0.1:$port"
}

class LanWebServer(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val weatherRepository: WeatherRepository,
    private val calendarRepository: CalendarRepository,
    private val smartHomeRepository: SmartHomeRepository
) {
    private val screenOptions = listOf(
        "dashboard" to "Painel Rotativo (Tela Cheia)",
        "lan_server" to "Tela IP & Como Fazer"
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var networkWatchJob: Job? = null

    @Volatile
    private var latestWeatherProvider: () -> WeatherSnapshot? = { null }

    @Volatile
    private var weatherRefreshCallback: () -> Unit = {}

    @Volatile
    private var alexaRefreshCallback: () -> Unit = {}

    @Volatile
    private var alexaDevicesProvider: () -> List<com.example.data.remote.alexa.SmartHomeDevice> = { emptyList() }

    @Volatile
    private var alexaToggleCallback: (com.example.data.remote.alexa.SmartHomeDevice) -> Unit = {}

    private val _state = MutableStateFlow(LanServerState())
    val state: StateFlow<LanServerState> = _state.asStateFlow()

    fun attachHooks(
        snapshotProvider: () -> WeatherSnapshot?,
        onRefreshWeather: () -> Unit,
        onRefreshAlexa: () -> Unit = {},
        alexaDevicesListProvider: () -> List<com.example.data.remote.alexa.SmartHomeDevice> = { emptyList() },
        onToggleAlexaDevice: (com.example.data.remote.alexa.SmartHomeDevice) -> Unit = {}
    ) {
        latestWeatherProvider = snapshotProvider
        weatherRefreshCallback = onRefreshWeather
        alexaRefreshCallback = onRefreshAlexa
        alexaDevicesProvider = alexaDevicesListProvider
        alexaToggleCallback = onToggleAlexaDevice
    }

    fun markSessionConfirmed() {
        _state.value = _state.value.copy(webSessionConfirmed = true)
    }

    fun start(preferredPort: Int = 8765) {
        if (acceptJob?.isActive == true && serverSocket?.isClosed == false) {
            refreshNetworkAddress()
            return
        }

        _state.value = _state.value.copy(
            phase = LanServerPhase.STARTING,
            port = preferredPort,
            statusText = "Abrindo porta $preferredPort e hospedando página Web LAN..."
        )

        acceptJob?.cancel()
        networkWatchJob?.cancel()

        acceptJob = scope.launch {
            delay(450L)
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
                    statusText = "Não foi possível abrir porta de servidor local ($preferredPort..${preferredPort + 10})."
                )
                return@launch
            }

            serverSocket = boundSocket
            updateStateWithDetectedIp(chosenPort)

            while (isActive && !boundSocket.isClosed) {
                try {
                    val client = boundSocket.accept()
                    launch { handleClient(client) }
                } catch (_: Exception) {
                    if (!isActive || boundSocket.isClosed) break
                }
            }
        }

        // Low-frequency fallback check (20s) to conserve battery; ConnectivityManager drives instant updates
        networkWatchJob = scope.launch {
            while (isActive) {
                delay(20_000L)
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
                statusText = "Servidor LAN pronto · Abra http://$ip:$port no PC"
            )
        } else {
            prev.copy(
                phase = LanServerPhase.NO_WIFI,
                ipAddress = "",
                port = port,
                statusText = "Porta $port aberta · Conecte no Wi-Fi para ver o IP da rede local"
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

                request.method == "GET" && path == "/api/state" -> {
                    val json = buildStateJson().toString()
                    sendResponse(output, 200, "application/json; charset=utf-8", json.toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/confirm" -> {
                    settingsDataStore.updateSettings { it.copy(webSetupConfirmedOnce = true) }
                    _state.value = _state.value.copy(webSessionConfirmed = true)
                    recordSync("Acesso confirmado pelo navegador do PC")
                    val resp = JSONObject()
                        .put("ok", true)
                        .put("confirmed", true)
                        .put("message", "Conexão confirmada! Painel liberado no celular.")
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/apply" -> {
                    val resultJson = applySettingsFromWeb(request.body)
                    sendResponse(output, 200, "application/json; charset=utf-8", resultJson.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/screen" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val screen = body?.optString("screen").orEmpty()
                    val match = screenOptions.find { it.first == screen }
                    if (match != null) {
                        settingsDataStore.updateSettings {
                            it.copy(activeScreenRoute = match.first, webSetupConfirmedOnce = true)
                        }
                        _state.value = _state.value.copy(webSessionConfirmed = true)
                        recordSync("Tela alterada pelo PC: ${match.second}")
                        val resp = JSONObject()
                            .put("ok", true)
                            .put("activeScreen", match.first)
                            .put("message", "Tela alterada no celular: ${match.second}")
                        sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                    } else {
                        sendResponse(output, 404, "application/json; charset=utf-8", """{"ok":false,"error":"Tela inválida"}""".toByteArray(Charsets.UTF_8))
                    }
                }

                request.method == "POST" && path == "/api/media/upload" -> {
                    val resp = handleMediaUpload(request.body)
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "GET" && path.startsWith("/media/") -> {
                    val name = path.removePrefix("/media/").replace("..", "").replace("/", "")
                    val file = File(File(context.filesDir, "slide_media"), name)
                    if (file.exists() && file.isFile) {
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
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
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
                        recordSync("Cidade alterada pelo PC: ${body.optString("name")}")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/weather/select" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val cityId = body?.optLong("id", -1L) ?: -1L
                    if (cityId > 0) {
                        weatherRepository.selectCity(cityId)
                        weatherRefreshCallback()
                        recordSync("Cidade favorita ativada pelo PC")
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
                        recordSync("Cidade removida pela Web")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/slide/focus" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val slot = body?.optInt("slot", 1)?.coerceIn(1, PanelSettings.MAX_SLIDES) ?: 1
                    settingsDataStore.updateSettings { it.copy(activeScreenRoute = "dashboard", webSetupConfirmedOnce = true) }
                    _state.value = _state.value.copy(
                        webSessionConfirmed = true,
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
                            recordSync("Evento adicionado pelo PC: $title")
                        }
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/calendar/delete" -> {
                    val id = runCatching { JSONObject(request.body).optLong("id", -1L) }.getOrDefault(-1L)
                    val list = calendarRepository.allEvents.first()
                    list.find { it.id == id }?.let { ev ->
                        calendarRepository.deleteEvent(ev)
                        recordSync("Evento removido pelo PC")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/alexa" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val resp = JSONObject().put("ok", true)
                    if (body != null) {
                        val newToken = body.optString("alexaAccessToken", "").trim()
                        val profile = if (newToken.isNotBlank()) {
                            smartHomeRepository.fetchAmazonProfile(newToken).getOrNull()
                        } else null

                        settingsDataStore.updateSettings { current ->
                            val newUrl = body.optString("alexaApiBaseUrl", current.alexaApiBaseUrl).trim()
                            val newClientId = body.optString("alexaClientId", current.alexaClientId).trim()
                            val activeToken = if (newToken.isNotBlank()) newToken else current.alexaAccessToken
                            current.copy(
                                alexaApiBaseUrl = newUrl,
                                alexaClientId = newClientId,
                                alexaAccessToken = activeToken,
                                amazonAccountName = profile?.name?.takeIf { it.isNotBlank() } ?: current.amazonAccountName,
                                amazonAccountEmail = profile?.email?.takeIf { it.isNotBlank() } ?: current.amazonAccountEmail,
                                amazonUserId = profile?.userId?.takeIf { it.isNotBlank() } ?: current.amazonUserId,
                                alexaUserLabel = profile?.name?.takeIf { it.isNotBlank() }
                                    ?: if (activeToken.isNotBlank()) "Conta Amazon Vinculada" else current.alexaUserLabel
                            )
                        }
                        if (profile != null) {
                            resp.put("amazonName", profile.name)
                            resp.put("amazonEmail", profile.email)
                        }
                        alexaRefreshCallback()
                        recordSync("Conta Amazon / Alexa configurada pelo PC")
                    }
                    sendResponse(output, 200, "application/json; charset=utf-8", resp.toString().toByteArray(Charsets.UTF_8))
                }

                request.method == "POST" && path == "/api/alexa/toggle" -> {
                    val body = runCatching { JSONObject(request.body) }.getOrNull()
                    val devId = body?.optString("id").orEmpty()
                    val dev = alexaDevicesProvider().find { it.id == devId }
                    if (dev != null) {
                        alexaToggleCallback(dev)
                        recordSync("Comando Alexa enviado: ${dev.name}")
                        sendResponse(output, 200, "application/json; charset=utf-8", """{"ok":true}""".toByteArray(Charsets.UTF_8))
                    } else {
                        sendResponse(output, 404, "application/json; charset=utf-8", """{"ok":false,"error":"Dispositivo não encontrado"}""".toByteArray(Charsets.UTF_8))
                    }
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
            settingsDataStore.updateSettings { current ->
                val nextSlides = current.slideConfigs.map { s ->
                    if (s.slot == slot) s.copy(mediaUrl = savedPath) else s
                }
                current.copy(slideConfigs = nextSlides)
            }
            recordSync("Foto/GIF enviada pelo PC para Tela $slot")
            JSONObject()
                .put("ok", true)
                .put("mediaUrl", savedPath)
                .put("message", "Mídia salva no celular para Tela $slot!")
        } catch (e: Exception) {
            JSONObject().put("ok", false).put("error", e.localizedMessage ?: "Falha no envio da mídia")
        }
    }

    private suspend fun buildStateJson(): JSONObject {
        val settings = settingsDataStore.settingsFlow.first()
        val cities = weatherRepository.favoriteCities.first()
        val events = calendarRepository.allEvents.first()
        val weather = latestWeatherProvider() ?: weatherRepository.getCachedSnapshot()

        val root = JSONObject()
        root.put("appVersion", "Beta 0.0.02")
        root.put("releaseNote", "App passa para a versão Beta 0.0.02 · Configuração exclusiva pela Web e transição suave entre telas")
        root.put("serverUrl", _state.value.webUrl)
        root.put("webSessionConfirmed", _state.value.webSessionConfirmed)
        root.put("activeScreen", settings.activeScreenRoute)

        val alexaArr = JSONArray()
        alexaDevicesProvider().forEach { d ->
            alexaArr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("name", d.name)
                    .put("room", d.room)
                    .put("isOn", d.isOn)
                    .put("isOnline", d.isOnline)
                    .put("supportsPowerControl", d.supportsPowerControl)
            )
        }
        root.put("alexaDevices", alexaArr)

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
                .put("timeHm", DateTimeUtils.formatClockHm())
                .put("seconds", DateTimeUtils.formatClockSeconds())
                .put("fullDate", DateTimeUtils.formatFullDate())
        )

        if (weather != null) {
            val timeFmt = SimpleDateFormat("HH:mm:ss", Locale("pt", "BR"))
            root.put(
                "weather",
                JSONObject()
                    .put("cityName", weather.cityName)
                    .put("currentTempC", weather.currentTempC)
                    .put("feelsLikeC", weather.feelsLikeC)
                    .put("humidityPercent", weather.humidityPercent)
                    .put("windSpeedKmh", weather.windSpeedKmh)
                    .put("condition", WeatherMapper.describeWmoCode(weather.weatherCode))
                    .put("updatedAtLabel", timeFmt.format(Date(weather.updatedAtMillis)))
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
            )
        }

        root.put(
            "settings",
            JSONObject()
                .put("activeScreenRoute", settings.activeScreenRoute)
                .put("dashboardLayout", settings.dashboardLayout.id)
                .put("themeMode", settings.themeMode.id)
                .put("accentPaletteId", settings.accentPaletteId)
                .put("orientationMode", settings.orientationMode.id)
                .put("brightnessLevel", settings.brightnessLevel.toDouble())
                .put("refreshIntervalMinutes", settings.refreshIntervalMinutes)
                .put("showSecondsInClock", settings.showSecondsInClock)
                .put("keepScreenOn", settings.keepScreenOn)
                .put("hideSystemBars", settings.hideSystemBars)
                .put("autoNightMode", settings.autoNightMode)
                .put("burnInProtection", settings.burnInProtection)
                .put("slideshowAutoRotate", settings.slideshowAutoRotate)
                .put("alexaApiBaseUrl", settings.alexaApiBaseUrl)
                .put("alexaClientId", settings.alexaClientId)
                .put("hasAlexaToken", settings.alexaAccessToken.isNotBlank())
                .put("amazonAccountName", settings.amazonAccountName)
                .put("amazonAccountEmail", settings.amazonAccountEmail)
                .put("slideConfigs", slidesArr)
        )

        root.put(
            "layoutOptions",
            JSONArray().apply {
                DashboardLayoutStyle.entries.forEach {
                    put(JSONObject().put("id", it.id).put("label", it.label))
                }
            }
        )
        root.put(
            "slideScreenTypes",
            JSONArray().apply {
                SlideScreenType.entries.forEach {
                    put(JSONObject().put("id", it.id).put("label", it.label))
                }
            }
        )
        root.put(
            "clockStyles",
            JSONArray().apply {
                ClockStyle.entries.forEach {
                    put(JSONObject().put("id", it.id).put("label", it.label))
                }
            }
        )
        root.put(
            "gadgetPositions",
            JSONArray().apply {
                GadgetPosition.entries.forEach {
                    put(JSONObject().put("id", it.id).put("label", it.label))
                }
            }
        )
        root.put(
            "gadgetOptions",
            JSONArray().apply {
                SlideGadgetOption.entries.forEach {
                    put(JSONObject().put("id", it.id).put("label", it.label))
                }
            }
        )
        root.put(
            "orientationOptions",
            JSONArray().apply {
                OrientationMode.entries.forEach {
                    put(JSONObject().put("id", it.id).put("label", it.label))
                }
            }
        )

        root.put(
            "cities",
            JSONArray().apply {
                cities.forEach { c ->
                    put(
                        JSONObject()
                            .put("id", c.id)
                            .put("name", c.name)
                            .put("isSelected", c.isSelected)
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
                    val gArr = obj.optJSONArray("gadgetIds")
                    val gadgets = mutableListOf<String>()
                    if (gArr != null) {
                        for (g in 0 until minOf(gArr.length(), PanelSettings.MAX_GADGETS_PER_SLIDE)) {
                            val id = gArr.optString(g)
                            if (SlideGadgetOption.entries.any { it.id == id } && id !in gadgets) {
                                gadgets.add(id)
                            }
                        }
                    }
                    parsedSlides.add(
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
            }

            settingsDataStore.updateSettings { current ->
                val layout = DashboardLayoutStyle.entries.find { it.id == json.optString("dashboardLayout") }
                    ?: current.dashboardLayout
                val orientation = OrientationMode.entries.find { it.id == json.optString("orientationMode") }
                    ?: current.orientationMode
                val reqScreen = json.optString("activeScreen", current.activeScreenRoute)
                val nextScreen = if (screenOptions.any { it.first == reqScreen }) reqScreen else current.activeScreenRoute
                val derivedTheme = if (layout == DashboardLayoutStyle.CLARA) ThemeMode.LIGHT else ThemeMode.DARK

                current.copy(
                    activeScreenRoute = nextScreen,
                    dashboardLayout = layout,
                    themeMode = derivedTheme,
                    accentPaletteId = json.optString("accentPaletteId", current.accentPaletteId),
                    orientationMode = orientation,
                    brightnessLevel = json.optDouble("brightnessLevel", current.brightnessLevel.toDouble()).toFloat(),
                    refreshIntervalMinutes = json.optInt("refreshIntervalMinutes", current.refreshIntervalMinutes).coerceIn(1, 60),
                    showSecondsInClock = json.optBoolean("showSecondsInClock", current.showSecondsInClock),
                    keepScreenOn = json.optBoolean("keepScreenOn", current.keepScreenOn),
                    hideSystemBars = json.optBoolean("hideSystemBars", current.hideSystemBars),
                    autoNightMode = json.optBoolean("autoNightMode", current.autoNightMode),
                    burnInProtection = json.optBoolean("burnInProtection", current.burnInProtection),
                    slideshowAutoRotate = json.optBoolean("slideshowAutoRotate", current.slideshowAutoRotate),
                    webSetupConfirmedOnce = true,
                    slideConfigs = if (parsedSlides.isNotEmpty()) parsedSlides else current.slideConfigs
                )
            }

            _state.value = _state.value.copy(webSessionConfirmed = true)
            val timeLabel = SimpleDateFormat("HH:mm:ss", Locale("pt", "BR")).format(Date())
            recordSync("Configurações salvas no celular às $timeLabel")
            JSONObject()
                .put("ok", true)
                .put("message", "Dados enviados e salvos no celular às $timeLabel!")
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

        // Allow up to 10 MB for Photo/GIF base64 upload from PC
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
