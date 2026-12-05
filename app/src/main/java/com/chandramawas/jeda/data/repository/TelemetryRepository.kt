package com.chandramawas.jeda.data.repository

import android.os.Build
import com.chandramawas.jeda.data.local.JedaDatabase
import com.chandramawas.jeda.data.local.entity.InterventionEventEntity
import com.chandramawas.jeda.data.local.entity.ParticipantProfileEntity
import com.chandramawas.jeda.data.local.entity.ScrollSessionEntity
import com.chandramawas.jeda.data.local.entity.TargetAppEntity
import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity
import com.chandramawas.jeda.data.local.export.LocalCsvExporter
import com.chandramawas.jeda.data.local.preferences.JedaPreferences
import com.chandramawas.jeda.data.remote.SupabaseClientProvider
import com.chandramawas.jeda.data.remote.dto.InterventionEventDto
import com.chandramawas.jeda.data.remote.dto.ParticipantProfileDto
import com.chandramawas.jeda.data.remote.dto.ScrollSessionDto
import com.chandramawas.jeda.data.remote.dto.TelemetryLogDto
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TelemetryRepository @Inject constructor(
    private val database: JedaDatabase,
    private val preferences: JedaPreferences,
    private val csvExporter: LocalCsvExporter,
    private val supabaseProvider: SupabaseClientProvider,
) {
    private val profileDao = database.participantProfileDao()
    private val targetAppDao = database.targetAppDao()
    private val sessionDao = database.scrollSessionDao()
    private val telemetryLogDao = database.telemetryLogDao()
    private val interventionDao = database.interventionEventDao()

    fun observeTargetApps(): Flow<List<TargetAppEntity>> = targetAppDao.observeAll()

    fun observeSessions(): Flow<List<ScrollSessionEntity>> = sessionDao.observeAll()

    fun observeRecentLogs(limit: Int = 200): Flow<List<TelemetryLogEntity>> =
        telemetryLogDao.observeRecent(limit)

    fun observeInterventions(): Flow<List<InterventionEventEntity>> = interventionDao.observeAll()

    fun observePendingSyncCount(): Flow<Int> = combine(
        sessionDao.observeUnsyncedCount(),
        telemetryLogDao.observeUnsyncedCount(),
        interventionDao.observeUnsyncedCount(),
    ) { sessions, logs, events -> sessions + logs + events }

    suspend fun ensureDefaultsInitialized() {
        if (targetAppDao.countAll() == 0) {
            targetAppDao.upsertAll(TargetAppEntity.DEFAULT_APPS)
        }
        val uuid = preferences.getOrCreateDeviceUuid()
        if (profileDao.getProfile() == null) {
            val settings = preferences.settingsFlow.first()
            profileDao.upsert(
                ParticipantProfileEntity(
                    deviceUuid = uuid,
                    sensitivityPreset = settings.sensitivityPreset.name,
                    isBaselineMode = settings.isBaselineMode,
                    doomscrollingScaleScore = settings.doomscrollingScaleScore,
                    deviceOem = Build.MANUFACTURER ?: "Unknown",
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun syncProfileFromPreferences() {
        val settings = preferences.settingsFlow.first()
        val existing = profileDao.getProfile()
        val uuid = existing?.deviceUuid ?: preferences.getOrCreateDeviceUuid()
        profileDao.upsert(
            ParticipantProfileEntity(
                deviceUuid = uuid,
                sensitivityPreset = settings.sensitivityPreset.name,
                isBaselineMode = settings.isBaselineMode,
                doomscrollingScaleScore = settings.doomscrollingScaleScore,
                deviceOem = existing?.deviceOem ?: (Build.MANUFACTURER ?: "Unknown"),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            )
        )
    }

    suspend fun getMonitoredPackages(): Set<String> =
        targetAppDao.getMonitoredPackages().toSet()

    suspend fun setTargetAppMonitored(packageName: String, isMonitored: Boolean) {
        targetAppDao.setMonitored(packageName, isMonitored)
    }

    suspend fun upsertTargetApp(app: TargetAppEntity) {
        targetAppDao.upsert(app)
    }

    suspend fun upsertSession(session: ScrollSessionEntity) {
        sessionDao.upsert(session)
    }

    suspend fun saveLog(log: TelemetryLogEntity) {
        telemetryLogDao.insert(log)
    }

    suspend fun saveIntervention(event: InterventionEventEntity) {
        interventionDao.insert(event)
    }

    suspend fun exportCsvToLocal(): File {
        val logs = telemetryLogDao.getAll()
        return csvExporter.exportTelemetryLogs(logs)
    }

    /**
     * Uploads unsynced anonymized rows to Supabase PostgreSQL only when opt-in research sync is enabled.
     */
    suspend fun syncPendingData(): Result<Int> = runCatching {
        val settings = preferences.settingsFlow.first()
        if (!settings.isResearchSyncOptIn) {
            return@runCatching 0
        }
        val client = supabaseProvider.client
            ?: error("Supabase belum dikonfigurasi pada local.properties")

        ensureDefaultsInitialized()
        val profile = profileDao.getProfile()
        if (profile != null) {
            client.from("participant_profiles").upsert(
                ParticipantProfileDto(
                    deviceUuid = profile.deviceUuid,
                    sensitivityPreset = settings.sensitivityPreset.name,
                    isBaselineMode = settings.isBaselineMode,
                    doomscrollingScaleScore = settings.doomscrollingScaleScore,
                    deviceOem = profile.deviceOem,
                    createdAt = Instant.ofEpochMilli(profile.createdAt).toString(),
                )
            )
        }

        var syncedCount = 0

        val unsyncedSessions = sessionDao.getUnsynced()
        if (unsyncedSessions.isNotEmpty()) {
            client.from("scroll_sessions").upsert(
                unsyncedSessions.map {
                    ScrollSessionDto(
                        sessionId = it.sessionId,
                        deviceUuid = it.deviceUuid,
                        startedAt = Instant.ofEpochMilli(it.startedAt).toString(),
                        endedAt = it.endedAt?.let { end -> Instant.ofEpochMilli(end).toString() },
                        totalDurationMin = it.totalDurationMin,
                        maxDoomscrollIndex = it.maxDoomscrollIndex,
                        avgDoomscrollIndex = it.avgDoomscrollIndex,
                        totalSwipes = it.totalSwipes,
                        isBaselineSession = it.isBaselineSession,
                    )
                }
            )
            sessionDao.markSynced(unsyncedSessions.map { it.sessionId })
            syncedCount += unsyncedSessions.size
        }

        val unsyncedLogs = telemetryLogDao.getUnsynced()
        if (unsyncedLogs.isNotEmpty()) {
            client.from("telemetry_logs").upsert(
                unsyncedLogs.map {
                    TelemetryLogDto(
                        logId = it.logId,
                        sessionId = it.sessionId,
                        packageName = it.packageName,
                        recordedAt = Instant.ofEpochMilli(it.recordedAt).toString(),
                        swipeFreqPerMin = it.swipeFreqPerMin,
                        shortDwellPct = it.shortDwellPct,
                        sessionMinutes = it.sessionMinutes,
                        circadianScore = it.circadianScore,
                        doomscrollIndex = it.doomscrollIndex,
                        frictionLevel = it.frictionLevel,
                    )
                }
            )
            telemetryLogDao.markSynced(unsyncedLogs.map { it.logId })
            syncedCount += unsyncedLogs.size
        }

        val unsyncedEvents = interventionDao.getUnsynced()
        if (unsyncedEvents.isNotEmpty()) {
            client.from("intervention_events").upsert(
                unsyncedEvents.map {
                    InterventionEventDto(
                        eventId = it.eventId,
                        sessionId = it.sessionId,
                        packageName = it.packageName,
                        triggeredAt = Instant.ofEpochMilli(it.triggeredAt).toString(),
                        frictionLevel = it.frictionLevel,
                        doomscrollIndex = it.doomscrollIndex,
                        userAction = it.userAction,
                    )
                }
            )
            interventionDao.markSynced(unsyncedEvents.map { it.eventId })
            syncedCount += unsyncedEvents.size
        }

        syncedCount
    }
}
