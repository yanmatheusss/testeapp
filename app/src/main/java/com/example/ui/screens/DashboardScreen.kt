package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DateTimeUtils
import com.example.data.local.entity.CalendarEventEntity
import com.example.data.local.entity.NewsArticleEntity
import com.example.data.local.prefs.ClockStyle
import com.example.data.local.prefs.GadgetPosition
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.PanelSlideConfig
import com.example.data.local.prefs.SlideGadgetOption
import com.example.data.local.prefs.SlideScreenType
import com.example.data.local.prefs.SlideTransitionStyle
import com.example.data.remote.server.LanServerState
import com.example.data.remote.weather.WeatherMapper
import com.example.data.remote.weather.WeatherSnapshot
import com.example.system.BatteryStatus
import com.example.ui.components.AnimatedWeatherIcon
import com.example.ui.components.HiddenSlidingTopBar
import com.example.ui.components.LocalHideContentBackdrop
import com.example.ui.components.MetricChip
import com.example.ui.components.SmartGlassCard
import com.example.ui.components.StyledClockDisplay
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.viewmodel.ClockUiState
import com.example.ui.viewmodel.SatelliteUiState
import com.example.ui.viewmodel.VisualAlertCue
import com.example.ui.viewmodel.WeatherUiState
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val SlowSilkyEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

