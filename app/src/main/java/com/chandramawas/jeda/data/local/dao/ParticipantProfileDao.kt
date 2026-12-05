package com.chandramawas.jeda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chandramawas.jeda.data.local.entity.ParticipantProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParticipantProfileDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ParticipantProfileEntity)

    @Query("SELECT * FROM participant_profiles LIMIT 1")
    suspend fun getProfile(): ParticipantProfileEntity?

    @Query("SELECT * FROM participant_profiles LIMIT 1")
    fun observeProfile(): Flow<ParticipantProfileEntity?>
}
