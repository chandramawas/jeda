package com.chandramawas.jeda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "telemetry_logs",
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
        Index(value = ["package_name"]),
        Index(value = ["recorded_at"]),
        Index(value = ["is_synced"]),
    ],
)
data class TelemetryLogEntity(
    @PrimaryKey
    @ColumnInfo(name = "log_id")
    val logId: String,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    @ColumnInfo(name = "swipe_freq_per_min")
    val swipeFreqPerMin: Int,
    @ColumnInfo(name = "short_dwell_pct")
    val shortDwellPct: Float,
    @ColumnInfo(name = "session_minutes")
    val sessionMinutes: Float,
    @ColumnInfo(name = "circadian_score")
    val circadianScore: Float,
    @ColumnInfo(name = "doomscroll_index")
    val doomscrollIndex: Float,
    @ColumnInfo(name = "friction_level")
    val frictionLevel: Int,
    @ColumnInfo(name = "is_synced")
    val isSynced: Boolean = false,
)
