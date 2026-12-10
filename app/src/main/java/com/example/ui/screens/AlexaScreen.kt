package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Power
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.prefs.PanelSettings
import com.example.data.remote.alexa.SmartDeviceType
import com.example.data.remote.alexa.SmartHomeDevice
import com.example.data.repository.AlexaConnectionState
import com.example.ui.components.ModuleCardHeader
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun AlexaScreen(
    settings: PanelSettings,
    alexaState: AlexaConnectionState,
    buildLwaUrl: (String) -> String,
    onSaveConfig: (clientId: String, apiBaseUrl: String, accessToken: String, userLabel: String) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshDevices: () -> Unit,
    onToggleDevicePower: (SmartHomeDevice) -> Unit,
    onSetDeviceBrightness: (SmartHomeDevice, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var clientId by remember(settings.alexaClientId) { mutableStateOf(settings.alexaClientId) }
    var apiBaseUrl by remember(settings.alexaApiBaseUrl) { mutableStateOf(settings.alexaApiBaseUrl) }
    var accessToken by remember(settings.alexaAccessToken) { mutableStateOf(settings.alexaAccessToken) }
    var userLabel by remember(settings.alexaUserLabel) { mutableStateOf(settings.alexaUserLabel) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Architecture & Status Banner
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(
                    title = "Integração Amazon Alexa & Casa Inteligente",
                    icon = Icons.Rounded.Home,
                    actionLabel = "Atualizar",
                    onActionClick = onRefreshDevices
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Conecte sua conta Amazon (Login with Amazon) para puxar seu perfil automaticamente e controlar dispositivos Alexa Smart Home na Tela 5 do painel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (settings.amazonAccountName.isNotBlank() || settings.amazonAccountEmail.isNotBlank()) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Conta Amazon: ${settings.amazonAccountName.ifBlank { "Conectada" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (settings.amazonAccountEmail.isNotBlank()) {
                                Text(
                                    text = settings.amazonAccountEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                when (alexaState) {
                    is AlexaConnectionState.Disconnected -> {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusWarning.copy(alpha = 0.14f),
                            contentColor = StatusWarning
                        ) {
                            Text(
                                text = "Status: Não conectado. Insira seu LWA Client ID e clique em Login Amazon ou cole o Token LWA para puxar sua conta Amazon.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusWarning,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    is AlexaConnectionState.AccountReadyNoEndpoint -> {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusWarning.copy(alpha = 0.14f),
                            contentColor = StatusWarning
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Conta Amazon conectada! Preencha abaixo a URL do gateway Smart Home para listar e ativar seus dispositivos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = onDisconnect, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Rounded.LinkOff,
                                        contentDescription = "Desconectar conta Amazon",
                                        tint = StatusDanger
                                    )
                                }
                            }
                        }
                    }
                    is AlexaConnectionState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Sincronizando conta Amazon e dispositivos...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is AlexaConnectionState.Connected -> {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusSuccess.copy(alpha = 0.14f),
                            contentColor = StatusSuccess
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Conectado · ${alexaState.devices.size} dispositivo(s) reais",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StatusSuccess
                                )
                                IconButton(onClick = onDisconnect, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Rounded.LinkOff,
                                        contentDescription = "Desconectar Alexa",
                                        tint = StatusDanger
                                    )
                                }
                            }
                        }
                    }
                    is AlexaConnectionState.Error -> {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = StatusDanger.copy(alpha = 0.14f),
                            contentColor = StatusDanger
                        ) {
                            Text(
                                text = alexaState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Credentials / LWA Configuration
        item {
            SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Credenciais LWA & Endpoint Smart Home", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = apiBaseUrl,
                    onValueChange = { apiBaseUrl = it },
                    label = { Text("URL Base da API Smart Home / Skill Bridge") },
                    placeholder = { Text("https://api.seudominio.com/alexa/") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alexa_endpoint_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = clientId,
                    onValueChange = { clientId = it },
                    label = { Text("Amazon LWA Client ID (Opcional para OAuth)") },
                    placeholder = { Text("amzn1.application-oa2-client.xxx") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alexa_client_id_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = accessToken,
                    onValueChange = { accessToken = it },
                    label = { Text("Bearer / LWA Access Token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alexa_token_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = userLabel,
                    onValueChange = { userLabel = it },
                    label = { Text("Identificação da Conta / Residência") },
                    placeholder = { Text("Ex: Casa Principal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onSaveConfig(clientId, apiBaseUrl, accessToken, userLabel) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("alexa_save_config_button")
                    ) {
                        Text("Salvar e Conectar")
                    }

                    OutlinedButton(
                        onClick = {
                            if (clientId.isNotBlank()) {
                                val url = buildLwaUrl(clientId)
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                runCatching { context.startActivity(intent) }
                            }
                        },
                        enabled = clientId.isNotBlank(),
                        modifier = Modifier.testTag("alexa_lwa_oauth_button")
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Login Amazon")
                    }
                }
            }
        }

        // Real Devices List when connected
        if (alexaState is AlexaConnectionState.Connected) {
            if (alexaState.devices.isEmpty()) {
                item {
                    SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Nenhum dispositivo retornado pelo endpoint configurado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(alexaState.devices, key = { it.id }) { device ->
                    SmartDeviceControlCard(
                        device = device,
                        onTogglePower = { onToggleDevicePower(device) },
                        onBrightnessChange = { level -> onSetDeviceBrightness(device, level) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartDeviceControlCard(
    device: SmartHomeDevice,
    onTogglePower: () -> Unit,
    onBrightnessChange: (Int) -> Unit
) {
    var sliderValue by remember(device.brightness) {
        mutableFloatStateOf((device.brightness ?: 100).toFloat())
    }

    SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when (device.type) {
                        SmartDeviceType.LIGHT -> Icons.Rounded.Lightbulb
                        SmartDeviceType.THERMOSTAT, SmartDeviceType.SENSOR -> Icons.Rounded.Thermostat
                        else -> Icons.Rounded.Power
                    },
                    contentDescription = null,
                    tint = if (device.isOn) StatusWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
                Column {
                    Text(device.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = buildString {
                            append(device.room)
                            append(" · ")
                            append(if (device.isOnline) "Online" else "Offline")
                            device.temperatureC?.let { append(" · ${String.format("%.1f", it)}°C") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (device.isOnline) StatusSuccess else StatusDanger
                    )
                }
            }
            if (device.supportsPowerControl) {
                Switch(
                    checked = device.isOn,
                    onCheckedChange = { onTogglePower() }
                )
            }
        }

        if (device.supportsBrightness) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Brilho ${sliderValue.roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    onValueChangeFinished = { onBrightnessChange(sliderValue.roundToInt()) },
                    valueRange = 0f..100f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
