package com.example.system

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AmbientLightReading(
    val hasSensor: Boolean = false,
    val lux: Float = -1f,
    val suggestLightTheme: Boolean? = null,
    val recommendedBrightness: Float? = null,
)

/**
 * Monitors the device hardware light sensor (Sensor.TYPE_LIGHT) with EMA smoothing and
 * hysteresis so rapid passing shadows do not cause UI theme or brightness flicker.
 */
class AmbientLightMonitor(context: Context) {

    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val _reading = MutableStateFlow(AmbientLightReading(hasSensor = lightSensor != null))
    val reading: StateFlow<AmbientLightReading> = _reading.asStateFlow()

    @Volatile
    private var isRegistered = false

    private var smoothedLux: Float? = null
    private var currentSuggestLight: Boolean? = null

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            val rawLux = event?.values?.firstOrNull() ?: return
            if (rawLux.isNaN() || rawLux < 0f) return

            val nextSmoothed = smoothedLux?.let { prev ->
                prev + EMA_ALPHA * (rawLux - prev)
            } ?: rawLux
            smoothedLux = nextSmoothed

            val nextLight = when {
                nextSmoothed >= LIGHT_HIGH_THRESHOLD_LUX -> true
                nextSmoothed <= LIGHT_LOW_THRESHOLD_LUX -> false
                else -> currentSuggestLight ?: (nextSmoothed >= 100f)
            }
            currentSuggestLight = nextLight

            val normalized = ((nextSmoothed - LIGHT_LOW_THRESHOLD_LUX) /
                (LIGHT_HIGH_THRESHOLD_LUX - LIGHT_LOW_THRESHOLD_LUX)).coerceIn(0f, 1f)
            val brightness = when {
                nextSmoothed >= LIGHT_HIGH_THRESHOLD_LUX -> 0.80f
                nextSmoothed <= LIGHT_LOW_THRESHOLD_LUX -> 0.26f
                else -> 0.32f + normalized * 0.42f
            }

            _reading.value = AmbientLightReading(
                hasSensor = true,
                lux = (nextSmoothed * 10f).roundToInt() / 10f,
                suggestLightTheme = nextLight,
                recommendedBrightness = brightness.coerceIn(0.18f, 0.88f),
            )
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    @Synchronized
    fun start() {
        val manager = sensorManager ?: return
        val sensor = lightSensor ?: return
        if (isRegistered) return
        val ok = runCatching {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }.getOrDefault(false)
        isRegistered = ok
    }

    @Synchronized
    fun stop() {
        val manager = sensorManager ?: return
        if (!isRegistered) return
        runCatching { manager.unregisterListener(listener) }
        isRegistered = false
        smoothedLux = null
        currentSuggestLight = null
        _reading.value = AmbientLightReading(hasSensor = lightSensor != null)
    }

    private companion object {
        const val EMA_ALPHA = 0.35f
        const val LIGHT_HIGH_THRESHOLD_LUX = 180f
        const val LIGHT_LOW_THRESHOLD_LUX = 35f
    }
}
