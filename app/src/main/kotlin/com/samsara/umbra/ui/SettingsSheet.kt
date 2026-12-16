package com.samsara.umbra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.samsara.umbra.data.OutlineClockMode
import com.samsara.umbra.data.PhotoMaskStyle
import com.samsara.umbra.data.PhotoSourceMode
import com.samsara.umbra.data.RoomClockStyle
import com.samsara.umbra.data.UmbraSettings
import com.samsara.umbra.engine.ImmichConnectionStatus
import com.samsara.umbra.engine.WorldClockProvider
import com.samsara.umbra.ui.theme.DisplayThemeMode
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.NightAccentPalette
import com.samsara.umbra.ui.theme.UmbraThemeTokens

data class PermissionCapabilities(
    val canDrawOverlays: Boolean,
    val canWriteSettings: Boolean,
    val hasDndAccess: Boolean,
    val hasMediaAccess: Boolean,
    val hasCalendarAccess: Boolean,
    val hasLocationAccess: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UmbraSettingsSheet(
    settings: UmbraSettings,
    ambientLux: Float?,
    appVersion: String,
    capabilities: PermissionCapabilities,
    immichStatus: ImmichConnectionStatus?,
    onDismiss: () -> Unit,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit,
    onTestImmich: (serverUrl: String, apiKey: String) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onRequestDndAccess: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickFolder: () -> Unit,
    onOpenDreamSettings: () -> Unit,
    onOpenGithub: () -> Unit,
    onSyncDockService: (Boolean) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography

    var showCityPicker by remember { mutableStateOf(false) }
    var citySearchQuery by remember { mutableStateOf("") }
    var immichUrlDraft by remember(settings.immichServerUrl) { mutableStateOf(settings.immichServerUrl) }
    var immichKeyDraft by remember(settings.immichApiKey) { mutableStateOf(settings.immichApiKey) }

    UmbraPureBlackSheet(onDismiss = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        UmbraText(
                            text = "UMBRA STAND SETTINGS",
                            style = typo.headlineMedium,
                            color = colors.primary
                        )
                        val luxLabel = ambientLux?.let { "Ambient light: ${"%.1f".format(it)} lux" }
                            ?: "Ambient light sensor unavailable"
                        UmbraText(
                            text = luxLabel,
                            style = typo.labelMedium,
                            color = colors.muted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ActionChip(label = "SCREENSAVER", onClick = onOpenDreamSettings)
                        ActionChip(label = "DONE", onClick = onDismiss)
                    }
                }
            }

            item { SectionHeader("CLOCK STYLES & NIGHT VISION") }

            item {
                ChipSelectorRow(
                    label = "Clock Style",
                    options = RoomClockStyle.entries.map { it to it.label },
                    selected = settings.roomClockStyle,
                    onSelect = { style ->
                        onUpdateSettings { it.copy(roomClockStyle = style) }
                    }
                )
            }

            item {
                ChipSelectorRow(
                    label = "Night Accent",
                    options = listOf(
                        NightAccentPalette.CRIMSON to "Crimson",
                        NightAccentPalette.AMBER to "Amber"
                    ),
                    selected = settings.nightPalette,
                    onSelect = { palette ->
                        onUpdateSettings { it.copy(nightPalette = palette) }
                    }
                )
            }

            item {
                ChipSelectorRow(
                    label = "Theme Mode",
                    options = listOf(
                        DisplayThemeMode.AUTO to "Auto (<5 lux)",
                        DisplayThemeMode.NIGHT to "Night",
                        DisplayThemeMode.DAY to "Day"
                    ),
                    selected = settings.displayThemeMode,
                    onSelect = { mode ->
                        onUpdateSettings { it.copy(displayThemeMode = mode) }
                    }
                )
            }

            item {
                ChipSelectorRow(
                    label = "Outline Numerals",
                    options = listOf(
                        OutlineClockMode.AUTO_AFTER_MIDNIGHT to "After Midnight",
                        OutlineClockMode.ALWAYS to "Always",
                        OutlineClockMode.OFF to "Solid"
                    ),
                    selected = settings.outlineClockMode,
                    onSelect = { mode ->
                        onUpdateSettings { it.copy(outlineClockMode = mode) }
                    }
                )
            }

            item {
                ToggleRow(
                    title = "24-Hour Clock",
                    subtitle = "Tabular numerals without horizontal jitter",
                    checked = settings.use24HourFormat,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(use24HourFormat = v) } }
                )
            }

            item {
                ToggleRow(
                    title = "Show Seconds (1 FPS)",
                    subtitle = "Disable for 1/60 FPS overnight battery savings",
                    checked = settings.showSeconds,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showSeconds = v) } }
                )
            }

            item {
                ToggleRow(
                    title = "Natural Alarm Countdown",
                    subtitle = "Shows rounded phrasing (e.g. Next alarm in an hour and a quarter)",
                    checked = settings.showAlarmCountdownText,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(showAlarmCountdownText = v) } }
                )
            }

            item { SectionHeader("WORLD CLOCK (UP TO 3 LOCATIONS)") }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UmbraText(
                            text = "Selected Cities (${settings.worldClockCities.size}/3)",
                            style = typo.titleMedium,
                            color = colors.primary
                        )
                        ActionChip(
                            label = if (showCityPicker) "HIDE SEARCH" else "SEARCH & EDIT",
                            onClick = { showCityPicker = !showCityPicker }
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        settings.worldClockCities.forEach { city ->
                            UmbraSurface(
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, colors.primary),
                                modifier = Modifier.clickable {
                                    onUpdateSettings { s ->
                                        s.copy(worldClockCities = s.worldClockCities.filterNot { it.id == city.id })
                                    }
                                }
                            ) {
                                UmbraText(
                                    text = "${city.cityName}  ×",
                                    style = typo.labelMedium,
                                    color = colors.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (showCityPicker) {
                        UmbraTextField(
                            value = citySearchQuery,
                            onValueChange = { citySearchQuery = it },
                            label = "SEARCH ANY CITY OR IANA TIMEZONE (e.g. Zurich, Pacific/Fiji)"
                        )
                        val results = remember(citySearchQuery) {
                            WorldClockProvider.searchCitiesAndZones(citySearchQuery)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            results.forEach { candidate ->
                                val isSelected = settings.worldClockCities.any { it.zoneId == candidate.zoneId }
                                val canAdd = isSelected ||
                                    settings.worldClockCities.size < WorldClockProvider.MAX_WORLD_CLOCK_CITIES
                                UmbraSurface(
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) colors.primary else colors.outline.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.clickable(enabled = canAdd) {
                                        onUpdateSettings { s ->
                                            val nextList = if (isSelected) {
                                                s.worldClockCities.filterNot { it.zoneId == candidate.zoneId }
                                            } else if (s.worldClockCities.size < WorldClockProvider.MAX_WORLD_CLOCK_CITIES) {
                                                s.worldClockCities + candidate
                                            } else {
                                                s.worldClockCities
                                            }
                                            s.copy(worldClockCities = nextList)
                                        }
                                    }
                                ) {
                                    UmbraText(
                                        text = candidate.cityName,
                                        style = typo.labelMedium,
                                        color = when {
                                            isSelected -> colors.primary
                                            canAdd -> colors.secondary
                                            else -> colors.muted.copy(alpha = 0.45f)
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    ToggleRow(
                        title = "Also Show Cities in Photo Frame",
                        subtitle = "Displays selected cities in the Photo Frame clock sidebar",
                        checked = settings.worldClockEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(worldClockEnabled = v) } }
                    )
                }
            }

            item { SectionHeader("PHOTO FRAME, FOLDERS, IMMICH & MD3 MASKS") }

            item {
                ChipSelectorRow(
                    label = "Photo Source",
                    options = PhotoSourceMode.entries.map { it to it.label },
                    selected = settings.photoSourceMode,
                    onSelect = { mode ->
                        onUpdateSettings { it.copy(photoSourceMode = mode) }
                    }
                )
            }

            item {
                ChipSelectorRow(
                    label = "Expressive MD3 Mask (Google TV Style)",
                    options = PhotoMaskStyle.entries.map { it to it.label },
                    selected = settings.photoMaskStyle,
                    onSelect = { mask ->
                        onUpdateSettings { it.copy(photoMaskStyle = mask) }
                    }
                )
            }

            item {
                ToggleRow(
                    title = "Shuffle Photo Order",
                    subtitle = "Randomizes playback across selected photos, folder, or Immich",
                    checked = settings.shufflePhotos,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(shufflePhotos = v) } }
                )
            }

            item {
                ToggleRow(
                    title = "Hide Photo Frame in Night Mode",
                    subtitle = "Hides the photo frame page below 5 lux for pitch-black rooms",
                    checked = settings.hidePhotoFrameInNightMode,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hidePhotoFrameInNightMode = v) } }
                )
            }

            when (settings.photoSourceMode) {
                PhotoSourceMode.LOCAL_PHOTOS -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                UmbraText(
                                    text = "Selected Photos",
                                    style = typo.titleMedium,
                                    color = colors.primary
                                )
                                UmbraText(
                                    text = "${settings.photoUriStrings.size} photos selected",
                                    style = typo.bodyMedium,
                                    color = colors.muted
                                )
                            }
                            ActionChip(label = "PICK PHOTOS", onClick = onPickPhotos)
                        }
                    }
                }

                PhotoSourceMode.LOCAL_FOLDER -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                UmbraText(
                                    text = "Photo Folder",
                                    style = typo.titleMedium,
                                    color = colors.primary
                                )
                                UmbraText(
                                    text = settings.photoFolderUri ?: "No folder selected",
                                    style = typo.bodyMedium,
                                    color = colors.muted
                                )
                            }
                            ActionChip(label = "PICK FOLDER", onClick = onPickFolder)
                        }
                    }
                }

                PhotoSourceMode.IMMICH -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            UmbraTextField(
                                value = immichUrlDraft,
                                onValueChange = { immichUrlDraft = it },
                                label = "LOCAL IMMICH SERVER URL (e.g. http://192.168.1.50:2283)"
                            )
                            UmbraTextField(
                                value = immichKeyDraft,
                                onValueChange = { immichKeyDraft = it },
                                label = "IMMICH API KEY",
                                isPassword = true
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UmbraText(
                                    text = immichStatus?.message ?: "Save and test your LAN Immich connection",
                                    style = typo.bodyMedium,
                                    color = if (immichStatus?.connected == true) colors.primary else colors.muted,
                                    modifier = Modifier.weight(1f).padding(end = 12.dp)
                                )
                                ActionChip(
                                    label = "SAVE & TEST",
                                    onClick = {
                                        onUpdateSettings {
                                            it.copy(
                                                immichServerUrl = immichUrlDraft.trim(),
                                                immichApiKey = immichKeyDraft.trim()
                                            )
                                        }
                                        onTestImmich(immichUrlDraft.trim(), immichKeyDraft.trim())
                                    }
                                )
                            }

                            val albums = immichStatus?.albums.orEmpty()
                            if (albums.isNotEmpty()) {
                                UmbraText(
                                    text = "Immich Album",
                                    style = typo.titleMedium,
                                    color = colors.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val allSelected = settings.immichAlbumId == null
                                    UmbraSurface(
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(
                                            1.dp,
                                            if (allSelected) colors.primary else colors.outline.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.clickable {
                                            onUpdateSettings {
                                                it.copy(immichAlbumId = null, immichAlbumName = null)
                                            }
                                        }
                                    ) {
                                        UmbraText(
                                            text = "All Random",
                                            style = typo.labelMedium,
                                            color = if (allSelected) colors.primary else colors.muted,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                    albums.forEach { album ->
                                        val isSelected = settings.immichAlbumId == album.id
                                        UmbraSurface(
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSelected) colors.primary else colors.outline.copy(alpha = 0.5f)
                                            ),
                                            modifier = Modifier.clickable {
                                                onUpdateSettings {
                                                    it.copy(
                                                        immichAlbumId = album.id,
                                                        immichAlbumName = album.name
                                                    )
                                                }
                                            }
                                        ) {
                                            UmbraText(
                                                text = "${album.name} (${album.assetCount})",
                                                style = typo.labelMedium,
                                                color = if (isSelected) colors.primary else colors.muted,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { SectionHeader("BURN-IN & LUMINANCE PROTECTION") }

            item {
                ToggleRow(
                    title = "Elliptical Pixel Shifting",
                    subtitle = "Shifts layout smoothly every 60s across ~16dp orbit",
                    checked = settings.pixelShiftEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(pixelShiftEnabled = v) } }
                )
            }

            item {
                ToggleRow(
                    title = "Slow Opacity Breathing",
                    subtitle = "10-second gentle cycle between 70% and 90% luminance",
                    checked = settings.breathingOpacityEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(breathingOpacityEnabled = v) } }
                )
            }

            item {
                ToggleRow(
                    title = "Auto-Sleep in Pitch Darkness",
                    subtitle = "Releases screen lock after idle; tap or wave to wake 15s",
                    checked = settings.autoSleepInDarkness,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoSleepInDarkness = v) } }
                )
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        UmbraText(
                            text = "Night Window Brightness",
                            style = typo.titleMedium,
                            color = colors.primary
                        )
                        UmbraText(
                            text = "${(settings.nightBrightnessOverride * 100).toInt()}%",
                            style = typo.titleMedium,
                            color = colors.secondary
                        )
                    }
                    UmbraSlider(
                        value = settings.nightBrightnessOverride,
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(nightBrightnessOverride = v) }
                        },
                        valueRange = 0.01f..0.10f
                    )
                }
            }

            item { SectionHeader("STAND TRIGGERS & CHARGING SAFEGUARDS") }

            item {
                ToggleRow(
                    title = "Auto-Launch When Docked",
                    subtitle = "Starts Umbra when charging in landscape",
                    checked = settings.autoLaunchOnDock,
                    onCheckedChange = { v ->
                        onUpdateSettings { it.copy(autoLaunchOnDock = v) }
                        onSyncDockService(v)
                    }
                )
            }

            item {
                PermissionRow(
                    title = "Display Over Lock Screen",
                    rationale = "Allows Umbra to appear automatically over your lock screen when docked",
                    granted = capabilities.canDrawOverlays,
                    actionLabel = "GRANT OVERLAY",
                    onAction = onRequestOverlayPermission
                )
            }

            item {
                PermissionRow(
                    title = "Modify System Brightness",
                    rationale = "Dims below the standard system slider at night and restores on undock",
                    granted = capabilities.canWriteSettings,
                    actionLabel = "ALLOW WRITE",
                    onAction = onRequestWriteSettings
                )
            }

            item {
                ToggleRow(
                    title = "Do Not Disturb Sync",
                    subtitle = if (capabilities.hasDndAccess) {
                        "Silences non-alarm interruptions while docked"
                    } else {
                        "Requires Do Not Disturb policy access"
                    },
                    checked = settings.dndSyncEnabled && capabilities.hasDndAccess,
                    onCheckedChange = { v ->
                        if (v && !capabilities.hasDndAccess) {
                            onRequestDndAccess()
                        } else {
                            onUpdateSettings { it.copy(dndSyncEnabled = v) }
                        }
                    }
                )
            }

            item {
                ToggleRow(
                    title = "Charge Target Chime Alert",
                    subtitle = "Plays a subtle chime once when charging reaches target %",
                    checked = settings.chargeAlertAt80Enabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(chargeAlertAt80Enabled = v) } }
                )
            }

            if (settings.chargeAlertAt80Enabled) {
                item {
                    ChipSelectorRow(
                        label = "Charge Alert Threshold",
                        options = listOf(80 to "80%", 85 to "85%", 90 to "90%"),
                        selected = settings.chargeAlertThresholdPercent,
                        onSelect = { pct ->
                            onUpdateSettings { it.copy(chargeAlertThresholdPercent = pct) }
                        }
                    )
                }
            }

            item {
                PermissionRow(
                    title = "Now Playing Media Bridge",
                    rationale = "Reads active Spotify / YouTube Music session metadata on-device",
                    granted = capabilities.hasMediaAccess,
                    actionLabel = "ENABLE BRIDGE",
                    onAction = onRequestMediaAccess
                )
            }

            item {
                PermissionRow(
                    title = "Upcoming Calendar Agenda",
                    rationale = "Shows your next morning event on the dashboard",
                    granted = capabilities.hasCalendarAccess,
                    actionLabel = "ALLOW CALENDAR",
                    onAction = onRequestCalendarPermission
                )
            }

            item {
                PermissionRow(
                    title = "Local Weather (Hourly Cache)",
                    rationale = "Uses coarse location only to fetch hourly local forecast",
                    granted = capabilities.hasLocationAccess && settings.weatherEnabled,
                    actionLabel = "ENABLE WEATHER",
                    onAction = onRequestLocationPermission
                )
            }

            item { SectionHeader("ABOUT") }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenGithub)
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        UmbraText(
                            text = "Umbra · v$appVersion",
                            style = typo.titleMedium,
                            color = colors.primary
                        )
                        UmbraText(
                            text = "MIT Open Source · github.com/imanitrajput/Umbra",
                            style = typo.bodyMedium,
                            color = colors.muted
                        )
                    }
                    ActionChip(label = "GITHUB", onClick = onOpenGithub)
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(modifier = Modifier.padding(top = 6.dp)) {
        UmbraDivider(color = colors.outline.copy(alpha = 0.3f))
        Spacer(Modifier.height(10.dp))
        UmbraText(
            text = title,
            style = typo.labelMedium,
            color = colors.secondary
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            UmbraText(text = title, style = typo.titleMedium, color = colors.primary)
            UmbraText(text = subtitle, style = typo.bodyMedium, color = colors.muted)
        }
        UmbraSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(
    title: String,
    rationale: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            UmbraText(text = title, style = typo.titleMedium, color = colors.primary)
            UmbraText(text = rationale, style = typo.bodyMedium, color = colors.muted)
        }
        ActionChip(
            label = if (granted) "GRANTED" else actionLabel,
            highlighted = !granted,
            onClick = onAction
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipSelectorRow(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(modifier = Modifier.fillMaxWidth()) {
        UmbraText(text = label, style = typo.titleMedium, color = colors.primary)
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, text) ->
                val isSelected = value == selected
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) colors.primary else colors.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.clickable { onSelect(value) }
                ) {
                    UmbraText(
                        text = text,
                        style = typo.labelMedium,
                        color = if (isSelected) colors.primary else colors.muted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    highlighted: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    UmbraSurface(
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (highlighted) colors.primary else colors.outline.copy(alpha = 0.5f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        UmbraText(
            text = label,
            style = typo.labelMedium,
            color = if (highlighted) colors.primary else colors.muted,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
