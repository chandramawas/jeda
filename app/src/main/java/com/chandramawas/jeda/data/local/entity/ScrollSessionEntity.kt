package com.chandramawas.jeda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scroll_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ParticipantProfileEntity::class,
            parentColumns = ["device_uuid"],
            childColumns = ["device_uuid"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["device_uuid"]), Index(value = ["is_synced"])],
)
data class ScrollSessionEntity(
    @PrimaryKey
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "device_uuid")
    val deviceUuid: String,
    @ColumnInfo(name = "started_at")
    val startedAt: Long,
    @ColumnInfo(name = "ended_at")
    val endedAt: Long? = null,
    @ColumnInfo(name = "total_duration_min")
    val totalDurationMin: Float = 0f,
    @ColumnInfo(name = "max_doomscroll_index")
    val maxDoomscrollIndex: Float = 0f,
    @ColumnInfo(name = "avg_doomscroll_index")
    val avgDoomscrollIndex: Float = 0f,
    @ColumnInfo(name = "total_swipes")
    val totalSwipes: Int = 0,
    @ColumnInfo(name = "is_baseline_session")
    val isBaselineSession: Boolean = false,
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,
)
