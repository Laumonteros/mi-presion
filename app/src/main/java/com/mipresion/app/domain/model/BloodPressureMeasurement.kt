package com.mipresion.app.domain.model

enum class DayPeriod(val label: String) {
    MORNING("Mañana"),
    AFTERNOON("Tarde"),
    NIGHT("Noche");

    companion object {
        fun fromHour(hourOfDay: Int): DayPeriod = when (hourOfDay) {
            in 5..12 -> MORNING
            in 13..19 -> AFTERNOON
            else -> NIGHT
        }

        fun fromNameOrDefault(value: String): DayPeriod =
            entries.firstOrNull { it.name == value } ?: MORNING
    }
}

data class BloodPressureMeasurement(
    val id: Long = 0L,
    val systolic: Int,
    val diastolic: Int,
    val timestampMillis: Long,
    val dayPeriod: DayPeriod,
    val notes: String = ""
)
