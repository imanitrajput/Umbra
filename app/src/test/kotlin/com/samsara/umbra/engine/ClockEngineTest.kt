package com.samsara.umbra.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ClockEngineTest {

    @Test
    fun `computeDelayToNextBoundary aligns exactly to second and minute boundaries`() {
        assertEquals(250L, ClockEngine.computeDelayToNextBoundary(1_700_000_000_750L, tickSeconds = true))
        assertEquals(1_000L, ClockEngine.computeDelayToNextBoundary(1_700_000_001_000L, tickSeconds = true))
        assertEquals(45_000L, ClockEngine.computeDelayToNextBoundary(15_000L, tickSeconds = false))
        assertEquals(60_000L, ClockEngine.computeDelayToNextBoundary(120_000L, tickSeconds = false))
    }

    @Test
    fun `snapshotFor formats 12h and 24h cleanly without losing deep night check`() {
        val zone = ZoneId.of("UTC")
        val midnightMs = ZonedDateTime.of(2026, 12, 15, 0, 5, 9, 0, zone).toInstant().toEpochMilli()
        val noonMs = ZonedDateTime.of(2026, 12, 15, 13, 42, 3, 0, zone).toInstant().toEpochMilli()

        val snap12 = ClockEngine.snapshotFor(midnightMs, use24Hour = false, zoneId = zone)
        assertEquals("12", snap12.hourText)
        assertEquals("05", snap12.minuteText)
        assertEquals("09", snap12.secondText)
        assertEquals("AM", snap12.amPmText)
        assertTrue(snap12.isDeepNightHours)

        val snap24 = ClockEngine.snapshotFor(noonMs, use24Hour = true, zoneId = zone)
        assertEquals("13", snap24.hourText)
        assertEquals("42", snap24.minuteText)
        assertEquals("", snap24.amPmText)
        assertFalse(snap24.isDeepNightHours)
    }
}
