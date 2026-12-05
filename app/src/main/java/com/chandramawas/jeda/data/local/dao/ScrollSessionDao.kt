package com.chandramawas.jeda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chandramawas.jeda.data.local.entity.ScrollSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScrollSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: ScrollSessionEntity)

    @Query("SELECT * FROM scroll_sessions ORDER BY started_at DESC")
    fun observeAll(): Flow<List<ScrollSessionEntity>>

    @Query("SELECT * FROM scroll_sessions WHERE started_at >= :sinceMs ORDER BY started_at DESC")
    fun observeSince(sinceMs: Long): Flow<List<ScrollSessionEntity>>

    @Query("SELECT * FROM scroll_sessions WHERE is_synced = 0")
    suspend fun getUnsynced(): List<ScrollSessionEntity>

    @Query("SELECT COUNT(*) FROM scroll_sessions WHERE is_synced = 0")
    fun observeUnsyncedCount(): Flow<Int>

    @Query("UPDATE scroll_sessions SET is_synced = 1 WHERE session_id IN (:ids)")
    suspend fun markSynced(ids: List<String>)
}
