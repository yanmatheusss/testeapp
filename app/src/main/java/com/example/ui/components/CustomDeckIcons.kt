package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.server.LanServerPhase
import com.example.data.remote.server.LanServerState
import com.example.system.BatteryStatus
import com.example.ui.theme.LocalSmartDeckColors
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

private val TopBarEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Custom sculpted Calendar page emblem displaying today's day number clearly.
 */
@Composable
fun CalendarEmblemIcon(
    dayNumber: Int,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val bodySurface = if (LocalSmartDeckColors.current.isLightSurface) {
        Color(0xFFFFFFFF)
    } else {
        Color(0xFF152036)
    }
    val borderCol = accentColor.copy(alpha = 0.65f)
    val textCol = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cardTop = h * 0.14f
            val cardH = h - cardTop
            val corner = CornerRadius(w * 0.24f, w * 0.24f)

            // Main rounded page body
            drawRoundRect(
                color = bodySurface,
                topLeft = Offset(w * 0.04f, cardTop),
                size = Size(w * 0.92f, cardH * 0.94f),
                cornerRadius = corner
            )
            // Colored header ribbon
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(accentColor, accentColor.copy(alpha = 0.78f))
                ),
                topLeft = Offset(w * 0.04f, cardTop),
                size = Size(w * 0.92f, cardH * 0.30f),
                cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
            )
            // Outer crisp frame
            drawRoundRect(
                color = borderCol,
                topLeft = Offset(w * 0.04f, cardTop),
                size = Size(w * 0.92f, cardH * 0.94f),
                cornerRadius = corner,
                style = Stroke(width = w * 0.05f)
            )
            // Twin binding pins at top
            drawLine(
                color = textCol.copy(alpha = 0.85f),
                start = Offset(w * 0.31f, h * 0.05f),
                end = Offset(w * 0.31f, h * 0.22f),
                strokeWidth = w * 0.085f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = textCol.copy(alpha = 0.85f),
                start = Offset(w * 0.69f, h * 0.05f),
                end = Offset(w * 0.69f, h * 0.22f),
                strokeWidth = w * 0.085f,
                cap = StrokeCap.Round
            )
        }
        Text(
            text = dayNumber.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = (size.value * 0.40f).sp,
                fontFeatureSettings = "tnum"
            ),
            color = textCol,
            modifier = Modifier.padding(top = size * 0.26f)
        )
    }
}

/**
 * Custom sculpted Newspaper/Editorial emblem for the local news block.
 */
