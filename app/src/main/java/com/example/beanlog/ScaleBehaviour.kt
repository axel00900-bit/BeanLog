package com.example.beanlog

/** Pure scale calculations kept separate so timer, cup and flow behaviour can be unit tested. */
internal object ScaleBehaviour {
    fun netWeight(rawWeightGrams: Double, cupWeightGrams: Double, compensateCup: Boolean): Double =
        rawWeightGrams - if (compensateCup) cupWeightGrams.coerceAtLeast(0.0) else 0.0

    fun shouldAutoStartTimer(
        enabled: Boolean,
        hasMeasurement: Boolean,
        netWeightGrams: Double,
        timerRunning: Boolean,
        manuallyStopped: Boolean
    ): Boolean = enabled && hasMeasurement && netWeightGrams > 0.2 && !timerRunning && !manuallyStopped

    fun isFlowOutsideRange(
        enabled: Boolean,
        connected: Boolean,
        hasMeasurement: Boolean,
        flowGramsPerSecond: Double,
        minimum: Float,
        maximum: Float
    ): Boolean = enabled && connected && hasMeasurement &&
        flowGramsPerSecond > 0.15 &&
        (flowGramsPerSecond < minimum || flowGramsPerSecond > maximum)

    fun flowRateForUnit(flowGramsPerSecond: Double, unit: String): Double =
        if (unit == "oz") flowGramsPerSecond / 28.349523125 else flowGramsPerSecond
}
