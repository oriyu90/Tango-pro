package com.example.tangopro.web

import kotlin.test.Test
import kotlin.test.assertEquals

class TimerLogicTest {
    @Test
    fun urgentThresholdIsLastFifthClamped() {
        assertEquals(3.0, timerUrgentThresholdSeconds(5))
        assertEquals(3.0, timerUrgentThresholdSeconds(10))
        assertEquals(3.0, timerUrgentThresholdSeconds(15))
        assertEquals(5.0, timerUrgentThresholdSeconds(30))
        assertEquals(5.0, timerUrgentThresholdSeconds(60))
    }

    @Test
    fun remainingTenthsRoundUpAndNeverReadZeroEarly() {
        assertEquals("10.0", formatRemainingTenths(10_000.0))
        assertEquals("4.3", formatRemainingTenths(4_250.0))
        assertEquals("0.1", formatRemainingTenths(1.0))
        assertEquals("0.0", formatRemainingTenths(0.0))
        assertEquals("0.0", formatRemainingTenths(-500.0))
    }
}
