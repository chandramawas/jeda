package com.chandramawas.jeda.domain.model

enum class FrictionLevel(val code: Int, val label: String) {
    NONE(0, "Normal"),
    MILD_TINT(1, "Ringan (Peredupan Visual)"),
    NUDGE_PILL(2, "Tinggi (Floating Nudge Pill)"),
    MINDFUL_PAUSE(3, "Kritis (Jeda Napas 15 Detik)");

    companion object {
        fun fromCode(code: Int): FrictionLevel =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}
