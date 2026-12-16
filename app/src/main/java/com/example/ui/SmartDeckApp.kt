package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.data.local.prefs.PanelSettings
import com.example.ui.components.ClimaVivoSkyBackground
import com.example.ui.screens.AnimatedOpeningSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LanServerScreen
import com.example.ui.screens.MandatoryInternetScreen
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.SmartDeckTheme
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.viewmodel.AppStartupPhase
import com.example.ui.viewmodel.SmartDeckViewModel
import com.example.ui.viewmodel.WeatherUiState
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object SmartDeckRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_LAN_SERVER = "lan_server"
}

@Composable
fun SmartDeckRoot(
    viewModel: SmartDeckViewModel,
    canWriteBrightnessSettings: () -> Boolean = { true },
    onRequestWriteBrightnessPermission: () -> Unit = {}
) {
    val startupPhase by viewModel.startupPhase.collectAsStateWithLifecycle()
    val settings by viewModel.effectiveSettings.collectAsStateWithLifecycle()
    val useDark by viewModel.useDarkTheme.collectAsStateWithLifecycle()
    val nightActive by viewModel.isNightModeCurrentlyActive.collectAsStateWithLifecycle()
    val sleepActive by viewModel.isSleepModeCurrentlyActive.collectAsStateWithLifecycle()
    val clock by viewModel.clockState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val satelliteState by viewModel.satelliteState.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val newsArticles by viewModel.newsArticles.collectAsStateWithLifecycle()
    val newsRotationIndex by viewModel.newsRotationIndex.collectAsStateWithLifecycle()
    val lanServerState by viewModel.lanServerState.collectAsStateWithLifecycle()
    val batteryStatus by viewModel.batteryStatus.collectAsStateWithLifecycle()
    val isPowerSavingActive by viewModel.isPowerSavingActive.collectAsStateWithLifecycle()
    val discreetVisualAlertCue by viewModel.discreetVisualAlertCue.collectAsStateWithLifecycle()

    val accentPalette = AccentPalette.fromId(settings.accentPaletteId)

    SmartDeckTheme(
        darkTheme = useDark,
        nightModeActive = nightActive,
        sleepModeActive = sleepActive,
        layoutStyle = settings.dashboardLayout,
        accentPalette = accentPalette,
        dynamicBgColors = settings.dynamicBgColors,
        wallpaperAccentHex = settings.wallpaperDominantHex,
        wallpaperIsLight = settings.wallpaperIsLight
    ) {
        when (startupPhase) {
            AppStartupPhase.SPLASH_BOOT -> {
                AnimatedOpeningSplashScreen(lanServerState = lanServerState)
            }

            AppStartupPhase.NO_INTERNET -> {
                MandatoryInternetScreen(onRetry = viewModel::recheckInternetConnection)
            }

            AppStartupPhase.READY -> {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: SmartDeckRoutes.ROUTE_DASHBOARD

                fun navigateTo(route: String) {
                    val safeRoute = if (route == SmartDeckRoutes.ROUTE_LAN_SERVER) {
                        SmartDeckRoutes.ROUTE_LAN_SERVER
                    } else {
                        SmartDeckRoutes.ROUTE_DASHBOARD
                    }
                    viewModel.setActiveScreen(safeRoute)
                    if (currentRoute != safeRoute) {
                        navController.navigate(safeRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                LaunchedEffect(settings.activeScreenRoute) {
                    val safeTarget = if (settings.activeScreenRoute == SmartDeckRoutes.ROUTE_LAN_SERVER) {
                        SmartDeckRoutes.ROUTE_LAN_SERVER
                    } else {
                        SmartDeckRoutes.ROUTE_DASHBOARD
                    }
                    if (currentRoute != safeTarget) {
                        navController.navigate(safeTarget) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }

                BackHandler(enabled = currentRoute != SmartDeckRoutes.ROUTE_DASHBOARD) {
                    navigateTo(SmartDeckRoutes.ROUTE_DASHBOARD)
                }

                val extraColors = LocalSmartDeckColors.current
                val bgColor = MaterialTheme.colorScheme.background
                val isDashboard = currentRoute == SmartDeckRoutes.ROUTE_DASHBOARD
                val activeWeather = (weatherState as? WeatherUiState.Success)?.snapshot
                    ?: (weatherState as? WeatherUiState.Error)?.cached
                val wallpaperFile = remember(settings.wallpaperPhotoPath) {
                    settings.wallpaperPhotoPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                        .drawBehind {
                            if (settings.dashboardLayout != DashboardLayoutStyle.ESCURA &&
                                settings.dashboardLayout != DashboardLayoutStyle.CORES_DINAMICAS &&
                                settings.dashboardLayout != DashboardLayoutStyle.CLIMA_INTELIGENTE &&
                                settings.dashboardLayout != DashboardLayoutStyle.VIDRO_IPHONE &&
                                !sleepActive
                            ) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(extraColors.ambientGlow, Color.Transparent),
                                        center = Offset(size.width * 0.2f, size.height * 0.15f),
                                        radius = size.maxDimension * 0.7f
                                    )
                                )
                            }
                        }
                ) {
                    if (settings.dashboardLayout == DashboardLayoutStyle.CORES_DINAMICAS && !sleepActive) {
                        MovingColorsBackground(
                            hexColors = settings.dynamicBgColors,
                            speedMode = if (nightActive) "lenta" else settings.dynamicBgColors.let { settings.dynamicBgSpeed },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (settings.dashboardLayout == DashboardLayoutStyle.CLIMA_INTELIGENTE && !sleepActive) {
                        ClimaVivoSkyBackground(
                            weatherCode = activeWeather?.weatherCode ?: 1,
                            isDay = activeWeather?.isDay ?: true,
                            sleepModeActive = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (settings.dashboardLayout == DashboardLayoutStyle.VIDRO_IPHONE && !sleepActive && wallpaperFile != null) {
                        val context = LocalContext.current
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(wallpaperFile)
                                .size(1920, 1080)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Plano de fundo do painel",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (settings.wallpaperIsLight) Color.White.copy(alpha = 0.12f)
                                    else Color.Black.copy(alpha = 0.24f)
                                )
                        )
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onBackground,
                        contentWindowInsets = if (isDashboard && settings.hideSystemBars) {
                            WindowInsets(0, 0, 0, 0)
                        } else {
                            WindowInsets.safeDrawing
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = SmartDeckRoutes.ROUTE_DASHBOARD,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                composable(SmartDeckRoutes.ROUTE_DASHBOARD) {
                                    DashboardScreen(
                                        clock = clock,
                                        settings = settings,
                                        sleepModeActive = sleepActive,
                                        weatherState = weatherState,
                                        satelliteState = satelliteState,
                                        lanServerState = lanServerState,
                                        calendarEvents = calendarEvents,
                                        newsArticles = newsArticles,
                                        newsRotationIndex = newsRotationIndex,
                                        onOpenIpGuide = { navigateTo(SmartDeckRoutes.ROUTE_LAN_SERVER) },
                                        onSetTouchLock = viewModel::setTouchLock,
                                        onUpdateSatellitePrefs = { styleId, z ->
                                            viewModel.updateSatellitePreferences(mapStyle = styleId, zoomLevel = z)
                                        },
                                        batteryStatus = batteryStatus,
                                        isPowerSavingActive = isPowerSavingActive,
                                        discreetVisualAlertCue = discreetVisualAlertCue,
                                        onDismissVisualAlertCue = viewModel::dismissVisualAlertCue
                                    )
                                }

                                composable(SmartDeckRoutes.ROUTE_LAN_SERVER) {
                                    LanServerScreen(
                                        lanServerState = lanServerState,
                                        sleepModeActive = sleepActive,
                                        hasWriteBrightnessPermission = canWriteBrightnessSettings(),
                                        onRequestWriteBrightnessPermission = onRequestWriteBrightnessPermission,
                                        onRefreshIp = viewModel::refreshLanServerAddress,
                                        onBackToDashboard = { navigateTo(SmartDeckRoutes.ROUTE_DASHBOARD) }
                                    )
                                }
                            }
                        }
                    }

                    if (sleepActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.28f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MovingColorsBackground(
    hexColors: List<String>,
    speedMode: String,
    modifier: Modifier = Modifier
) {
    val palette = remember(hexColors) {
        val parsed = hexColors.mapNotNull { parseHexColorOrNull(it) }
        if (parsed.size >= 2) parsed else PanelSettings.DEFAULT_DYNAMIC_COLORS.mapNotNull { parseHexColorOrNull(it) }
    }
    val durationMs = when (speedMode) {
        "lenta" -> 22_000
        "vibrante" -> 8_500
        else -> 14_000
    }
    val transition = rememberInfiniteTransition(label = "moving_color_mesh")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_phase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val c0 = palette[0]
        val c1 = palette[1 % palette.size]
        val c2 = palette[2 % palette.size]
        val c3 = palette[3 % palette.size]

        // Flowing base linear wash
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(c0.copy(alpha = 0.85f), c1.copy(alpha = 0.85f)),
                start = Offset(w * (0.2f + 0.25f * cos(phase)), 0f),
                end = Offset(w * (0.8f - 0.25f * cos(phase)), h)
            )
        )

        // Orb 1 gliding smoothly
        val orb1Center = Offset(
            x = w * (0.35f + 0.30f * cos(phase)),
            y = h * (0.35f + 0.25f * sin(phase * 1.1f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c2.copy(alpha = 0.78f), Color.Transparent),
                center = orb1Center,
                radius = size.maxDimension * 0.68f
            ),
            radius = size.maxDimension * 0.68f,
            center = orb1Center
        )

        // Orb 2 counter-gliding
        val orb2Center = Offset(
            x = w * (0.68f + 0.28f * sin(phase + 1.8f)),
            y = h * (0.68f + 0.24f * cos(phase * 0.9f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c3.copy(alpha = 0.72f), Color.Transparent),
                center = orb2Center,
                radius = size.maxDimension * 0.62f
            ),
            radius = size.maxDimension * 0.62f,
            center = orb2Center
        )
    }
}
