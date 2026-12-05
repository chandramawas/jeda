package com.chandramawas.jeda.domain.model

import com.chandramawas.jeda.domain.fuzzy.CircadianSet
import com.chandramawas.jeda.domain.fuzzy.DurationSet
import com.chandramawas.jeda.domain.fuzzy.FuzzyRule
import com.chandramawas.jeda.domain.fuzzy.OutputSet
import com.chandramawas.jeda.domain.fuzzy.ShortDwellSet
import com.chandramawas.jeda.domain.fuzzy.SwipeFreqSet

data class FiredRule(
    val rule: FuzzyRule,
    val alpha: Double,
)

data class FuzzifiedInputs(
    val swipeFreq: Map<SwipeFreqSet, Double>,
    val shortDwell: Map<ShortDwellSet, Double>,
    val duration: Map<DurationSet, Double>,
    val circadian: Map<CircadianSet, Double>,
)

data class FuzzyResult(
    val doomscrollIndex: Double,
    val frictionLevel: FrictionLevel,
    val fuzzifiedInputs: FuzzifiedInputs,
    val firedRules: List<FiredRule>,
    val aggregatedOutputStrengths: Map<OutputSet, Double>,
    val centroidNumerator: Double,
    val centroidDenominator: Double,
)
