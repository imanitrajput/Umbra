package com.samsara.umbra.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmCountdownTest {

    @Test
    fun `formatNaturalTimeUntilAlarm produces rounded natural phrases`() {
        assertEquals(
            "Next alarm in a few minutes",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(2 * 60_000L)
        )
        assertEquals(
            "Next alarm in a quarter of an hour",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(15 * 60_000L)
        )
        assertEquals(
            "Next alarm in half an hour",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(32 * 60_000L)
        )
        assertEquals(
            "Next alarm in an hour",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(61 * 60_000L)
        )
        assertEquals(
            "Next alarm in an hour and a quarter",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(74 * 60_000L)
        )
        assertEquals(
            "Next alarm in 2 hours and a half",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(152 * 60_000L)
        )
        assertEquals(
            "Next alarm in 7 hours and three quarters",
            AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(464 * 60_000L)
        )
    }
}
