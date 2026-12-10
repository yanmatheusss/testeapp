package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.DateTimeUtils
import com.example.core.SimpleDateKey
import com.example.data.local.entity.CalendarEventEntity
import com.example.ui.components.ModuleCardHeader
import com.example.ui.components.SmartGlassCard
import com.example.ui.theme.StatusDanger
import com.example.ui.viewmodel.CalendarDisplayMode
import java.util.Calendar

@Composable
fun CalendarScreen(
    events: List<CalendarEventEntity>,
    selectedDate: SimpleDateKey,
    displayMode: CalendarDisplayMode,
    syncMessage: String?,
    onSelectDate: (SimpleDateKey) -> Unit,
    onChangeDisplayMode: (CalendarDisplayMode) -> Unit,
    onSaveEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (CalendarEventEntity) -> Unit,
    onImportDeviceCalendar: () -> Unit,
    onClearSyncMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = SimpleDateKey.today()
    var visibleMonthYear by remember { mutableStateOf(today.year to today.month) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }

    val readCalendarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onImportDeviceCalendar()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    val dayEvents = remember(events, selectedDate) {
        events.filter { SimpleDateKey.fromMillis(it.dateMillis) == selectedDate }
            .sortedBy { it.startTime }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Controls & Sync Card
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = displayMode == CalendarDisplayMode.MONTHLY,
                                onClick = { onChangeDisplayMode(CalendarDisplayMode.MONTHLY) },
                                label = { Text("Mensal") }
                            )
                            FilterChip(
                                selected = displayMode == CalendarDisplayMode.WEEKLY,
                                onClick = { onChangeDisplayMode(CalendarDisplayMode.WEEKLY) },
                                label = { Text("Semanal") }
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.READ_CALENDAR
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onImportDeviceCalendar()
                                else readCalendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            modifier = Modifier.testTag("sync_google_calendar_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Google Agenda")
                        }
                    }

                    if (!syncMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = syncMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Fechar",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.clickable(onClick = onClearSyncMessage)
                            )
                        }
                    }
                }
            }

            // Calendar Grid Card
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            if (displayMode == CalendarDisplayMode.MONTHLY) {
                                val cal = Calendar.getInstance().apply {
                                    set(visibleMonthYear.first, visibleMonthYear.second, 1)
                                    add(Calendar.MONTH, -1)
                                }
                                visibleMonthYear = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
                            } else {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = selectedDate.toEpochDayStartMillis()
                                    add(Calendar.DAY_OF_MONTH, -7)
                                }
                                val next = SimpleDateKey.fromMillis(cal.timeInMillis)
                                onSelectDate(next)
                                visibleMonthYear = next.year to next.month
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Anterior")
                        }

                        Text(
                            text = DateTimeUtils.formatMonthYear(visibleMonthYear.first, visibleMonthYear.second),
                            style = MaterialTheme.typography.titleLarge
                        )

                        IconButton(onClick = {
                            if (displayMode == CalendarDisplayMode.MONTHLY) {
                                val cal = Calendar.getInstance().apply {
                                    set(visibleMonthYear.first, visibleMonthYear.second, 1)
                                    add(Calendar.MONTH, 1)
                                }
                                visibleMonthYear = cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
                            } else {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = selectedDate.toEpochDayStartMillis()
                                    add(Calendar.DAY_OF_MONTH, 7)
                                }
                                val next = SimpleDateKey.fromMillis(cal.timeInMillis)
                                onSelectDate(next)
                                visibleMonthYear = next.year to next.month
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Próximo")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val headers = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        headers.forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    val rows: List<List<SimpleDateKey?>> = if (displayMode == CalendarDisplayMode.MONTHLY) {
                        DateTimeUtils.buildMonthGrid(visibleMonthYear.first, visibleMonthYear.second).chunked(7)
                    } else {
                        listOf(DateTimeUtils.buildWeekDays(selectedDate))
                    }

                    rows.forEach { week ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        ) {
                            week.forEach { cell ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cell != null) {
                                        val isToday = cell == today
                                        val isSelected = cell == selectedDate
                                        val hasEvents = events.any { SimpleDateKey.fromMillis(it.dateMillis) == cell }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected -> MaterialTheme.colorScheme.primary
                                                        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable { onSelectDate(cell) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cell.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (hasEvents && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .size(5.dp)
                                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Events for Selected Date
            item {
                SmartGlassCard(modifier = Modifier.fillMaxWidth()) {
                    ModuleCardHeader(
                        title = "Compromissos · ${DateTimeUtils.formatShortDate(selectedDate.toEpochDayStartMillis())}",
                        icon = Icons.Rounded.CalendarMonth,
                        actionLabel = "Novo Evento",
                        onActionClick = { showAddDialog = true }
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (dayEvents.isEmpty()) {
                        Text(
                            text = "Nenhum compromisso neste dia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dayEvents.forEach { ev ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(Color(ev.colorHex), CircleShape)
                                            )
                                            Column {
                                                Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${ev.startTime} - ${ev.endTime}" +
                                                        if (ev.reminderMinutesBefore >= 0) " · Lembrete ${ev.reminderMinutesBefore}m" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (ev.description.isNotBlank()) {
                                                    Text(
                                                        ev.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { editingEvent = ev }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Editar compromisso")
                                            }
                                            IconButton(onClick = { onDeleteEvent(ev) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Excluir", tint = StatusDanger)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_event_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Adicionar compromisso")
        }
    }

    if (showAddDialog || editingEvent != null) {
        CalendarEventEditorDialog(
            initial = editingEvent,
            selectedDate = selectedDate,
            onDismiss = {
                showAddDialog = false
                editingEvent = null
            },
            onSave = { event ->
                if (event.reminderMinutesBefore >= 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                onSaveEvent(event)
                showAddDialog = false
                editingEvent = null
            }
        )
    }
}

@Composable
private fun CalendarEventEditorDialog(
    initial: CalendarEventEntity?,
    selectedDate: SimpleDateKey,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:00") }
    var reminderMinutes by remember { mutableIntStateOf(initial?.reminderMinutesBefore ?: 15) }
    var colorHex by remember { mutableLongStateOf(initial?.colorHex ?: 0xFF38BDF8L) }

    val colorChoices = listOf(0xFF38BDF8L, 0xFF10B981L, 0xFFF59E0BL, 0xFF8B5CF6L, 0xFFF43F5EL)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Novo Compromisso" else "Editar Compromisso") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição / Local") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Início (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("Fim (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Lembrete", style = MaterialTheme.typography.labelLarge)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(-1 to "Sem", 0 to "Na hora", 15 to "15m", 30 to "30m")) { (mins, label) ->
                        FilterChip(
                            selected = reminderMinutes == mins,
                            onClick = { reminderMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (colorHex == hex) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Color.White, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CalendarEventEntity(
                            id = initial?.id ?: 0L,
                            title = title.trim(),
                            description = description.trim(),
                            dateMillis = initial?.dateMillis ?: selectedDate.toEpochDayStartMillis(),
                            startTime = startTime.trim().ifBlank { "09:00" },
                            endTime = endTime.trim().ifBlank { "10:00" },
                            reminderMinutesBefore = reminderMinutes,
                            colorHex = colorHex,
                            source = initial?.source ?: "LOCAL"
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("event_save_button")
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
