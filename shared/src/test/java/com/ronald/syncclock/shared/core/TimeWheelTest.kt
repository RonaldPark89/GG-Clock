package com.ronald.syncclock.shared.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeWheelTest {
    @Test fun stepWrapsBothWays() {
        assertEquals(0, WheelMath.step(59, 1, 0..59))
        assertEquals(59, WheelMath.step(0, -1, 0..59))
        assertEquals(12, WheelMath.step(1, -1, 1..12))
        assertEquals(1, WheelMath.step(12, 1, 1..12))
        assertEquals(5, WheelMath.step(0, 65, 0..59))
    }

    @Test fun twelveHourRoundTrip() {
        assertEquals(12 to false, WheelMath.to12h(0))
        assertEquals(7 to false, WheelMath.to12h(7))
        assertEquals(12 to true, WheelMath.to12h(12))
        assertEquals(11 to true, WheelMath.to12h(23))
        for (h in 0..23) {
            val (h12, pm) = WheelMath.to12h(h)
            assertEquals(h, WheelMath.to24h(h12, pm))
        }
    }

    @Test fun durationSplitAndCap() {
        assertEquals(Triple(0, 5, 0), WheelMath.hms(300))
        assertEquals(Triple(1, 2, 3), WheelMath.hms(3723))
        assertEquals(Triple(23, 59, 59), WheelMath.hms(999_999))
        assertEquals(3723L, WheelMath.seconds(1, 2, 3))
    }
}