@Composable
fun NewsEmblemIcon(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val sheetBg = if (LocalSmartDeckColors.current.isLightSurface) Color(0xFFFFFFFF) else Color(0xFF17223B)
    val lineCol = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Back folded flap
        drawRoundRect(
            color = accentColor.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.16f, h * 0.16f),
            size = Size(w * 0.76f, h * 0.76f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        // Main sheet
        drawRoundRect(
            color = sheetBg,
            topLeft = Offset(w * 0.06f, h * 0.08f),
            size = Size(w * 0.78f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.75f),
            topLeft = Offset(w * 0.06f, h * 0.08f),
            size = Size(w * 0.78f, h * 0.78f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
            style = Stroke(width = w * 0.05f)
        )
        // Photo thumbnail block
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w * 0.16f, h * 0.22f),
            size = Size(w * 0.26f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.07f, w * 0.07f)
        )
        // Headline bars
        drawLine(lineCol, Offset(w * 0.49f, h * 0.27f), Offset(w * 0.74f, h * 0.27f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
        drawLine(lineCol, Offset(w * 0.49f, h * 0.43f), Offset(w * 0.74f, h * 0.43f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        drawLine(lineCol, Offset(w * 0.16f, h * 0.61f), Offset(w * 0.74f, h * 0.61f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
        drawLine(lineCol.copy(alpha = 0.5f), Offset(w * 0.16f, h * 0.73f), Offset(w * 0.60f, h * 0.73f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    }
}

/**
 * Custom sculpted Clock emblem for mini-clock gadgets & headers.
 */
@Composable
fun ClockEmblemIcon(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val faceBg = if (LocalSmartDeckColors.current.isLightSurface) Color.White else Color(0xFF152036)
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = faceBg, radius = r * 0.88f, center = c)
        drawCircle(color = accentColor, radius = r * 0.88f, center = c, style = Stroke(width = r * 0.16f))
        // Hands (10:10 iconic angle)
        drawLine(accentColor, c, Offset(c.x - r * 0.30f, c.y - r * 0.24f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
        drawLine(accentColor, c, Offset(c.x + r * 0.38f, c.y - r * 0.34f), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
        drawCircle(color = accentColor, radius = r * 0.13f, center = c)
    }
}

/**
 * Custom Defense Civil alert shield emblem.
 */
@Composable
fun CivilDefenseShieldIcon(
    isSevere: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val shieldFill = if (isSevere) Color(0xFFDC2626) else Color(0xFFEA580C)
    val accent = Color(0xFFFEF08A)
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            lineTo(w * 0.90f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.58f)
            quadraticTo(w * 0.72f, h * 0.84f, w * 0.50f, h * 0.94f)
            quadraticTo(w * 0.28f, h * 0.84f, w * 0.14f, h * 0.58f)
            lineTo(w * 0.10f, h * 0.22f)
            close()
        }
        drawPath(path, shieldFill)
        drawPath(path, Color.White.copy(alpha = 0.45f), style = Stroke(width = w * 0.055f))
        // Exclamation mark
        drawLine(
            color = accent,
            start = Offset(w * 0.50f, h * 0.30f),
            end = Offset(w * 0.50f, h * 0.58f),
            strokeWidth = w * 0.12f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = accent,
            radius = w * 0.065f,
            center = Offset(w * 0.50f, h * 0.73f)
        )
    }
}

/**
 * Hidden top overlay bar that slides down from the top on tap, displaying:
 * Left: Web LAN IP & connection status (opens IP guide)
 * Center: Touch Lock button (prevents accidental touches from sliding the bar down)
 * Right: Active slide name (+ Sleep Mode indicator when active)
 */
@Composable
fun HiddenSlidingTopBar(
    visible: Boolean,
    lanServerState: LanServerState,
    activeSlideLabel: String,
    sleepModeActive: Boolean,
    touchLockEnabled: Boolean,
    onOpenIpGuide: () -> Unit,
    onToggleTouchLock: () -> Unit,
    modifier: Modifier = Modifier,
    batteryStatus: BatteryStatus? = null,
    isPowerSavingActive: Boolean = false
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            animationSpec = tween(durationMillis = 380, easing = TopBarEase),
            initialOffsetY = { -it - 48 }
        ) + fadeIn(tween(durationMillis = 240)),
        exit = slideOutVertically(
            animationSpec = tween(durationMillis = 340, easing = TopBarEase),
            targetOffsetY = { -it - 48 }
        ) + fadeOut(tween(durationMillis = 220)),
        modifier = modifier
    ) {
        val barBg = when {
            sleepModeActive -> Color(0xFF060709).copy(alpha = 0.94f)
            LocalSmartDeckColors.current.isLightSurface -> Color(0xFF0F172A).copy(alpha = 0.88f)
            else -> Color(0xFF091120).copy(alpha = 0.90f)
        }
        val barBorder = if (sleepModeActive) {
            Color(0xFF78350F).copy(alpha = 0.55f)
        } else {
            Color.White.copy(alpha = 0.22f)
        }

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = barBg,
            border = BorderStroke(1.dp, barBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("hidden_sliding_top_bar")
        ) {
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val compactBar = maxWidth < 430.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (compactBar) 6.dp else 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // LEFT: IP & Connection badge
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        AdaptiveConnectionBadge(
                            lanServerState = lanServerState,
                            sleepModeActive = sleepModeActive,
                            compact = compactBar,
                            onClick = onOpenIpGuide
                        )
                    }

                    // CENTER: Touch Lock button (Cadeado)
                    Box(
                        modifier = Modifier.padding(horizontal = if (compactBar) 4.dp else 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        TopBarLockButton(
                            locked = touchLockEnabled,
                            sleepModeActive = sleepModeActive,
                            compact = compactBar,
                            onClick = onToggleTouchLock
                        )
                    }

                    // RIGHT: Battery pill (discreet) + Active Slide Name
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (batteryStatus != null) {
                            TopBarBatteryPill(
                                batteryStatus = batteryStatus,
                                isPowerSavingActive = isPowerSavingActive,
                                sleepModeActive = sleepModeActive,
                                compact = compactBar
                            )
                        }
                        TopBarSlideNamePill(
                            slideLabel = activeSlideLabel,
                            sleepModeActive = sleepModeActive,
                            compact = compactBar
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBarBatteryPill(
    batteryStatus: BatteryStatus,
    isPowerSavingActive: Boolean,
    sleepModeActive: Boolean,
    compact: Boolean
) {
    val tint = when {
        sleepModeActive -> Color(0xFFD97706)
        batteryStatus.isCharging -> StatusSuccess
        isPowerSavingActive || batteryStatus.percent <= 20 -> StatusWarning
        else -> Color(0xFFE2E8F0)
    }
    val bg = when {
        sleepModeActive -> Color(0xFF0D1016).copy(alpha = 0.90f)
        isPowerSavingActive -> StatusWarning.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.10f)
    }
    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.36f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag("top_bar_battery_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (batteryStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                contentDescription = if (batteryStatus.isCharging) "Carregando ${batteryStatus.percent}%" else "Bateria ${batteryStatus.percent}%",
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (isPowerSavingActive && !compact) "${batteryStatus.percent}% Eco" else "${batteryStatus.percent}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = tint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun TopBarLockButton(
    locked: Boolean,
    sleepModeActive: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    val bgTarget = when {
        locked && sleepModeActive -> Color(0xFF78350F).copy(alpha = 0.45f)
        locked -> StatusWarning.copy(alpha = 0.24f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val fgTarget = when {
        sleepModeActive -> Color(0xFFD97706)
        locked -> StatusWarning
        else -> Color(0xFFF8FAFC)
    }
    val borderTarget = when {
        locked -> fgTarget.copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.22f)
    }

    val bgColor by animateColorAsState(bgTarget, tween(300), label = "lock_btn_bg")
    val fgColor by animateColorAsState(fgTarget, tween(300), label = "lock_btn_fg")
    val borderColor by animateColorAsState(borderTarget, tween(300), label = "lock_btn_border")

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("touch_lock_button")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 14.dp,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = if (locked) {
                    "Toques bloqueados. Toque para destravar"
                } else {
                    "Bloquear toques na tela com cadeado"
                },
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            if (!compact) {
                Text(
                    text = if (locked) "Bloqueado" else "Bloquear",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun TopBarSlideNamePill(
    slideLabel: String,
    sleepModeActive: Boolean,
    compact: Boolean = false
) {
    val pillBg = if (sleepModeActive) {
        Color(0xFF0D1016).copy(alpha = 0.90f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }
    val pillFg = if (sleepModeActive) Color(0xFFD97706) else Color(0xFFE2E8F0)

    Surface(
        shape = CircleShape,
        color = pillBg,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 42.dp)
            .testTag("top_bar_slide_name")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 9.dp else 12.dp,
                vertical = 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (sleepModeActive) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
                    contentDescription = "Modo Dormir ativo",
                    tint = pillFg,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = slideLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = pillFg,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Adaptive Web LAN / Wi-Fi indicator button that guarantees high contrast
 * on dark, light, dynamic moving colors, weather gradients, and sleep mode—while
 * keeping a 48dp touch target and showing the local IP clearly.
 */
@Composable
fun AdaptiveConnectionBadge(
    lanServerState: LanServerState,
    sleepModeActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val extra = LocalSmartDeckColors.current
    val isLight = extra.isLightSurface && !sleepModeActive

    val bgTarget = when {
        sleepModeActive -> Color(0xFF0A0C10).copy(alpha = 0.88f)
        isLight -> Color(0xFF0F172A).copy(alpha = 0.88f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val borderTarget = when {
        sleepModeActive -> Color(0xFF78350F).copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.24f)
    }
    val fgTarget = when {
        sleepModeActive -> Color(0xFFD97706)
        else -> Color(0xFFF8FAFC)
    }
    val dotColor = when (lanServerState.phase) {
        LanServerPhase.RUNNING -> if (sleepModeActive) Color(0xFF15803D) else StatusSuccess
        LanServerPhase.NO_WIFI -> StatusDanger
        LanServerPhase.STARTING -> StatusWarning
        LanServerPhase.ERROR -> StatusDanger
    }

    val bgColor by animateColorAsState(bgTarget, tween(450), label = "conn_bg")
    val borderColor by animateColorAsState(borderTarget, tween(450), label = "conn_border")
    val fgColor by animateColorAsState(fgTarget, tween(450), label = "conn_fg")

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        contentColor = fgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("dashboard_discreet_button")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 12.dp,
                vertical = 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                drawCircle(color = dotColor)
            }
            Icon(
                imageVector = if (lanServerState.phase == LanServerPhase.NO_WIFI) {
                    Icons.Rounded.WifiOff
                } else {
                    Icons.Rounded.Wifi
                },
                contentDescription = "Ver endereço Web LAN e conexão",
                tint = fgColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = lanServerState.ipAddress.ifBlank {
                    if (lanServerState.phase == LanServerPhase.NO_WIFI) "Sem Wi-Fi" else "127.0.0.1"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
