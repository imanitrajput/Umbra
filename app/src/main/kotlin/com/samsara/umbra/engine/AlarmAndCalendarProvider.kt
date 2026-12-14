package com.samsara.umbra.engine

import android.Manifest
import android.app.AlarmManager
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class NextAlarmInfo(
    val formattedTime: String,
    val dayLabel: String,
    val triggerEpochMillis: Long,
    val naturalCountdownText: String
)

data class CalendarEventInfo(
    val title: String,
    val timeLabel: String,
    val location: String?
)

class AlarmAndCalendarProvider(private val context: Context) {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun readNextAlarm(use24Hour: Boolean, nowMillis: Long = System.currentTimeMillis()): NextAlarmInfo? {
        val next = runCatching { alarmManager?.nextAlarmClock }.getOrNull() ?: return null
        val triggerMs = next.triggerTime
        if (triggerMs <= nowMillis) return null

        val zone = ZoneId.systemDefault()
        val alarmDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(triggerMs), zone)
        val nowDt = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), zone)

        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        val formatted = alarmDt
            .format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
            .uppercase(Locale.getDefault())

        val dayLabel = when {
            alarmDt.toLocalDate() == nowDt.toLocalDate() -> "TODAY"
            alarmDt.toLocalDate() == nowDt.toLocalDate().plusDays(1) -> "TOMORROW"
            else -> alarmDt.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault()))
                .uppercase(Locale.getDefault())
        }
        return NextAlarmInfo(
            formattedTime = formatted,
            dayLabel = dayLabel,
            triggerEpochMillis = triggerMs,
            naturalCountdownText = formatNaturalTimeUntilAlarm(triggerMs - nowMillis)
        )
    }

    fun hasCalendarPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

    suspend fun readNextCalendarEvent(use24Hour: Boolean): CalendarEventInfo? =
        withContext(Dispatchers.IO) {
            if (!hasCalendarPermission()) return@withContext null

            val nowMs = System.currentTimeMillis()
            val endWindowMs = nowMs + 24L * 60L * 60L * 1000L

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, nowMs)
            ContentUris.appendId(builder, endWindowMs)

            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.ALL_DAY
            )

            runCatching {
                appContext.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                        val beginMs = cursor.getLong(1)
                        val location = cursor.getString(2)?.takeIf { it.isNotBlank() }
                        val allDay = cursor.getInt(3) == 1

                        val timeLabel = if (allDay) {
                            "ALL DAY"
                        } else {
                            val dt = LocalDateTime.ofInstant(
                                Instant.ofEpochMilli(beginMs),
                                ZoneId.systemDefault()
                            )
                            val pattern = if (use24Hour) "HH:mm" else "h:mm a"
                            dt.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault()))
                                .uppercase(Locale.getDefault())
                        }
                        return@withContext CalendarEventInfo(
                            title = title,
                            timeLabel = timeLabel,
                            location = location
                        )
                    }
                    null
                }
            }.getOrNull()
        }

    companion object {
        /**
         * Formats time remaining until the next alarm using rounded, natural English phrases
         * (e.g. "Next alarm in an hour and a quarter", "Next alarm in half an hour").
         */
        fun formatNaturalTimeUntilAlarm(deltaMillis: Long): String {
            if (deltaMillis <= 0L) return "Next alarm now"
            val totalMinutes = (deltaMillis / 60_000.0).roundToInt()

            if (totalMinutes < 4) return "Next alarm in a few minutes"
            if (totalMinutes < 53) {
                return when {
                    totalMinutes < 8 -> "Next alarm in about 5 minutes"
                    totalMinutes < 13 -> "Next alarm in about 10 minutes"
                    totalMinutes < 19 -> "Next alarm in a quarter of an hour"
                    totalMinutes < 27 -> "Next alarm in about 20 minutes"
                    totalMinutes < 38 -> "Next alarm in half an hour"
                    else -> "Next alarm in three quarters of an hour"
                }
            }

            // Round total minutes to nearest 15-minute quarter hour
            val roundedQuarterMinutes = ((totalMinutes + 7) / 15) * 15
            val hours = roundedQuarterMinutes / 60
            val remainderMinutes = roundedQuarterMinutes % 60

            val hourPhrase = if (hours == 1) "an hour" else "$hours hours"
            return when (remainderMinutes) {
                0 -> "Next alarm in $hourPhrase"
                15 -> "Next alarm in $hourPhrase and a quarter"
                30 -> "Next alarm in $hourPhrase and a half"
                else -> "Next alarm in $hourPhrase and three quarters"
            }
        }
    }
}
