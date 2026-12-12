package com.mipresion.app.domain.logic

import com.mipresion.app.domain.model.BloodPressureCategory
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.DayPeriod
import com.mipresion.app.domain.model.ThresholdSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class BloodPressureClassifierTest {

    @Test
    fun classify_defaultThresholds_matchesSpec() {
        // Verde (Normal): Sistólica hasta 139 y Diastólica hasta 90
        assertEquals(BloodPressureCategory.NORMAL, BloodPressureClassifier.classify(120, 80))
        assertEquals(BloodPressureCategory.NORMAL, BloodPressureClassifier.classify(139, 90))

        // Naranja (Alta / Precaución): Sistólica 140..189 o Diastólica > 90
        assertEquals(BloodPressureCategory.HIGH, BloodPressureClassifier.classify(140, 80))
        assertEquals(BloodPressureCategory.HIGH, BloodPressureClassifier.classify(189, 85))
        assertEquals(BloodPressureCategory.HIGH, BloodPressureClassifier.classify(130, 91))
        assertEquals(BloodPressureCategory.HIGH, BloodPressureClassifier.classify(155, 98))

        // Rojo (Peligrosa / Alerta): Sistólica >= 190
        assertEquals(BloodPressureCategory.DANGER, BloodPressureClassifier.classify(190, 80))
        assertEquals(BloodPressureCategory.DANGER, BloodPressureClassifier.classify(205, 115))
    }

    @Test
    fun classify_customThresholds_isRespected() {
        val custom = ThresholdSettings(
            normalMaxSystolic = 130,
            normalMaxDiastolic = 85,
            dangerMinSystolic = 180
        )
        assertEquals(BloodPressureCategory.NORMAL, BloodPressureClassifier.classify(130, 85, custom))
        assertEquals(BloodPressureCategory.HIGH, BloodPressureClassifier.classify(131, 80, custom))
        assertEquals(BloodPressureCategory.HIGH, BloodPressureClassifier.classify(125, 86, custom))
        assertEquals(BloodPressureCategory.DANGER, BloodPressureClassifier.classify(180, 90, custom))
    }

    @Test
    fun detectAbbreviatedInput_suggestsMmHgConversion() {
        val suggestion = BloodPressureClassifier.detectAbbreviatedInput("13", "8")
        assertNotNull(suggestion)
        assertEquals(130, suggestion!!.suggestedSystolic)
        assertEquals(80, suggestion.suggestedDiastolic)

        val decimalSuggestion = BloodPressureClassifier.detectAbbreviatedInput("12,5", "7.5")
        assertNotNull(decimalSuggestion)
        assertEquals(125, decimalSuggestion!!.suggestedSystolic)
        assertEquals(75, decimalSuggestion.suggestedDiastolic)

        // Valores normales en mmHg no disparan sugerencia
        assertNull(BloodPressureClassifier.detectAbbreviatedInput("130", "80"))
    }

    @Test
    fun validate_rejectsInvalidRangesAndInvertedValues() {
        assertTrue(BloodPressureClassifier.validate(120, 80) is ValidationResult.Valid)
        assertTrue(BloodPressureClassifier.validate(80, 120) is ValidationResult.Error)
        assertTrue(BloodPressureClassifier.validate(13, 8) is ValidationResult.Error)
        assertTrue(BloodPressureClassifier.validate(null, 80) is ValidationResult.Error)
    }

    @Test
    fun statsCalculator_computes7And30DayAverages() {
        val now = 1_700_000_000_000L
        val measurements = listOf(
            BloodPressureMeasurement(1, 120, 80, now - TimeUnit.DAYS.toMillis(1), DayPeriod.MORNING),
            BloodPressureMeasurement(2, 140, 90, now - TimeUnit.DAYS.toMillis(3), DayPeriod.NIGHT),
            BloodPressureMeasurement(3, 150, 95, now - TimeUnit.DAYS.toMillis(15), DayPeriod.MORNING),
            BloodPressureMeasurement(4, 180, 100, now - TimeUnit.DAYS.toMillis(45), DayPeriod.NIGHT)
        )

        val stats = StatsCalculator.calculate(measurements, ThresholdSettings(), nowMillis = now)
        assertEquals(1L, stats.latest?.id)
        assertEquals(2, stats.last7Days?.count)
        assertEquals(130, stats.last7Days?.avgSystolic)
        assertEquals(85, stats.last7Days?.avgDiastolic)
        assertEquals(BloodPressureCategory.NORMAL, stats.last7Days?.category)

        assertEquals(3, stats.last30Days?.count)
        assertEquals(137, stats.last30Days?.avgSystolic)
        assertEquals(88, stats.last30Days?.avgDiastolic)
        assertEquals(4, stats.totalCount)
    }
}
