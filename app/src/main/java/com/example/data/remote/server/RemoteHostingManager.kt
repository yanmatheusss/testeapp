package com.example.data.remote.server

import android.content.Context
import android.net.wifi.WifiManager
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class RemoteHostingState(
    val enabled: Boolean = false,
    val relayTopic: String = "",
    val relayUrl: String = "",
    val publicIp: String = "",
    val publicUrl: String = "",
    val connected: Boolean = false,
    val upnpMapped: Boolean = false,
    val statusText: String = "Desativado",
    val pinProtected: Boolean = false,
    val pinLockedUntilMs: Long = 0L
)

data class PinVerifyResult(
    val allowed: Boolean,
    val locked: Boolean = false,
    val remainingSeconds: Int = 0,
    val attemptsLeft: Int = RemotePinGuard.MAX_ATTEMPTS
)

class RemotePinGuard(
    private val maxAttempts: Int = MAX_ATTEMPTS,
    private val lockoutDurationMs: Long = LOCKOUT_DURATION_MS
) {
    private var failedAttempts = 0
    @Volatile
    var lockedUntilMs: Long = 0L
        private set

    @Synchronized
    fun verify(expectedPin: String, providedPin: String, nowMs: Long = System.currentTimeMillis()): PinVerifyResult {
        val cleanExpected = expectedPin.trim()
        if (cleanExpected.isEmpty()) {
            failedAttempts = 0
            lockedUntilMs = 0L
            return PinVerifyResult(allowed = true)
        }
        if (nowMs < lockedUntilMs) {
            val remSec = (((lockedUntilMs - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
            return PinVerifyResult(allowed = false, locked = true, remainingSeconds = remSec, attemptsLeft = 0)
        }
        val match = MessageDigest.isEqual(
            providedPin.trim().toByteArray(StandardCharsets.UTF_8),
            cleanExpected.toByteArray(StandardCharsets.UTF_8)
        )
        if (match) {
            failedAttempts = 0
            lockedUntilMs = 0L
            return PinVerifyResult(allowed = true)
        }
        failedAttempts += 1
        return if (failedAttempts >= maxAttempts) {
            lockedUntilMs = nowMs + lockoutDurationMs
            failedAttempts = 0
            val remSec = (lockoutDurationMs / 1000L).toInt()
            PinVerifyResult(allowed = false, locked = true, remainingSeconds = remSec, attemptsLeft = 0)
        } else {
            PinVerifyResult(
                allowed = false,
                locked = false,
                attemptsLeft = (maxAttempts - failedAttempts).coerceAtLeast(0)
            )
        }
    }

    @Synchronized
    fun reset() {
        failedAttempts = 0
        lockedUntilMs = 0L
    }

    companion object {
        const val MAX_ATTEMPTS = 5
        const val LOCKOUT_DURATION_MS = 5 * 60_000L
    }
}

/**
 * Modo Teste de Hospedagem Remota:
 * - Mantém LAN local como prioridade máxima.
 * - Opcionalmente tenta abrir porta via UPnP IGD (SSDP + SOAP) e consulta IP público real (api.ipify.org).
 * - Mantém canal HTTPS/SSE em tempo real via ntfy.sh protegido por token (comparação constant-time),
 *   sem jamais inventar conexões ou status falsos.
 */
class RemoteHostingManager(
    private val context: Context,
    private val httpClient: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(RemoteHostingState())
    val state: StateFlow<RemoteHostingState> = _state.asStateFlow()

    private val sseClient: OkHttpClient = httpClient.newBuilder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .connectTimeout(12, TimeUnit.SECONDS)
        .build()

    private var workerJob: Job? = null
    private var activeCall: Call? = null
    private var lastConfigKey: String = ""

    @Volatile
    private var currentTopic: String = ""
    @Volatile
    private var currentToken: String = ""
    @Volatile
    private var currentPin: String = ""
    private val pinGuard = RemotePinGuard()

    fun syncConfig(
        enabled: Boolean,
        topic: String,
        token: String,
        upnpEnabled: Boolean,
        lanPort: Int,
        pinCode: String = "",
        onRemoteCommand: (action: String, payload: JSONObject) -> JSONObject,
    ) {
        val safeTopic = topic.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
        val safeToken = token.trim()
        val safePin = pinCode.filter { it.isDigit() }.take(8)
        val configKey = "$enabled|$safeTopic|$safeToken|$upnpEnabled|$lanPort|$safePin"
        if (configKey == lastConfigKey && (workerJob?.isActive == true || !enabled)) {
            return
        }
        lastConfigKey = configKey
        currentTopic = safeTopic
        currentToken = safeToken
        if (currentPin != safePin) {
            currentPin = safePin
            pinGuard.reset()
        }

        if (!enabled || safeTopic.isBlank() || safeToken.isBlank()) {
            stopInternal()
            _state.value = RemoteHostingState(
                enabled = enabled,
                relayTopic = safeTopic,
                statusText = if (enabled) "Configure o tópico e token remoto" else "Desativado",
                pinProtected = safePin.isNotBlank()
            )
            return
        }

        stopInternal()
        val relayUrl = "https://ntfy.sh/$safeTopic"
        _state.value = RemoteHostingState(
            enabled = true,
            relayTopic = safeTopic,
            relayUrl = relayUrl,
            statusText = "Conectando túnel remoto (Modo Teste)...",
            pinProtected = safePin.isNotBlank(),
            pinLockedUntilMs = pinGuard.lockedUntilMs
        )

        workerJob = scope.launch {
            var publicIp = ""
            var publicUrl = ""
            var upnpMapped = false

            val localIp = resolveLanIpv4()
            publicIp = fetchPublicIpv4()
            if (upnpEnabled && localIp != null) {
                upnpMapped = tryUpnpPortMapping(localIp = localIp, port = lanPort)
                if (upnpMapped && publicIp.isNotBlank()) {
                    publicUrl = "http://$publicIp:$lanPort"
                }
            }

            _state.value = _state.value.copy(
                publicIp = publicIp,
                publicUrl = publicUrl,
                upnpMapped = upnpMapped,
                statusText = if (upnpMapped && publicUrl.isNotBlank()) {
                    "UPnP ativo ($publicUrl) · Conectando relay..."
                } else {
                    "Conectando relay HTTPS..."
                },
            )

            while (isActive) {
                val sseUrl = "$relayUrl/sse"
                val request = Request.Builder()
                    .url(sseUrl)
                    .header("Accept", "text/event-stream")
                    .build()

                val call = sseClient.newCall(request)
                activeCall = call
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            _state.value = _state.value.copy(
                                connected = false,
                                statusText = "Relay HTTP ${response.code} — tentando novamente",
                            )
                        } else {
                            _state.value = _state.value.copy(
                                connected = true,
                                statusText = buildReadyStatus(upnpMapped, publicUrl, relayUrl),
                            )
                            val body = response.body
                            if (body != null) {
                                val reader = BufferedReader(
                                    InputStreamReader(body.byteStream(), StandardCharsets.UTF_8),
                                )
                                var line: String?
                                while (isActive) {
                                    line = reader.readLine() ?: break
                                    if (!line.startsWith("data:")) continue
                                    val dataPayload = line.removePrefix("data:").trim()
                                    if (dataPayload.isBlank()) continue
                                    handleSseEvent(
                                        rawEvent = dataPayload,
                                        safeTopic = safeTopic,
                                        expectedToken = safeToken,
                                        onRemoteCommand = onRemoteCommand,
                                    )
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    if (isActive) {
                        _state.value = _state.value.copy(
                            connected = false,
                            statusText = "Relay desconectado — reconectando...",
                        )
                    }
                } finally {
                    activeCall = null
                }
                if (isActive) {
                    delay(4_000L)
                }
            }
        }
    }

    fun publishState(stateJson: String) {
        val topic = currentTopic
        if (topic.isBlank() || !_state.value.enabled) return
        scope.launch {
            runCatching {
                val envelope = JSONObject().apply {
                    put("type", "state")
                    put("state", JSONObject(stateJson))
                }.toString()
                postToNtfy("${topic}_resp", envelope)
            }
        }
    }

    fun stop() {
        lastConfigKey = ""
        stopInternal()
        _state.value = RemoteHostingState(statusText = "Desativado")
    }

    private fun stopInternal() {
        runCatching { activeCall?.cancel() }
        activeCall = null
        workerJob?.cancel()
        workerJob = null
    }

    private fun handleSseEvent(
        rawEvent: String,
        safeTopic: String,
        expectedToken: String,
        onRemoteCommand: (action: String, payload: JSONObject) -> JSONObject,
    ) {
        val outer = runCatching { JSONObject(rawEvent) }.getOrNull() ?: return
        val eventType = outer.optString("event", "message")
        if (eventType != "message") return
        val innerRaw = outer.optString("message", "").trim()
        if (innerRaw.isBlank()) return
        val cmd = runCatching { JSONObject(innerRaw) }.getOrNull() ?: return

        val providedToken = cmd.optString("token", "").trim()
        if (!constantTimeEquals(providedToken, expectedToken)) {
            return
        }

        val action = cmd.optString("action", "").trim()
        val requestId = cmd.optString("id", "")
        val providedPin = cmd.optString("pin", "").trim()
        val pinCheck = pinGuard.verify(currentPin, providedPin)
        _state.value = _state.value.copy(pinLockedUntilMs = pinGuard.lockedUntilMs)

        if (!pinCheck.allowed) {
            val errResult = JSONObject().apply {
                put("ok", false)
                put("locked", pinCheck.locked)
                put("remainingSeconds", pinCheck.remainingSeconds)
                put("attemptsLeft", pinCheck.attemptsLeft)
                put(
                    "error",
                    if (pinCheck.locked) {
                        "Acesso remoto bloqueado por ${pinCheck.remainingSeconds}s após tentativas inválidas"
                    } else {
                        "PIN incorreto (${pinCheck.attemptsLeft} tentativa(s) restante(s))"
                    }
                )
            }
            val ackEnvelope = JSONObject().apply {
                put("type", "ack")
                put("id", requestId)
                put("action", action)
                put("result", errResult)
            }.toString()
            runCatching { postToNtfy("${safeTopic}_resp", ackEnvelope) }
            return
        }

        val payload = cmd.optJSONObject("payload") ?: JSONObject()

        val result = runCatching {
            onRemoteCommand(action, payload)
        }.getOrElse { err ->
            JSONObject().apply {
                put("ok", false)
                put("error", err.message ?: "Erro interno")
            }
        }

        val responseEnvelope = JSONObject().apply {
            put("type", "ack")
            put("id", requestId)
            put("action", action)
            put("result", result)
        }.toString()

        runCatching { postToNtfy("${safeTopic}_resp", responseEnvelope) }
    }

    private fun postToNtfy(topic: String, bodyText: String) {
        val req = Request.Builder()
            .url("https://ntfy.sh/$topic")
            .post(bodyText.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        httpClient.newCall(req).execute().use { /* consume & close */ }
    }

    private fun fetchPublicIpv4(): String {
        return runCatching {
            val req = Request.Builder().url("https://api.ipify.org").get().build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching ""
                val text = resp.body?.string()?.trim().orEmpty()
                if (Regex("^\\d{1,3}(\\.\\d{1,3}){3}$").matches(text)) text else ""
            }
        }.getOrDefault("")
    }

    private fun tryUpnpPortMapping(localIp: String, port: Int): Boolean {
        val socket = DatagramSocket()
        return try {
            socket.soTimeout = 1_800
            val mSearch = (
                "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 1\r\n" +
                    "ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n"
                ).toByteArray(StandardCharsets.US_ASCII)
            val packet = DatagramPacket(
                mSearch,
                mSearch.size,
                InetAddress.getByName("239.255.255.250"),
                1900,
            )
            socket.send(packet)

            val buf = ByteArray(2048)
            val respPacket = DatagramPacket(buf, buf.size)
            socket.receive(respPacket)
            val ssdpResp = String(respPacket.data, 0, respPacket.length, StandardCharsets.UTF_8)
            val locationLine = ssdpResp.lineSequence()
                .firstOrNull { it.startsWith("LOCATION:", ignoreCase = true) }
                ?: return false
            val locationUrl = locationLine.substringAfter(":").trim()
            if (!locationUrl.startsWith("http://", ignoreCase = true)) return false

            val descXml = URL(locationUrl).openConnection().run {
                connectTimeout = 1_800
                readTimeout = 1_800
                getInputStream().bufferedReader().use { it.readText() }
            }
            val controlPath = extractWanIpControlUrl(descXml) ?: return false
            val baseUrl = URL(locationUrl)
            val controlUrl = URL(baseUrl.protocol, baseUrl.host, baseUrl.port, controlPath)

            val soapBody = """
                <?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
                  <s:Body>
                    <u:AddPortMapping xmlns:u="urn:schemas-upnp-org:service:WANIPConnection:1">
                      <NewRemoteHost></NewRemoteHost>
                      <NewExternalPort>$port</NewExternalPort>
                      <NewProtocol>TCP</NewProtocol>
                      <NewInternalPort>$port</NewInternalPort>
                      <NewInternalClient>$localIp</NewInternalClient>
                      <NewEnabled>1</NewEnabled>
                      <NewPortMappingDescription>SmartDeck</NewPortMappingDescription>
                      <NewLeaseDuration>3600</NewLeaseDuration>
                    </u:AddPortMapping>
                  </s:Body>
                </s:Envelope>
            """.trimIndent()

            val conn = (controlUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 2_000
                readTimeout = 2_000
                setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
                setRequestProperty(
                    "SOAPACTION",
                    "\"urn:schemas-upnp-org:service:WANIPConnection:1#AddPortMapping\"",
                )
            }
            conn.outputStream.use { it.write(soapBody.toByteArray(StandardCharsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            code in 200..299
        } catch (_: Exception) {
            false
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun extractWanIpControlUrl(xml: String): String? {
        val serviceIdx = xml.indexOf("WANIPConnection", ignoreCase = true)
        if (serviceIdx < 0) return null
        val slice = xml.substring(serviceIdx, (serviceIdx + 1200).coerceAtMost(xml.length))
        val match = Regex("<controlURL>([^<]+)</controlURL>", RegexOption.IGNORE_CASE).find(slice)
            ?: return null
        val path = match.groupValues[1].trim()
        return if (path.startsWith("/")) path else "/$path"
    }

    @Suppress("DEPRECATION")
    private fun resolveLanIpv4(): String? {
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            for (iface in interfaces) {
                if (!iface.isUp || iface.isLoopback) continue
                for (addr in iface.inetAddresses) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return addr.hostAddress
                    }
                }
            }
        }
        val wifiMgr = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val ipInt = wifiMgr?.connectionInfo?.ipAddress ?: 0
        if (ipInt == 0) return null
        return String.format(
            "%d.%d.%d.%d",
            ipInt and 0xff,
            ipInt shr 8 and 0xff,
            ipInt shr 16 and 0xff,
            ipInt shr 24 and 0xff,
        )
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val ba = a.toByteArray(StandardCharsets.UTF_8)
        val bb = b.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(ba, bb) && a.isNotEmpty()
    }

    private fun buildReadyStatus(upnpMapped: Boolean, publicUrl: String, relayUrl: String): String {
        return if (upnpMapped && publicUrl.isNotBlank()) {
            "Online (Relay + UPnP $publicUrl)"
        } else {
            "Relay HTTPS ativo ($relayUrl)"
        }
    }
}
