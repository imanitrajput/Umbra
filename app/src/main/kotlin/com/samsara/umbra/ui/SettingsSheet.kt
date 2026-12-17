package com.samsara.umbra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraThemeTokens

data class PermissionCapabilities(
    val canDrawOverlays: Boolean,
    val canWriteSettings: Boolean,
    val hasDndAccess: Boolean,
    val hasMediaAccess: Boolean,
    val hasCalendarAccess: Boolean,
    val hasLocationAccess: Boolean
)

private enum class SettingsTab(val label: String) {
    CLOCK("CLOCK"),
    MEDIA("WORLD & PHOTOS"),
    POWER("OLED & POWER"),
    SYSTEM("SYSTEM")
}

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
    var activeTab by remember { mutableStateOf(SettingsTab.CLOCK) }

    UmbraPureBlackSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            // Pinned Header with Top Day/Night/Auto Toggle + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    UmbraText(
                        text = "UMBRA SETTINGS",
                        style = typo.headlineMedium,
                        color = colors.primary
                    )
                    val luxLabel = ambientLux?.let { "${"%.1f".format(it)} lux" } ?: "Light sensor N/A"
                    UmbraText(
                        text = "v$appVersion · $luxLabel",
                        style = typo.labelMedium,
                        color = colors.muted
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick Day / Night / Auto toggle right at the top of Settings
                    UmbraSurface(
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, colors.primary),
                        modifier = Modifier.clickable {
                            onUpdateSettings { current ->
                                val next = when (current.displayThemeMode) {
                                    DisplayThemeMode.AUTO -> DisplayThemeMode.NIGHT
                                    DisplayThemeMode.NIGHT -> DisplayThemeMode.DAY
                                    DisplayThemeMode.DAY -> DisplayThemeMode.AUTO
                                }
                                current.copy(displayThemeMode = next)
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (colors.isNightActive) {
                                UmbraIcons.Moon(color = colors.primary, size = 14.dp)
                            } else {
                                UmbraIcons.Sun(color = colors.primary, size = 14.dp)
                            }
                            Spacer(Modifier.width(6.dp))
                            UmbraText(
                                text = settings.displayThemeMode.name,
                                style = typo.labelMedium,
                                color = colors.primary
                            )
                        }
                    }

                    ActionChip(label = "DONE", onClick = onDismiss)
                }
            }

            Spacer(Modifier.height(12.dp))

            // 4 Clean Category Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    UmbraSurface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) colors.primary.copy(alpha = 0.14f) else SurfaceAmoledBlack,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.primary else colors.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = tab }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            UmbraText(
                                text = tab.label,
                                style = typo.labelMedium,
                                color = if (selected) colors.primary else colors.muted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Tab Content inside adaptive 1-or-2 column grid
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                val isWide = maxWidth >= 560.dp
                when (activeTab) {
                    SettingsTab.CLOCK -> ClockTabContent(
                        isWide = isWide,
                        settings = settings,
                        onUpdateSettings = onUpdateSettings
                    )

                    SettingsTab.MEDIA -> MediaAndWorldTabContent(
                        isWide = isWide,
                        settings = settings,
                        immichStatus = immichStatus,
                        onUpdateSettings = onUpdateSettings,
                        onTestImmich = onTestImmich,
                        onPickPhotos = onPickPhotos,
                        onPickFolder = onPickFolder
                    )

                    SettingsTab.POWER -> OledAndPowerTabContent(
                        isWide = isWide,
                        settings = settings,
                        onUpdateSettings = onUpdateSettings
                    )

                    SettingsTab.SYSTEM -> SystemAndAboutTabContent(
                        isWide = isWide,
                        settings = settings,
                        appVersion = appVersion,
                        capabilities = capabilities,
                        onUpdateSettings = onUpdateSettings,
                        onRequestOverlayPermission = onRequestOverlayPermission,
                        onRequestWriteSettings = onRequestWriteSettings,
                        onRequestDndAccess = onRequestDndAccess,
                        onRequestMediaAccess = onRequestMediaAccess,
                        onRequestCalendarPermission = onRequestCalendarPermission,
                        onRequestLocationPermission = onRequestLocationPermission,
                        onOpenDreamSettings = onOpenDreamSettings,
                        onOpenGithub = onOpenGithub,
                        onSyncDockService = onSyncDockService
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockTabContent(
    isWide: Boolean,
    settings: UmbraSettings,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit
) {
    val styleCard: @Composable () -> Unit = {
        SettingsCard(title = "STYLE & PALETTE") {
            ChipSelectorRow(
                label = "Clock Style",
                options = RoomClockStyle.entries.map { it to it.label },
                selected = settings.roomClockStyle,
                onSelect = { style -> onUpdateSettings { it.copy(roomClockStyle = style) } }
            )
            ChipSelectorRow(
                label = "Night Accent",
                options = listOf(
                    NightAccentPalette.CRIMSON to "Crimson",
                    NightAccentPalette.AMBER to "Amber"
                ),
                selected = settings.nightPalette,
                onSelect = { palette -> onUpdateSettings { it.copy(nightPalette = palette) } }
            )
            ChipSelectorRow(
                label = "Display Mode",
                options = listOf(
                    DisplayThemeMode.AUTO to "Auto (<5 lux)",
                    DisplayThemeMode.NIGHT to "Night",
                    DisplayThemeMode.DAY to "Day"
                ),
                selected = settings.displayThemeMode,
                onSelect = { mode -> onUpdateSettings { it.copy(displayThemeMode = mode) } }
            )
        }
    }

    val formatCard: @Composable () -> Unit = {
        SettingsCard(title = "FORMAT & NUMERALS") {
            ChipSelectorRow(
                label = "Outline Numerals",
                options = listOf(
                    OutlineClockMode.AUTO_AFTER_MIDNIGHT to "After Midnight",
                    OutlineClockMode.ALWAYS to "Always",
                    OutlineClockMode.OFF to "Solid"
                ),
                selected = settings.outlineClockMode,
                onSelect = { mode -> onUpdateSettings { it.copy(outlineClockMode = mode) } }
            )
            ToggleRow(
                title = "24-Hour Clock",
                subtitle = "Tabular numerals without jitter",
                checked = settings.use24HourFormat,
                onCheckedChange = { v -> onUpdateSettings { it.copy(use24HourFormat = v) } }
            )
            ToggleRow(
                title = "Show Seconds (1 FPS)",
                subtitle = "Disable for 1/60 FPS overnight savings",
                checked = settings.showSeconds,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showSeconds = v) } }
            )
            ToggleRow(
                title = "Natural Alarm Countdown",
                subtitle = "e.g. Next alarm in an hour and a quarter",
                checked = settings.showAlarmCountdownText,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showAlarmCountdownText = v) } }
            )
        }
    }

    AdaptiveTwoColumnGrid(isWide = isWide, left = styleCard, right = formatCard)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MediaAndWorldTabContent(
    isWide: Boolean,
    settings: UmbraSettings,
    immichStatus: ImmichConnectionStatus?,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit,
    onTestImmich: (String, String) -> Unit,
    onPickPhotos: () -> Unit,
    onPickFolder: () -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    var showCityPicker by remember { mutableStateOf(false) }
    var citySearchQuery by remember { mutableStateOf("") }
    var immichUrlDraft by remember(settings.immichServerUrl) { mutableStateOf(settings.immichServerUrl) }
    var immichKeyDraft by remember(settings.immichApiKey) { mutableStateOf(settings.immichApiKey) }

    val worldCard: @Composable () -> Unit = {
        SettingsCard(title = "WORLD CLOCK (${settings.worldClockCities.size}/3)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                UmbraText(
                    text = "Global Cities",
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
                    label = "SEARCH CITY OR IANA ZONE (e.g. Zurich, Pacific/Fiji)"
                )
                val results = remember(citySearchQuery) {
                    WorldClockProvider.searchCitiesAndZones(citySearchQuery, limit = 16)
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
                title = "Show Cities in Photo Frame",
                subtitle = "Adds selected cities to Photo Frame sidebar",
                checked = settings.worldClockEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(worldClockEnabled = v) } }
            )
        }
    }

    val photoCard: @Composable () -> Unit = {
        SettingsCard(title = "PHOTO FRAME & IMMICH") {
            ChipSelectorRow(
                label = "Photo Source",
                options = PhotoSourceMode.entries.map { it to it.label },
                selected = settings.photoSourceMode,
                onSelect = { mode -> onUpdateSettings { it.copy(photoSourceMode = mode) } }
            )
            ChipSelectorRow(
                label = "Expressive MD3 Mask",
                options = PhotoMaskStyle.entries.map { it to it.label },
                selected = settings.photoMaskStyle,
                onSelect = { mask -> onUpdateSettings { it.copy(photoMaskStyle = mask) } }
            )
            ToggleRow(
                title = "Shuffle Photo Order",
                subtitle = "Randomizes playback order",
                checked = settings.shufflePhotos,
                onCheckedChange = { v -> onUpdateSettings { it.copy(shufflePhotos = v) } }
            )
            ToggleRow(
                title = "Hide Photo Frame in Night Mode",
                subtitle = "Hides photo frame below 5 lux",
                checked = settings.hidePhotoFrameInNightMode,
                onCheckedChange = { v -> onUpdateSettings { it.copy(hidePhotoFrameInNightMode = v) } }
            )

            when (settings.photoSourceMode) {
                PhotoSourceMode.LOCAL_PHOTOS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UmbraText(
                            text = "${settings.photoUriStrings.size} photos selected",
                            style = typo.bodyMedium,
                            color = colors.muted
                        )
                        ActionChip(label = "PICK PHOTOS", onClick = onPickPhotos)
                    }
                }

                PhotoSourceMode.LOCAL_FOLDER -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UmbraText(
                            text = settings.photoFolderUri ?: "No folder selected",
                            style = typo.bodyMedium,
                            color = colors.muted,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        ActionChip(label = "PICK FOLDER", onClick = onPickFolder)
                    }
                }

                PhotoSourceMode.IMMICH -> {
                    UmbraTextField(
                        value = immichUrlDraft,
                        onValueChange = { immichUrlDraft = it },
                        label = "LOCAL IMMICH URL (e.g. http://192.168.1.50:2283)"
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
                            text = immichStatus?.message ?: "Save and test LAN Immich connection",
                            style = typo.bodyMedium,
                            color = if (immichStatus?.connected == true) colors.primary else colors.muted,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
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
                                    onUpdateSettings { it.copy(immichAlbumId = null, immichAlbumName = null) }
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
                                            it.copy(immichAlbumId = album.id, immichAlbumName = album.name)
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

    AdaptiveTwoColumnGrid(isWide = isWide, left = worldCard, right = photoCard)
}

@Composable
private fun OledAndPowerTabContent(
    isWide: Boolean,
    settings: UmbraSettings,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography

    val burnInCard: @Composable () -> Unit = {
        SettingsCard(title = "OLED BURN-IN PROTECTION") {
            ToggleRow(
                title = "Elliptical Pixel Shifting",
                subtitle = "Shifts layout every 60s across ~16dp orbit",
                checked = settings.pixelShiftEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(pixelShiftEnabled = v) } }
            )
            ToggleRow(
                title = "Slow Opacity Breathing",
                subtitle = "10-second gentle cycle (70%–90%)",
                checked = settings.breathingOpacityEnabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(breathingOpacityEnabled = v) } }
            )
            ToggleRow(
                title = "Auto-Sleep in Darkness",
                subtitle = "Sleeps after idle; tap or wave to wake 15s",
                checked = settings.autoSleepInDarkness,
                onCheckedChange = { v -> onUpdateSettings { it.copy(autoSleepInDarkness = v) } }
            )
        }
    }

    val powerCard: @Composable () -> Unit = {
        SettingsCard(title = "BRIGHTNESS & CHARGING") {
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
                onValueChange = { v -> onUpdateSettings { it.copy(nightBrightnessOverride = v) } },
                valueRange = 0.01f..0.10f
            )
            ToggleRow(
                title = "Charge Target Chime",
                subtitle = "Subtle chime once at target %",
                checked = settings.chargeAlertAt80Enabled,
                onCheckedChange = { v -> onUpdateSettings { it.copy(chargeAlertAt80Enabled = v) } }
            )
            if (settings.chargeAlertAt80Enabled) {
                ChipSelectorRow(
                    label = "Alert Threshold",
                    options = listOf(80 to "80%", 85 to "85%", 90 to "90%"),
                    selected = settings.chargeAlertThresholdPercent,
                    onSelect = { pct -> onUpdateSettings { it.copy(chargeAlertThresholdPercent = pct) } }
                )
            }
        }
    }

    AdaptiveTwoColumnGrid(isWide = isWide, left = burnInCard, right = powerCard)
}

