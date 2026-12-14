package com.samsara.umbra.engine

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ClockSnapshot(
    val hourText: String,
    val minuteText: String,
    val secondText: String,
    val amPmText: String,
    val dateText: String,
    val hour24: Int,
    val minute: Int,
    val second: Int,
    val epochMillis: Long
) {
    val isDeepNightHours: Boolean
        get() = hour24 in 0..5 && (hour24 < 5 || minute < 30)
}

object ClockEngine {

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())

    /**
     * Computes exact delay in milliseconds until the next system boundary
     * (either 1_000 ms for seconds mode or 60_000 ms for minute-only 1/60 FPS mode).
     * Guarantees zero drift over 8+ overnight hours.
     */
    fun computeDelayToNextBoundary(nowEpochMs: Long, tickSeconds: Boolean): Long {
        val intervalMs = if (tickSeconds) 1_000L else 60_000L
        val remainder = nowEpochMs % intervalMs
        val delta = intervalMs - remainder
        return if (delta <= 0L) intervalMs else delta
    }

    fun snapshotFor(
        epochMillis: Long,
        use24Hour: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ClockSnapshot {
        val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMillis), zoneId)
        val hour24 = dateTime.hour
        val displayHour = when {
            use24Hour -> hour24
            hour24 % 12 == 0 -> 12
            else -> hour24 % 12
        }
        val amPm = if (use24Hour) "" else if (hour24 < 12) "AM" else "PM"

        return ClockSnapshot(
            hourText = if (use24Hour) "%02d".format(displayHour) else displayHour.toString(),
            minuteText = "%02d".format(dateTime.minute),
            secondText = "%02d".format(dateTime.second),
            amPmText = amPm,
            dateText = dateTime.format(dateFormatter).uppercase(Locale.getDefault()),
            hour24 = hour24,
            minute = dateTime.minute,
            second = dateTime.second,
            epochMillis = epochMillis
        )
    }

    fun observeClock(
        use24Hour: Boolean,
        tickSeconds: Boolean,
        timeProvider: () -> Long = { System.currentTimeMillis() }
    ): Flow<ClockSnapshot> = flow {
        while (true) {
            val now = timeProvider()
            emit(snapshotFor(now, use24Hour))
            val waitMs = computeDelayToNextBoundary(now, tickSeconds)
            delay(waitMs)
        }
    }
}
