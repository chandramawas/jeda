package com.chandramawas.jeda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chandramawas.jeda.data.local.entity.InterventionEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InterventionEventDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: InterventionEventEntity)

    @Query("SELECT * FROM intervention_events ORDER BY triggered_at DESC")
    fun observeAll(): Flow<List<InterventionEventEntity>>

    @Query("SELECT * FROM intervention_events WHERE is_synced = 0 ORDER BY triggered_at ASC")
    suspend fun getUnsynced(): List<InterventionEventEntity>

    @Query("SELECT COUNT(*) FROM intervention_events WHERE is_synced = 0")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("UPDATE intervention_events SET is_synced = 1 WHERE event_id IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}
