package com.chandramawas.jeda.domain.session

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CrossAppSessionTrackerTest {

    @Test
    fun `applies fixed 300ms debounce to rapid scroll events`() {
        val tracker = CrossAppSessionTracker()
        val pkg = "com.zhiliaoapp.musically"

        assertTrue(tracker.onScrollEvent(pkg, nowMs = 1_000L))
        assertFalse(tracker.onScrollEvent(pkg, nowMs = 1_150L))
        assertFalse(tracker.onScrollEvent(pkg, nowMs = 1_299L))
        assertTrue(tracker.onScrollEvent(pkg, nowMs = 1_300L))

        val features = tracker.computeWindowFeatures(nowMs = 1_500L, localHourOfDay = 14)
        assertEquals(2.0, features.swipeFreqPerMin)
    }

    @Test
    fun `computes short dwell percentage for intervals within 0_5s to 5_0s`() {
        val tracker = CrossAppSessionTracker()
        val pkg = "com.instagram.android"

        // Intervals: 2.0s (short), 3.0s (short), 8.0s (long), 4.0s (short) => 3/4 = 75%
        tracker.onScrollEvent(pkg, nowMs = 10_000L)
        tracker.onScrollEvent(pkg, nowMs = 12_000L)
        tracker.onScrollEvent(pkg, nowMs = 15_000L)
        tracker.onScrollEvent(pkg, nowMs = 23_000L)
        tracker.onScrollEvent(pkg, nowMs = 27_000L)

        val features = tracker.computeWindowFeatures(nowMs = 28_000L, localHourOfDay = 14)
        assertEquals(5.0, features.swipeFreqPerMin)
        assertEquals(75.0, features.shortDwellPct, 1e-6)
    }

    @Test
    fun `maintains cross-app session when switching target apps within 120 seconds`() {
        val tracker = CrossAppSessionTracker()

        tracker.onAppForeground("com.zhiliaoapp.musically", isTargetApp = true, nowMs = 0L)
        val firstSessionId = tracker.activeSessionId
        assertNotNull(firstSessionId)

        // Leave to launcher for 60 seconds (<= 120s)
        assertNull(tracker.onAppForeground("com.android.launcher", isTargetApp = false, nowMs = 60_000L))
        assertNull(tracker.onAppForeground("com.instagram.android", isTargetApp = true, nowMs = 120_000L))

        assertEquals(firstSessionId, tracker.activeSessionId)
    }

    @Test
    fun `resets session after more than 120 seconds outside target apps`() {
        val tracker = CrossAppSessionTracker()

        tracker.onAppForeground("com.zhiliaoapp.musically", isTargetApp = true, nowMs = 0L)
        val firstSessionId = tracker.activeSessionId

        tracker.onAppForeground("com.android.launcher", isTargetApp = false, nowMs = 60_000L)
        val closed = tracker.onAppForeground("com.instagram.android", isTargetApp = true, nowMs = 185_000L)

        assertNotNull(closed)
        assertEquals(firstSessionId, closed?.sessionId)
        assertNotEquals(firstSessionId, tracker.activeSessionId)
    }

    @Test
    fun `resets session when screen stays off for more than 120 seconds`() {
        val tracker = CrossAppSessionTracker()

        tracker.onAppForeground("com.google.android.youtube", isTargetApp = true, nowMs = 0L)
        tracker.onScreenOff(nowMs = 30_000L)

        val closed = tracker.onUserPresent(nowMs = 160_000L)
        assertNotNull(closed)
        assertNull(tracker.activeSessionId)
    }

    @Test
    fun `applies 10x demo time-scale multiplier to session duration`() {
        val tracker = CrossAppSessionTracker()
        tracker.timeScaleMultiplier = 10.0

        tracker.onAppForeground("com.zhiliaoapp.musically", isTargetApp = true, nowMs = 0L)
        val features = tracker.computeWindowFeatures(nowMs = 120_000L, localHourOfDay = 23)

        // 2 real minutes * 10x = 20 simulated minutes
        assertEquals(20.0, features.sessionMinutes, 1e-6)
    }

    @Test
    fun `tracks 60s pill cooldown and 5m snooze accurately`() {
        val tracker = CrossAppSessionTracker()

        tracker.activatePillCooldown(nowMs = 1_000L)
        assertTrue(tracker.isPillInCooldown(nowMs = 1_000L))
        assertTrue(tracker.isPillInCooldown(nowMs = 60_999L))
        assertFalse(tracker.isPillInCooldown(nowMs = 61_000L))

        tracker.activateSnooze(nowMs = 1_000L)
        assertTrue(tracker.isSnoozed(nowMs = 1_000L))
        assertTrue(tracker.isSnoozed(nowMs = 300_999L))
        assertFalse(tracker.isSnoozed(nowMs = 301_000L))
    }

    @Test
    fun `exposes activeSessionStartMs and activeSessionTotalSwipes across session lifecycle`() {
        val tracker = CrossAppSessionTracker()
        assertEquals(0L, tracker.activeSessionStartMs)
        assertEquals(0, tracker.activeSessionTotalSwipes)

        tracker.onAppForeground("com.zhiliaoapp.musically", isTargetApp = true, nowMs = 5_000L)
        assertEquals(5_000L, tracker.activeSessionStartMs)
        assertEquals(0, tracker.activeSessionTotalSwipes)

        assertTrue(tracker.onScrollEvent("com.zhiliaoapp.musically", nowMs = 6_000L))
        // Debounced (<300ms) swipe must not increment total swipes
        assertFalse(tracker.onScrollEvent("com.zhiliaoapp.musically", nowMs = 6_100L))
        assertTrue(tracker.onScrollEvent("com.zhiliaoapp.musically", nowMs = 6_500L))
        // Beyond 60s sliding window: total swipes retains cumulative session count
        assertTrue(tracker.onScrollEvent("com.instagram.android", nowMs = 80_000L))

        assertEquals(5_000L, tracker.activeSessionStartMs)
        assertEquals(3, tracker.activeSessionTotalSwipes)

        val features = tracker.computeWindowFeatures(nowMs = 80_000L, localHourOfDay = 14)
        assertEquals(1.0, features.swipeFreqPerMin)
        assertEquals(3, tracker.activeSessionTotalSwipes)

        tracker.forceEndSession(nowMs = 85_000L)
        assertEquals(0L, tracker.activeSessionStartMs)
        assertEquals(0, tracker.activeSessionTotalSwipes)
    }

    @Test
    fun `checkSessionExpiry closes only after exceeding 120s outside target or screen off`() {
        val tracker = CrossAppSessionTracker()
        assertNull(tracker.checkSessionExpiry(nowMs = 10_000L))

        tracker.onAppForeground("com.zhiliaoapp.musically", isTargetApp = true, nowMs = 1_000L)
        tracker.onScrollEvent("com.zhiliaoapp.musically", nowMs = 2_000L)
        assertNull(tracker.checkSessionExpiry(nowMs = 200_000L))

        tracker.onAppForeground("com.android.launcher", isTargetApp = false, nowMs = 10_000L)
        // Exactly 120_000ms after leaving target app is not expired yet
        assertNull(tracker.checkSessionExpiry(nowMs = 130_000L))

        val expired = tracker.checkSessionExpiry(nowMs = 130_001L)
        assertNotNull(expired)
        assertEquals(1_000L, expired?.startedAtMs)
        assertEquals(130_001L, expired?.endedAtMs)
        assertEquals(1, expired?.totalSwipes)
        assertNull(tracker.activeSessionId)
        assertEquals(0L, tracker.activeSessionStartMs)
        assertEquals(0, tracker.activeSessionTotalSwipes)

        // Screen-off expiry via checkSessionExpiry
        tracker.onAppForeground("com.instagram.android", isTargetApp = true, nowMs = 200_000L)
        tracker.onScreenOff(nowMs = 210_000L)
        assertNull(tracker.checkSessionExpiry(nowMs = 330_000L))
        val screenExpired = tracker.checkSessionExpiry(nowMs = 330_001L)
        assertNotNull(screenExpired)
        assertEquals(200_000L, screenExpired?.startedAtMs)
    }

    @Test
    fun `forceEndSession returns accurate summary and resets session state and pill cooldown`() {
        val tracker = CrossAppSessionTracker()
        assertNull(tracker.forceEndSession(nowMs = 1_000L))

        tracker.timeScaleMultiplier = 2.0
        tracker.onAppForeground("com.twitter.android", isTargetApp = true, nowMs = 10_000L)
        val sessionId = tracker.activeSessionId
        tracker.onScrollEvent("com.twitter.android", nowMs = 15_000L)
        tracker.onScrollEvent("com.twitter.android", nowMs = 20_000L)
        tracker.activatePillCooldown(nowMs = 25_000L)
        assertTrue(tracker.isPillInCooldown(nowMs = 30_000L))

        val summary = tracker.forceEndSession(nowMs = 70_000L)
        assertNotNull(summary)
        assertEquals(sessionId, summary?.sessionId)
        assertEquals(10_000L, summary?.startedAtMs)
        assertEquals(70_000L, summary?.endedAtMs)
        // 1 real minute * 2.0x multiplier = 2.0 minutes
        assertEquals(2.0, summary?.totalDurationMin ?: -1.0, 1e-6)
        assertEquals(2, summary?.totalSwipes)

        assertNull(tracker.activeSessionId)
        assertEquals(0L, tracker.activeSessionStartMs)
        assertEquals(0, tracker.activeSessionTotalSwipes)
        assertNull(tracker.currentPackage)
        assertFalse(tracker.isMonitoringTargetForeground)
        assertFalse(tracker.isPillInCooldown(nowMs = 30_000L))
    }
}
