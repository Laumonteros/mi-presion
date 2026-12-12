package com.mipresion.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mipresion.app.domain.logic.BloodPressureClassifier
import com.mipresion.app.domain.model.AverageReading
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.ThresholdSettings
import com.mipresion.app.ui.components.MedicalDisclaimerCard
import com.mipresion.app.ui.components.StatusBadge
import com.mipresion.app.ui.components.visuals
import com.mipresion.app.ui.viewmodel.MainUiState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeHistoryScreen(
    uiState: MainUiState,
    onAddClick: () -> Unit,
    onEditClick: (BloodPressureMeasurement) -> Unit,
    onDeleteConfirm: (Long) -> Unit,
    onDismissFeedback: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<BloodPressureMeasurement?>(null) }

    val zone = remember { ZoneId.systemDefault() }
    val localeEs = remember { Locale("es", "AR") }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", localeEs) }
    val dayHeaderFormatter = remember { DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", localeEs) }

    val groupedByDay = remember(uiState.measurements) {
        uiState.measurements
            .sortedByDescending { it.timestampMillis }
            .groupBy { Instant.ofEpochMilli(it.timestampMillis).atZone(zone).toLocalDate() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Confirmación visual inmediata al guardar una medición
            uiState.lastSavedFeedback?.let { feedback ->
                item(key = "saved_feedback") {
                    val visuals = feedback.category.visuals()
                    Card(
                        colors = CardDefaults.cardColors(containerColor = visuals.bgColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (feedback.isEdit) {
                                        "Medición actualizada: ${feedback.systolic}/${feedback.diastolic} mmHg"
                                    } else {
                                        "Medición guardada: ${feedback.systolic}/${feedback.diastolic} mmHg"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = visuals.fgColor
                                )
                                StatusBadge(category = feedback.category, useShortLabel = false)
                            }
                            IconButton(onClick = onDismissFeedback) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar aviso",
                                    tint = visuals.fgColor
                                )
                            }
                        }
                    }
                }
            }

            // Resumen superior: última medición + promedios 7 y 30 días
            item(key = "summary_section") {
                SummarySection(
                    uiState = uiState,
                    timeFormatter = timeFormatter,
                    zone = zone
                )
            }

            if (groupedByDay.isEmpty()) {
                item(key = "empty_state") {
                    EmptyHistoryCard()
                }
            } else {
                item(key = "history_title") {
                    Text(
                        text = "Historial diario",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                groupedByDay.forEach { (date, itemsForDay) ->
                    item(key = "header_$date") {
                        Text(
                            text = formatDayHeader(date, dayHeaderFormatter),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(itemsForDay, key = { it.id }) { measurement ->
                        MeasurementCard(
                            measurement = measurement,
                            thresholds = uiState.thresholds,
                            timeFormatter = timeFormatter,
                            zone = zone,
                            onEdit = { onEditClick(measurement) },
                            onDelete = { pendingDelete = measurement }
                        )
                    }
                }
            }

            item(key = "disclaimer") {
                Spacer(Modifier.height(4.dp))
                MedicalDisclaimerCard()
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddClick,
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Nueva medición", style = MaterialTheme.typography.titleMedium) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .height(58.dp)
        )
    }

    pendingDelete?.let { itemToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("¿Eliminar esta medición?") },
            text = {
                Text(
                    "Se eliminará el registro de ${itemToDelete.systolic}/${itemToDelete.diastolic} mmHg. Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteConfirm(itemToDelete.id)
                        pendingDelete = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SummarySection(
    uiState: MainUiState,
    timeFormatter: DateTimeFormatter,
    zone: ZoneId
) {
    val stats = uiState.stats
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Tarjeta de última medición
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Última medición",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (stats.latest != null && stats.latestCategory != null) {
                    val zdt = Instant.ofEpochMilli(stats.latest.timestampMillis).atZone(zone)
                    val dateStr = zdt.format(DateTimeFormatter.ofPattern("dd/MM", Locale("es", "AR")))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "${stats.latest.systolic}/${stats.latest.diastolic} mmHg",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$dateStr • ${zdt.format(timeFormatter)} • ${stats.latest.dayPeriod.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadge(category = stats.latestCategory, useShortLabel = true)
                    }
                } else {
                    Text(
                        text = "Sin mediciones aún",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Promedios 7 y 30 días lado a lado
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AverageMiniCard(
                title = "Promedio 7 días",
                reading = stats.last7Days,
                modifier = Modifier.weight(1f)
            )
            AverageMiniCard(
                title = "Promedio 30 días",
                reading = stats.last30Days,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun AverageMiniCard(
    title: String,
    reading: AverageReading?,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (reading != null) {
                Text(
                    text = "${reading.avgSystolic}/${reading.avgDiastolic}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "mmHg (${reading.count} tomas)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusBadge(category = reading.category, useShortLabel = true)
            } else {
                Text(
                    text = "—",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Sin datos",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MeasurementCard(
    measurement: BloodPressureMeasurement,
    thresholds: ThresholdSettings,
    timeFormatter: DateTimeFormatter,
    zone: ZoneId,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = BloodPressureClassifier.classify(
        measurement.systolic,
        measurement.diastolic,
        thresholds
    )
    val timeStr = Instant.ofEpochMilli(measurement.timestampMillis)
        .atZone(zone)
        .format(timeFormatter)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${measurement.systolic}/${measurement.diastolic} mmHg",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$timeStr hs • ${measurement.dayPeriod.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(category = category, useShortLabel = true)
            }

            if (measurement.notes.isNotBlank()) {
                Text(
                    text = "Nota: ${measurement.notes}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text("Editar")
                }
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.padding(horizontal = 3.dp))
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = "Comience su registro diario",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Toque el botón \"Nueva medición\" para guardar su primera toma de presión arterial. Todo queda guardado de forma privada en su teléfono.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatDayHeader(date: LocalDate, formatter: DateTimeFormatter): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Hoy"
        today.minusDays(1) -> "Ayer"
        else -> date.format(formatter).replaceFirstChar { it.uppercase() }
    }
}
