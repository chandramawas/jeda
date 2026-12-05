package com.chandramawas.jeda.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.chandramawas.jeda.data.local.dao.InterventionEventDao
import com.chandramawas.jeda.data.local.dao.ParticipantProfileDao
import com.chandramawas.jeda.data.local.dao.ScrollSessionDao
import com.chandramawas.jeda.data.local.dao.TargetAppDao
import com.chandramawas.jeda.data.local.dao.TelemetryLogDao
import com.chandramawas.jeda.data.local.entity.InterventionEventEntity
import com.chandramawas.jeda.data.local.entity.ParticipantProfileEntity
import com.chandramawas.jeda.data.local.entity.ScrollSessionEntity
import com.chandramawas.jeda.data.local.entity.TargetAppEntity
import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity

@Database(
    entities = [
        ParticipantProfileEntity::class,
        TargetAppEntity::class,
        ScrollSessionEntity::class,
        TelemetryLogEntity::class,
        InterventionEventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class JedaDatabase : RoomDatabase() {
    abstract fun participantProfileDao(): ParticipantProfileDao
    abstract fun targetAppDao(): TargetAppDao
    abstract fun scrollSessionDao(): ScrollSessionDao
    abstract fun telemetryLogDao(): TelemetryLogDao
    abstract fun interventionEventDao(): InterventionEventDao

    companion object {
        const val DATABASE_NAME = "jeda_database.db"
    }
}
