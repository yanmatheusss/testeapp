package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.prefs.OrientationMode
import com.example.system.PanelKeepAliveService
import com.example.ui.SmartDeckRoot
import com.example.ui.viewmodel.SmartDeckViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: SmartDeckViewModel by viewModels {
        val app = application as SmartDeckApplication
        SmartDeckViewModel.factory(app.container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PanelKeepAliveService.startSafely(this)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val nightActive by viewModel.isNightModeCurrentlyActive.collectAsStateWithLifecycle()
            val sleepActive by viewModel.isSleepModeCurrentlyActive.collectAsStateWithLifecycle()
            val ambientBrightness by viewModel.ambientBrightnessOverride.collectAsStateWithLifecycle()

            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            LaunchedEffect(settings.hideSystemBars) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                if (settings.hideSystemBars) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            LaunchedEffect(
                settings.brightnessLevel,
                settings.sleepBrightness,
                nightActive,
                sleepActive,
                ambientBrightness
            ) {
                val lp = window.attributes
                lp.screenBrightness = when {
                    sleepActive -> settings.sleepBrightness.coerceIn(0.01f, 0.20f)
                    nightActive && settings.brightnessLevel < 0f -> 0.12f
                    nightActive && settings.brightnessLevel > 0.25f -> 0.15f
                    settings.brightnessLevel >= 0.05f -> settings.brightnessLevel.coerceIn(0.05f, 1.0f)
                    ambientBrightness != null -> (ambientBrightness ?: 0.5f).coerceIn(0.15f, 0.90f)
                    else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                window.attributes = lp

                // Also dim system brightness if user granted WRITE_SETTINGS permission
                if (sleepActive && canWriteSystemSettings()) {
                    runCatching {
                        val sysVal = (settings.sleepBrightness.coerceIn(0.01f, 0.20f) * 255).toInt().coerceIn(2, 50)
                        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
                        Settings.System.putInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, sysVal)
                    }
                }
            }

            LaunchedEffect(settings.orientationMode) {
                requestedOrientation = when (settings.orientationMode) {
                    OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                }
            }

            SmartDeckRoot(
                viewModel = viewModel,
                canWriteBrightnessSettings = { canWriteSystemSettings() },
                onRequestWriteBrightnessPermission = { requestWriteSettingsPermission() }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.setForegroundActive(true)
    }

    override fun onStop() {
        viewModel.setForegroundActive(false)
        super.onStop()
    }

    private fun canWriteSystemSettings(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(this)
        } else {
            true
        }
    }

    private fun requestWriteSettingsPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.System.canWrite(this)) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }
        }
    }
}
