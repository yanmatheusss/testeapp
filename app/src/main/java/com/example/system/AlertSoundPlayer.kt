package com.example.system

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plays a gentle, short optional alert chime for urgent Civil Defense alerts or due calendar events,
 * strictly silenced whenever Sleep Mode is active or muted from the Web panel.
 */
class AlertSoundPlayer(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var lastPlayedMs = 0L

    fun playSoftChimeIfAllowed(
        sleepActive: Boolean,
        masterEnabled: Boolean,
        categoryEnabled: Boolean
    ): Boolean {
        if (!shouldPlayAlertSound(sleepActive, masterEnabled, categoryEnabled)) return false
        val now = System.currentTimeMillis()
        if (now - lastPlayedMs < MIN_GAP_MS) return false
        lastPlayedMs = now

        scope.launch {
            runCatching {
                val generator = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 38)
                try {
                    generator.startTone(ToneGenerator.TONE_PROP_BEEP2, 240)
                    delay(280L)
                } finally {
                    generator.release()
                }
            }
        }
        return true
    }

    companion object {
        private const val MIN_GAP_MS = 10_000L

        fun shouldPlayAlertSound(
            sleepActive: Boolean,
            masterEnabled: Boolean,
            categoryEnabled: Boolean
        ): Boolean = !sleepActive && masterEnabled && categoryEnabled
    }
}
