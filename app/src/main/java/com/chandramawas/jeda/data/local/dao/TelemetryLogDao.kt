package com.chandramawas.jeda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TelemetryLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: TelemetryLogEntity)

    @Query("SELECT * FROM telemetry_logs ORDER BY recorded_at DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<TelemetryLogEntity>>

    @Query("SELECT * FROM telemetry_logs ORDER BY recorded_at ASC")
    suspend fun getAll(): List<TelemetryLogEntity>

    @Query("SELECT * FROM telemetry_logs WHERE is_synced = 0 ORDER BY recorded_at ASC LIMIT :batchSize")
    suspend fun getUnsynced(batchSize: Int = 500): List<TelemetryLogEntity>

    @Query("SELECT COUNT(*) FROM telemetry_logs WHERE is_synced = 0")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("UPDATE telemetry_logs SET is_synced = 1 WHERE log_id IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}
