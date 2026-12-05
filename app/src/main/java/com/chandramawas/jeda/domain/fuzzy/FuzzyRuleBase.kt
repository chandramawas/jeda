package com.chandramawas.jeda.domain.fuzzy

enum class SwipeFreqSet(val labelId: String) {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Tinggi"),
}

enum class ShortDwellSet(val labelId: String) {
    LOW("Rendah"),
    MEDIUM("Sedang"),
    HIGH("Tinggi"),
}

enum class DurationSet(val labelId: String) {
    SHORT("Singkat"),
    MEDIUM("Sedang"),
    LONG("Lama"),
}

enum class CircadianSet(val labelId: String) {
    NORMAL("Normal"),
    LATE_NIGHT("Larut Malam"),
}

enum class OutputSet(val labelId: String) {
    NORMAL("Normal"),
    MILD("Ringan"),
    HIGH("Tinggi"),
    CRITICAL("Kritis"),
}

data class FuzzyRule(
    val id: String,
    val swipeFreq: SwipeFreqSet,
    val shortDwell: ShortDwellSet,
    val duration: DurationSet,
    val circadian: CircadianSet,
    val output: OutputSet,
)

/**
 * Complete 54-rule Mamdani rule base (3 x 3 x 3 x 2) matching Bab III specification.
 */
object FuzzyRuleBase {
    val rules: List<FuzzyRule> = listOf(
        // Fs = LOW
        FuzzyRule("R1", SwipeFreqSet.LOW, ShortDwellSet.LOW, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R2", SwipeFreqSet.LOW, ShortDwellSet.LOW, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.NORMAL),
        FuzzyRule("R3", SwipeFreqSet.LOW, ShortDwellSet.LOW, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R4", SwipeFreqSet.LOW, ShortDwellSet.LOW, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.NORMAL),
        FuzzyRule("R5", SwipeFreqSet.LOW, ShortDwellSet.LOW, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R6", SwipeFreqSet.LOW, ShortDwellSet.LOW, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.MILD),

        FuzzyRule("R7", SwipeFreqSet.LOW, ShortDwellSet.MEDIUM, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R8", SwipeFreqSet.LOW, ShortDwellSet.MEDIUM, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.NORMAL),
        FuzzyRule("R9", SwipeFreqSet.LOW, ShortDwellSet.MEDIUM, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R10", SwipeFreqSet.LOW, ShortDwellSet.MEDIUM, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R11", SwipeFreqSet.LOW, ShortDwellSet.MEDIUM, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R12", SwipeFreqSet.LOW, ShortDwellSet.MEDIUM, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.HIGH),

        FuzzyRule("R13", SwipeFreqSet.LOW, ShortDwellSet.HIGH, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R14", SwipeFreqSet.LOW, ShortDwellSet.HIGH, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R15", SwipeFreqSet.LOW, ShortDwellSet.HIGH, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R16", SwipeFreqSet.LOW, ShortDwellSet.HIGH, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.HIGH),
        FuzzyRule("R17", SwipeFreqSet.LOW, ShortDwellSet.HIGH, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R18", SwipeFreqSet.LOW, ShortDwellSet.HIGH, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.HIGH),

        // Fs = MEDIUM
        FuzzyRule("R19", SwipeFreqSet.MEDIUM, ShortDwellSet.LOW, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R20", SwipeFreqSet.MEDIUM, ShortDwellSet.LOW, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.NORMAL),
        FuzzyRule("R21", SwipeFreqSet.MEDIUM, ShortDwellSet.LOW, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R22", SwipeFreqSet.MEDIUM, ShortDwellSet.LOW, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R23", SwipeFreqSet.MEDIUM, ShortDwellSet.LOW, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R24", SwipeFreqSet.MEDIUM, ShortDwellSet.LOW, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.HIGH),

        FuzzyRule("R25", SwipeFreqSet.MEDIUM, ShortDwellSet.MEDIUM, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R26", SwipeFreqSet.MEDIUM, ShortDwellSet.MEDIUM, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R27", SwipeFreqSet.MEDIUM, ShortDwellSet.MEDIUM, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R28", SwipeFreqSet.MEDIUM, ShortDwellSet.MEDIUM, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.HIGH),
        FuzzyRule("R29", SwipeFreqSet.MEDIUM, ShortDwellSet.MEDIUM, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R30", SwipeFreqSet.MEDIUM, ShortDwellSet.MEDIUM, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.CRITICAL),

        FuzzyRule("R31", SwipeFreqSet.MEDIUM, ShortDwellSet.HIGH, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R32", SwipeFreqSet.MEDIUM, ShortDwellSet.HIGH, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R33", SwipeFreqSet.MEDIUM, ShortDwellSet.HIGH, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R34", SwipeFreqSet.MEDIUM, ShortDwellSet.HIGH, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.HIGH),
        FuzzyRule("R35", SwipeFreqSet.MEDIUM, ShortDwellSet.HIGH, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R36", SwipeFreqSet.MEDIUM, ShortDwellSet.HIGH, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.CRITICAL),

        // Fs = HIGH
        FuzzyRule("R37", SwipeFreqSet.HIGH, ShortDwellSet.LOW, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.NORMAL),
        FuzzyRule("R38", SwipeFreqSet.HIGH, ShortDwellSet.LOW, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R39", SwipeFreqSet.HIGH, ShortDwellSet.LOW, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R40", SwipeFreqSet.HIGH, ShortDwellSet.LOW, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.HIGH),
        FuzzyRule("R41", SwipeFreqSet.HIGH, ShortDwellSet.LOW, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R42", SwipeFreqSet.HIGH, ShortDwellSet.LOW, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.HIGH),

        FuzzyRule("R43", SwipeFreqSet.HIGH, ShortDwellSet.MEDIUM, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R44", SwipeFreqSet.HIGH, ShortDwellSet.MEDIUM, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.MILD),
        FuzzyRule("R45", SwipeFreqSet.HIGH, ShortDwellSet.MEDIUM, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R46", SwipeFreqSet.HIGH, ShortDwellSet.MEDIUM, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.HIGH),
        FuzzyRule("R47", SwipeFreqSet.HIGH, ShortDwellSet.MEDIUM, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.CRITICAL),
        FuzzyRule("R48", SwipeFreqSet.HIGH, ShortDwellSet.MEDIUM, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.CRITICAL),

        FuzzyRule("R49", SwipeFreqSet.HIGH, ShortDwellSet.HIGH, DurationSet.SHORT, CircadianSet.NORMAL, OutputSet.MILD),
        FuzzyRule("R50", SwipeFreqSet.HIGH, ShortDwellSet.HIGH, DurationSet.SHORT, CircadianSet.LATE_NIGHT, OutputSet.HIGH),
        FuzzyRule("R51", SwipeFreqSet.HIGH, ShortDwellSet.HIGH, DurationSet.MEDIUM, CircadianSet.NORMAL, OutputSet.HIGH),
        FuzzyRule("R52", SwipeFreqSet.HIGH, ShortDwellSet.HIGH, DurationSet.MEDIUM, CircadianSet.LATE_NIGHT, OutputSet.CRITICAL),
        FuzzyRule("R53", SwipeFreqSet.HIGH, ShortDwellSet.HIGH, DurationSet.LONG, CircadianSet.NORMAL, OutputSet.CRITICAL),
        FuzzyRule("R54", SwipeFreqSet.HIGH, ShortDwellSet.HIGH, DurationSet.LONG, CircadianSet.LATE_NIGHT, OutputSet.CRITICAL),
    )
}