@Composable
fun DashboardScreen(
    clock: ClockUiState,
    settings: PanelSettings,
    sleepModeActive: Boolean,
    weatherState: WeatherUiState,
    lanServerState: LanServerState,
    calendarEvents: List<CalendarEventEntity>,
    newsArticles: List<NewsArticleEntity>,
    newsRotationIndex: Int,
    onOpenIpGuide: () -> Unit,
    onSetTouchLock: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    satelliteState: SatelliteUiState = SatelliteUiState.Loading,
    onUpdateSatellitePrefs: (mapStyle: String?, zoomLevel: Int?) -> Unit = { _, _ -> },
    batteryStatus: BatteryStatus? = null,
    isPowerSavingActive: Boolean = false,
    discreetVisualAlertCue: VisualAlertCue? = null,
    onDismissVisualAlertCue: () -> Unit = {}
) {
    val enabledSlides = remember(settings.slideConfigs) {
        settings.slideConfigs
            .filter { it.enabled }
            .sortedBy { it.slot }
            .ifEmpty { listOf(PanelSettings.defaultSlides().first()) }
    }
    val enabledSlotKey = remember(enabledSlides) { enabledSlides.map { it.slot } }

    var currentIndex by remember(enabledSlotKey) { mutableIntStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, enabledSlides.lastIndex)
    val activeSlide = enabledSlides[safeIndex]

    var isTopBarVisible by remember { mutableStateOf(false) }
    var barInteractionNonce by remember { mutableIntStateOf(0) }
    var lockTapCount by remember { mutableIntStateOf(0) }
    var statusHint by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isTopBarVisible, barInteractionNonce) {
        if (isTopBarVisible) {
            delay(4800L)
            isTopBarVisible = false
        }
    }

    LaunchedEffect(lockTapCount) {
        if (lockTapCount > 0) {
            delay(2600L)
            lockTapCount = 0
        }
    }

    LaunchedEffect(statusHint) {
        if (statusHint != null) {
            delay(2200L)
            statusHint = null
        }
    }

    LaunchedEffect(settings.touchLockEnabled) {
        if (settings.touchLockEnabled) {
            isTopBarVisible = false
        } else {
            lockTapCount = 0
        }
    }

    LaunchedEffect(lanServerState.slideFocusNonce) {
        val reqSlot = lanServerState.requestedSlideSlot
        if (reqSlot != null && lanServerState.slideFocusNonce > 0L) {
            val foundIdx = enabledSlides.indexOfFirst { it.slot == reqSlot }
            if (foundIdx >= 0) {
                currentIndex = foundIdx
            }
        }
    }

    LaunchedEffect(enabledSlides, settings.slideshowAutoRotate, safeIndex) {
        if (settings.slideshowAutoRotate && enabledSlides.size > 1) {
            val waitMs = activeSlide.durationSeconds.coerceIn(10, 3600) * 1000L
            delay(waitMs)
            currentIndex = (safeIndex + 1) % enabledSlides.size
        }
    }

    val weatherSnapshot = when (weatherState) {
        is WeatherUiState.Success -> weatherState.snapshot
        is WeatherUiState.Error -> weatherState.cached
        else -> null
    }

    val touchLockEnabled = settings.touchLockEnabled

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight
        val isWide = maxWidth >= 520.dp || isLandscape
        val compactHeight = maxHeight < 460.dp

        // Fullscreen slide stage + tap gesture detector (1 tap reveals when unlocked, 5 taps unlocks when locked)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_touch_stage")
                .pointerInput(touchLockEnabled, isTopBarVisible) {
                    awaitEachGesture {
                        val pass = if (touchLockEnabled) PointerEventPass.Initial else PointerEventPass.Final
                        val down = awaitFirstDown(requireUnconsumed = false, pass = pass)
                        val downTime = down.uptimeMillis
                        val downPos = down.position
                        var maxDist = 0f
                        var multiTouch = false
                        var upTime = downTime
                        var consumedByChild = down.isConsumed
                        if (touchLockEnabled) {
                            down.consume()
                        }
                        while (true) {
                            val event = awaitPointerEvent(pass)
                            if (event.changes.size > 1) multiTouch = true
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val dist = (change.position - downPos).getDistance()
                            if (dist > maxDist) maxDist = dist
                            if (change.isConsumed) consumedByChild = true
                            if (touchLockEnabled) {
                                change.consume()
                            }
                            if (!change.pressed) {
                                upTime = change.uptimeMillis
                                break
                            }
                        }
                        val slop = viewConfiguration.touchSlop
                        if (!multiTouch && maxDist <= slop && (upTime - downTime) < 550L) {
                            if (!touchLockEnabled) {
                                if (!consumedByChild) {
                                    if (isTopBarVisible) {
                                        isTopBarVisible = false
                                    } else {
                                        isTopBarVisible = true
                                        barInteractionNonce += 1
                                    }
                                }
                            } else {
                                val nextCount = lockTapCount + 1
                                if (nextCount >= 5) {
                                    lockTapCount = 0
                                    statusHint = null
                                    onSetTouchLock(false)
                                    isTopBarVisible = true
                                    barInteractionNonce += 1
                                } else {
                                    lockTapCount = nextCount
                                }
                            }
                        }
                    }
                }
        ) {
            val burnInX = if (settings.burnInProtection) clock.burnInOffsetX else 0
            val burnInY = if (settings.burnInProtection) clock.burnInOffsetY else 0
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(burnInX, burnInY) }
                    .padding(
                        horizontal = if (isWide) 14.dp else 10.dp,
                        vertical = if (compactHeight) 6.dp else 10.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Fullscreen Slide Showcase using 100% of vertical room (top bar is an overlay!)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    AnimatedContent(
                        targetState = activeSlide,
                        contentKey = { Pair(it.slot, it.screenType) },
                        transitionSpec = {
                            when (targetState.transitionStyle) {
                                SlideTransitionStyle.CINEMATIC_FADE -> {
                                    fadeIn(tween(1500, easing = SlowSilkyEasing)) togetherWith
                                        fadeOut(tween(1150, easing = SlowSilkyEasing))
                                }
                                SlideTransitionStyle.SOFT_ZOOM -> {
                                    (fadeIn(tween(1300, easing = SlowSilkyEasing)) +
                                        scaleIn(initialScale = 0.91f, animationSpec = tween(1300, easing = SlowSilkyEasing))) togetherWith
                                        (fadeOut(tween(1000, easing = SlowSilkyEasing)) +
                                            scaleOut(targetScale = 1.05f, animationSpec = tween(1000, easing = SlowSilkyEasing)))
                                }
                                SlideTransitionStyle.VERTICAL_RISE -> {
                                    (fadeIn(tween(1250, easing = SlowSilkyEasing)) +
                                        slideInVertically(tween(1250, easing = SlowSilkyEasing)) { (it * 0.14f).toInt() }) togetherWith
                                        (fadeOut(tween(950, easing = SlowSilkyEasing)) +
                                            slideOutVertically(tween(950, easing = SlowSilkyEasing)) { -(it * 0.10f).toInt() })
                                }
                                SlideTransitionStyle.SMOOTH_SLIDE -> {
                                    (fadeIn(tween(1350, easing = SlowSilkyEasing)) +
                                        slideInHorizontally(tween(1350, easing = SlowSilkyEasing)) { (it * 0.09f).toInt() } +
                                        scaleIn(initialScale = 0.97f, animationSpec = tween(1350, easing = SlowSilkyEasing))) togetherWith
                                        (fadeOut(tween(1050, easing = SlowSilkyEasing)) +
                                            slideOutHorizontally(tween(1050, easing = SlowSilkyEasing)) { -(it * 0.06f).toInt() } +
                                            scaleOut(targetScale = 0.985f, animationSpec = tween(1050, easing = SlowSilkyEasing)))
                                }
                            }
                        },
                        label = "custom_slide_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { slide ->
                        val hideBackdrop = settings.hideAllCardBackdrops || slide.hideCardBackdrop
                        CompositionLocalProvider(LocalHideContentBackdrop provides hideBackdrop) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                SlideStageLayout(
                                    slide = slide,
                                    clock = clock,
                                    settings = settings,
                                    sleepModeActive = sleepModeActive,
                                    weatherState = weatherState,
                                    satelliteState = satelliteState,
                                    weatherSnapshot = weatherSnapshot,
                                    calendarEvents = calendarEvents,
                                    newsArticles = newsArticles,
                                    newsRotationIndex = newsRotationIndex,
                                    isWide = isWide,
                                    compactHeight = compactHeight,
                                    onUpdateSatellitePrefs = onUpdateSatellitePrefs
                                )
                            }
                        }
                    }
                }

                if (enabledSlides.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            enabledSlides.forEachIndexed { idx, slideItem ->
                                val active = idx == safeIndex
                                val pillWidth by animateDpAsState(
                                    targetValue = if (active) 24.dp else 8.dp,
                                    animationSpec = tween(durationMillis = 650, easing = SlowSilkyEasing),
                                    label = "slide_pill_width"
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = !touchLockEnabled) { currentIndex = idx }
                                        .padding(horizontal = 5.dp, vertical = 6.dp)
                                        .testTag("slide_dot_${slideItem.slot}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(pillWidth)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle brief hint only after lock activation or on 3rd-4th tap while locked (never on 1st accidental tap)
        val liveLockMessage = when {
            statusHint != null -> statusHint
            touchLockEnabled && lockTapCount >= 3 -> "Bloqueado · toque mais ${5 - lockTapCount}x para abrir a barra"
            else -> null
        }

        AnimatedVisibility(
            visible = liveLockMessage != null && !isTopBarVisible,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(240)) + slideOutVertically(tween(220)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF091120).copy(alpha = 0.86f),
                border = BorderStroke(1.dp, StatusWarning.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("lock_status_hint")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = StatusWarning,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = liveLockMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFF8FAFC)
                    )
                }
            }
        }

        // Discreet visual alert banner for Civil Defense or due Calendar reminders
        AnimatedVisibility(
            visible = discreetVisualAlertCue != null && !isTopBarVisible,
            enter = fadeIn(tween(260)) + slideInVertically(tween(280)) { -it / 2 },
            exit = fadeOut(tween(260)) + slideOutVertically(tween(260)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(top = 12.dp, start = 14.dp, end = 14.dp)
        ) {
            val cue = discreetVisualAlertCue
            if (cue != null) {
                val cueTint = if (cue.isCivilDefense) StatusDanger else StatusWarning
                Surface(
                    onClick = onDismissVisualAlertCue,
                    shape = CircleShape,
                    color = Color(0xFF0A101D).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, cueTint.copy(alpha = 0.70f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.testTag("discreet_visual_alert_cue")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (cue.isCivilDefense) Icons.Rounded.WarningAmber else Icons.Rounded.NotificationsActive,
                            contentDescription = cue.title,
                            tint = cueTint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${cue.title}: ${cue.message}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }

        // Hidden sliding top overlay bar (IP left | Touch Lock center | Battery + Slide Name right)
        HiddenSlidingTopBar(
            visible = isTopBarVisible,
            lanServerState = lanServerState,
            activeSlideLabel = activeSlide.screenType.label,
            sleepModeActive = sleepModeActive,
            touchLockEnabled = touchLockEnabled,
            batteryStatus = batteryStatus,
            isPowerSavingActive = isPowerSavingActive,
            onOpenIpGuide = {
                barInteractionNonce += 1
                onOpenIpGuide()
            },
            onToggleTouchLock = {
                if (!touchLockEnabled) {
                    lockTapCount = 0
                    onSetTouchLock(true)
                    isTopBarVisible = false
                    statusHint = "Barra bloqueada · Dê 5 toques na tela para abrir"
                } else {
                    lockTapCount = 0
                    onSetTouchLock(false)
                    barInteractionNonce += 1
                }
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

/**
 * Staged Slide Choreography:
 * Primary screen enters smoothly first, then each requested extra gadget animates in
 * one-by-one while the stage resizes seamlessly like a slide presentation.
 */
@Composable
private fun SlideStageLayout(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    settings: PanelSettings,
    sleepModeActive: Boolean,
    weatherState: WeatherUiState,
    satelliteState: SatelliteUiState,
    weatherSnapshot: WeatherSnapshot?,
    calendarEvents: List<CalendarEventEntity>,
    newsArticles: List<NewsArticleEntity>,
    newsRotationIndex: Int,
    isWide: Boolean,
    compactHeight: Boolean,
    onUpdateSatellitePrefs: (mapStyle: String?, zoomLevel: Int?) -> Unit = { _, _ -> }
) {
    val activeGadgets = remember(slide.gadgetIds) {
        slide.gadgetIds.mapNotNull { id -> SlideGadgetOption.entries.find { it.id == id } }
            .take(PanelSettings.MAX_GADGETS_PER_SLIDE)
    }
    var visibleGadgetCount by remember(slide.slot, slide.screenType, activeGadgets) {
        mutableIntStateOf(0)
    }

    LaunchedEffect(slide.slot, slide.screenType, activeGadgets) {
        visibleGadgetCount = 0
        if (activeGadgets.isNotEmpty()) {
            delay(500L)
            for (step in 1..activeGadgets.size) {
                visibleGadgetCount = step
                if (step < activeGadgets.size) delay(360L)
            }
        }
    }

    val shownGadgets = activeGadgets.take(visibleGadgetCount)
    val hasShownGadgets = shownGadgets.isNotEmpty()
    val position = slide.gadgetPosition

    val mainContent: @Composable (Modifier) -> Unit = { mod ->
        Box(
            modifier = mod.animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            contentAlignment = Alignment.Center
        ) {
            when (slide.screenType) {
                SlideScreenType.CLOCK_WEATHER -> {
                    ClockAndWeatherMainView(
                        slide = slide,
                        clock = clock,
                        showSeconds = settings.showSecondsInClock,
                        sleepModeActive = sleepModeActive,
                        weatherState = weatherState,
                        weatherSnapshot = weatherSnapshot,
                        isWide = isWide,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.WEATHER_ONLY -> {
                    WeatherOnlySlideContent(
                        slide = slide,
                        clock = clock,
                        weatherState = weatherState,
                        weatherSnapshot = weatherSnapshot,
                        sleepModeActive = sleepModeActive,
                        compactHeight = compactHeight,
                        hasSideGadgets = hasShownGadgets && (position == GadgetPosition.LEFT || position == GadgetPosition.RIGHT) && isWide
                    )
                }
                SlideScreenType.PHOTO_GIF -> {
                    PhotoGifSlideContent(
                        slide = slide,
                        clock = clock,
                        showSeconds = settings.showSecondsInClock,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.CALENDAR -> {
                    CalendarSlideContent(
                        clock = clock,
                        showSeconds = settings.showSecondsInClock,
                        calendarEvents = calendarEvents,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.CLOCK_ONLY -> {
                    StyledClockDisplay(
                        clock = clock,
                        style = slide.clockStyle,
                        showSeconds = settings.showSecondsInClock,
                        compactHeight = compactHeight,
                        showDate = true,
                        centered = true
                    )
                }
                SlideScreenType.TEXT_REMINDER -> {
                    TextReminderSlideContent(
                        slide = slide,
                        clock = clock,
                        compactHeight = compactHeight,
                        sleepModeActive = sleepModeActive
                    )
                }
                SlideScreenType.NEWS_LOCAL -> {
                    val cityLabel = settings.newsRegionQuery.ifBlank { weatherSnapshot?.cityName.orEmpty() }
                    NewsLocalSlideContent(
                        newsArticles = newsArticles,
                        rotationIndex = newsRotationIndex,
                        clock = clock,
                        cityLabel = cityLabel,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.SOLAR_LIVE -> {
                    SolarLiveSlideContent(
                        slide = slide,
                        clock = clock,
                        weatherSnapshot = weatherSnapshot,
                        sleepModeActive = sleepModeActive,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.SATELLITE_LIVE -> {
                    SatelliteLiveSlideContent(
                        slide = slide,
                        clock = clock,
                        satelliteState = satelliteState,
                        weatherSnapshot = weatherSnapshot,
                        sleepModeActive = sleepModeActive,
                        compactHeight = compactHeight,
                        mapStyle = settings.satelliteMapStyle,
                        zoomLevel = settings.satelliteZoomLevel,
                        windyModel = settings.windyModel,
                        onSelectMapStyle = { styleId -> onUpdateSatellitePrefs(styleId, null) },
                        onSelectZoomLevel = { z -> onUpdateSatellitePrefs(null, z) }
                    )
                }
                SlideScreenType.CIVIL_DEFENSE -> {
                    CivilDefenseSlideContent(
                        slide = slide,
                        clock = clock,
                        weatherState = weatherState,
                        weatherSnapshot = weatherSnapshot,
                        sleepModeActive = sleepModeActive,
                        compactHeight = compactHeight
                    )
                }
                SlideScreenType.WEATHER_INDICES -> {
                    WeatherIndicesSlideContent(
                        clock = clock,
                        weatherState = weatherState,
                        weatherSnapshot = weatherSnapshot,
                        sleepModeActive = sleepModeActive,
                        compactHeight = compactHeight
                    )
                }
            }
        }
    }

    val gadgetsHorizontal = position == GadgetPosition.TOP || position == GadgetPosition.BOTTOM || !isWide
    val gadgetSection: @Composable (Modifier) -> Unit = { mod ->
        SlideGadgetRack(
            gadgets = shownGadgets,
            horizontal = gadgetsHorizontal,
            clock = clock,
            showSeconds = settings.showSecondsInClock,
            weatherSnapshot = weatherSnapshot,
            calendarEvents = calendarEvents,
            newsArticles = newsArticles,
            newsRotationIndex = newsRotationIndex,
            sleepModeActive = sleepModeActive,
            modifier = mod
        )
    }

    if (activeGadgets.isEmpty()) {
        mainContent(Modifier.fillMaxSize())
        return
    }

    when {
        position == GadgetPosition.TOP || (!isWide && position != GadgetPosition.BOTTOM) -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnimatedVisibility(
                    visible = hasShownGadgets,
                    enter = fadeIn(tween(520)) + slideInVertically(tween(560, easing = SlowSilkyEasing)) { -it / 2 } + expandIn(tween(520)),
                    exit = fadeOut(tween(300)) + shrinkOut()
                ) {
                    gadgetSection(Modifier.fillMaxWidth())
                }
                mainContent(Modifier.weight(1f).fillMaxWidth())
            }
        }
        position == GadgetPosition.BOTTOM -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                mainContent(Modifier.weight(1f).fillMaxWidth())
                AnimatedVisibility(
                    visible = hasShownGadgets,
                    enter = fadeIn(tween(520)) + slideInVertically(tween(560, easing = SlowSilkyEasing)) { it / 2 } + expandIn(tween(520)),
                    exit = fadeOut(tween(300)) + shrinkOut()
                ) {
                    gadgetSection(Modifier.fillMaxWidth())
                }
            }
        }
        position == GadgetPosition.LEFT -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = hasShownGadgets,
                    enter = fadeIn(tween(540)) + slideInHorizontally(tween(580, easing = SlowSilkyEasing)) { -it / 2 } + expandIn(tween(540)),
                    exit = fadeOut(tween(300)) + shrinkOut(),
                    modifier = Modifier.weight(0.54f)
                ) {
                    gadgetSection(Modifier.fillMaxWidth())
                }
                mainContent(Modifier.weight(if (hasShownGadgets) 1.32f else 1f).fillMaxSize())
            }
        }
        else -> {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                mainContent(Modifier.weight(if (hasShownGadgets) 1.32f else 1f).fillMaxSize())
                AnimatedVisibility(
                    visible = hasShownGadgets,
                    enter = fadeIn(tween(540)) + slideInHorizontally(tween(580, easing = SlowSilkyEasing)) { it / 2 } + expandIn(tween(540)),
                    exit = fadeOut(tween(300)) + shrinkOut(),
                    modifier = Modifier.weight(0.54f)
                ) {
                    gadgetSection(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ClockAndWeatherMainView(
    slide: PanelSlideConfig,
    clock: ClockUiState,
    showSeconds: Boolean,
    sleepModeActive: Boolean,
    weatherState: WeatherUiState,
    weatherSnapshot: WeatherSnapshot?,
    isWide: Boolean,
    compactHeight: Boolean
) {
    val isOfflineFallback = weatherState is WeatherUiState.Error
    val isRefreshing = (weatherState as? WeatherUiState.Success)?.isRefreshing == true
    val updatedLabel = remember(weatherSnapshot?.updatedAtMillis, clock.use24HourFormat) {
        weatherSnapshot?.updatedAtMillis?.let {
            DateTimeUtils.formatClockWithPeriod(it, clock.use24HourFormat, showSeconds = false)
        }
    }

    val topCenteredLayout = !isWide || slide.clockStyle == ClockStyle.CLOCK_TOP_WEATHER_BOTTOM

    if (topCenteredLayout) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 14.dp, Alignment.CenterVertically)
        ) {
            StyledClockDisplay(
                clock = clock,
                style = slide.clockStyle,
                showSeconds = showSeconds,
                compactHeight = compactHeight,
                showDate = true,
                centered = true
            )
            WeatherStatusBadge(updatedLabel, isOfflineFallback, isRefreshing)
            SmartGlassCard(modifier = Modifier.fillMaxWidth().testTag("clean_home_weather_card")) {
                MainWeatherCardBody(
                    snapshot = weatherSnapshot,
                    weatherState = weatherState,
                    animated = slide.weatherAnimated && !sleepModeActive,
                    compactHeight = compactHeight
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(if (compactHeight) 14.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1.05f), verticalArrangement = Arrangement.Center) {
                StyledClockDisplay(
                    clock = clock,
                    style = slide.clockStyle,
                    showSeconds = showSeconds,
                    compactHeight = compactHeight,
                    showDate = true,
                    centered = false
                )
                Spacer(modifier = Modifier.height(12.dp))
                WeatherStatusBadge(updatedLabel, isOfflineFallback, isRefreshing)
            }

            SmartGlassCard(modifier = Modifier.weight(0.95f).testTag("clean_home_weather_card")) {
                MainWeatherCardBody(
                    snapshot = weatherSnapshot,
                    weatherState = weatherState,
                    animated = slide.weatherAnimated && !sleepModeActive,
                    compactHeight = compactHeight
                )
            }
        }
    }
}

@Composable
private fun WeatherStatusBadge(
    updatedLabel: String?,
    isOffline: Boolean,
    isRefreshing: Boolean
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isRefreshing) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = if (isOffline) Icons.Rounded.CloudOff else Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = if (isOffline) StatusWarning else StatusSuccess,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = when {
                    isOffline && updatedLabel != null -> "Modo salvo · $updatedLabel"
                    updatedLabel != null -> "Clima ao vivo · $updatedLabel"
                    else -> "Sincronizando clima..."
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MainWeatherCardBody(
    snapshot: WeatherSnapshot?,
    weatherState: WeatherUiState,
    animated: Boolean,
    compactHeight: Boolean
) {
    if (snapshot != null) {
        val statusText = remember(snapshot) { WeatherMapper.describeDetailedStatus(snapshot) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1.1f)
            ) {
                AnimatedWeatherIcon(
                    weatherCode = snapshot.weatherCode,
                    isDay = snapshot.isDay,
                    size = if (compactHeight) 52.dp else 68.dp,
                    animated = animated
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${snapshot.currentTempC.roundToInt()}°C",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = if (compactHeight) 36.sp else 46.sp,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(0.9f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = snapshot.cityName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Sensação ${snapshot.feelsLikeC.roundToInt()}°C",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        Spacer(modifier = Modifier.height(if (compactHeight) 10.dp else 14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricChip(Icons.Rounded.WaterDrop, "Umidade", "${snapshot.humidityPercent}%", Modifier.weight(1f))
            MetricChip(Icons.Rounded.Umbrella, "Chuva", "${snapshot.rainProbabilityNow}%", Modifier.weight(1f))
            MetricChip(Icons.Rounded.Air, "Vento", "${snapshot.windSpeedKmh.roundToInt()} km/h", Modifier.weight(1f))
        }
    } else if (weatherState is WeatherUiState.Loading) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text("Carregando clima...", style = MaterialTheme.typography.titleMedium)
        }
    } else {
        Text(
            text = "Aguardando atualização do clima via internet...",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
        )
    }
}
