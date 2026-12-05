package com.chandramawas.jeda.domain.model

enum class SensitivityPreset(
    val displayName: String,
    val level1Threshold: Double,
    val level2Threshold: Double,
    val level3Threshold: Double,
) {
    RELAXED(
        displayName = "Santai",
        level1Threshold = 45.0,
        level2Threshold = 72.0,
        level3Threshold = 90.0,
    ),
    STANDARD(
        displayName = "Standar",
        level1Threshold = 35.0,
        level2Threshold = 65.0,
        level3Threshold = 85.0,
    ),
    STRICT(
        displayName = "Ketat",
        level1Threshold = 25.0,
        level2Threshold = 55.0,
        level3Threshold = 75.0,
    );

    fun resolveFrictionLevel(doomscrollIndex: Double): FrictionLevel = when {
        doomscrollIndex > level3Threshold -> FrictionLevel.MINDFUL_PAUSE
        doomscrollIndex > level2Threshold -> FrictionLevel.NUDGE_PILL
        doomscrollIndex > level1Threshold -> FrictionLevel.MILD_TINT
        else -> FrictionLevel.NONE
    }

    companion object {
        fun fromName(name: String?): SensitivityPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: STANDARD
    }
}
