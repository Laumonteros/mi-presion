package com.mipresion.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.mipresion.app.domain.logic.BloodPressureClassifier
import com.mipresion.app.domain.logic.StatsCalculator
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.ThresholdSettings
import com.mipresion.app.ui.components.MedicalDisclaimerCard
import com.mipresion.app.ui.components.StatusBadge
import com.mipresion.app.ui.components.visuals
import com.mipresion.app.ui.theme.ChartDiastolicLine
import com.mipresion.app.ui.theme.ChartSystolicLine
import com.mipresion.app.ui.theme.StatusOrangeDot
import com.mipresion.app.ui.theme.StatusRedDot
import com.mipresion.app.ui.viewmodel.ChartPeriod
import com.mipresion.app.ui.viewmodel.MainUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun ChartsScreen(
    uiState: MainUiState,
    onSelectPeriod: (ChartPeriod) -> Unit
) {
    val filteredAsc = remember(uiState.measurements, uiState.selectedChartPeriod) {
        val days = uiState.selectedChartPeriod.days
        val cutoff = if (days != null) {
            System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days.toLong())
        } else {
            0L
        }
        uiState.measurements
            .filter { it.timestampMillis >= cutoff }
            .sortedBy { it.timestampMillis }
    }

    val periodAverage = remember(filteredAsc, uiState.thresholds) {
        StatsCalculator.averageOf(filteredAsc, uiState.thresholds)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Evolución de la presión",
            style = MaterialTheme.typography.headlineSmall
        )

        // Filtro por período
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChartPeriod.entries.forEach { period ->
                FilterChip(
                    selected = uiState.selectedChartPeriod == period,
                    onClick = { onSelectPeriod(period) },
                    label = { Text(period.label) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Resumen del período
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Promedio (${uiState.selectedChartPeriod.label})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (periodAverage != null) {
                        Text(
                            text = "${periodAverage.avgSystolic}/${periodAverage.avgDiastolic} mmHg",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "${periodAverage.count} mediciones registradas",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Sin mediciones en este período",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                periodAverage?.let {
                    StatusBadge(category = it.category, useShortLabel = true)
                }
            }
        }

        // Gráfico de líneas (Sistólica y Diastólica)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredAsc.isEmpty()) {
                    Text(
                        text = "Registre al menos una medición para visualizar el gráfico de tendencia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    BloodPressureLineChart(
                        measurements = filteredAsc,
                        thresholds = uiState.thresholds,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    )

                    // Leyenda clara
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem(color = ChartSystolicLine, label = "Sistólica (alta)")
                        LegendItem(color = ChartDiastolicLine, label = "Diastólica (baja)")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        LegendItem(
                            color = StatusOrangeDot,
                            label = "Umbral precaución (${uiState.thresholds.highMinSystolic})"
                        )
                        LegendItem(
                            color = StatusRedDot,
                            label = "Umbral alerta (${uiState.thresholds.dangerMinSystolic})"
                        )
                    }
                }
            }
        }

        MedicalDisclaimerCard()
    }
}

@Composable
private fun BloodPressureLineChart(
    measurements: List<BloodPressureMeasurement>,
    thresholds: ThresholdSettings,
    modifier: Modifier = Modifier
) {
    val zone = remember { ZoneId.systemDefault() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM", Locale("es", "AR")) }

    val maxDataVal = measurements.maxOf { it.systolic }
    val minDataVal = measurements.minOf { it.diastolic }
    val yMax = maxOf(200, ((maxDataVal + 15) / 10) * 10, thresholds.dangerMinSystolic + 10)
    val yMin = minOf(50, ((minDataVal - 10) / 10) * 10).coerceAtLeast(30)

    val startLabel = Instant.ofEpochMilli(measurements.first().timestampMillis).atZone(zone).format(dateFmt)
    val endLabel = Instant.ofEpochMilli(measurements.last().timestampMillis).atZone(zone).format(dateFmt)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(modifier = modifier) {
            val leftPad = 42.dp.toPx()
            val rightPad = 14.dp.toPx()
            val topPad = 12.dp.toPx()
            val bottomPad = 16.dp.toPx()

            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            fun yFor(value: Int): Float {
                val fraction = (value - yMin).toFloat() / (yMax - yMin).toFloat()
                return topPad + chartH * (1f - fraction.coerceIn(0f, 1f))
            }

            fun xFor(index: Int): Float {
                return if (measurements.size <= 1) {
                    leftPad + chartW / 2f
                } else {
                    leftPad + chartW * (index.toFloat() / (measurements.size - 1).toFloat())
                }
            }

            val labelPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.rgb(71, 85, 92)
                textSize = 11.dp.toPx()
                isAntiAlias = true
            }

            // Líneas horizontales de grilla (cada 30 mmHg aprox)
            val gridSteps = listOf(yMin, (yMin + yMax) / 2, yMax)
            gridSteps.forEach { value ->
                val y = yFor(value)
                drawLine(
                    color = Color(0xFFDDE5E3),
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    value.toString(),
                    4.dp.toPx(),
                    y + 4.dp.toPx(),
                    labelPaint
                )
            }

            // Líneas de referencia de umbrales (Naranja y Rojo)
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            val orangeY = yFor(thresholds.highMinSystolic)
            drawLine(
                color = StatusOrangeDot.copy(alpha = 0.7f),
                start = Offset(leftPad, orangeY),
                end = Offset(size.width - rightPad, orangeY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dashEffect
            )

            val redY = yFor(thresholds.dangerMinSystolic)
            drawLine(
                color = StatusRedDot.copy(alpha = 0.7f),
                start = Offset(leftPad, redY),
                end = Offset(size.width - rightPad, redY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = dashEffect
            )

            // Curvas de Sistólica y Diastólica
            if (measurements.size > 1) {
                val sysPath = Path()
                val diaPath = Path()
                measurements.forEachIndexed { idx, m ->
                    val x = xFor(idx)
                    val sy = yFor(m.systolic)
                    val dy = yFor(m.diastolic)
                    if (idx == 0) {
                        sysPath.moveTo(x, sy)
                        diaPath.moveTo(x, dy)
                    } else {
                        sysPath.lineTo(x, sy)
                        diaPath.lineTo(x, dy)
                    }
                }
                drawPath(
                    path = sysPath,
                    color = ChartSystolicLine,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = diaPath,
                    color = ChartDiastolicLine,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Puntos coloreados según el semáforo
            measurements.forEachIndexed { idx, m ->
                val x = xFor(idx)
                val catColor = BloodPressureClassifier
                    .classify(m.systolic, m.diastolic, thresholds)
                    .visuals()
                    .dotColor

                drawCircle(
                    color = Color.White,
                    radius = 6.dp.toPx(),
                    center = Offset(x, yFor(m.systolic))
                )
                drawCircle(
                    color = catColor,
                    radius = 4.5.dp.toPx(),
                    center = Offset(x, yFor(m.systolic))
                )

                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = Offset(x, yFor(m.diastolic))
                )
                drawCircle(
                    color = ChartDiastolicLine,
                    radius = 3.5.dp.toPx(),
                    center = Offset(x, yFor(m.diastolic))
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 42.dp, end = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = startLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (measurements.size > 1) {
                Text(
                    text = endLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
