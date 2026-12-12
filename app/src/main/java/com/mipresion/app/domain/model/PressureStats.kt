package com.mipresion.app.domain.model

data class AverageReading(
    val avgSystolic: Int,
    val avgDiastolic: Int,
    val count: Int,
    val category: BloodPressureCategory
)

data class PressureStats(
    val latest: BloodPressureMeasurement? = null,
    val latestCategory: BloodPressureCategory? = null,
    val last7Days: AverageReading? = null,
    val last30Days: AverageReading? = null,
    val totalCount: Int = 0
)
