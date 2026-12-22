package com.example.beanlog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScaleBehaviourTest {
    @Test
    fun cupCompensationShowsNegativeOffsetBeforeCupAndNetWeightAfterward() {
        assertEquals(-50.0, ScaleBehaviour.netWeight(0.0, 50.0, true), 0.0001)
        assertEquals(0.0, ScaleBehaviour.netWeight(50.0, 50.0, true), 0.0001)
        assertEquals(18.0, ScaleBehaviour.netWeight(68.0, 50.0, true), 0.0001)
    }

    @Test
    fun cupCompensationCanBeDisabled() {
        assertEquals(50.0, ScaleBehaviour.netWeight(50.0, 50.0, false), 0.0001)
    }

    @Test
    fun autoTimerStartsOnlyForNewNetWeightAndNotAfterManualStop() {
        assertTrue(ScaleBehaviour.shouldAutoStartTimer(true, true, 1.0, false, false))
        assertFalse(ScaleBehaviour.shouldAutoStartTimer(true, true, 1.0, false, true))
        assertFalse(ScaleBehaviour.shouldAutoStartTimer(true, true, 0.0, false, false))
        assertFalse(ScaleBehaviour.shouldAutoStartTimer(true, false, 1.0, false, false))
        assertFalse(ScaleBehaviour.shouldAutoStartTimer(true, true, 1.0, true, false))
    }

    @Test
    fun flowAlertsDoNotTriggerWhenIdleOrDisconnected() {
        assertFalse(ScaleBehaviour.isFlowOutsideRange(true, true, true, 0.0, 1f, 3f))
        assertFalse(ScaleBehaviour.isFlowOutsideRange(true, true, true, 0.1, 1f, 3f))
        assertFalse(ScaleBehaviour.isFlowOutsideRange(true, false, true, 0.5, 1f, 3f))
        assertFalse(ScaleBehaviour.isFlowOutsideRange(true, true, false, 0.5, 1f, 3f))
    }

    @Test
    fun flowAlertsTriggerOnlyForActiveFlowOutsideConfiguredRange() {
        assertTrue(ScaleBehaviour.isFlowOutsideRange(true, true, true, 0.5, 1f, 3f))
        assertTrue(ScaleBehaviour.isFlowOutsideRange(true, true, true, 4.0, 1f, 3f))
        assertFalse(ScaleBehaviour.isFlowOutsideRange(true, true, true, 2.0, 1f, 3f))
        assertFalse(ScaleBehaviour.isFlowOutsideRange(false, true, true, 4.0, 1f, 3f))
    }

    @Test
    fun flowRateConversionMatchesSelectedWeightUnit() {
        assertEquals(1.0, ScaleBehaviour.flowRateForUnit(28.349523125, "oz"), 0.0001)
        assertEquals(28.349523125, ScaleBehaviour.flowRateForUnit(28.349523125, "g"), 0.0001)
    }
}
