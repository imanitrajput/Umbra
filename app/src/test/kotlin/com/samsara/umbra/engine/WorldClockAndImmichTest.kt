package com.samsara.umbra.engine

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class WorldClockAndImmichTest {

    @Test
    fun `world clock enforces max 3 cities and computes day delta`() {
        val localZone = ZoneId.of("UTC")
        val epoch = ZonedDateTime.of(2026, 12, 15, 22, 30, 0, 0, localZone).toInstant().toEpochMilli()

        val cities = listOf(
            WorldClockCity("nyc", "New York", "America/New_York"),
            WorldClockCity("lon", "London", "Europe/London"),
            WorldClockCity("tyo", "Tokyo", "Asia/Tokyo"),
            WorldClockCity("syd", "Sydney", "Australia/Sydney")
        )
        val readings = WorldClockProvider.readingsFor(
            cities = cities,
            epochMillis = epoch,
            use24Hour = true,
            localZone = localZone
        )

        assertEquals(3, readings.size)
        assertEquals("New York", readings[0].city.cityName)
        assertEquals("TODAY", readings[0].dayDeltaLabel)
        assertEquals("Tokyo", readings[2].city.cityName)
        assertEquals("+1D", readings[2].dayDeltaLabel)

        val readings12h = WorldClockProvider.readingsFor(
            cities = cities.take(1),
            epochMillis = epoch,
            use24Hour = false,
            localZone = localZone
        )
        assertEquals(true, readings12h[0].formattedTime.endsWith("AM") || readings12h[0].formattedTime.endsWith("PM"))
    }

    @Test
    fun `immich client normalizes url and parses image assets and albums`() {
        assertEquals("http://192.168.1.50:2283", ImmichClient.normalizeServerUrl("192.168.1.50:2283/"))
        assertEquals("https://photos.lan", ImmichClient.normalizeServerUrl("https://photos.lan/"))

        val albums = ImmichClient.parseAlbumsJson(
            """
            [
              {"id":"a1","albumName":"Landscapes","assetCount":14},
              {"id":"a2","albumName":"Empty","assetCount":0}
            ]
            """.trimIndent()
        )
        assertEquals(1, albums.size)
        assertEquals("a1", albums[0].id)
        assertEquals("Landscapes", albums[0].name)

        val assetIds = ImmichClient.parseAssetIdsFromArray(
            org.json.JSONArray(
                """
                [
                  {"id":"img1","type":"IMAGE"},
                  {"id":"vid1","type":"VIDEO"},
                  {"id":"img2","type":"IMAGE"}
                ]
                """.trimIndent()
            )
        )
        assertEquals(listOf("img1", "img2"), assetIds)
    }

    @Test
    fun `world clock search queries full IANA zones beyond presets`() {
        val fijiMatches = WorldClockProvider.searchCitiesAndZones("Fiji")
        assertEquals(true, fijiMatches.any { it.zoneId == "Pacific/Fiji" })
    }

    @Test
    fun `immich cache eviction deletes oldest files to stay within byte limit`() {
        val tempDir = java.nio.file.Files.createTempDirectory("immich_cache_test").toFile()
        try {
            val f1 = java.io.File(tempDir, "old.img").apply {
                writeBytes(ByteArray(100))
                setLastModified(1_000L)
            }
            val f2 = java.io.File(tempDir, "mid.img").apply {
                writeBytes(ByteArray(100))
                setLastModified(2_000L)
            }
            val f3 = java.io.File(tempDir, "new.img").apply {
                writeBytes(ByteArray(100))
                setLastModified(3_000L)
            }

            ImmichClient.evictCacheToLimit(tempDir, maxBytes = 150L)

            assertEquals(false, f1.exists())
            assertEquals(false, f2.exists())
            assertEquals(true, f3.exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `immich cleartext http is restricted to local LAN and loopback hosts`() {
        assertEquals(null, ImmichClient.validateEndpointUrl("http://192.168.1.50:2283"))
        assertEquals(null, ImmichClient.validateEndpointUrl("http://10.0.0.25:2283"))
        assertEquals(null, ImmichClient.validateEndpointUrl("http://172.20.1.8:2283"))
        assertEquals(null, ImmichClient.validateEndpointUrl("http://immich.local:2283"))
        assertEquals(null, ImmichClient.validateEndpointUrl("http://localhost:2283"))
        assertEquals(null, ImmichClient.validateEndpointUrl("https://photos.example.com"))

        val publicHttpError = ImmichClient.validateEndpointUrl("http://photos.example.com")
        assertEquals("Public Immich servers must use https://", publicHttpError)
    }
}
