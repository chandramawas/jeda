package com.chandramawas.jeda.domain.fuzzy

import com.chandramawas.jeda.domain.model.FrictionLevel
import com.chandramawas.jeda.domain.model.SensitivityPreset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MamdaniFuzzyEngineTest {

    private val engine = MamdaniFuzzyEngine()

    @Test
    fun `rule base contains all 54 unique combinations of 3x3x3x2 inputs`() {
        val rules = FuzzyRuleBase.rules
        assertEquals(54, rules.size)

        val uniqueAntecedents = rules.map {
            listOf(it.swipeFreq, it.shortDwell, it.duration, it.circadian)
        }.toSet()
        assertEquals(54, uniqueAntecedents.size)
    }

    @Test
    fun `matches Bab III manual step-by-step calculation within 0_01 tolerance`() {
        // Skenario Bab III: 23:30 WIB -> Fs=13, Rd=80%, Ts=22m, Ch=9.0 => D=82.17 (Level 2)
        val result = engine.evaluate(
            fs = 13.0,
            rd = 80.0,
            ts = 22.0,
            ch = MembershipFunctions.circadianScoreForHour(23),
            preset = SensitivityPreset.STANDARD,
        )

        val firedMap = result.firedRules.associate { it.rule.id to it.alpha }
        assertEquals(4, firedMap.size)
        assertEquals(0.20, firedMap.getValue("R34"), 1e-6)
        assertEquals(0.20, firedMap.getValue("R36"), 1e-6)
        assertEquals(0.30, firedMap.getValue("R52"), 1e-6)
        assertEquals(0.20, firedMap.getValue("R54"), 1e-6)

        assertEquals(0.20, result.aggregatedOutputStrengths.getValue(OutputSet.HIGH), 1e-6)
        assertEquals(0.30, result.aggregatedOutputStrengths.getValue(OutputSet.CRITICAL), 1e-6)

        assertEquals(817.7941, result.centroidNumerator, 0.01)
        assertEquals(9.9529, result.centroidDenominator, 0.01)
        assertEquals(82.17, result.doomscrollIndex, 0.01)
        assertEquals(FrictionLevel.NUDGE_PILL, result.frictionLevel)
    }

    @Test
    fun `escalates to Level 3 Mindful Pause when session reaches 25 minutes late at night`() {
        val result = engine.evaluate(
            fs = 13.0,
            rd = 80.0,
            ts = 25.0,
            ch = 9.0,
            preset = SensitivityPreset.STANDARD,
        )

        assertTrue(result.doomscrollIndex > 85.0, "Expected D > 85.0, got ${result.doomscrollIndex}")
        assertEquals(FrictionLevel.MINDFUL_PAUSE, result.frictionLevel)
    }

    @Test
    fun `protects long focused YouTube video during daytime (anti-false-positive)`() {
        val result = engine.evaluate(
            fs = 1.0,
            rd = 10.0,
            ts = 45.0,
            ch = MembershipFunctions.circadianScoreForHour(14),
            preset = SensitivityPreset.STANDARD,
        )

        assertTrue(result.doomscrollIndex <= 35.0, "Expected D <= 35.0, got ${result.doomscrollIndex}")
        assertEquals(FrictionLevel.NONE, result.frictionLevel)
    }

    @Test
    fun `limits long focused video late at night to Mild level at most`() {
        val result = engine.evaluate(
            fs = 1.0,
            rd = 10.0,
            ts = 45.0,
            ch = MembershipFunctions.circadianScoreForHour(23),
            preset = SensitivityPreset.STANDARD,
        )

        assertEquals(FrictionLevel.MILD_TINT, result.frictionLevel)
    }

    @Test
    fun `caps daytime short quick check at Mild level`() {
        val result = engine.evaluate(
            fs = 20.0,
            rd = 90.0,
            ts = 3.0,
            ch = MembershipFunctions.circadianScoreForHour(12),
            preset = SensitivityPreset.STANDARD,
        )

        assertTrue(result.frictionLevel.code <= FrictionLevel.MILD_TINT.code)
    }

    @Test
    fun `triggers critical Level 3 during intense late-night doomscrolling`() {
        val result = engine.evaluate(
            fs = 25.0,
            rd = 95.0,
            ts = 40.0,
            ch = 9.0,
            preset = SensitivityPreset.STANDARD,
        )

        assertTrue(result.doomscrollIndex > 85.0)
        assertEquals(FrictionLevel.MINDFUL_PAUSE, result.frictionLevel)
    }

    @Test
    fun `clamps out-of-range inputs cleanly`() {
        val highClamped = engine.evaluate(fs = 999.0, rd = 200.0, ts = 180.0, ch = 50.0)
        val maxExact = engine.evaluate(fs = 30.0, rd = 100.0, ts = 60.0, ch = 10.0)
        assertEquals(maxExact.doomscrollIndex, highClamped.doomscrollIndex, 1e-9)

        val lowClamped = engine.evaluate(fs = -5.0, rd = -10.0, ts = -1.0, ch = -2.0)
        val minExact = engine.evaluate(fs = 0.0, rd = 0.0, ts = 0.0, ch = 0.0)
        assertEquals(minExact.doomscrollIndex, lowClamped.doomscrollIndex, 1e-9)
    }

    @Test
    fun `circadian mapping matches Bab III hour schedule`() {
        for (h in 6..19) assertEquals(1.0, MembershipFunctions.circadianScoreForHour(h))
        assertEquals(3.0, MembershipFunctions.circadianScoreForHour(20))
        assertEquals(5.0, MembershipFunctions.circadianScoreForHour(21))
        for (h in listOf(22, 23, 0, 1, 2)) assertEquals(9.0, MembershipFunctions.circadianScoreForHour(h))
        assertEquals(7.5, MembershipFunctions.circadianScoreForHour(3))
        assertEquals(7.5, MembershipFunctions.circadianScoreForHour(4))
        assertEquals(4.5, MembershipFunctions.circadianScoreForHour(5))
    }

    @Test
    fun `sensitivity presets resolve friction thresholds accurately`() {
        val score = 82.17
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.RELAXED.resolveFrictionLevel(score))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.STANDARD.resolveFrictionLevel(score))
        assertEquals(FrictionLevel.MINDFUL_PAUSE, SensitivityPreset.STRICT.resolveFrictionLevel(score))
    }

    @Test
    fun `santai preset resolves all threshold boundaries accurately`() {
        assertEquals("Santai", SensitivityPreset.RELAXED.displayName)
        assertEquals(FrictionLevel.NONE, SensitivityPreset.RELAXED.resolveFrictionLevel(0.0))
        assertEquals(FrictionLevel.NONE, SensitivityPreset.RELAXED.resolveFrictionLevel(45.0))
        assertEquals(FrictionLevel.MILD_TINT, SensitivityPreset.RELAXED.resolveFrictionLevel(45.01))
        assertEquals(FrictionLevel.MILD_TINT, SensitivityPreset.RELAXED.resolveFrictionLevel(72.0))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.RELAXED.resolveFrictionLevel(72.01))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.RELAXED.resolveFrictionLevel(90.0))
        assertEquals(FrictionLevel.MINDFUL_PAUSE, SensitivityPreset.RELAXED.resolveFrictionLevel(90.01))
    }

    @Test
    fun `standar preset resolves all threshold boundaries accurately`() {
        assertEquals("Standar", SensitivityPreset.STANDARD.displayName)
        assertEquals(FrictionLevel.NONE, SensitivityPreset.STANDARD.resolveFrictionLevel(0.0))
        assertEquals(FrictionLevel.NONE, SensitivityPreset.STANDARD.resolveFrictionLevel(35.0))
        assertEquals(FrictionLevel.MILD_TINT, SensitivityPreset.STANDARD.resolveFrictionLevel(35.01))
        assertEquals(FrictionLevel.MILD_TINT, SensitivityPreset.STANDARD.resolveFrictionLevel(65.0))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.STANDARD.resolveFrictionLevel(65.01))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.STANDARD.resolveFrictionLevel(85.0))
        assertEquals(FrictionLevel.MINDFUL_PAUSE, SensitivityPreset.STANDARD.resolveFrictionLevel(85.01))
    }

    @Test
    fun `ketat preset resolves all threshold boundaries accurately`() {
        assertEquals("Ketat", SensitivityPreset.STRICT.displayName)
        assertEquals(FrictionLevel.NONE, SensitivityPreset.STRICT.resolveFrictionLevel(0.0))
        assertEquals(FrictionLevel.NONE, SensitivityPreset.STRICT.resolveFrictionLevel(25.0))
        assertEquals(FrictionLevel.MILD_TINT, SensitivityPreset.STRICT.resolveFrictionLevel(25.01))
        assertEquals(FrictionLevel.MILD_TINT, SensitivityPreset.STRICT.resolveFrictionLevel(55.0))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.STRICT.resolveFrictionLevel(55.01))
        assertEquals(FrictionLevel.NUDGE_PILL, SensitivityPreset.STRICT.resolveFrictionLevel(75.0))
        assertEquals(FrictionLevel.MINDFUL_PAUSE, SensitivityPreset.STRICT.resolveFrictionLevel(75.01))
    }

    @Test
    fun `engine evaluate applies preset thresholds consistently on same doomscroll index`() {
        val relaxed = engine.evaluate(fs = 13.0, rd = 80.0, ts = 22.0, ch = 9.0, preset = SensitivityPreset.RELAXED)
        val standard = engine.evaluate(fs = 13.0, rd = 80.0, ts = 22.0, ch = 9.0, preset = SensitivityPreset.STANDARD)
        val strict = engine.evaluate(fs = 13.0, rd = 80.0, ts = 22.0, ch = 9.0, preset = SensitivityPreset.STRICT)

        assertEquals(relaxed.doomscrollIndex, standard.doomscrollIndex, 1e-9)
        assertEquals(standard.doomscrollIndex, strict.doomscrollIndex, 1e-9)
        assertEquals(FrictionLevel.NUDGE_PILL, relaxed.frictionLevel)
        assertEquals(FrictionLevel.NUDGE_PILL, standard.frictionLevel)
        assertEquals(FrictionLevel.MINDFUL_PAUSE, strict.frictionLevel)

        val moderate = engine.evaluate(fs = 1.0, rd = 10.0, ts = 45.0, ch = 9.0, preset = SensitivityPreset.RELAXED)
        val moderateStandard = engine.evaluate(fs = 1.0, rd = 10.0, ts = 45.0, ch = 9.0, preset = SensitivityPreset.STANDARD)
        val moderateStrict = engine.evaluate(fs = 1.0, rd = 10.0, ts = 45.0, ch = 9.0, preset = SensitivityPreset.STRICT)
        assertEquals(moderate.doomscrollIndex, moderateStandard.doomscrollIndex, 1e-9)
        assertEquals(moderate.frictionLevel, SensitivityPreset.RELAXED.resolveFrictionLevel(moderate.doomscrollIndex))
        assertEquals(moderateStandard.frictionLevel, SensitivityPreset.STANDARD.resolveFrictionLevel(moderateStandard.doomscrollIndex))
        assertEquals(moderateStrict.frictionLevel, SensitivityPreset.STRICT.resolveFrictionLevel(moderateStrict.doomscrollIndex))
    }

    @Test
    fun `evaluation latency stays well below 5ms requirement`() {
        // Warm up JIT
        repeat(100) {
            engine.evaluate(13.0, 80.0, 22.0, 9.0)
        }
        val startNs = System.nanoTime()
        val iterations = 1_000
        repeat(iterations) {
            engine.evaluate(13.0, 80.0, 22.0, 9.0)
        }
        val avgMs = (System.nanoTime() - startNs) / 1_000_000.0 / iterations
        assertTrue(avgMs < 5.0, "Expected avg latency < 5ms, got ${avgMs}ms")
    }
}
