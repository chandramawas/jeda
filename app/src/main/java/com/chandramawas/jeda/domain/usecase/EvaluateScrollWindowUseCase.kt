package com.chandramawas.jeda.domain.usecase

import com.chandramawas.jeda.domain.fuzzy.MamdaniFuzzyEngine
import com.chandramawas.jeda.domain.model.FuzzyResult
import com.chandramawas.jeda.domain.model.SensitivityPreset
import com.chandramawas.jeda.domain.model.TelemetryFeatures
import com.chandramawas.jeda.domain.session.CrossAppSessionTracker
import javax.inject.Inject

data class WindowEvaluationOutput(
    val features: TelemetryFeatures,
    val fuzzyResult: FuzzyResult,
)

class EvaluateScrollWindowUseCase @Inject constructor(
    private val fuzzyEngine: MamdaniFuzzyEngine,
) {
    operator fun invoke(
        tracker: CrossAppSessionTracker,
        nowMs: Long,
        localHourOfDay: Int,
        preset: SensitivityPreset,
    ): WindowEvaluationOutput {
        val features = tracker.computeWindowFeatures(
            nowMs = nowMs,
            localHourOfDay = localHourOfDay,
        )
        val fuzzyResult = fuzzyEngine.evaluate(
            features = features,
            preset = preset,
        )
        return WindowEvaluationOutput(
            features = features,
            fuzzyResult = fuzzyResult,
        )
    }
}
