package com.chandramawas.jeda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "intervention_events",
    foreignKeys = [
        ForeignKey(
            entity = ScrollSessionEntity::class,
            parentColumns = ["session_id"],
            childColumns = ["session_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["session_id"]),
        Index(value = ["triggered_at"]),
        Index(value = ["is_synced"]),
    ],
)
data class InterventionEventEntity(
    @PrimaryKey
    @ColumnInfo(name = "event_id")
    val eventId: String,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "triggered_at")
    val triggeredAt: Long,
    @ColumnInfo(name = "friction_level")
    val frictionLevel: Int,
    @ColumnInfo(name = "doomscroll_index")
    val doomscrollIndex: Float,
    @ColumnInfo(name = "user_action")
    val userAction: String,
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,
)
