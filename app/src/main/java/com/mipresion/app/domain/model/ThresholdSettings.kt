package com.mipresion.app.domain.model

data class ThresholdSettings(
    val normalMaxSystolic: Int = DEFAULT_NORMAL_MAX_SYSTOLIC,
    val normalMaxDiastolic: Int = DEFAULT_NORMAL_MAX_DIASTOLIC,
    val dangerMinSystolic: Int = DEFAULT_DANGER_MIN_SYSTOLIC
) {
    val highMinSystolic: Int get() = normalMaxSystolic + 1
    val highMaxSystolic: Int get() = dangerMinSystolic - 1
    val highMinDiastolic: Int get() = normalMaxDiastolic + 1

    fun isValid(): Boolean =
        normalMaxSystolic in 90..200 &&
            normalMaxDiastolic in 60..140 &&
            dangerMinSystolic in (normalMaxSystolic + 10)..260

    companion object {
        const val DEFAULT_NORMAL_MAX_SYSTOLIC = 139
        const val DEFAULT_NORMAL_MAX_DIASTOLIC = 90
        const val DEFAULT_DANGER_MIN_SYSTOLIC = 190
    }
}
