package com.mipresion.app.domain.logic

import com.mipresion.app.domain.model.AverageReading
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.PressureStats
import com.mipresion.app.domain.model.ThresholdSettings
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

object StatsCalculator {

    fun calculate(
        measurements: List<BloodPressureMeasurement>,
        thresholds: ThresholdSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): PressureStats {
        if (measurements.isEmpty()) return PressureStats()

        val sortedDesc = measurements.sortedByDescending { it.timestampMillis }
        val latest = sortedDesc.first()
        val latestCategory = BloodPressureClassifier.classify(
            latest.systolic,
            latest.diastolic,
            thresholds
        )

        val sevenDaysAgo = nowMillis - TimeUnit.DAYS.toMillis(7)
        val thirtyDaysAgo = nowMillis - TimeUnit.DAYS.toMillis(30)

        val last7 = sortedDesc.filter { it.timestampMillis >= sevenDaysAgo }
        val last30 = sortedDesc.filter { it.timestampMillis >= thirtyDaysAgo }

        return PressureStats(
            latest = latest,
            latestCategory = latestCategory,
            last7Days = averageOf(last7, thresholds),
            last30Days = averageOf(last30, thresholds),
            totalCount = measurements.size
        )
    }

    fun averageOf(
        items: List<BloodPressureMeasurement>,
        thresholds: ThresholdSettings
    ): AverageReading? {
        if (items.isEmpty()) return null
        val avgSys = items.map { it.systolic }.average().roundToInt()
        val avgDia = items.map { it.diastolic }.average().roundToInt()
        return AverageReading(
            avgSystolic = avgSys,
            avgDiastolic = avgDia,
            count = items.size,
            category = BloodPressureClassifier.classify(avgSys, avgDia, thresholds)
        )
    }
}
