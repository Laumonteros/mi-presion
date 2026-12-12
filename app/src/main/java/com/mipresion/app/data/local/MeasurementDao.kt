package com.mipresion.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {

    @Query("SELECT * FROM measurements ORDER BY timestamp_millis DESC")
    fun observeAll(): Flow<List<MeasurementEntity>>

    @Query(
        "SELECT * FROM measurements WHERE timestamp_millis BETWEEN :startMillis AND :endMillis ORDER BY timestamp_millis ASC"
    )
    suspend fun getInDateRange(startMillis: Long, endMillis: Long): List<MeasurementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MeasurementEntity): Long

    @Update
    suspend fun update(entity: MeasurementEntity)

    @Delete
    suspend fun delete(entity: MeasurementEntity)

    @Query("DELETE FROM measurements WHERE id = :id")
    suspend fun deleteById(id: Long)
}
