package com.chandramawas.jeda.service

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chandramawas.jeda.R
import com.chandramawas.jeda.data.local.entity.InterventionEventEntity
import com.chandramawas.jeda.data.local.entity.ScrollSessionEntity
import com.chandramawas.jeda.data.local.entity.TelemetryLogEntity
import com.chandramawas.jeda.data.local.preferences.JedaPreferences
import com.chandramawas.jeda.data.local.preferences.JedaSettingsState
import com.chandramawas.jeda.data.repository.TelemetryRepository
import com.chandramawas.jeda.domain.model.FrictionLevel
import com.chandramawas.jeda.domain.model.UserAction
import com.chandramawas.jeda.domain.session.CrossAppSessionTracker
import com.chandramawas.jeda.domain.session.SessionSummary
import com.chandramawas.jeda.domain.usecase.EvaluateScrollWindowUseCase
import com.chandramawas.jeda.service.overlay.FrictionOverlayManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import javax.inject.Inject

/**
 * Strict-Privacy AccessibilityService (canRetrieveWindowContent="false").
 * Listens only to TYPE_WINDOW_STATE_CHANGED and TYPE_VIEW_SCROLLED without reading screen content.
 */
@AndroidEntryPoint
class JedaAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var sessionTracker: CrossAppSessionTracker

    @Inject
    lateinit var evaluateScrollWindowUseCase: EvaluateScrollWindowUseCase

    @Inject
    lateinit var overlayManager: FrictionOverlayManager

    @Inject
    lateinit var telemetryRepository: TelemetryRepository

    @Inject
    lateinit var preferences: JedaPreferences

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var evaluationJob: Job? = null
    private var screenStateReceiver: ScreenStateReceiver? = null

    @Volatile
    private var monitoredPackages: Set<String> = emptySet()

    @Volatile
    private var currentSettings: JedaSettingsState = JedaSettingsState()

    @Volatile
    private var cachedImePackages: Set<String> = emptySet()

    @Volatile
    private var lastImeRefreshMs: Long = 0L

    private var activeSessionMaxIndex: Double = 0.0
    private var activeSessionSumIndex: Double = 0.0
    private var activeSessionEvalCount: Int = 0

    override fun onServiceConnected() {
        super.onServiceConnected()
        refreshImePackages()
        observeSettingsAndTargets()
        registerScreenReceiver()
        showOngoingStatusNotification()
        startEvaluationLoop()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val nowMs = System.currentTimeMillis()
        val isTarget = pkg in monitoredPackages

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                if (TransientWindowFilter.shouldIgnoreWindowChange(
                        eventPackage = pkg,
                        eventClassName = event.className?.toString(),
                        selfPackage = packageName,
                        hasActiveOverlay = overlayManager.hasActiveOverlay(),
                        isPreviewActive = overlayManager.isPreviewActive(),
                        imePackages = getImePackages(nowMs),
                    )
                ) {
                    return
                }
                val closed = sessionTracker.onAppForeground(
                    packageName = pkg,
                    isTargetApp = isTarget,
                    nowMs = nowMs,
                )
                if (closed != null) {
                    finalizeClosedSession(closed)
                }
                if (!isTarget) {
                    overlayManager.clearAllOverlays()
                }
            }

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (isTarget) {
                    val hadSession = sessionTracker.activeSessionId != null
                    sessionTracker.onScrollEvent(packageName = pkg, nowMs = nowMs)
                    if (!hadSession) {
                        resetSessionMetrics()
                    }
                }
            }
        }
    }

    override fun onInterrupt() {
        overlayManager.clearAllOverlays()
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterScreenReceiver()
        evaluationJob?.cancel()
        overlayManager.clearAllOverlays()
        cancelOngoingStatusNotification()
        serviceScope.cancel()
    }

    fun navigateToHome() {
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun observeSettingsAndTargets() {
        serviceScope.launch {
            telemetryRepository.ensureDefaultsInitialized()
            telemetryRepository.observeTargetApps().collectLatest { apps ->
                monitoredPackages = apps.filter { it.isMonitored }.map { it.packageName }.toSet()
            }
        }
        serviceScope.launch {
            preferences.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                sessionTracker.timeScaleMultiplier = settings.demoTimeScale
            }
        }
    }

    private fun registerScreenReceiver() {
        val receiver = ScreenStateReceiver(
            onScreenOff = {
                sessionTracker.onScreenOff(System.currentTimeMillis())
                overlayManager.clearAllOverlays()
            },
            onUserPresent = {
                val closed = sessionTracker.onUserPresent(System.currentTimeMillis())
                if (closed != null) {
                    finalizeClosedSession(closed)
                }
            },
        )
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        screenStateReceiver = receiver
    }

    private fun unregisterScreenReceiver() {
        screenStateReceiver?.let {
            runCatching { unregisterReceiver(it) }
        }
        screenStateReceiver = null
    }

    private fun startEvaluationLoop() {
        evaluationJob?.cancel()
        evaluationJob = serviceScope.launch {
            while (isActive) {
                delay(CrossAppSessionTracker.EVALUATION_INTERVAL_MS)
                evaluateCurrentWindow()
            }
        }
    }

    private suspend fun evaluateCurrentWindow() {
        val nowMs = System.currentTimeMillis()
        val expired = sessionTracker.checkSessionExpiry(nowMs)
        if (expired != null) {
            finalizeClosedSession(expired)
            if (!overlayManager.isPreviewActive()) {
                overlayManager.clearAllOverlays()
            }
            return
        }

        val sessionId = sessionTracker.activeSessionId ?: return
        val activePkg = sessionTracker.currentPackage ?: return
        if (!sessionTracker.isMonitoringTargetForeground) return

        val settings = currentSettings
        val deviceUuid = settings.deviceUuid.ifBlank { preferences.getOrCreateDeviceUuid() }
        val localHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        val output = evaluateScrollWindowUseCase(
            tracker = sessionTracker,
            nowMs = nowMs,
            localHourOfDay = localHour,
            preset = settings.sensitivityPreset,
        )

        val index = output.fuzzyResult.doomscrollIndex
        activeSessionMaxIndex = maxOf(activeSessionMaxIndex, index)
        activeSessionSumIndex += index
        activeSessionEvalCount++

        val sessionStartedAt = sessionTracker.activeSessionStartMs.takeIf { it > 0L } ?: nowMs
        telemetryRepository.upsertSession(
            ScrollSessionEntity(
                sessionId = sessionId,
                deviceUuid = deviceUuid,
                startedAt = sessionStartedAt,
                endedAt = null,
                totalDurationMin = output.features.sessionMinutes.toFloat(),
                maxDoomscrollIndex = activeSessionMaxIndex.toFloat(),
                avgDoomscrollIndex = (activeSessionSumIndex / activeSessionEvalCount).toFloat(),
                totalSwipes = sessionTracker.activeSessionTotalSwipes,
                isBaselineSession = settings.isBaselineMode,
                isSynced = false,
            )
        )

        telemetryRepository.saveLog(
            TelemetryLogEntity(
                logId = UUID.randomUUID().toString(),
                sessionId = sessionId,
                packageName = activePkg,
                recordedAt = nowMs,
                swipeFreqPerMin = output.features.swipeFreqPerMin.toInt(),
                shortDwellPct = output.features.shortDwellPct.toFloat(),
                sessionMinutes = output.features.sessionMinutes.toFloat(),
                circadianScore = output.features.circadianScore.toFloat(),
                doomscrollIndex = index.toFloat(),
                frictionLevel = output.fuzzyResult.frictionLevel.code,
                isSynced = false,
            )
        )

        if (settings.isBaselineMode || sessionTracker.isSnoozed(nowMs)) {
            if (!overlayManager.isPreviewActive()) {
                overlayManager.clearAllOverlays()
            }
            return
        }

        overlayManager.applyFriction(
            level = output.fuzzyResult.frictionLevel,
            doomscrollIndex = index,
            preset = settings.sensitivityPreset,
            isPillInCooldown = sessionTracker.isPillInCooldown(nowMs),
            enableGrayscaleAdb = settings.isGrayscaleAdbEnabled,
            onPillBreakClicked = {
                recordIntervention(sessionId, activePkg, FrictionLevel.NUDGE_PILL, index, UserAction.EXITED_HOME)
                overlayManager.clearAllOverlays()
                navigateToHome()
            },
            onPillDismissed = {
                sessionTracker.activatePillCooldown(System.currentTimeMillis())
                recordIntervention(sessionId, activePkg, FrictionLevel.NUDGE_PILL, index, UserAction.PILL_DISMISSED)
            },
            onPauseExitHome = {
                recordIntervention(sessionId, activePkg, FrictionLevel.MINDFUL_PAUSE, index, UserAction.EXITED_HOME)
                navigateToHome()
            },
            onPauseSnooze = {
                sessionTracker.activateSnooze(System.currentTimeMillis())
                recordIntervention(sessionId, activePkg, FrictionLevel.MINDFUL_PAUSE, index, UserAction.SNOOZED_5MIN)
            },
        )
    }

    private fun recordIntervention(
        sessionId: String,
        packageName: String,
        level: FrictionLevel,
        doomscrollIndex: Double,
        action: UserAction,
    ) {
        serviceScope.launch {
            telemetryRepository.saveIntervention(
                InterventionEventEntity(
                    eventId = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    packageName = packageName,
                    triggeredAt = System.currentTimeMillis(),
                    frictionLevel = level.code,
                    doomscrollIndex = doomscrollIndex.toFloat(),
                    userAction = action.name,
                    isSynced = false,
                )
            )
        }
    }

    private fun finalizeClosedSession(summary: SessionSummary) {
        val maxIdx = activeSessionMaxIndex
        val avgIdx = if (activeSessionEvalCount > 0) activeSessionSumIndex / activeSessionEvalCount else 0.0
        resetSessionMetrics()

        serviceScope.launch {
            val deviceUuid = preferences.getOrCreateDeviceUuid()
            telemetryRepository.upsertSession(
                ScrollSessionEntity(
                    sessionId = summary.sessionId,
                    deviceUuid = deviceUuid,
                    startedAt = summary.startedAtMs,
                    endedAt = summary.endedAtMs,
                    totalDurationMin = summary.totalDurationMin.toFloat(),
                    maxDoomscrollIndex = maxIdx.toFloat(),
                    avgDoomscrollIndex = avgIdx.toFloat(),
                    totalSwipes = summary.totalSwipes,
                    isBaselineSession = currentSettings.isBaselineMode,
                    isSynced = false,
                )
            )
        }
    }

    private fun resetSessionMetrics() {
        activeSessionMaxIndex = 0.0
        activeSessionSumIndex = 0.0
        activeSessionEvalCount = 0
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            STATUS_CHANNEL_ID,
            getString(R.string.notification_channel_status_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_status_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private fun showOngoingStatusNotification() {
        createNotificationChannel()
        if (!hasNotificationPermission()) return

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = launchIntent?.let { intent ->
            PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val notification = NotificationCompat.Builder(this, STATUS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.notification_status_title))
            .setContentText(getString(R.string.notification_status_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .apply {
                if (contentPendingIntent != null) {
                    setContentIntent(contentPendingIntent)
                }
            }
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(STATUS_NOTIFICATION_ID, notification)
        }
    }

    private fun cancelOngoingStatusNotification() {
        runCatching {
            NotificationManagerCompat.from(this).cancel(STATUS_NOTIFICATION_ID)
        }
    }

    private fun getImePackages(nowMs: Long): Set<String> {
        if (cachedImePackages.isEmpty() || (nowMs - lastImeRefreshMs) > IME_CACHE_TTL_MS) {
            refreshImePackages(nowMs)
        }
        return cachedImePackages
    }

    private fun refreshImePackages(nowMs: Long = System.currentTimeMillis()) {
        val packages = runCatching {
            getSystemService(InputMethodManager::class.java)
                ?.enabledInputMethodList
                ?.mapNotNull { it.packageName }
                ?.toSet()
                .orEmpty()
        }.getOrDefault(cachedImePackages)
        cachedImePackages = packages
        lastImeRefreshMs = nowMs
    }

    private companion object {
        const val STATUS_CHANNEL_ID = "jeda_companion_status"
        const val STATUS_NOTIFICATION_ID = 1001
        const val IME_CACHE_TTL_MS = 30_000L
    }
}
