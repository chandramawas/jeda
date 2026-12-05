package com.chandramawas.jeda.domain.fuzzy

object MembershipFunctions {

    /**
     * Left-shoulder trapezoidal membership function TrapL(x; a, b, c, d) with a == b.
     */
    fun trapL(x: Double, c: Double, d: Double): Double = when {
        x <= c -> 1.0
        x >= d -> 0.0
        else -> (d - x) / (d - c)
    }

    /**
     * Triangular membership function Tri(x; a, b, c).
     */
    fun tri(x: Double, a: Double, b: Double, c: Double): Double = when {
        x <= a || x >= c -> 0.0
        x <= b -> (x - a) / (b - a)
        else -> (c - x) / (c - b)
    }

    /**
     * Right-shoulder trapezoidal membership function TrapR(x; a, b, c, d) with c == d.
     */
    fun trapR(x: Double, a: Double, b: Double): Double = when {
        x <= a -> 0.0
        x >= b -> 1.0
        else -> (x - a) / (b - a)
    }

    /**
     * Maps local hour of day (0..23) to circadian vulnerability score Ch in [0, 10].
     */
    fun circadianScoreForHour(hourOfDay: Int): Double {
        val normalizedHour = ((hourOfDay % 24) + 24) % 24
        return when (normalizedHour) {
            in 6..19 -> 1.0
            20 -> 3.0
            21 -> 5.0
            22, 23, 0, 1, 2 -> 9.0
            3, 4 -> 7.5
            5 -> 4.5
            else -> 1.0
        }
    }
}
