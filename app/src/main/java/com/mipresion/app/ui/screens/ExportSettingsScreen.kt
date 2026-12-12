package com.mipresion.app.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mipresion.app.domain.model.ReminderSettings
import com.mipresion.app.domain.model.ThresholdSettings
import com.mipresion.app.ui.components.MedicalDisclaimerCard
import com.mipresion.app.ui.viewmodel.MainUiState
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class ExportPreset(val label: String, val daysBack: Long?) {
    DAYS_7("Últimos 7 días", 7),
    DAYS_30("Último mes", 30),
    DAYS_90("Últimos 3 meses", 90),
    ALL("Todo el historial", null),
    CUSTOM("Elegir fechas", null)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportSettingsScreen(
    uiState: MainUiState,
    onExportPdf: (startMillis: Long, endMillis: Long) -> Unit,
    onShareText: (startMillis: Long, endMillis: Long) -> Unit,
    onUpdateReminders: (ReminderSettings) -> Unit,
    onUpdateThresholds: (ThresholdSettings) -> Unit,
    onResetThresholds: () -> Unit
) {
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val localeEs = remember { Locale("es", "AR") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", localeEs) }

    var selectedPreset by remember { mutableStateOf(ExportPreset.DAYS_30) }
    var customStartDate by remember { mutableStateOf(LocalDate.now().minusDays(30)) }
    var customEndDate by remember { mutableStateOf(LocalDate.now()) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    // Rango efectivo en milisegundos
    val (rangeStartMillis, rangeEndMillis) = remember(
        selectedPreset,
        customStartDate,
        customEndDate,
        uiState.measurements
    ) {
        val endToday = LocalDate.now().atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
        when (selectedPreset) {
            ExportPreset.DAYS_7, ExportPreset.DAYS_30, ExportPreset.DAYS_90 -> {
                val start = LocalDate.now()
                    .minusDays(selectedPreset.daysBack ?: 30)
                    .atStartOfDay(zone)
                    .toInstant()
                    .toEpochMilli()
                start to endToday
            }
            ExportPreset.ALL -> {
                val oldest = uiState.measurements.minOfOrNull { it.timestampMillis }
                    ?: LocalDate.now().minusDays(30).atStartOfDay(zone).toInstant().toEpochMilli()
                oldest to endToday
            }
            ExportPreset.CUSTOM -> {
                val s = customStartDate.atStartOfDay(zone).toInstant().toEpochMilli()
                val e = customEndDate.atTime(LocalTime.MAX).atZone(zone).toInstant().toEpochMilli()
                if (s <= e) s to e else e to s
            }
        }
    }

    val countInRange = remember(uiState.measurements, rangeStartMillis, rangeEndMillis) {
        uiState.measurements.count { it.timestampMillis in rangeStartMillis..rangeEndMillis }
    }

    // TimePicker de recordatorios
    var editingMorningTime by remember { mutableStateOf(false) }
    var editingEveningTime by remember { mutableStateOf(false) }

    // Estado editable de umbrales
    var normalMaxSysText by remember { mutableStateOf(uiState.thresholds.normalMaxSystolic.toString()) }
    var normalMaxDiaText by remember { mutableStateOf(uiState.thresholds.normalMaxDiastolic.toString()) }
    var dangerMinSysText by remember { mutableStateOf(uiState.thresholds.dangerMinSystolic.toString()) }

    LaunchedEffect(uiState.thresholds) {
        normalMaxSysText = uiState.thresholds.normalMaxSystolic.toString()
        normalMaxDiaText = uiState.thresholds.normalMaxDiastolic.toString()
        dangerMinSysText = uiState.thresholds.dangerMinSystolic.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Reporte para el médico (función destacada)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Generar reporte para el médico",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Cree un PDF limpio y listo para imprimir o compartir por WhatsApp o correo electrónico.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExportPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }

                if (selectedPreset == ExportPreset.CUSTOM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pickingStartDate = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 3.dp))
                            Text("Desde ${customStartDate.format(dateFormatter)}")
                        }
                        OutlinedButton(
                            onClick = { pickingEndDate = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CalendarToday, contentDescription = null)
                            Spacer(Modifier.padding(horizontal = 3.dp))
                            Text("Hasta ${customEndDate.format(dateFormatter)}")
                        }
                    }
                }

                Text(
                    text = "Mediciones incluidas en el rango: $countInRange",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = { onExportPdf(rangeStartMillis, rangeEndMillis) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Text("Generar y compartir PDF", style = MaterialTheme.typography.titleMedium)
                }

                OutlinedButton(
                    onClick = { onShareText(rangeStartMillis, rangeEndMillis) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null)
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Text("Enviar resumen en texto (WhatsApp / Mail)")
                }
            }
        }

        // 2. Recordatorios diarios (2 tomas)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Recordatorios diarios",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Notificaciones locales en el teléfono (funcionan sin internet).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ReminderRow(
                    title = "Primera toma (Mañana)",
                    enabled = uiState.reminders.morningEnabled,
                    hour = uiState.reminders.morningHour,
                    minute = uiState.reminders.morningMinute,
                    onToggle = { enabled ->
                        onUpdateReminders(uiState.reminders.copy(morningEnabled = enabled))
                    },
                    onPickTime = { editingMorningTime = true }
                )

                HorizontalDivider()

                ReminderRow(
                    title = "Segunda toma (Noche)",
                    enabled = uiState.reminders.eveningEnabled,
                    hour = uiState.reminders.eveningHour,
                    minute = uiState.reminders.eveningMinute,
                    onToggle = { enabled ->
                        onUpdateReminders(uiState.reminders.copy(eveningEnabled = enabled))
                    },
                    onPickTime = { editingEveningTime = true }
                )
            }
        }

        // 3. Umbrales del semáforo (personalizables según indicación médica)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Umbrales del semáforo",
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Modifique estos valores solo si su médico le indicó rangos personalizados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = normalMaxSysText,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) normalMaxSysText = it },
                        label = { Text("Verde Sist. ≤") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = normalMaxDiaText,
                        onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) normalMaxDiaText = it },
                        label = { Text("Verde Diast. ≤") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = dangerMinSysText,
                    onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) dangerMinSysText = it },
                    label = { Text("Rojo (Alerta) Sistólica desde") },
                    suffix = { Text("mmHg") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetThresholds()
                            Toast.makeText(context, "Umbrales restaurados", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restaurar")
                    }
                    Button(
                        onClick = {
                            val candidate = ThresholdSettings(
                                normalMaxSystolic = normalMaxSysText.toIntOrNull() ?: -1,
                                normalMaxDiastolic = normalMaxDiaText.toIntOrNull() ?: -1,
                                dangerMinSystolic = dangerMinSysText.toIntOrNull() ?: -1
                            )
                            if (candidate.isValid()) {
                                onUpdateThresholds(candidate)
                                Toast.makeText(context, "Umbrales guardados", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Revise los valores (ej. Verde ≤ 139/90, Rojo ≥ 190).",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Guardar umbrales")
                    }
                }
            }
        }

        MedicalDisclaimerCard()
    }

    // Pickers de fecha personalizada para reporte
    if (pickingStartDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = customStartDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingStartDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            customStartDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        pickingStartDate = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartDate = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = state) }
    }

    if (pickingEndDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = customEndDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickingEndDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let {
                            customEndDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        pickingEndDate = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { pickingEndDate = false }) { Text("Cancelar") }
            }
        ) { DatePicker(state = state) }
    }

    // TimePickers para los 2 recordatorios diarios
    if (editingMorningTime) {
        val tpState = rememberTimePickerState(
            initialHour = uiState.reminders.morningHour,
            initialMinute = uiState.reminders.morningMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { editingMorningTime = false },
            title = { Text("Hora de la primera toma") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateReminders(
                            uiState.reminders.copy(
                                morningHour = tpState.hour,
                                morningMinute = tpState.minute,
                                morningEnabled = true
                            )
                        )
                        editingMorningTime = false
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingMorningTime = false }) { Text("Cancelar") }
            }
        )
    }

    if (editingEveningTime) {
        val tpState = rememberTimePickerState(
            initialHour = uiState.reminders.eveningHour,
            initialMinute = uiState.reminders.eveningMinute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { editingEveningTime = false },
            title = { Text("Hora de la segunda toma") },
            text = { TimePicker(state = tpState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateReminders(
                            uiState.reminders.copy(
                                eveningHour = tpState.hour,
                                eveningMinute = tpState.minute,
                                eveningEnabled = true
                            )
                        )
                        editingEveningTime = false
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingEveningTime = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ReminderRow(
    title: String,
    enabled: Boolean,
    hour: Int,
    minute: Int,
    onToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit
) {
    val formattedTime = String.format(Locale.getDefault(), "%02d:%02d hs", hour, minute)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                onClick = onPickTime,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(Icons.Rounded.AccessTime, contentDescription = null)
                Spacer(Modifier.padding(horizontal = 4.dp))
                Text(formattedTime)
            }
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle
        )
    }
}
