package com.chandramawas.jeda.domain.fuzzy

import com.chandramawas.jeda.domain.model.FiredRule
import com.chandramawas.jeda.domain.model.FuzzifiedInputs
import com.chandramawas.jeda.domain.model.FuzzyResult
import com.chandramawas.jeda.domain.model.SensitivityPreset
import com.chandramawas.jeda.domain.model.TelemetryFeatures
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin Mamdani Fuzzy Inference System (FIS) for real-time Doomscroll Index computation.
 * Steps: Fuzzification -> Rule Implication (MIN) -> Aggregation (MAX) -> Discrete Centroid (z = 0..100).
 */
class MamdaniFuzzyEngine(
    private val rules: List<FuzzyRule> = FuzzyRuleBase.rules,
) {

    fun evaluate(
        features: TelemetryFeatures,
        preset: SensitivityPreset = SensitivityPreset.STANDARD,
    ): FuzzyResult = evaluate(
        fs = features.swipeFreqPerMin,
        rd = features.shortDwellPct,
        ts = features.sessionMinutes,
        ch = features.circadianScore,
        preset = preset,
    )

    fun evaluate(
        fs: Double,
        rd: Double,
        ts: Double,
        ch: Double,
        preset: SensitivityPreset = SensitivityPreset.STANDARD,
    ): FuzzyResult {
        val clampedFs = fs.coerceIn(0.0, 30.0)
        val clampedRd = rd.coerceIn(0.0, 100.0)
        val clampedTs = ts.coerceIn(0.0, 60.0)
        val clampedCh = ch.coerceIn(0.0, 10.0)

        val muFs = fuzzifySwipeFreq(clampedFs)
        val muRd = fuzzifyShortDwell(clampedRd)
        val muTs = fuzzifyDuration(clampedTs)
        val muCh = fuzzifyCircadian(clampedCh)

        val fuzzified = FuzzifiedInputs(
            swipeFreq = muFs,
            shortDwell = muRd,
            duration = muTs,
            circadian = muCh,
        )

        val firedRules = mutableListOf<FiredRule>()
        val aggregatedStrengths = mutableMapOf(
            OutputSet.NORMAL to 0.0,
            OutputSet.MILD to 0.0,
            OutputSet.HIGH to 0.0,
            OutputSet.CRITICAL to 0.0,
        )

        for (rule in rules) {
            val alpha = minOf(
                muFs.getValue(rule.swipeFreq),
                muRd.getValue(rule.shortDwell),
                muTs.getValue(rule.duration),
                muCh.getValue(rule.circadian),
            )
            if (alpha > 0.0) {
                firedRules += FiredRule(rule = rule, alpha = alpha)
                val current = aggregatedStrengths.getValue(rule.output)
                aggregatedStrengths[rule.output] = max(current, alpha)
            }
        }

        val aggregatedCurve = DoubleArray(101) { zInt ->
            val z = zInt.toDouble()
            val normalMu = min(aggregatedStrengths.getValue(OutputSet.NORMAL), outputMembership(OutputSet.NORMAL, z))
            val mildMu = min(aggregatedStrengths.getValue(OutputSet.MILD), outputMembership(OutputSet.MILD, z))
            val highMu = min(aggregatedStrengths.getValue(OutputSet.HIGH), outputMembership(OutputSet.HIGH, z))
            val criticalMu = min(aggregatedStrengths.getValue(OutputSet.CRITICAL), outputMembership(OutputSet.CRITICAL, z))
            maxOf(normalMu, mildMu, highMu, criticalMu)
        }

        var numerator = 0.0
        var denominator = 0.0
        for (z in 0..100) {
            val mu = aggregatedCurve[z]
            numerator += z * mu
            denominator += mu
        }

        val doomscrollIndex = if (denominator > 0.0) numerator / denominator else 0.0
        val frictionLevel = preset.resolveFrictionLevel(doomscrollIndex)

        return FuzzyResult(
            doomscrollIndex = doomscrollIndex,
            frictionLevel = frictionLevel,
            fuzzifiedInputs = fuzzified,
            firedRules = firedRules,
            aggregatedOutputStrengths = aggregatedStrengths,
            centroidNumerator = numerator,
            centroidDenominator = denominator,
        )
    }

    internal fun fuzzifySwipeFreq(fs: Double): Map<SwipeFreqSet, Double> = mapOf(
        SwipeFreqSet.LOW to MembershipFunctions.trapL(fs, c = 3.0, d = 6.0),
        SwipeFreqSet.MEDIUM to MembershipFunctions.tri(fs, a = 4.0, b = 9.0, c = 14.0),
        SwipeFreqSet.HIGH to MembershipFunctions.trapR(fs, a = 11.0, b = 16.0),
    )

    internal fun fuzzifyShortDwell(rd: Double): Map<ShortDwellSet, Double> = mapOf(
        ShortDwellSet.LOW to MembershipFunctions.trapL(rd, c = 20.0, d = 40.0),
        ShortDwellSet.MEDIUM to MembershipFunctions.tri(rd, a = 30.0, b = 50.0, c = 70.0),
        ShortDwellSet.HIGH to MembershipFunctions.trapR(rd, a = 60.0, b = 75.0),
    )

    internal fun fuzzifyDuration(ts: Double): Map<DurationSet, Double> = mapOf(
        DurationSet.SHORT to MembershipFunctions.trapL(ts, c = 5.0, d = 10.0),
        DurationSet.MEDIUM to MembershipFunctions.tri(ts, a = 7.0, b = 15.0, c = 25.0),
        DurationSet.LONG to MembershipFunctions.trapR(ts, a = 20.0, b = 30.0),
    )

    internal fun fuzzifyCircadian(ch: Double): Map<CircadianSet, Double> = mapOf(
        CircadianSet.NORMAL to MembershipFunctions.trapL(ch, c = 4.0, d = 6.0),
        CircadianSet.LATE_NIGHT to MembershipFunctions.trapR(ch, a = 4.0, b = 7.0),
    )

    internal fun outputMembership(set: OutputSet, z: Double): Double = when (set) {
        OutputSet.NORMAL -> MembershipFunctions.trapL(z, c = 20.0, d = 38.0)
        OutputSet.MILD -> MembershipFunctions.tri(z, a = 28.0, b = 50.0, c = 68.0)
        OutputSet.HIGH -> MembershipFunctions.tri(z, a = 58.0, b = 75.0, c = 88.0)
        OutputSet.CRITICAL -> MembershipFunctions.trapR(z, a = 80.0, b = 90.0)
    }
}
