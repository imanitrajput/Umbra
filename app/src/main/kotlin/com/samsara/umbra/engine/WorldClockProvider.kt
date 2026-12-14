package com.samsara.umbra.engine

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WorldClockCity(
    val id: String,
    val cityName: String,
    val zoneId: String
)

data class WorldClockReading(
    val city: WorldClockCity,
    val formattedTime: String,
    val dayDeltaLabel: String,
    val utcOffsetLabel: String
)

object WorldClockProvider {

    const val MAX_WORLD_CLOCK_CITIES = 3

    val presetCities: List<WorldClockCity> = listOf(
        WorldClockCity("nyc", "New York", "America/New_York"),
        WorldClockCity("lax", "Los Angeles", "America/Los_Angeles"),
        WorldClockCity("chi", "Chicago", "America/Chicago"),
        WorldClockCity("tor", "Toronto", "America/Toronto"),
        WorldClockCity("lon", "London", "Europe/London"),
        WorldClockCity("par", "Paris", "Europe/Paris"),
        WorldClockCity("ber", "Berlin", "Europe/Berlin"),
        WorldClockCity("zrh", "Zurich", "Europe/Zurich"),
        WorldClockCity("dxb", "Dubai", "Asia/Dubai"),
        WorldClockCity("del", "New Delhi", "Asia/Kolkata"),
        WorldClockCity("sin", "Singapore", "Asia/Singapore"),
        WorldClockCity("bkk", "Bangkok", "Asia/Bangkok"),
        WorldClockCity("hkg", "Hong Kong", "Asia/Hong_Kong"),
        WorldClockCity("sha", "Shanghai", "Asia/Shanghai"),
        WorldClockCity("tyo", "Tokyo", "Asia/Tokyo"),
        WorldClockCity("sel", "Seoul", "Asia/Seoul"),
        WorldClockCity("syd", "Sydney", "Australia/Sydney"),
        WorldClockCity("mel", "Melbourne", "Australia/Melbourne"),
        WorldClockCity("akl", "Auckland", "Pacific/Auckland"),
        WorldClockCity("sao", "Sao Paulo", "America/Sao_Paulo"),
        WorldClockCity("mex", "Mexico City", "America/Mexico_City"),
        WorldClockCity("jnb", "Johannesburg", "Africa/Johannesburg"),
        WorldClockCity("cai", "Cairo", "Africa/Cairo"),
        WorldClockCity("ist", "Istanbul", "Europe/Istanbul"),
        WorldClockCity("hnl", "Honolulu", "Pacific/Honolulu"),
        WorldClockCity("anc", "Anchorage", "America/Anchorage"),
        WorldClockCity("utc", "UTC", "UTC")
    )

    fun searchCitiesAndZones(query: String, limit: Int = 24): List<WorldClockCity> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return presetCities

        val presetMatches = presetCities.filter {
            it.cityName.contains(trimmed, ignoreCase = true) ||
                it.zoneId.contains(trimmed, ignoreCase = true)
        }
        val existingZoneIds = presetMatches.mapTo(HashSet()) { it.zoneId }

        val ianaMatches = ZoneId.getAvailableZoneIds()
            .asSequence()
            .filter { id ->
                !id.startsWith("Etc/") &&
                    !existingZoneIds.contains(id) &&
                    id.contains(trimmed, ignoreCase = true)
            }
            .sorted()
            .take((limit - presetMatches.size).coerceAtLeast(0))
            .map { zoneId ->
                val rawCity = zoneId.substringAfterLast('/').replace('_', ' ')
                WorldClockCity(
                    id = zoneId.lowercase(Locale.ROOT),
                    cityName = rawCity,
                    zoneId = zoneId
                )
            }
            .toList()

        return (presetMatches + ianaMatches).take(limit)
    }

    fun readingsFor(
        cities: List<WorldClockCity>,
        epochMillis: Long,
        use24Hour: Boolean,
        localZone: ZoneId = ZoneId.systemDefault()
    ): List<WorldClockReading> {
        if (cities.isEmpty()) return emptyList()
        val instant = Instant.ofEpochMilli(epochMillis)
        val localDate: LocalDate = ZonedDateTime.ofInstant(instant, localZone).toLocalDate()
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        val formatter = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

        return cities.take(MAX_WORLD_CLOCK_CITIES).mapNotNull { city ->
            val zone = runCatching { ZoneId.of(city.zoneId) }.getOrNull() ?: return@mapNotNull null
            val targetZdt = ZonedDateTime.ofInstant(instant, zone)
            val targetDate = targetZdt.toLocalDate()
            val deltaDays = targetDate.toEpochDay() - localDate.toEpochDay()
            val dayLabel = when {
                deltaDays > 0L -> "+${deltaDays}D"
                deltaDays < 0L -> "${deltaDays}D"
                else -> "TODAY"
            }
            val offset = targetZdt.offset
            val offsetLabel = if (offset.totalSeconds == 0) "UTC" else "UTC${offset.id}"
            WorldClockReading(
                city = city,
                formattedTime = targetZdt.format(formatter).uppercase(Locale.getDefault()),
                dayDeltaLabel = dayLabel,
                utcOffsetLabel = offsetLabel
            )
        }
    }
}
