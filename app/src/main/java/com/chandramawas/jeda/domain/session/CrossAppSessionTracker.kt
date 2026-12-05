package com.chandramawas.jeda.domain.session

import com.chandramawas.jeda.domain.fuzzy.MembershipFunctions
import com.chandramawas.jeda.domain.model.TelemetryFeatures
import java.util.UUID

data class SessionSummary(
    val sessionId: String,
    val startedAtMs: Long,
    val endedAtMs: Long,
    val totalDurationMin: Double,
    val totalSwipes: Int,
)

/**
 * Tracks cross-app social media sessions using a 60-second sliding window,
 * fixed 300ms scroll debounce, and 120-second cooldown reset when leaving target apps or turning screen off.
 */
class CrossAppSessionTracker(
    private val debounceMs: Long = FIXED_DEBOUNCE_MS,
    private val slidingWindowMs: Long = SLIDING_WINDOW_MS,
    private val sessionCooldownResetMs: Long = SESSION_COOLDOWN_RESET_MS,
) {

    private val swipeTimestamps = ArrayDeque<Long>()
    private var currentSessionId: String? = null
    private var sessionStartMs: Long = 0L
    private var lastTargetActiveMs: Long = 0L
    private var lastSwipeMs: Long = Long.MIN_VALUE
    private var screenOffAtMs: Long? = null
    private var activePackageName: String? = null
    private var isForegroundTarget: Boolean = false
    private var totalSessionSwipes: Int = 0

    private var snoozeUntilMs: Long = 0L
    private var pillDismissedUntilMs: Long = 0L

    @Volatile
    var timeScaleMultiplier: Double = 1.0

    val activeSessionId: String?
        get() = currentSessionId

    val activeSessionStartMs: Long
        get() = sessionStartMs

    val activeSessionTotalSwipes: Int
        get() = totalSessionSwipes

    val currentPackage: String?
        get() = activePackageName

    val isMonitoringTargetForeground: Boolean
        get() = isForegroundTarget

    /**
     * Handles foreground window changes. Returns a closed [SessionSummary] if an existing session expired.
     */
    @Synchronized
    fun onAppForeground(
        packageName: String,
        isTargetApp: Boolean,
        nowMs: Long,
    ): SessionSummary? {
        var closedSummary: SessionSummary? = null

        if (currentSessionId != null && hasExpired(nowMs)) {
            closedSummary = endSessionInternal(nowMs)
        }

        if (isTargetApp) {
            screenOffAtMs = null
            if (currentSessionId == null) {
                startNewSession(nowMs)
            }
            activePackageName = packageName
            isForegroundTarget = true
            lastTargetActiveMs = nowMs
        } else {
            if (isForegroundTarget) {
                lastTargetActiveMs = nowMs
            }
            isForegroundTarget = false
        }

        return closedSummary
    }

    /**
     * Records a debounced TYPE_VIEW_SCROLLED event (fixed 300ms debounce).
     * Returns true if the swipe passed debounce and was recorded.
     */
    @Synchronized
    fun onScrollEvent(
        packageName: String,
        nowMs: Long,
    ): Boolean {
        if (currentSessionId == null) {
            startNewSession(nowMs)
        }
        activePackageName = packageName
        isForegroundTarget = true
        lastTargetActiveMs = nowMs
        screenOffAtMs = null

        if (lastSwipeMs != Long.MIN_VALUE && (nowMs - lastSwipeMs) < debounceMs) {
            return false
        }

        lastSwipeMs = nowMs
        swipeTimestamps.addLast(nowMs)
        totalSessionSwipes++
        pruneOldSwipes(nowMs)
        return true
    }

    @Synchronized
    fun onScreenOff(nowMs: Long) {
        if (isForegroundTarget) {
            lastTargetActiveMs = nowMs
        }
        screenOffAtMs = nowMs
        isForegroundTarget = false
    }

    @Synchronized
    fun onUserPresent(nowMs: Long): SessionSummary? {
        val offAt = screenOffAtMs
        screenOffAtMs = null
        if (currentSessionId != null && offAt != null && (nowMs - offAt) > sessionCooldownResetMs) {
            return endSessionInternal(nowMs)
        }
        return null
    }

    /**
     * Checks if the active session should close due to >120s outside target apps or screen-off.
     */
    @Synchronized
    fun checkSessionExpiry(nowMs: Long): SessionSummary? {
        if (currentSessionId != null && hasExpired(nowMs)) {
            return endSessionInternal(nowMs)
        }
        return null
    }

    @Synchronized
    fun forceEndSession(nowMs: Long): SessionSummary? {
        if (currentSessionId == null) return null
        return endSessionInternal(nowMs)
    }

    @Synchronized
    fun computeWindowFeatures(
        nowMs: Long,
        localHourOfDay: Int,
    ): TelemetryFeatures {
        pruneOldSwipes(nowMs)

        val swipeFreqPerMin = swipeTimestamps.size.toDouble().coerceIn(0.0, 30.0)
        val shortDwellPct = computeShortDwellPercentage()

        val rawElapsedMin = if (currentSessionId != null && nowMs >= sessionStartMs) {
            (nowMs - sessionStartMs) / 60_000.0
        } else {
            0.0
        }
        val scaledSessionMinutes = (rawElapsedMin * timeScaleMultiplier).coerceIn(0.0, 60.0)
        val circadianScore = MembershipFunctions.circadianScoreForHour(localHourOfDay)

        return TelemetryFeatures(
            swipeFreqPerMin = swipeFreqPerMin,
            shortDwellPct = shortDwellPct,
            sessionMinutes = scaledSessionMinutes,
            circadianScore = circadianScore,
        )
    }

    @Synchronized
    fun activateSnooze(nowMs: Long, durationMs: Long = SNOOZE_DURATION_MS) {
        snoozeUntilMs = nowMs + durationMs
    }

    @Synchronized
    fun isSnoozed(nowMs: Long): Boolean = nowMs < snoozeUntilMs

    @Synchronized
    fun activatePillCooldown(nowMs: Long, durationMs: Long = PILL_COOLDOWN_MS) {
        pillDismissedUntilMs = nowMs + durationMs
    }

    @Synchronized
    fun isPillInCooldown(nowMs: Long): Boolean = nowMs < pillDismissedUntilMs

    private fun startNewSession(nowMs: Long) {
        currentSessionId = UUID.randomUUID().toString()
        sessionStartMs = nowMs
        lastTargetActiveMs = nowMs
        lastSwipeMs = Long.MIN_VALUE
        totalSessionSwipes = 0
        swipeTimestamps.clear()
        pillDismissedUntilMs = 0L
    }

    private fun endSessionInternal(nowMs: Long): SessionSummary {
        val summary = SessionSummary(
            sessionId = currentSessionId!!,
            startedAtMs = sessionStartMs,
            endedAtMs = nowMs,
            totalDurationMin = ((nowMs - sessionStartMs).coerceAtLeast(0L) / 60_000.0) * timeScaleMultiplier,
            totalSwipes = totalSessionSwipes,
        )
        currentSessionId = null
        sessionStartMs = 0L
        lastTargetActiveMs = 0L
        lastSwipeMs = Long.MIN_VALUE
        screenOffAtMs = null
        activePackageName = null
        isForegroundTarget = false
        totalSessionSwipes = 0
        swipeTimestamps.clear()
        pillDismissedUntilMs = 0L
        return summary
    }

    private fun hasExpired(nowMs: Long): Boolean {
        val offAt = screenOffAtMs
        if (offAt != null && (nowMs - offAt) > sessionCooldownResetMs) {
            return true
        }
        if (!isForegroundTarget && lastTargetActiveMs > 0L && (nowMs - lastTargetActiveMs) > sessionCooldownResetMs) {
            return true
        }
        return false
    }

    private fun pruneOldSwipes(nowMs: Long) {
        val cutoff = nowMs - slidingWindowMs
        while (swipeTimestamps.isNotEmpty() && swipeTimestamps.first() < cutoff) {
            swipeTimestamps.removeFirst()
        }
    }

    private fun computeShortDwellPercentage(): Double {
        if (swipeTimestamps.size < 2) return 0.0
        var shortIntervals = 0
        val totalIntervals = swipeTimestamps.size - 1
        for (i in 1 until swipeTimestamps.size) {
            val deltaMs = swipeTimestamps[i] - swipeTimestamps[i - 1]
            if (deltaMs in SHORT_DWELL_MIN_MS..SHORT_DWELL_MAX_MS) {
                shortIntervals++
            }
        }
        return (shortIntervals.toDouble() / totalIntervals.toDouble()) * 100.0
    }

    companion object {
        const val FIXED_DEBOUNCE_MS = 300L
        const val SLIDING_WINDOW_MS = 60_000L
        const val EVALUATION_INTERVAL_MS = 10_000L
        const val SESSION_COOLDOWN_RESET_MS = 120_000L
        const val PILL_COOLDOWN_MS = 60_000L
        const val SNOOZE_DURATION_MS = 300_000L
        const val SHORT_DWELL_MIN_MS = 500L
        const val SHORT_DWELL_MAX_MS = 5_000L
    }
}
