package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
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
        handleIntentData(intent)

        val app = application as SmartDeckApplication

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val nightActive by viewModel.isNightModeCurrentlyActive.collectAsStateWithLifecycle()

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

            LaunchedEffect(settings.brightnessLevel, nightActive) {
                val lp = window.attributes
                lp.screenBrightness = when {
                    nightActive && settings.brightnessLevel < 0f -> 0.12f
                    nightActive && settings.brightnessLevel > 0.25f -> 0.15f
                    settings.brightnessLevel >= 0.05f -> settings.brightnessLevel.coerceIn(0.05f, 1.0f)
                    else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
                window.attributes = lp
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
                container = app.container
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentData(intent)
    }

    private fun handleIntentData(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "smartdeck" && data.host == "alexa") {
            val payload = data.fragment ?: data.query ?: return
            viewModel.handleAlexaOAuthRedirect(payload)
        }
    }
}