@Composable
private fun SystemAndAboutTabContent(
    isWide: Boolean,
    settings: UmbraSettings,
    appVersion: String,
    capabilities: PermissionCapabilities,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onRequestDndAccess: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenDreamSettings: () -> Unit,
    onOpenGithub: () -> Unit,
    onSyncDockService: (Boolean) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography

    val permissionsCard: @Composable () -> Unit = {
        SettingsCard(title = "TRIGGERS & PERMISSIONS") {
            ToggleRow(
                title = "Auto-Launch When Docked",
                subtitle = "Launches when charging in landscape",
                checked = settings.autoLaunchOnDock,
                onCheckedChange = { v ->
                    onUpdateSettings { it.copy(autoLaunchOnDock = v) }
                    onSyncDockService(v)
                }
            )
            ToggleRow(
                title = "Do Not Disturb Sync",
                subtitle = if (capabilities.hasDndAccess) {
                    "Silences non-alarm interruptions while docked"
                } else {
                    "Requires DND policy access"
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
            PermissionRow(
                title = "Display Over Lock Screen",
                rationale = "Auto-launch above lock screen at night",
                granted = capabilities.canDrawOverlays,
                actionLabel = "GRANT",
                onAction = onRequestOverlayPermission
            )
            PermissionRow(
                title = "Modify System Brightness",
                rationale = "Dim below system slider & restore on exit",
                granted = capabilities.canWriteSettings,
                actionLabel = "ALLOW",
                onAction = onRequestWriteSettings
            )
        }
    }

    val integrationsAndAboutCard: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard(title = "WIDGET INTEGRATIONS") {
                PermissionRow(
                    title = "Now Playing Media Bridge",
                    rationale = "Spotify / YouTube Music metadata & controls",
                    granted = capabilities.hasMediaAccess,
                    actionLabel = "ENABLE",
                    onAction = onRequestMediaAccess
                )
                PermissionRow(
                    title = "Calendar Agenda",
                    rationale = "Next upcoming morning event",
                    granted = capabilities.hasCalendarAccess,
                    actionLabel = "ALLOW",
                    onAction = onRequestCalendarPermission
                )
                PermissionRow(
                    title = "Local Weather (Hourly)",
                    rationale = "Coarse location forecast cache",
                    granted = capabilities.hasLocationAccess && settings.weatherEnabled,
                    actionLabel = "ENABLE",
                    onAction = onRequestLocationPermission
                )
            }

            SettingsCard(title = "SCREEN SAVER & ABOUT") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        UmbraText(
                            text = "Android Screen Saver",
                            style = typo.titleMedium,
                            color = colors.primary
                        )
                        UmbraText(
                            text = "Register Umbra in system Display settings",
                            style = typo.bodyMedium,
                            color = colors.muted
                        )
                    }
                    ActionChip(label = "OPEN", onClick = onOpenDreamSettings)
                }

                UmbraDivider(color = colors.outline.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenGithub),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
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
        }
    }

    AdaptiveTwoColumnGrid(
        isWide = isWide,
        left = permissionsCard,
        right = integrationsAndAboutCard
    )
}

@Composable
private fun AdaptiveTwoColumnGrid(
    isWide: Boolean,
    left: @Composable () -> Unit,
    right: @Composable () -> Unit
) {
    if (isWide) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1f)) { left() }
            Box(modifier = Modifier.weight(1f)) { right() }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            left()
            right()
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceAmoledBlack)
            .border(1.dp, colors.outline.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        UmbraText(
            text = title,
            style = typo.labelMedium,
            color = colors.secondary
        )
        content()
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
            .padding(vertical = 2.dp),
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
            .padding(vertical = 2.dp),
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
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
