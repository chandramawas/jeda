package com.chandramawas.jeda.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ParticipantProfileDto(
    @SerialName("device_uuid") val deviceUuid: String,
    @SerialName("sensitivity_preset") val sensitivityPreset: String,
    @SerialName("is_baseline_mode") val isBaselineMode: Boolean,
    @SerialName("doomscrolling_scale_score") val doomscrollingScaleScore: Int? = null,
    @SerialName("device_oem") val deviceOem: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class ScrollSessionDto(
    @SerialName("session_id") val sessionId: String,
    @SerialName("device_uuid") val deviceUuid: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("total_duration_min") val totalDurationMin: Float,
    @SerialName("max_doomscroll_index") val maxDoomscrollIndex: Float,
    @SerialName("avg_doomscroll_index") val avgDoomscrollIndex: Float,
    @SerialName("total_swipes") val totalSwipes: Int,
    @SerialName("is_baseline_session") val isBaselineSession: Boolean,
)

@Serializable
data class TelemetryLogDto(
    @SerialName("log_id") val logId: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("package_name") val packageName: String,
    @SerialName("recorded_at") val recordedAt: String,
    @SerialName("swipe_freq_per_min") val swipeFreqPerMin: Int,
    @SerialName("short_dwell_pct") val shortDwellPct: Float,
    @SerialName("session_minutes") val sessionMinutes: Float,
    @SerialName("circadian_score") val circadianScore: Float,
    @SerialName("doomscroll_index") val doomscrollIndex: Float,
    @SerialName("friction_level") val frictionLevel: Int,
)

@Serializable
data class InterventionEventDto(
    @SerialName("event_id") val eventId: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("package_name") val packageName: String,
    @SerialName("triggered_at") val triggeredAt: String,
    @SerialName("friction_level") val frictionLevel: Int,
    @SerialName("doomscroll_index") val doomscrollIndex: Float,
    @SerialName("user_action") val userAction: String,
)
