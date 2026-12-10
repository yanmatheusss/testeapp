package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.prefs.DashboardLayoutStyle
import com.example.data.local.prefs.DashboardModuleId
import com.example.data.local.prefs.ModuleSize
import com.example.data.local.prefs.OrientationMode
import com.example.data.local.prefs.PanelSettings
import com.example.data.local.prefs.ThemeMode
import com.example.ui.components.ModuleCardHeader
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.AccentPalette
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: PanelSettings,
    onUpdateSettings: ((PanelSettings) -> PanelSettings) -> Unit,
    onSelectLayout: (DashboardLayoutStyle) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectAccent: (String) -> Unit,
    onSelectOrientation: (OrientationMode) -> Unit,
    onToggleModule: (DashboardModuleId) -> Unit,
    onSetModuleSize: (DashboardModuleId, ModuleSize) -> Unit,
    onMoveModule: (Int, Int) -> Unit,
    onOpenLanServer: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenAlexa: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val orderedModules = remember(settings.moduleConfigs) {
        settings.moduleConfigs.sortedBy { it.order }
    }

    val bootNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. Nota de Versão Beta 0.0.01
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Smart Deck · Beta 0.0.01", icon = Icons.Rounded.Info)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Nota da atualização: App passa para a versão Beta 0.0.01. Câmeras IP e Sites foram removidos para máxima estabilidade, economia de bateria e suporte a 5 telas rotativas pela Web LAN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Atalhos Rápidos
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Atalhos de Configuração", icon = Icons.Rounded.DashboardCustomize)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onOpenWeather, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Cloud, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Cidade")
                    }
                    OutlinedButton(onClick = onOpenAlexa, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Home, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("Conta Amazon")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenLanServer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Abrir Servidor Web LAN (Configurar pelo PC)")
                }
            }
        }

        // 2. Dashboard Layout
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Layout do Painel", icon = Icons.Rounded.DashboardCustomize)
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardLayoutStyle.entries.forEach { layout ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (settings.dashboardLayout == layout) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectLayout(layout) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(layout.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    layout.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Reorder, Toggle & Resize Modules (Supports Long-press Drag OR Up/Down Arrows)
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(
                    title = "Módulos do Dashboard (Arrastar / Tamanho)",
                    icon = Icons.Rounded.DragIndicator
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Segure e arraste ou use as setas para reordenar. Ative/desative e escolha o tamanho de cada cartão.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    orderedModules.forEachIndexed { index, cfg ->
                        var dragAccumulator by remember { mutableFloatStateOf(0f) }
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(index, orderedModules.size) {
                                    detectDragGesturesAfterLongPress(
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragAccumulator += dragAmount.y
                                            if (dragAccumulator > 70f && index < orderedModules.lastIndex) {
                                                onMoveModule(index, index + 1)
                                                dragAccumulator = 0f
                                            } else if (dragAccumulator < -70f && index > 0) {
                                                onMoveModule(index, index - 1)
                                                dragAccumulator = 0f
                                            }
                                        },
                                        onDragEnd = { dragAccumulator = 0f },
                                        onDragCancel = { dragAccumulator = 0f }
                                    )
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DragIndicator,
                                            contentDescription = "Arrastar",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(cfg.moduleId.label, style = MaterialTheme.typography.titleSmall)
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onMoveModule(index, index - 1) },
                                            enabled = index > 0,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Mover para cima", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { onMoveModule(index, index + 1) },
                                            enabled = index < orderedModules.lastIndex,
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Mover para baixo", modifier = Modifier.size(16.dp))
                                        }
                                        Switch(
                                            checked = cfg.enabled,
                                            onCheckedChange = { onToggleModule(cfg.moduleId) }
                                        )
                                    }
                                }

                                if (cfg.enabled) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ModuleSize.entries.forEach { sz ->
                                            FilterChip(
                                                selected = cfg.size == sz,
                                                onClick = { onSetModuleSize(cfg.moduleId, sz) },
                                                label = { Text(sz.label, style = MaterialTheme.typography.labelSmall) }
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

        // 4. Theme & Accent Colors
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Aparência e Cores", icon = Icons.Rounded.Palette)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Tema", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Cor de destaque", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(AccentPalette.entries) { palette ->
                        val selected = settings.accentPaletteId == palette.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectAccent(palette.id) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.darkPrimary)
                                    .then(
                                        if (selected) Modifier.border(3.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(palette.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 5. Permanent Panel Mode (Always-On, Burn-in, Brightness, Night Mode, Boot, Orientation, Refresh)
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Modo Painel Permanente", icon = Icons.Rounded.ScreenLockPortrait)
                Spacer(modifier = Modifier.height(10.dp))

                SettingsSwitchRow(
                    title = "Manter tela ligada continuamente",
                    subtitle = "Impede o aparelho de apagar a tela no painel",
                    checked = settings.keepScreenOn,
                    testTag = "switch_keep_screen_on",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(keepScreenOn = v) } }
                )
                SettingsSwitchRow(
                    title = "Ocultar barras do sistema (Tela cheia)",
                    subtitle = "Esconde barra de status e navegação automaticamente",
                    checked = settings.hideSystemBars,
                    testTag = "switch_hide_bars",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideSystemBars = v) } }
                )
                SettingsSwitchRow(
                    title = "Proteção contra burn-in (OLED)",
                    subtitle = "Desloca discretamente os elementos periodicamente",
                    checked = settings.burnInProtection,
                    testTag = "switch_burn_in",
                    onCheckedChange = { v -> onUpdateSettings { it.copy(burnInProtection = v) } }
                )
                SettingsSwitchRow(
                    title = "Exibir segundos no relógio",
                    subtitle = "Atualização segundo a segundo no painel principal",
                    checked = settings.showSecondsInClock,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showSecondsInClock = v) } }
                )
                SettingsSwitchRow(
                    title = "Iniciar ao ligar o aparelho",
                    subtitle = "Dispara abertura/notificação ao completar o boot",
                    checked = settings.autoStartOnBoot,
                    onCheckedChange = { v ->
                        if (v && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) bootNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateSettings { it.copy(autoStartOnBoot = v) }
                    }
                )
                SettingsSwitchRow(
                    title = "Recuperação automática pós-falha",
                    subtitle = "Reinicia o painel automaticamente após erro fatal",
                    checked = settings.crashRecoveryEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(crashRecoveryEnabled = v) } }
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text("Orientação da tela", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrientationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.orientationMode == mode,
                            onClick = { onSelectOrientation(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Intervalo de atualização automática", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(1, 5, 15, 30)) { mins ->
                        FilterChip(
                            selected = settings.refreshIntervalMinutes == mins,
                            onClick = { onUpdateSettings { it.copy(refreshIntervalMinutes = mins) } },
                            label = { Text("$mins min") }
                        )
                    }
                }
            }
        }

        // 6. Brightness & Auto Night Mode
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Brilho e Modo Noturno Automático", icon = Icons.Rounded.Brightness6)
                Spacer(modifier = Modifier.height(10.dp))

                val isAutoBrightness = settings.brightnessLevel < 0f
                SettingsSwitchRow(
                    title = "Brilho automático do sistema",
                    subtitle = "Desative para controlar o brilho fixo no painel",
                    checked = isAutoBrightness,
                    onCheckedChange = { auto ->
                        onUpdateSettings { it.copy(brightnessLevel = if (auto) -1f else 0.7f) }
                    }
                )

                if (!isAutoBrightness) {
                    Text(
                        text = "Brilho manual: ${(settings.brightnessLevel * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = settings.brightnessLevel.coerceIn(0.05f, 1f),
                        onValueChange = { v -> onUpdateSettings { it.copy(brightnessLevel = v) } },
                        valueRange = 0.05f..1f
                    )
                }

                SettingsSwitchRow(
                    title = "Modo noturno automático",
                    subtitle = "Reduz brilho e ativa fundo OLED ultraescuro à noite",
                    checked = settings.autoNightMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoNightMode = v) } }
                )

                if (settings.autoNightMode) {
                    Text(
                        text = "Início: ${settings.nightStartHour}:00 · Fim: ${settings.nightEndHour}:00",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hora início", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = settings.nightStartHour.toFloat(),
                                onValueChange = { h -> onUpdateSettings { it.copy(nightStartHour = h.roundToInt()) } },
                                valueRange = 18f..23f,
                                steps = 4
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hora fim", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = settings.nightEndHour.toFloat(),
                                onValueChange = { h -> onUpdateSettings { it.copy(nightEndHour = h.roundToInt()) } },
                                valueRange = 4f..9f,
                                steps = 4
                            )
                        }
                    }
                }
            }
        }

        // 7. Installation & Configuration Guide
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Guia Beta 0.0.01", icon = Icons.Rounded.Info)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = """
                        1. Servidor Web LAN (PC): Ao abrir o app, um servidor local é criado na rede Wi-Fi. Abra o IP:porta no computador e confirme o acesso para configurar as 5 telas rotativas, relógios, fotos/GIF e gadgets.
                        2. Clima (Open-Meteo): Atualizado a cada 1 minuto com internet obrigatória e salvo localmente ao fechar o app.
                        3. Alexa & Conta Amazon: Vincule sua conta Amazon LWA para puxar nome/e-mail e controlar dispositivos ativos direto na Tela 5.
                        4. Painel Permanente: Tela cheia imersiva sem desligar o display e loop de relógio otimizado para gastar o mínimo de bateria.
                    """.trimIndent(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}
