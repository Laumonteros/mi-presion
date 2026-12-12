package com.mipresion.app.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.mipresion.app.domain.logic.BloodPressureClassifier
import com.mipresion.app.domain.logic.StatsCalculator
import com.mipresion.app.domain.model.BloodPressureCategory
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.ThresholdSettings
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MedicalReportPdfGenerator(private val context: Context) {

    companion object {
        // Hoja A4 en puntos PostScript (72 dpi)
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN_X = 36f
        private const val MARGIN_TOP = 40f
        private const val FOOTER_Y = 812f
        private const val MAX_CONTENT_Y = 780f
    }

    private val localeEs = Locale("es", "AR")
    private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", localeEs)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", localeEs)
    private val fileDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", localeEs)

    fun generatePdf(
        measurements: List<BloodPressureMeasurement>,
        startMillis: Long,
        endMillis: Long,
        thresholds: ThresholdSettings
    ): File {
        val sortedAsc = measurements.sortedBy { it.timestampMillis }
        val zone = ZoneId.systemDefault()
        val startDateStr = Instant.ofEpochMilli(startMillis).atZone(zone).format(dateFormatter)
        val endDateStr = Instant.ofEpochMilli(endMillis).atZone(zone).format(dateFormatter)
        val generatedStr = Instant.now().atZone(zone).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", localeEs))

        val avgReading = StatsCalculator.averageOf(sortedAsc, thresholds)
        val normalCount = sortedAsc.count { BloodPressureClassifier.classify(it.systolic, it.diastolic, thresholds) == BloodPressureCategory.NORMAL }
        val highCount = sortedAsc.count { BloodPressureClassifier.classify(it.systolic, it.diastolic, thresholds) == BloodPressureCategory.HIGH }
        val dangerCount = sortedAsc.count { BloodPressureClassifier.classify(it.systolic, it.diastolic, thresholds) == BloodPressureCategory.DANGER }

        val document = PdfDocument()
        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 107, 92)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(70, 78, 86)
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 34, 44)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(32, 38, 46)
            textSize = 9.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(24, 34, 44)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerBgPaint = Paint().apply { color = Color.rgb(232, 243, 240) }
        val altRowBgPaint = Paint().apply { color = Color.rgb(248, 250, 251) }
        val cardBgPaint = Paint().apply { color = Color.rgb(244, 247, 249) }
        val linePaint = Paint().apply {
            color = Color.rgb(210, 218, 224)
            strokeWidth = 0.8f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 118, 126)
            textSize = 8f
        }

        // Encabezado primera página
        var y = MARGIN_TOP
        canvas.drawText("Reporte de Presión Arterial", MARGIN_X, y, titlePaint)
        y += 16f
        canvas.drawText("Período: $startDateStr al $endDateStr   •   Generado: $generatedStr", MARGIN_X, y, subtitlePaint)
        y += 12f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        y += 16f

        // Tarjeta de resumen
        canvas.drawRoundRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 66f, 6f, 6f, cardBgPaint)
        canvas.drawText("Resumen del período", MARGIN_X + 12f, y + 18f, sectionPaint)
        val avgText = if (avgReading != null) {
            "Promedio general: ${avgReading.avgSystolic}/${avgReading.avgDiastolic} mmHg (${avgReading.category.shortLabel})  •  Total de tomas: ${avgReading.count}"
        } else {
            "No hay mediciones registradas en este período."
        }
        canvas.drawText(avgText, MARGIN_X + 12f, y + 36f, boldBodyPaint)
        canvas.drawText(
            "Distribución:  Normal (Verde): $normalCount   |   Precaución (Naranja): $highCount   |   Alerta (Rojo): $dangerCount",
            MARGIN_X + 12f,
            y + 52f,
            bodyPaint
        )
        y += 82f

        // Umbrales aplicados
        canvas.drawText(
            "Criterio semáforo: Normal ≤ ${thresholds.normalMaxSystolic}/${thresholds.normalMaxDiastolic} mmHg  •  " +
                "Precaución ${thresholds.highMinSystolic}-${thresholds.highMaxSystolic} o Diastólica > ${thresholds.normalMaxDiastolic}  •  " +
                "Alerta ≥ ${thresholds.dangerMinSystolic} mmHg",
            MARGIN_X,
            y,
            footerPaint
        )
        y += 16f

        fun drawTableHeader(targetCanvas: Canvas, startY: Float): Float {
            targetCanvas.drawRect(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + 22f, headerBgPaint)
            val textY = startY + 14.5f
            targetCanvas.drawText("Fecha", MARGIN_X + 6f, textY, boldBodyPaint)
            targetCanvas.drawText("Hora", MARGIN_X + 68f, textY, boldBodyPaint)
            targetCanvas.drawText("Momento", MARGIN_X + 106f, textY, boldBodyPaint)
            targetCanvas.drawText("Sist.", MARGIN_X + 162f, textY, boldBodyPaint)
            targetCanvas.drawText("Diast.", MARGIN_X + 198f, textY, boldBodyPaint)
            targetCanvas.drawText("Estado", MARGIN_X + 240f, textY, boldBodyPaint)
            targetCanvas.drawText("Notas", MARGIN_X + 322f, textY, boldBodyPaint)
            targetCanvas.drawLine(MARGIN_X, startY + 22f, PAGE_WIDTH - MARGIN_X, startY + 22f, linePaint)
            return startY + 22f
        }

        fun drawFooter(targetCanvas: Canvas, pageNum: Int) {
            targetCanvas.drawLine(MARGIN_X, FOOTER_Y - 12f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 12f, linePaint)
            targetCanvas.drawText(
                "Mi Presión — Herramienta de registro personal. No reemplaza la consulta ni el diagnóstico médico.",
                MARGIN_X,
                FOOTER_Y,
                footerPaint
            )
            val pageLabel = "Página $pageNum"
            val labelWidth = footerPaint.measureText(pageLabel)
            targetCanvas.drawText(pageLabel, PAGE_WIDTH - MARGIN_X - labelWidth, FOOTER_Y, footerPaint)
        }

        y = drawTableHeader(canvas, y)

        sortedAsc.forEachIndexed { index, item ->
            if (y + 20f > MAX_CONTENT_Y) {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)

                pageNumber += 1
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN_TOP
                canvas.drawText("Reporte de Presión Arterial (continuación)", MARGIN_X, y, sectionPaint)
                y += 14f
                y = drawTableHeader(canvas, y)
            }

            if (index % 2 == 1) {
                canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 20f, altRowBgPaint)
            }

            val zdt = Instant.ofEpochMilli(item.timestampMillis).atZone(zone)
            val category = BloodPressureClassifier.classify(item.systolic, item.diastolic, thresholds)
            val statusPaint = Paint(boldBodyPaint).apply {
                color = when (category) {
                    BloodPressureCategory.NORMAL -> Color.rgb(21, 128, 61)
                    BloodPressureCategory.HIGH -> Color.rgb(194, 65, 12)
                    BloodPressureCategory.DANGER -> Color.rgb(185, 28, 28)
                }
            }

            val textY = y + 13.5f
            canvas.drawText(zdt.format(dateFormatter), MARGIN_X + 6f, textY, bodyPaint)
            canvas.drawText(zdt.format(timeFormatter), MARGIN_X + 68f, textY, bodyPaint)
            canvas.drawText(item.dayPeriod.label, MARGIN_X + 106f, textY, bodyPaint)
            canvas.drawText("${item.systolic}", MARGIN_X + 162f, textY, boldBodyPaint)
            canvas.drawText("${item.diastolic}", MARGIN_X + 198f, textY, boldBodyPaint)
            canvas.drawText(category.shortLabel, MARGIN_X + 240f, textY, statusPaint)

            val noteClean = item.notes.replace("\n", " ").trim()
            val noteTruncated = if (noteClean.length > 36) noteClean.take(35) + "…" else noteClean
            canvas.drawText(noteTruncated, MARGIN_X + 322f, textY, bodyPaint)

            y += 20f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val fileName = "Reporte_Presion_${Instant.now().atZone(zone).format(fileDateFormatter)}.pdf"
        val outFile = File(reportsDir, fileName)
        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
        document.close()
        return outFile
    }
}
