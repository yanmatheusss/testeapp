package com.example.data.repository

import android.net.Uri
import com.example.data.remote.alexa.AlexaSmartHomeApi
import com.example.data.remote.alexa.SmartDeviceType
import com.example.data.remote.alexa.SmartHomeDevice
import com.example.data.remote.alexa.SmartHomeDeviceDto
import com.example.data.remote.alexa.SmartHomeDirectiveRequest
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

data class AmazonAccountProfile(
    val userId: String,
    val name: String,
    val email: String
)

sealed interface AlexaConnectionState {
    data object Disconnected : AlexaConnectionState
    data class AccountReadyNoEndpoint(val profile: AmazonAccountProfile?) : AlexaConnectionState
    data object Loading : AlexaConnectionState
    data class Connected(
        val devices: List<SmartHomeDevice>,
        val syncedAtMillis: Long,
        val profile: AmazonAccountProfile? = null
    ) : AlexaConnectionState
    data class Error(val message: String, val profile: AmazonAccountProfile? = null) : AlexaConnectionState
}

class SmartHomeRepository(
    private val okHttpClient: OkHttpClient,
    private val moshi: Moshi
) {
    fun buildLwaAuthorizationUrl(clientId: String): String {
        return Uri.parse("https://www.amazon.com/ap/oa").buildUpon()
            .appendQueryParameter("client_id", clientId.trim())
            .appendQueryParameter("scope", "profile alexa::smart_home")
            .appendQueryParameter("response_type", "token")
            .appendQueryParameter("redirect_uri", "smartdeck://alexa/callback")
            .build()
            .toString()
    }

    /**
     * Fetches the authenticated Amazon user profile directly from Amazon LWA API:
     * GET https://api.amazon.com/user/profile with Bearer access_token.
     */
    suspend fun fetchAmazonProfile(accessToken: String): Result<AmazonAccountProfile> = withContext(Dispatchers.IO) {
        runCatching {
            val token = accessToken.trim()
            if (token.isEmpty()) throw IllegalArgumentException("Access Token Amazon vazio.")
            val req = Request.Builder()
                .url("https://api.amazon.com/user/profile")
                .addHeader("Authorization", "Bearer $token")
                .get()
                .build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Amazon LWA retornou HTTP ${resp.code}")
                }
                val raw = resp.body?.string().orEmpty()
                val json = JSONObject(raw)
                AmazonAccountProfile(
                    userId = json.optString("user_id"),
                    name = json.optString("name"),
                    email = json.optString("email")
                )
            }
        }
    }

    private fun buildApi(baseUrl: String): AlexaSmartHomeApi {
        val normalized = baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AlexaSmartHomeApi::class.java)
    }

    suspend fun fetchDevices(
        apiBaseUrl: String,
        accessToken: String
    ): Result<List<SmartHomeDevice>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = apiBaseUrl.trim()
            val token = accessToken.trim()
            if (base.isEmpty() || token.isEmpty()) {
                throw IllegalStateException("Configure o Endpoint da API Smart Home e o Token LWA da Amazon.")
            }
            val api = buildApi(base)
            val response = api.getDevices("Bearer $token")
            if (!response.isSuccessful) {
                throw IllegalStateException("API Alexa retornou HTTP ${response.code()}: ${response.message()}")
            }
            val body = response.body() ?: throw IllegalStateException("Resposta vazia do endpoint Smart Home.")
            body.devices.map { mapDto(it) }
        }
    }

    suspend fun togglePower(
        apiBaseUrl: String,
        accessToken: String,
        device: SmartHomeDevice,
        turnOn: Boolean
    ): Result<SmartHomeDevice?> = withContext(Dispatchers.IO) {
        runCatching {
            val api = buildApi(apiBaseUrl)
            val directiveName = if (turnOn) "TurnOn" else "TurnOff"
            val response = api.sendDirective(
                authorization = "Bearer ${accessToken.trim()}",
                deviceId = device.id,
                body = SmartHomeDirectiveRequest(
                    namespace = "Alexa.PowerController",
                    name = directiveName
                )
            )
            if (!response.isSuccessful) {
                throw IllegalStateException("Falha ao enviar comando ($directiveName): HTTP ${response.code()}")
            }
            response.body()?.device?.let { mapDto(it) }
        }
    }

    suspend fun setBrightness(
        apiBaseUrl: String,
        accessToken: String,
        device: SmartHomeDevice,
        brightness: Int
    ): Result<SmartHomeDevice?> = withContext(Dispatchers.IO) {
        runCatching {
            val api = buildApi(apiBaseUrl)
            val clamped = brightness.coerceIn(0, 100)
            val response = api.sendDirective(
                authorization = "Bearer ${accessToken.trim()}",
                deviceId = device.id,
                body = SmartHomeDirectiveRequest(
                    namespace = "Alexa.BrightnessController",
                    name = "SetBrightness",
                    payload = mapOf("brightness" to clamped.toString())
                )
            )
            if (!response.isSuccessful) {
                throw IllegalStateException("Falha ao ajustar brilho: HTTP ${response.code()}")
            }
            response.body()?.device?.let { mapDto(it) }
        }
    }

    private fun mapDto(dto: SmartHomeDeviceDto): SmartHomeDevice {
        val type = when (dto.type.uppercase()) {
            "LIGHT" -> SmartDeviceType.LIGHT
            "SMARTPLUG", "PLUG" -> SmartDeviceType.PLUG
            "SWITCH" -> SmartDeviceType.SWITCH
            "THERMOSTAT" -> SmartDeviceType.THERMOSTAT
            "TEMPERATURE_SENSOR", "SENSOR" -> SmartDeviceType.SENSOR
            else -> SmartDeviceType.OTHER
        }
        val caps = dto.capabilities.map { it.uppercase() }
        return SmartHomeDevice(
            id = dto.id,
            name = dto.name,
            room = dto.room,
            type = type,
            isOnline = dto.online,
            isOn = dto.powerState.equals("ON", ignoreCase = true),
            brightness = dto.brightness,
            temperatureC = dto.temperature,
            supportsPowerControl = caps.isEmpty() || caps.any { it.contains("POWER") },
            supportsBrightness = caps.any { it.contains("BRIGHTNESS") } || dto.brightness != null
        )
    }
}
