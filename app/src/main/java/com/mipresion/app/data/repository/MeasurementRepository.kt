package com.mipresion.app.data.repository

import com.mipresion.app.data.local.MeasurementDao
import com.mipresion.app.data.local.toDomain
import com.mipresion.app.data.local.toEntity
import com.mipresion.app.domain.model.BloodPressureMeasurement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MeasurementRepository(private val dao: MeasurementDao) {

    fun observeAll(): Flow<List<BloodPressureMeasurement>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    suspend fun getInDateRange(
        startMillis: Long,
        endMillis: Long
    ): List<BloodPressureMeasurement> =
        dao.getInDateRange(startMillis, endMillis).map { it.toDomain() }

    suspend fun save(measurement: BloodPressureMeasurement): Long {
        return if (measurement.id == 0L) {
            dao.insert(measurement.toEntity())
        } else {
            dao.update(measurement.toEntity())
            measurement.id
        }
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }
}
