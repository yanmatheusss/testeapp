package com.example.data.remote.alexa

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

enum class SmartDeviceType {
    LIGHT,
    PLUG,
    SWITCH,
    THERMOSTAT,
    SENSOR,
    OTHER
}

data class SmartHomeDevice(
    val id: String,
    val name: String,
    val room: String,
    val type: SmartDeviceType,
    val isOnline: Boolean,
    val isOn: Boolean,
    val brightness: Int? = null, // 0..100
    val temperatureC: Double? = null,
    val supportsPowerControl: Boolean = true,
    val supportsBrightness: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SmartHomeDeviceDto(
    val id: String,
    val name: String,
    val room: String = "Casa",
    val type: String = "OTHER",
    val online: Boolean = true,
    val powerState: String = "OFF",
    val brightness: Int? = null,
    val temperature: Double? = null,
    val capabilities: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SmartHomeDevicesResponseDto(
    val devices: List<SmartHomeDeviceDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SmartHomeDirectiveRequest(
    val namespace: String,
    val name: String,
    val payload: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SmartHomeDirectiveResponse(
    val success: Boolean = false,
    val message: String = "",
    val device: SmartHomeDeviceDto? = null
)

/**
 * Official Alexa Smart Home Skill / Smart Properties / LWA compatible gateway interface.
 * Connects to a user-configured Smart Home API endpoint authenticated via Login with Amazon (LWA)
 * or Bearer token — never simulates fake devices when disconnected.
 */
interface AlexaSmartHomeApi {
    @GET("devices")
    suspend fun getDevices(
        @Header("Authorization") authorization: String
    ): Response<SmartHomeDevicesResponseDto>

    @POST("devices/{deviceId}/directive")
    suspend fun sendDirective(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: String,
        @Body body: SmartHomeDirectiveRequest
    ): Response<SmartHomeDirectiveResponse>
}
