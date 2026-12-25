package com.samsara.umbra.data

import android.content.Context
import android.content.SharedPreferences
import com.samsara.umbra.engine.WorldClockCity
import com.samsara.umbra.engine.WorldClockProvider
import com.samsara.umbra.ui.theme.DisplayThemeMode
import com.samsara.umbra.ui.theme.NightAccentPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class OutlineClockMode {
    AUTO_AFTER_MIDNIGHT,
    ALWAYS,
    OFF
}

enum class RoomClockStyle(val label: String) {
    DIGITAL("Digital"),
    STACKED("Stacked"),
    PLAYFUL("Playful"),
    DOT_MATRIX("Dot Matrix"),
    FLIP_CLOCK("Flip Clock"),
    NIXIE_TUBE("Nixie Tube"),
    CYBER_SLANT("Cyber Slant"),
    HORIZON_GRID("Neon Horizon"),
    CAMCORDER_OSD("Camcorder"),
    ANALOG("Eclipse Dial"),
    SWISS_ANALOG("Swiss Analog"),
    ORBIT_ANALOG("Orbital Analog"),
    SCALLOP_ANALOG("Scallop Dial"),
    SQUIRCLE_ANALOG("Squircle Dial"),
    CLASSIC_NUMERAL_ANALOG("Numeral Dial"),
    ECLIPSE_RING("Eclipse Ring"),
    SEGMENTED("LED Segment")
}

enum class StartPage(val label: String, val pageIndex: Int) {
    DASHBOARD("Dashboard", 0),
    ROOM_CLOCK("Room Clock", 1),
    WORLD_CLOCK("World Clock", 2),
    PHOTO_FRAME("Photo Frame", 3)
}

enum class PhotoSourceMode(val label: String) {
    LOCAL_PHOTOS("Photos"),
    LOCAL_FOLDER("Folder"),
    IMMICH("Immich")
}

enum class PhotoMaskStyle(val label: String) {
    AUTO_CYCLE("Auto MD3"),
    FULL_BLEED("Full"),
    SQUIRCLE("Squircle"),
    FLOWER("Flower"),
    ARCH("Arch"),
    SCALLOP("Scallop"),
    CLOVER("Clover")
}

data class UmbraSettings(
    val nightPalette: NightAccentPalette = NightAccentPalette.CRIMSON,
    val displayThemeMode: DisplayThemeMode = DisplayThemeMode.AUTO,
    val defaultStartPage: StartPage = StartPage.DASHBOARD,
    val use24HourFormat: Boolean = false,
    val showSeconds: Boolean = false,
    val autoHideSecondsInNightMode: Boolean = true,
    val outlineClockMode: OutlineClockMode = OutlineClockMode.AUTO_AFTER_MIDNIGHT,
    val roomClockStyle: RoomClockStyle = RoomClockStyle.DIGITAL,
    val pixelShiftEnabled: Boolean = true,
    val breathingOpacityEnabled: Boolean = false,
    val autoSleepInDarkness: Boolean = false,
    val doubleTapToSleepEnabled: Boolean = false,
    val showCornerTorchButton: Boolean = true,
    val autoSleepTimeoutSeconds: Int = 45,
    val nightBrightnessOverride: Float = 0.02f,
    val autoLaunchOnDock: Boolean = false,
    val dndSyncEnabled: Boolean = false,
    val chargeAlertAt80Enabled: Boolean = false,
    val chargeAlertThresholdPercent: Int = 80,
    val showAlarmCountdownText: Boolean = true,
    val weatherEnabled: Boolean = false,
    val photoSourceMode: PhotoSourceMode = PhotoSourceMode.LOCAL_PHOTOS,
    val photoMaskStyle: PhotoMaskStyle = PhotoMaskStyle.AUTO_CYCLE,
    val photoFrameIntervalSeconds: Int = 18,
    val shufflePhotos: Boolean = true,
    val hidePhotoFrameInNightMode: Boolean = false,
    val photoUriStrings: List<String> = emptyList(),
    val photoFolderUri: String? = null,
    val immichServerUrl: String = "",
    val immichApiKey: String = "",
    val immichAlbumId: String? = null,
    val immichAlbumName: String? = null,
    val worldClockEnabled: Boolean = false,
    val worldClockCities: List<WorldClockCity> = listOf(
        WorldClockCity("nyc", "New York", "America/New_York"),
        WorldClockCity("lon", "London", "Europe/London"),
        WorldClockCity("tyo", "Tokyo", "Asia/Tokyo")
    )
)

class UmbraPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<UmbraSettings> = _settings.asStateFlow()

    private fun load(): UmbraSettings {
        val rawUris = prefs.getString(KEY_PHOTO_URIS, "") ?: ""
        val uriList = rawUris.split("\n").filter { it.isNotBlank() }

        val rawCities = prefs.getString(KEY_WORLD_CLOCK_CITIES, null)
        val worldCities = if (rawCities == null) {
            UmbraSettings().worldClockCities
        } else {
            decodeCities(rawCities)
        }

        return UmbraSettings(
            nightPalette = enumValueOrDefault(
                prefs.getString(KEY_NIGHT_PALETTE, null),
                NightAccentPalette.CRIMSON
            ),
            displayThemeMode = enumValueOrDefault(
                prefs.getString(KEY_DISPLAY_MODE, null),
                DisplayThemeMode.AUTO
            ),
            defaultStartPage = enumValueOrDefault(
                prefs.getString(KEY_DEFAULT_START_PAGE, null),
                StartPage.DASHBOARD
            ),
            use24HourFormat = prefs.getBoolean(KEY_24_HOUR, false),
            showSeconds = prefs.getBoolean(KEY_SHOW_SECONDS, false),
            autoHideSecondsInNightMode = prefs.getBoolean(KEY_AUTO_HIDE_NIGHT_SECONDS, true),
            outlineClockMode = enumValueOrDefault(
                prefs.getString(KEY_OUTLINE_MODE, null),
                OutlineClockMode.AUTO_AFTER_MIDNIGHT
            ),
            roomClockStyle = enumValueOrDefault(
                prefs.getString(KEY_ROOM_CLOCK_STYLE, null),
                RoomClockStyle.DIGITAL
            ),
            pixelShiftEnabled = prefs.getBoolean(KEY_PIXEL_SHIFT, true),
            breathingOpacityEnabled = prefs.getBoolean(KEY_BREATHING, false),
            autoSleepInDarkness = prefs.getBoolean(KEY_AUTO_SLEEP, false),
            doubleTapToSleepEnabled = prefs.getBoolean(KEY_DOUBLE_TAP_SLEEP, false),
            showCornerTorchButton = prefs.getBoolean(KEY_SHOW_CORNER_TORCH, true),
            autoSleepTimeoutSeconds = prefs.getInt(KEY_AUTO_SLEEP_TIMEOUT, 45),
            nightBrightnessOverride = prefs.getFloat(KEY_NIGHT_BRIGHTNESS, 0.02f).coerceIn(0.01f, 0.10f),
            autoLaunchOnDock = prefs.getBoolean(KEY_AUTO_LAUNCH_DOCK, false),
            dndSyncEnabled = prefs.getBoolean(KEY_DND_SYNC, false),
            chargeAlertAt80Enabled = prefs.getBoolean(KEY_CHARGE_80_ALERT, false),
            chargeAlertThresholdPercent = prefs.getInt(KEY_CHARGE_THRESHOLD, 80).coerceIn(75, 95),
            showAlarmCountdownText = prefs.getBoolean(KEY_ALARM_COUNTDOWN_TEXT, true),
            weatherEnabled = prefs.getBoolean(KEY_WEATHER_ENABLED, false),
            photoSourceMode = enumValueOrDefault(
                prefs.getString(KEY_PHOTO_SOURCE_MODE, null),
                PhotoSourceMode.LOCAL_PHOTOS
            ),
            photoMaskStyle = enumValueOrDefault(
                prefs.getString(KEY_PHOTO_MASK_STYLE, null),
                PhotoMaskStyle.AUTO_CYCLE
            ),
            photoFrameIntervalSeconds = prefs.getInt(KEY_PHOTO_INTERVAL_SECONDS, 18).coerceIn(10, 60),
            shufflePhotos = prefs.getBoolean(KEY_SHUFFLE_PHOTOS, true),
            hidePhotoFrameInNightMode = prefs.getBoolean(KEY_HIDE_PHOTO_NIGHT, false),
            photoUriStrings = uriList,
            photoFolderUri = prefs.getString(KEY_PHOTO_FOLDER_URI, null)?.takeIf { it.isNotBlank() },
            immichServerUrl = prefs.getString(KEY_IMMICH_URL, "") ?: "",
            immichApiKey = prefs.getString(KEY_IMMICH_API_KEY, "") ?: "",
            immichAlbumId = prefs.getString(KEY_IMMICH_ALBUM_ID, null)?.takeIf { it.isNotBlank() },
            immichAlbumName = prefs.getString(KEY_IMMICH_ALBUM_NAME, null)?.takeIf { it.isNotBlank() },
            worldClockEnabled = prefs.getBoolean(KEY_WORLD_CLOCK_ENABLED, false),
            worldClockCities = worldCities
        )
    }

    fun update(transform: (UmbraSettings) -> UmbraSettings) {
        val updated = transform(_settings.value).let { s ->
            s.copy(worldClockCities = s.worldClockCities.take(WorldClockProvider.MAX_WORLD_CLOCK_CITIES))
        }
        _settings.value = updated
        save(updated)
    }

    fun refreshFromDisk() {
        _settings.update { load() }
    }

    private fun save(s: UmbraSettings) {
        prefs.edit()
            .putString(KEY_NIGHT_PALETTE, s.nightPalette.name)
            .putString(KEY_DISPLAY_MODE, s.displayThemeMode.name)
            .putString(KEY_DEFAULT_START_PAGE, s.defaultStartPage.name)
            .putBoolean(KEY_24_HOUR, s.use24HourFormat)
            .putBoolean(KEY_SHOW_SECONDS, s.showSeconds)
            .putBoolean(KEY_AUTO_HIDE_NIGHT_SECONDS, s.autoHideSecondsInNightMode)
            .putString(KEY_OUTLINE_MODE, s.outlineClockMode.name)
            .putString(KEY_ROOM_CLOCK_STYLE, s.roomClockStyle.name)
            .putBoolean(KEY_PIXEL_SHIFT, s.pixelShiftEnabled)
            .putBoolean(KEY_BREATHING, s.breathingOpacityEnabled)
            .putBoolean(KEY_AUTO_SLEEP, s.autoSleepInDarkness)
            .putBoolean(KEY_DOUBLE_TAP_SLEEP, s.doubleTapToSleepEnabled)
            .putBoolean(KEY_SHOW_CORNER_TORCH, s.showCornerTorchButton)
            .putInt(KEY_AUTO_SLEEP_TIMEOUT, s.autoSleepTimeoutSeconds)
            .putFloat(KEY_NIGHT_BRIGHTNESS, s.nightBrightnessOverride)
            .putBoolean(KEY_AUTO_LAUNCH_DOCK, s.autoLaunchOnDock)
            .putBoolean(KEY_DND_SYNC, s.dndSyncEnabled)
            .putBoolean(KEY_CHARGE_80_ALERT, s.chargeAlertAt80Enabled)
            .putInt(KEY_CHARGE_THRESHOLD, s.chargeAlertThresholdPercent)
            .putBoolean(KEY_ALARM_COUNTDOWN_TEXT, s.showAlarmCountdownText)
            .putBoolean(KEY_WEATHER_ENABLED, s.weatherEnabled)
            .putString(KEY_PHOTO_SOURCE_MODE, s.photoSourceMode.name)
            .putString(KEY_PHOTO_MASK_STYLE, s.photoMaskStyle.name)
            .putInt(KEY_PHOTO_INTERVAL_SECONDS, s.photoFrameIntervalSeconds)
            .putBoolean(KEY_SHUFFLE_PHOTOS, s.shufflePhotos)
            .putBoolean(KEY_HIDE_PHOTO_NIGHT, s.hidePhotoFrameInNightMode)
            .putString(KEY_PHOTO_URIS, s.photoUriStrings.joinToString("\n"))
            .putString(KEY_PHOTO_FOLDER_URI, s.photoFolderUri ?: "")
            .putString(KEY_IMMICH_URL, s.immichServerUrl)
            .putString(KEY_IMMICH_API_KEY, s.immichApiKey)
            .putString(KEY_IMMICH_ALBUM_ID, s.immichAlbumId ?: "")
            .putString(KEY_IMMICH_ALBUM_NAME, s.immichAlbumName ?: "")
            .putBoolean(KEY_WORLD_CLOCK_ENABLED, s.worldClockEnabled)
            .putString(KEY_WORLD_CLOCK_CITIES, encodeCities(s.worldClockCities))
            .apply()
    }

    private fun encodeCities(cities: List<WorldClockCity>): String =
        cities.joinToString("\n") { "${it.id}|${it.cityName}|${it.zoneId}" }

    private fun decodeCities(raw: String): List<WorldClockCity> =
        raw.split("\n")
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size == 3) {
                    WorldClockCity(id = parts[0], cityName = parts[1], zoneId = parts[2])
                } else {
                    null
                }
            }
            .take(WorldClockProvider.MAX_WORLD_CLOCK_CITIES)

    private inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }

    companion object {
        private const val PREFS_NAME = "umbra_settings"
        private const val KEY_NIGHT_PALETTE = "night_palette"
        private const val KEY_DISPLAY_MODE = "display_mode"
        private const val KEY_DEFAULT_START_PAGE = "default_start_page"
        private const val KEY_24_HOUR = "use_24_hour"
        private const val KEY_SHOW_SECONDS = "show_seconds"
        private const val KEY_AUTO_HIDE_NIGHT_SECONDS = "auto_hide_night_seconds"
        private const val KEY_OUTLINE_MODE = "outline_mode"
        private const val KEY_ROOM_CLOCK_STYLE = "room_clock_style"
        private const val KEY_PIXEL_SHIFT = "pixel_shift"
        private const val KEY_BREATHING = "breathing_opacity"
        private const val KEY_AUTO_SLEEP = "auto_sleep_dark"
        private const val KEY_DOUBLE_TAP_SLEEP = "double_tap_sleep"
        private const val KEY_SHOW_CORNER_TORCH = "show_corner_torch"
        private const val KEY_AUTO_SLEEP_TIMEOUT = "auto_sleep_timeout"
        private const val KEY_NIGHT_BRIGHTNESS = "night_brightness"
        private const val KEY_AUTO_LAUNCH_DOCK = "auto_launch_dock"
        private const val KEY_DND_SYNC = "dnd_sync"
        private const val KEY_CHARGE_80_ALERT = "charge_80_alert"
        private const val KEY_CHARGE_THRESHOLD = "charge_threshold"
        private const val KEY_ALARM_COUNTDOWN_TEXT = "alarm_countdown_text"
        private const val KEY_WEATHER_ENABLED = "weather_enabled"
        private const val KEY_PHOTO_SOURCE_MODE = "photo_source_mode"
        private const val KEY_PHOTO_MASK_STYLE = "photo_mask_style"
        private const val KEY_PHOTO_INTERVAL_SECONDS = "photo_interval_seconds"
        private const val KEY_SHUFFLE_PHOTOS = "shuffle_photos"
        private const val KEY_HIDE_PHOTO_NIGHT = "hide_photo_night"
        private const val KEY_PHOTO_URIS = "photo_uris"
        private const val KEY_PHOTO_FOLDER_URI = "photo_folder_uri"
        private const val KEY_IMMICH_URL = "immich_url"
        private const val KEY_IMMICH_API_KEY = "immich_api_key"
        private const val KEY_IMMICH_ALBUM_ID = "immich_album_id"
        private const val KEY_IMMICH_ALBUM_NAME = "immich_album_name"
        private const val KEY_WORLD_CLOCK_ENABLED = "world_clock_enabled"
        private const val KEY_WORLD_CLOCK_CITIES = "world_clock_cities"
    }
}
