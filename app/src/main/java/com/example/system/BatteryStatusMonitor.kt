package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class BatteryStatus(
    val percent: Int = 100,
    val isCharging: Boolean = false
)

/**
 * Monitors device battery level and charging status via sticky ACTION_BATTERY_CHANGED broadcasts
 * so Smart Deck can reduce refresh frequency on low battery and display a discreet status pill.
 */
class BatteryStatusMonitor(private val context: Context) {

    private val appContext = context.applicationContext
    private val _status = MutableStateFlow(readStickyBatteryStatus())
    val status: StateFlow<BatteryStatus> = _status.asStateFlow()

    @Volatile
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent == null) return
            _status.value = parseBatteryIntent(intent)
        }
    }

    @Synchronized
    fun start() {
        if (registered) return
        runCatching {
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val sticky = appContext.registerReceiver(receiver, filter)
            if (sticky != null) {
                _status.value = parseBatteryIntent(sticky)
            }
            registered = true
        }
    }

    @Synchronized
    fun stop() {
        if (!registered) return
        runCatching { appContext.unregisterReceiver(receiver) }
        registered = false
    }

    private fun readStickyBatteryStatus(): BatteryStatus {
        return runCatching {
            val sticky = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (sticky != null) parseBatteryIntent(sticky) else BatteryStatus()
        }.getOrDefault(BatteryStatus())
    }

    companion object {
        fun parseBatteryIntent(intent: Intent): BatteryStatus {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)

            val percent = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale).toInt().coerceIn(0, 100)
            } else {
                100
            }
            val charging = plugged != 0 ||
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            return BatteryStatus(percent = percent, isCharging = charging)
        }

        fun isSmartBatterySaverActive(
            status: BatteryStatus,
            enabled: Boolean,
            thresholdPercent: Int
        ): Boolean {
            if (!enabled || status.isCharging) return false
            val limit = thresholdPercent.coerceIn(5, 50)
            return status.percent in 1..limit
        }
    }
}
