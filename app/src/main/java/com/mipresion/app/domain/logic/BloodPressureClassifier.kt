package com.mipresion.app.domain.logic

import com.mipresion.app.domain.model.BloodPressureCategory
import com.mipresion.app.domain.model.ThresholdSettings
import kotlin.math.roundToInt

data class AbbreviatedSuggestion(
    val suggestedSystolic: Int,
    val suggestedDiastolic: Int
)

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Error(val message: String) : ValidationResult()
}

object BloodPressureClassifier {

    const val MIN_VALID_SYSTOLIC = 50
    const val MAX_VALID_SYSTOLIC = 300
    const val MIN_VALID_DIASTOLIC = 30
    const val MAX_VALID_DIASTOLIC = 200

    fun classify(
        systolic: Int,
        diastolic: Int,
        thresholds: ThresholdSettings = ThresholdSettings()
    ): BloodPressureCategory {
        return when {
            systolic >= thresholds.dangerMinSystolic -> BloodPressureCategory.DANGER
            systolic > thresholds.normalMaxSystolic || diastolic > thresholds.normalMaxDiastolic ->
                BloodPressureCategory.HIGH
            else -> BloodPressureCategory.NORMAL
        }
    }

    /**
     * Detecta si la persona ingresó valores abreviados comunes (ej. 13 y 8, o 12.5 y 7.5)
     * y ofrece convertirlos automáticamente a mmHg (130 y 80, o 125 y 75).
     */
    fun detectAbbreviatedInput(
        systolicText: String,
        diastolicText: String
    ): AbbreviatedSuggestion? {
        val sysDouble = systolicText.trim().replace(',', '.').toDoubleOrNull() ?: return null
        val diaDouble = diastolicText.trim().replace(',', '.').toDoubleOrNull() ?: return null

        val sysLooksAbbreviated = sysDouble in 5.0..30.0
        val diaLooksAbbreviated = diaDouble in 3.0..20.0

        if (!sysLooksAbbreviated && !diaLooksAbbreviated) return null

        val suggestedSys = if (sysLooksAbbreviated) (sysDouble * 10.0).roundToInt() else sysDouble.roundToInt()
        val suggestedDia = if (diaLooksAbbreviated) (diaDouble * 10.0).roundToInt() else diaDouble.roundToInt()

        if (suggestedSys !in MIN_VALID_SYSTOLIC..MAX_VALID_SYSTOLIC) return null
        if (suggestedDia !in MIN_VALID_DIASTOLIC..MAX_VALID_DIASTOLIC) return null
        if (suggestedSys <= suggestedDia) return null

        return AbbreviatedSuggestion(
            suggestedSystolic = suggestedSys,
            suggestedDiastolic = suggestedDia
        )
    }

    fun validate(systolic: Int?, diastolic: Int?): ValidationResult {
        if (systolic == null || diastolic == null) {
            return ValidationResult.Error("Ingrese ambos valores en mmHg (ej. 120 y 80).")
        }
        if (systolic !in MIN_VALID_SYSTOLIC..MAX_VALID_SYSTOLIC) {
            return ValidationResult.Error(
                "La sistólica debe estar entre $MIN_VALID_SYSTOLIC y $MAX_VALID_SYSTOLIC mmHg (ej. 130)."
            )
        }
        if (diastolic !in MIN_VALID_DIASTOLIC..MAX_VALID_DIASTOLIC) {
            return ValidationResult.Error(
                "La diastólica debe estar entre $MIN_VALID_DIASTOLIC y $MAX_VALID_DIASTOLIC mmHg (ej. 80)."
            )
        }
        if (systolic <= diastolic) {
            return ValidationResult.Error("La presión sistólica (alta) debe ser mayor que la diastólica (baja).")
        }
        return ValidationResult.Valid
    }
}
