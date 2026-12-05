package com.chandramawas.jeda.domain.model

data class TelemetryFeatures(
    val swipeFreqPerMin: Double,
    val shortDwellPct: Double,
    val sessionMinutes: Double,
    val circadianScore: Double,
)
