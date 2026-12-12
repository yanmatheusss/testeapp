package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.server.LanServerPhase
import com.example.data.remote.server.LanServerState
import com.example.ui.components.AutoFitSingleLineText
import com.example.ui.components.ModuleCardHeader
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanServerScreen(
    lanServerState: LanServerState,
    sleepModeActive: Boolean = false,
    hasWriteBrightnessPermission: Boolean = true,
    onRequestWriteBrightnessPermission: () -> Unit = {},
    onRefreshIp: () -> Unit,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(copiedFeedback) {
        if (copiedFeedback) {
            delay(2500L)
            copiedFeedback = false
        }
    }

    val statusColor by animateColorAsState(
        targetValue = when (lanServerState.phase) {
            LanServerPhase.STARTING -> StatusWarning
            LanServerPhase.RUNNING -> StatusSuccess
            LanServerPhase.NO_WIFI -> StatusWarning
            LanServerPhase.ERROR -> StatusDanger
        },
        label = "lan_status_color"
    )

    val phaseTitle = when (lanServerState.phase) {
        LanServerPhase.STARTING -> "Abrindo endereço na rede..."
        LanServerPhase.RUNNING -> "IP de Configuração Web Pronto"
        LanServerPhase.NO_WIFI -> "Conecte o aparelho no Wi-Fi"
        LanServerPhase.ERROR -> "Erro ao abrir porta local"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToDashboard,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .height(48.dp)
                        .testTag("back_to_dashboard_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Voltar ao Painel")
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(
                            text = "Beta 1.3.5 · Painel completo na rede",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            SmartGlassCard(
                allowBackdropOverride = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lan_server_status_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (lanServerState.phase == LanServerPhase.STARTING) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = statusColor)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                        }
                        Column {
                            Text(text = phaseTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Configure todas as telas e o visual pelo navegador do computador ou outro celular:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Icon(
                        imageVector = if (lanServerState.phase == LanServerPhase.NO_WIFI) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "DIGITE ESTE ENDEREÇO NO NAVEGADOR DO PC OU CELULAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AutoFitSingleLineText(
                            text = lanServerState.webUrl,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxFontSize = 26.sp,
                            minFontSize = 15.sp,
                            modifier = Modifier.fillMaxWidth().testTag("lan_server_url_text")
                        )
                        Text(
                            text = "IP: ${lanServerState.ipAddress.ifBlank { "127.0.0.1" }} · Porta: ${lanServerState.port}" +
                                if (sleepModeActive) " · Modo Dormir Ativo" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(lanServerState.webUrl))
                            copiedFeedback = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("lan_copy_url_button")
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (copiedFeedback) "Endereço Copiado!" else "Copiar Endereço IP")
                    }

                    OutlinedButton(
                        onClick = onRefreshIp,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("lan_refresh_ip_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Atualizar IP", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Atualizar IP")
                    }
                }
            }
        }

        if (!hasWriteBrightnessPermission) {
            item {
                SmartGlassCard(allowBackdropOverride = false, modifier = Modifier.fillMaxWidth()) {
                    ModuleCardHeader(title = "Permissão para Brilho Automático (Modo Dormir)", icon = Icons.Rounded.Info)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "O Smart Deck já reduz o brilho da janela e escurece os gadgets durante o Modo Dormir. Se desejar permitir que ele reduza também o brilho do sistema Android à noite, autorize abaixo:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRequestWriteBrightnessPermission,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Permitir Ajuste de Brilho do Sistema")
                    }
                }
            }
        }

        item {
            SmartGlassCard(allowBackdropOverride = false, modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Como Configurar Tudo pela Web", icon = Icons.Rounded.Info)
                Spacer(modifier = Modifier.height(10.dp))
                StepItem(
                    number = "1",
                    title = "Conecte na mesma rede Wi-Fi",
                    desc = "Deixe o celular e o computador (ou outro celular) conectados no mesmo Wi-Fi com internet ativa."
                )
                StepItem(
                    number = "2",
                    title = "Abra o endereço acima no navegador",
                    desc = "Digite ${lanServerState.webUrl} na barra de endereços. A página é simples, intuitiva e funciona no PC e no celular."
                )
                StepItem(
                    number = "3",
                    title = "Escolha telas, satélite ao vivo e estilo sem barra",
                    desc = "Ative Clima com Defesa Civil e Windy, Satélite Infravermelho (atualizado a cada 5 min), Relógios, Fotos sem corte, Lembretes, Notícias, opção sem barra translúcida e Cores em Movimento."
                )
                StepItem(
                    number = "4",
                    title = "Salve e deixe rodando com economia de bateria",
                    desc = "Ao clicar em \"Salvar Tudo no Celular\" na página Web, tudo atualiza na hora com gasto reduzido de energia."
                )
            }
        }

        item {
            SmartGlassCard(allowBackdropOverride = false, modifier = Modifier.fillMaxWidth()) {
                ModuleCardHeader(title = "Última Sincronização Recebida", icon = Icons.Rounded.Computer)
                Spacer(modifier = Modifier.height(8.dp))
                val lastSyncMs = lanServerState.lastSyncFromPcMs
                val syncTime = remember(lastSyncMs) {
                    lastSyncMs?.let {
                        SimpleDateFormat("dd/MM/yyyy 'às' HH:mm:ss", Locale("pt", "BR")).format(Date(it))
                    }
                }
                Text(
                    text = lanServerState.lastSyncMessage
                        ?: "Aguardando configurações enviadas pela página Web.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (lastSyncMs != null) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (syncTime != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recebido em $syncTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StepItem(
    number: String,
    title: String,
    desc: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(number, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
