package com.chandramawas.jeda.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "participant_profiles")
data class ParticipantProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "device_uuid")
    val deviceUuid: String,
    @ColumnInfo(name = "sensitivity_preset")
    val sensitivityPreset: String = "STANDARD",
    @ColumnInfo(name = "is_baseline_mode")
    val isBaselineMode: Boolean = false,
    @ColumnInfo(name = "doomscrolling_scale_score")
    val doomscrollingScaleScore: Int? = null,
    @ColumnInfo(name = "device_oem")
    val deviceOem: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
