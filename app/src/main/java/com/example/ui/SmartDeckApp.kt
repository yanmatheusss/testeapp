package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.ui.screens.AnimatedOpeningSplashScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LanServerScreen
import com.example.ui.screens.MandatoryInternetScreen
import com.example.ui.screens.WaitingPcConfirmationScreen
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.SmartDeckTheme
import com.example.ui.viewmodel.AppStartupPhase
import com.example.ui.viewmodel.SmartDeckViewModel

object SmartDeckRoutes {
    const val ROUTE_DASHBOARD = "dashboard"
    const val ROUTE_LAN_SERVER = "lan_server"
}

@Composable
fun SmartDeckRoot(
    viewModel: SmartDeckViewModel,
    container: AppContainer
) {
    val startupPhase by viewModel.startupPhase.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val useDark by viewModel.useDarkTheme.collectAsStateWithLifecycle()
    val nightActive by viewModel.isNightModeCurrentlyActive.collectAsStateWithLifecycle()
    val clock by viewModel.clockState.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
    val alexaState by viewModel.alexaState.collectAsStateWithLifecycle()
    val lanServerState by viewModel.lanServerState.collectAsStateWithLifecycle()

    val accentPalette = AccentPalette.fromId(settings.accentPaletteId)

    SmartDeckTheme(
        darkTheme = useDark,
        nightModeActive = nightActive,
        layoutStyle = settings.dashboardLayout,
        accentPalette = accentPalette
    ) {
        when (startupPhase) {
            AppStartupPhase.SPLASH_BOOT -> {
                AnimatedOpeningSplashScreen(lanServerState = lanServerState)
            }

            AppStartupPhase.NO_INTERNET -> {
                MandatoryInternetScreen(onRetry = viewModel::recheckInternetConnection)
            }

            AppStartupPhase.WAITING_PC_CONFIRM -> {
                WaitingPcConfirmationScreen(
                    lanServerState = lanServerState,
                    hasSavedConfigBefore = settings.webSetupConfirmedOnce,
                    onContinueSaved = viewModel::enterSavedPanelIfAlreadyConfigured,
                    onRefreshIp = viewModel::refreshLanServerAddress,
                    onRestartServer = viewModel::restartLanServer
                )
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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                        .drawBehind {
                            if (settings.dashboardLayout != DashboardLayoutStyle.ESCURA) {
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
                                .offset { IntOffset(clock.burnInOffsetX, clock.burnInOffsetY) }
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
                                        weatherState = weatherState,
                                        lanServerState = lanServerState,
                                        calendarEvents = calendarEvents,
                                        alexaState = alexaState,
                                        onOpenIpGuide = { navigateTo(SmartDeckRoutes.ROUTE_LAN_SERVER) }
                                    )
                                }

                                composable(SmartDeckRoutes.ROUTE_LAN_SERVER) {
                                    LanServerScreen(
                                        lanServerState = lanServerState,
                                        onRefreshIp = viewModel::refreshLanServerAddress,
                                        onBackToDashboard = { navigateTo(SmartDeckRoutes.ROUTE_DASHBOARD) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
