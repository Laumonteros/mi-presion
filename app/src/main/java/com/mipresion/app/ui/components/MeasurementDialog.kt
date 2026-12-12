package com.mipresion.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mipresion.app.domain.logic.BloodPressureClassifier
import com.mipresion.app.domain.logic.ValidationResult
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.DayPeriod
import com.mipresion.app.domain.model.ThresholdSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeasurementDialog(
    initialMeasurement: BloodPressureMeasurement?,
    thresholds: ThresholdSettings,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        systolic: Int,
        diastolic: Int,
        timestampMillis: Long,
        dayPeriod: DayPeriod,
        notes: String
    ) -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val initialZdt = remember(initialMeasurement) {
        val millis = initialMeasurement?.timestampMillis ?: System.currentTimeMillis()
        Instant.ofEpochMilli(millis).atZone(zone)
    }

    var systolicText by remember(initialMeasurement) {
        mutableStateOf(initialMeasurement?.systolic?.toString() ?: "")
    }
    var diastolicText by remember(initialMeasurement) {
        mutableStateOf(initialMeasurement?.diastolic?.toString() ?: "")
    }
    var selectedDate by remember(initialMeasurement) {
        mutableStateOf(initialZdt.toLocalDate())
    }
    var selectedTime by remember(initialMeasurement) {
        mutableStateOf(initialZdt.toLocalTime().withSecond(0).withNano(0))
    }
    var selectedPeriod by remember(initialMeasurement) {
        mutableStateOf(
            initialMeasurement?.dayPeriod ?: DayPeriod.fromHour(initialZdt.hour)
        )
    }
    var notes by remember(initialMeasurement) {
        mutableStateOf(initialMeasurement?.notes ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val localeEs = remember { Locale("es", "AR") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", localeEs) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", localeEs) }

    val abbreviatedSuggestion = remember(systolicText, diastolicText) {
        BloodPressureClassifier.detectAbbreviatedInput(systolicText, diastolicText)
    }

    val parsedSys = systolicText.trim().toIntOrNull()
    val parsedDia = diastolicText.trim().toIntOrNull()
    val previewCategory = remember(parsedSys, parsedDia, thresholds) {
        if (parsedSys != null && parsedDia != null &&
            BloodPressureClassifier.validate(parsedSys, parsedDia) is ValidationResult.Valid
        ) {
            BloodPressureClassifier.classify(parsedSys, parsedDia, thresholds)
        } else {
            null
        }
    }

    val quickNotes = listOf("En reposo", "Antes de la pastilla", "Después de la pastilla", "Con malestar")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (initialMeasurement == null) "Nueva medición" else "Editar medición",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = "Ingrese los valores en mmHg tal como figuran en el tensiómetro (ej. 120 y 80).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Campos numéricos grandes para Sistólica y Diastólica
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = systolicText,
                        onValueChange = { input ->
                            if (input.length <= 5 && input.all { it.isDigit() || it == '.' || it == ',' }) {
                                systolicText = input
                                validationError = null
                            }
                        },
                        label = { Text("Sistólica (alta)") },
                        placeholder = { Text("ej. 120") },
                        suffix = { Text("mmHg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        textStyle = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = diastolicText,
                        onValueChange = { input ->
                            if (input.length <= 5 && input.all { it.isDigit() || it == '.' || it == ',' }) {
                                diastolicText = input
                                validationError = null
                            }
                        },
                        label = { Text("Diastólica (baja)") },
                        placeholder = { Text("ej. 80") },
                        suffix = { Text("mmHg") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        textStyle = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Ayuda inteligente para valores abreviados (ej. 13 / 8 -> 130 / 80)
                if (abbreviatedSuggestion != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "¿Quisiste decir ${abbreviatedSuggestion.suggestedSystolic} / ${abbreviatedSuggestion.suggestedDiastolic} mmHg?",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = "Los tensiómetros miden en mmHg (por ejemplo 130/80 en lugar de 13/8).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Button(
                                onClick = {
                                    systolicText = abbreviatedSuggestion.suggestedSystolic.toString()
                                    diastolicText = abbreviatedSuggestion.suggestedDiastolic.toString()
                                    validationError = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Convertir a ${abbreviatedSuggestion.suggestedSystolic} / ${abbreviatedSuggestion.suggestedDiastolic} mmHg")
                            }
                        }
                    }
                }

                // Vista previa en vivo del semáforo
                if (previewCategory != null) {
                    val visuals = previewCategory.visuals()
                    Card(
                        colors = CardDefaults.cardColors(containerColor = visuals.bgColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            StatusBadge(category = previewCategory, useShortLabel = false)
                            Text(
                                text = previewCategory.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = visuals.fgColor
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // Fecha y hora (automáticas, editables)
                Text(
                    text = "Fecha y hora de la toma",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(selectedDate.format(dateFormatter))
                    }
                    OutlinedButton(
                        onClick = { showTimePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.AccessTime, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(selectedTime.format(timeFormatter))
                    }
                }

                // Momento del día
                Text(
                    text = "Momento del día",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Notas breves opcionales + chips rápidos
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 120) notes = it },
                    label = { Text("Nota breve (opcional)") },
                    placeholder = { Text("Ej. antes de la pastilla, en reposo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    quickNotes.forEach { suggestion ->
                        AssistChip(
                            onClick = {
                                notes = if (notes.isBlank()) suggestion else "$notes, $suggestion"
                            },
                            label = { Text(suggestion) }
                        )
                    }
                }

                // Botones de acción
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            val sys = systolicText.trim().toIntOrNull()
                            val dia = diastolicText.trim().toIntOrNull()
                            when (val check = BloodPressureClassifier.validate(sys, dia)) {
                                is ValidationResult.Error -> {
                                    validationError = check.message
                                }
                                ValidationResult.Valid -> {
                                    val millis = LocalDateTime.of(selectedDate, selectedTime)
                                        .atZone(zone)
                                        .toInstant()
                                        .toEpochMilli()
                                    onSave(
                                        initialMeasurement?.id ?: 0L,
                                        sys!!,
                                        dia!!,
                                        millis,
                                        selectedPeriod,
                                        notes.trim()
                                    )
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp)
                    ) {
                        Text("Guardar")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val initialUtcMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            selectedDate = Instant.ofEpochMilli(utcMillis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                        }
                        showDatePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = selectedTime.hour,
            initialMinute = selectedTime.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Seleccionar hora") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedTime = LocalTime.of(timePickerState.hour, timePickerState.minute)
                        selectedPeriod = DayPeriod.fromHour(timePickerState.hour)
                        showTimePicker = false
                    }
                ) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            }
        )
    }
}
