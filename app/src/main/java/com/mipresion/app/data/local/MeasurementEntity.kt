package com.mipresion.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.mipresion.app.domain.model.BloodPressureMeasurement
import com.mipresion.app.domain.model.DayPeriod

@Entity(
    tableName = "measurements",
    indices = [Index(value = ["timestamp_millis"])]
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "systolic")
    val systolic: Int,

    @ColumnInfo(name = "diastolic")
    val diastolic: Int,

    @ColumnInfo(name = "timestamp_millis")
    val timestampMillis: Long,

    @ColumnInfo(name = "day_period")
    val dayPeriod: String,

    @ColumnInfo(name = "notes")
    val notes: String = ""
)

fun MeasurementEntity.toDomain(): BloodPressureMeasurement = BloodPressureMeasurement(
    id = id,
    systolic = systolic,
    diastolic = diastolic,
    timestampMillis = timestampMillis,
    dayPeriod = DayPeriod.fromNameOrDefault(dayPeriod),
    notes = notes
)

fun BloodPressureMeasurement.toEntity(): MeasurementEntity = MeasurementEntity(
    id = id,
    systolic = systolic,
    diastolic = diastolic,
    timestampMillis = timestampMillis,
    dayPeriod = dayPeriod.name,
    notes = notes.trim()
)
