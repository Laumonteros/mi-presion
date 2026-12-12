package com.mipresion.app.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.mipresion.app.domain.logic.BloodPressureClassifier
import com.mipresion.app.domain.logic.StatsCalculator
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.ThresholdSettings
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ShareHelper {

    private val localeEs = Locale("es", "AR")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localeEs)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM HH:mm", localeEs)

    fun sharePdf(context: Context, pdfFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Reporte de Presión Arterial")
            putExtra(
                Intent.EXTRA_TEXT,
                "Adjunto el reporte de mediciones de presión arterial generado con Mi Presión."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Enviar reporte PDF al médico").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun buildTextSummary(
        measurements: List<BloodPressureMeasurement>,
        startMillis: Long,
        endMillis: Long,
        thresholds: ThresholdSettings
    ): String {
        val zone = ZoneId.systemDefault()
        val startStr = Instant.ofEpochMilli(startMillis).atZone(zone).format(dateFormatter)
        val endStr = Instant.ofEpochMilli(endMillis).atZone(zone).format(dateFormatter)
        val sortedAsc = measurements.sortedBy { it.timestampMillis }
        val avg = StatsCalculator.averageOf(sortedAsc, thresholds)

        return buildString {
            appendLine("Reporte de Presión Arterial ($startStr al $endStr)")
            if (avg != null) {
                appendLine("Promedio: ${avg.avgSystolic}/${avg.avgDiastolic} mmHg (${avg.category.shortLabel}) — ${avg.count} tomas")
            }
            appendLine()
            sortedAsc.forEach { m ->
                val dt = Instant.ofEpochMilli(m.timestampMillis).atZone(zone).format(dateTimeFormatter)
                val cat = BloodPressureClassifier.classify(m.systolic, m.diastolic, thresholds)
                val notePart = if (m.notes.isNotBlank()) " (${m.notes})" else ""
                appendLine("• $dt [${m.dayPeriod.label}]: ${m.systolic}/${m.diastolic} mmHg - ${cat.shortLabel}$notePart")
            }
            appendLine()
            append("Generado con Mi Presión (solo registro personal; no reemplaza consulta médica).")
        }
    }

    fun shareTextSummary(context: Context, summaryText: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Resumen de Presión Arterial")
            putExtra(Intent.EXTRA_TEXT, summaryText)
        }
        val chooser = Intent.createChooser(intent, "Compartir resumen por WhatsApp o correo").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
