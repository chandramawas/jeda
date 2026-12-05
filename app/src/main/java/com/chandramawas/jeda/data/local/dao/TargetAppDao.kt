package com.chandramawas.jeda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chandramawas.jeda.data.local.entity.TargetAppEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetAppDao {
    @Query("SELECT * FROM target_apps ORDER BY is_default DESC, app_label ASC")
    fun observeAll(): Flow<List<TargetAppEntity>>

    @Query("SELECT * FROM target_apps WHERE is_monitored = 1")
    fun observeMonitored(): Flow<List<TargetAppEntity>>

    @Query("SELECT package_name FROM target_apps WHERE is_monitored = 1")
    suspend fun getMonitoredPackages(): List<String>

    @Query("SELECT COUNT(*) FROM target_apps")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<TargetAppEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: TargetAppEntity)

    @Query("UPDATE target_apps SET is_monitored = :isMonitored WHERE package_name = :packageName")
    suspend fun setMonitored(packageName: String, isMonitored: Boolean)
}
