package com.samsara.umbra.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samsara.umbra.data.OutlineClockMode
import com.samsara.umbra.data.PhotoMaskStyle
import com.samsara.umbra.data.PhotoSourceMode
import com.samsara.umbra.data.RoomClockStyle
import com.samsara.umbra.data.StartPage
import com.samsara.umbra.data.UmbraSettings
import com.samsara.umbra.engine.ImmichConnectionStatus
import com.samsara.umbra.engine.WorldClockProvider
import com.samsara.umbra.ui.theme.DisplayThemeMode
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.NightAccentPalette
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraThemeTokens
import kotlin.math.cos
import kotlin.math.sin

data class PermissionCapabilities(
    val canDrawOverlays: Boolean,
    val canWriteSettings: Boolean,
    val hasDndAccess: Boolean,
    val hasMediaAccess: Boolean,
    val hasCalendarAccess: Boolean,
    val hasLocationAccess: Boolean
) {
    val activeCount: Int
        get() = listOf(
            canDrawOverlays,
            canWriteSettings,
            hasDndAccess,
            hasMediaAccess,
            hasCalendarAccess,
            hasLocationAccess
        ).count { it }
}

private enum class SettingsRoute(val title: String) {
    HOME("Settings"),
    CLOCK("Clock & Appearance"),
    WORLD("World Clock"),
    PHOTO("Photo Frame & Immich"),
    OLED("OLED & Power"),
    SYSTEM("System & Permissions")
}

// Elevated neutral dark Day-mode surfaces tuned for crisp portrait legibility without blinding white flash
private val SettingsCardSurface = Color(0xFF131317)
private val SettingsBadgeSurface = Color(0xFF1E1E24)
private val SettingsSubCardSurface = Color(0xFF1A1A20)
private val SettingsBorder = Color(0xFF282830)
private val SettingsDivider = Color(0xFF222229)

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
    UmbraPureBlackSheet(onDismiss = onDismiss) {
        UmbraSettingsScreen(
            settings = settings,
            ambientLux = ambientLux,
            appVersion = appVersion,
            capabilities = capabilities,
            immichStatus = immichStatus,
            onDismiss = onDismiss,
            onUpdateSettings = onUpdateSettings,
            onTestImmich = onTestImmich,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onRequestWriteSettings = onRequestWriteSettings,
            onRequestDndAccess = onRequestDndAccess,
            onRequestMediaAccess = onRequestMediaAccess,
            onRequestCalendarPermission = onRequestCalendarPermission,
            onRequestLocationPermission = onRequestLocationPermission,
            onPickPhotos = onPickPhotos,
            onPickFolder = onPickFolder,
            onOpenDreamSettings = onOpenDreamSettings,
            onOpenGithub = onOpenGithub,
            onSyncDockService = onSyncDockService
        )
    }
}

@Composable
fun UmbraSettingsScreen(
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
    var route by rememberSaveable { mutableStateOf(SettingsRoute.HOME) }

    BackHandler(enabled = route != SettingsRoute.HOME) {
        route = SettingsRoute.HOME
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceAmoledBlack)
    ) {
        // Industry-standard top app bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        if (route == SettingsRoute.HOME) {
                            onDismiss()
                        } else {
                            route = SettingsRoute.HOME
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                UmbraIcons.BackArrow(color = colors.primary, size = 21.dp)
            }

            Spacer(Modifier.width(6.dp))

            Column(modifier = Modifier.weight(1f)) {
                UmbraText(
                    text = route.title,
                    style = typo.headlineMedium,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (route == SettingsRoute.HOME) {
                    val luxLabel = ambientLux?.let { "${"%.1f".format(it)} lux" } ?: "Stand Day View"
                    UmbraText(
                        text = "Umbra Desk Stand · $luxLabel",
                        style = typo.labelMedium,
                        color = colors.muted,
                        maxLines = 1
                    )
                }
            }

            if (route == SettingsRoute.HOME) {
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    color = SettingsCardSurface,
                    border = BorderStroke(1.dp, SettingsBorder)
                ) {
                    UmbraText(
                        text = "v$appVersion",
                        style = typo.labelMedium,
                        color = colors.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else {
                ActionChip(
                    label = "DONE",
                    onClick = onDismiss
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SettingsDivider)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            when (route) {
                SettingsRoute.HOME -> SettingsHomeHub(
                    settings = settings,
                    appVersion = appVersion,
                    capabilities = capabilities,
                    onUpdateSettings = onUpdateSettings,
                    onNavigate = { route = it },
                    onOpenGithub = onOpenGithub
                )

                SettingsRoute.CLOCK -> ClockAppearanceSubPage(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )

                SettingsRoute.WORLD -> WorldClockSubPage(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )

                SettingsRoute.PHOTO -> PhotoFrameSubPage(
                    settings = settings,
                    immichStatus = immichStatus,
                    onUpdateSettings = onUpdateSettings,
                    onTestImmich = onTestImmich,
                    onPickPhotos = onPickPhotos,
                    onPickFolder = onPickFolder
                )

                SettingsRoute.OLED -> OledPowerSubPage(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )

                SettingsRoute.SYSTEM -> SystemPermissionsSubPage(
                    settings = settings,
                    capabilities = capabilities,
                    onUpdateSettings = onUpdateSettings,
                    onRequestOverlayPermission = onRequestOverlayPermission,
                    onRequestWriteSettings = onRequestWriteSettings,
                    onRequestDndAccess = onRequestDndAccess,
                    onRequestMediaAccess = onRequestMediaAccess,
                    onRequestCalendarPermission = onRequestCalendarPermission,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onOpenDreamSettings = onOpenDreamSettings,
                    onSyncDockService = onSyncDockService
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsHomeHub(
    settings: UmbraSettings,
    appVersion: String,
    capabilities: PermissionCapabilities,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
    onOpenGithub: () -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography

    SettingsGroup(header = "STAND LIGHTING") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SegmentedPillRow(
                options = listOf(
                    DisplayThemeMode.AUTO to "Auto (< 5 lux)",
                    DisplayThemeMode.NIGHT to "Night",
                    DisplayThemeMode.DAY to "Day"
                ),
                selected = settings.displayThemeMode,
                onSelect = { mode -> onUpdateSettings { it.copy(displayThemeMode = mode) } }
            )
            UmbraText(
                text = "Settings always stay in high-contrast Day view. Stand screen switches automatically by ambient light when Auto is active.",
                style = typo.bodyMedium,
                color = colors.muted
            )
        }
    }

    SettingsGroup(header = "PERSONALIZATION") {
        val accentLabel = when (settings.nightPalette) {
            NightAccentPalette.CRIMSON -> "Crimson"
            NightAccentPalette.AMBER -> "Amber"
            NightAccentPalette.MOONLIGHT -> "Moonlight"
        }
        HubNavigationRow(
            title = "Clock & Appearance",
            subtitle = "${settings.roomClockStyle.label} · $accentLabel · Starts on ${settings.defaultStartPage.label}",
            icon = { UmbraIcons.ClockOutline(color = colors.secondary, size = 20.dp) },
            onClick = { onNavigate(SettingsRoute.CLOCK) }
        )
        GroupHairline()
        val worldSummary = if (settings.worldClockCities.isEmpty()) {
            "No cities selected"
        } else {
            settings.worldClockCities.joinToString(", ") { it.cityName }
        }
        HubNavigationRow(
            title = "World Clock",
            subtitle = "$worldSummary (${settings.worldClockCities.size}/3)",
            icon = { UmbraIcons.Globe(color = colors.secondary, size = 20.dp) },
            onClick = { onNavigate(SettingsRoute.WORLD) }
        )
        GroupHairline()
        HubNavigationRow(
            title = "Photo Frame & Immich",
            subtitle = "${settings.photoSourceMode.label} · ${settings.photoMaskStyle.label} · ${settings.photoFrameIntervalSeconds}s",
            icon = { UmbraIcons.PhotoFrameIcon(color = colors.secondary, size = 20.dp) },
            onClick = { onNavigate(SettingsRoute.PHOTO) }
        )
    }

    SettingsGroup(header = "DISPLAY & DEVICE") {
        HubNavigationRow(
            title = "OLED Protection & Power",
            subtitle = "Pixel shift ${if (settings.pixelShiftEnabled) "on" else "off"} · ${(settings.nightBrightnessOverride * 100).toInt()}% night brightness",
            icon = { UmbraIcons.ShieldCheck(color = colors.secondary, size = 20.dp) },
            onClick = { onNavigate(SettingsRoute.OLED) }
        )
        GroupHairline()
        HubNavigationRow(
            title = "System & Permissions",
            subtitle = "${capabilities.activeCount}/6 active · ${if (settings.autoLaunchOnDock) "Dock auto-launch on" else "Screen saver & triggers"}",
            icon = { UmbraIcons.SettingsGear(color = colors.secondary, size = 20.dp) },
            onClick = { onNavigate(SettingsRoute.SYSTEM) }
        )
    }

    SettingsGroup(header = "ABOUT") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenGithub)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UmbraEmblemMini(accent = colors.secondary)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    UmbraText(
                        text = "Umbra · v$appVersion",
                        style = typo.titleMedium,
                        color = colors.primary
                    )
                    UmbraSurface(
                        shape = RoundedCornerShape(6.dp),
                        color = colors.secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.45f))
                    ) {
                        UmbraText(
                            text = "STABLE RELEASE",
                            style = typo.labelMedium.copy(fontSize = 10.sp),
                            color = colors.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                UmbraText(
                    text = "MIT Open Source · Offline & Private · github.com/imanitrajput/Umbra",
                    style = typo.bodyMedium,
                    color = colors.muted
                )
            }
            UmbraIcons.ChevronRight(color = colors.muted, size = 18.dp)
        }
    }
}

@Composable
private fun ClockAppearanceSubPage(
    settings: UmbraSettings,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit
) {
    val digitalStyles = remember {
        listOf(
            RoomClockStyle.DIGITAL,
            RoomClockStyle.STACKED,
            RoomClockStyle.PLAYFUL,
            RoomClockStyle.DOT_MATRIX
        )
    }
    val retroStyles = remember {
        listOf(
            RoomClockStyle.FLIP_CLOCK,
            RoomClockStyle.NIXIE_TUBE,
            RoomClockStyle.CYBER_SLANT,
            RoomClockStyle.HORIZON_GRID,
            RoomClockStyle.CAMCORDER_OSD
        )
    }
    val analogAndSegmentStyles = remember {
        listOf(
            RoomClockStyle.ANALOG,
            RoomClockStyle.SWISS_ANALOG,
            RoomClockStyle.ORBIT_ANALOG,
            RoomClockStyle.SCALLOP_ANALOG,
            RoomClockStyle.SQUIRCLE_ANALOG,
            RoomClockStyle.CLASSIC_NUMERAL_ANALOG,
            RoomClockStyle.ECLIPSE_RING,
            RoomClockStyle.SEGMENTED
        )
    }

    SettingsGroup(header = "DIGITAL (${digitalStyles.size})") {
        ClockStyleTwoColumnGrid(
            styles = digitalStyles,
            selected = settings.roomClockStyle,
            onSelect = { style -> onUpdateSettings { it.copy(roomClockStyle = style) } }
        )
    }

    SettingsGroup(header = "RETRO & SCI-FI (${retroStyles.size})") {
        ClockStyleTwoColumnGrid(
            styles = retroStyles,
            selected = settings.roomClockStyle,
            onSelect = { style -> onUpdateSettings { it.copy(roomClockStyle = style) } }
        )
    }

    SettingsGroup(header = "ANALOG DIALS & RING (${analogAndSegmentStyles.size})") {
        ClockStyleTwoColumnGrid(
            styles = analogAndSegmentStyles,
            selected = settings.roomClockStyle,
            onSelect = { style -> onUpdateSettings { it.copy(roomClockStyle = style) } }
        )
    }

    SettingsGroup(header = "NIGHT ACCENT & NUMERALS") {
        LabeledSegmentedSection(
            label = "Night Accent Palette",
            options = listOf(
                NightAccentPalette.CRIMSON to "Crimson",
                NightAccentPalette.AMBER to "Amber",
                NightAccentPalette.MOONLIGHT to "Moonlight"
            ),
            selected = settings.nightPalette,
            onSelect = { palette -> onUpdateSettings { it.copy(nightPalette = palette) } }
        )
        GroupHairline()
        LabeledSegmentedSection(
            label = "Outline Numerals",
            options = listOf(
                OutlineClockMode.AUTO_AFTER_MIDNIGHT to "Midnight",
                OutlineClockMode.ALWAYS to "Always",
                OutlineClockMode.OFF to "Solid"
            ),
            selected = settings.outlineClockMode,
            onSelect = { mode -> onUpdateSettings { it.copy(outlineClockMode = mode) } }
        )
    }

    SettingsGroup(header = "FORMAT & STARTUP") {
        LabeledChipSection(
            label = "Default Start Page",
            options = StartPage.entries.map { it to it.label },
            selected = settings.defaultStartPage,
            onSelect = { page -> onUpdateSettings { it.copy(defaultStartPage = page) } }
        )
        GroupHairline()
        ToggleRow(
            title = "24-Hour Clock",
            subtitle = "Tabular numerals without jitter",
            checked = settings.use24HourFormat,
            onCheckedChange = { v -> onUpdateSettings { it.copy(use24HourFormat = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Show Seconds (1 FPS)",
            subtitle = "Disable for 1/60 FPS overnight savings",
            checked = settings.showSeconds,
            onCheckedChange = { v -> onUpdateSettings { it.copy(showSeconds = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Pause Seconds in Night Mode",
            subtitle = "Auto-drops to 1/60 FPS below 5 lux",
            checked = settings.autoHideSecondsInNightMode,
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideSecondsInNightMode = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Natural Alarm Countdown",
            subtitle = "e.g. Next alarm in an hour and a quarter",
            checked = settings.showAlarmCountdownText,
            onCheckedChange = { v -> onUpdateSettings { it.copy(showAlarmCountdownText = v) } }
        )
    }
}

@Composable
private fun ClockStyleTwoColumnGrid(
    styles: List<RoomClockStyle>,
    selected: RoomClockStyle,
    onSelect: (RoomClockStyle) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        styles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { style ->
                    val isSelected = style == selected
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) colors.secondary.copy(alpha = 0.14f) else SettingsSubCardSurface
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) colors.secondary else SettingsBorder,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(style) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClockStyleThumbnail(
                            style = style,
                            color = if (isSelected) colors.secondary else colors.primary
                        )
                        UmbraText(
                            text = style.label,
                            style = typo.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) colors.primary else colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ClockStyleThumbnail(
    style: RoomClockStyle,
    color: Color
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceAmoledBlack),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            RoomClockStyle.ANALOG,
            RoomClockStyle.SWISS_ANALOG,
            RoomClockStyle.ORBIT_ANALOG,
            RoomClockStyle.SCALLOP_ANALOG,
            RoomClockStyle.SQUIRCLE_ANALOG,
            RoomClockStyle.CLASSIC_NUMERAL_ANALOG,
            RoomClockStyle.ECLIPSE_RING -> {
                Canvas(modifier = Modifier.size(24.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.42f
                    if (style == RoomClockStyle.SQUIRCLE_ANALOG) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2f, r * 2f),
                            cornerRadius = CornerRadius(6f, 6f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    } else if (style == RoomClockStyle.SCALLOP_ANALOG) {
                        repeat(10) { i ->
                            val a = (i / 10f) * (2f * Math.PI.toFloat())
                            drawCircle(
                                color = color,
                                radius = 2.dp.toPx(),
                                center = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
                            )
                        }
                    } else {
                        drawCircle(
                            color = color,
                            radius = r,
                            center = c,
                            style = Stroke(
                                width = if (style == RoomClockStyle.ECLIPSE_RING) 2.5.dp.toPx() else 1.5.dp.toPx()
                            )
                        )
                    }
                    drawLine(color, c, Offset(c.x, c.y - r * 0.55f), 1.5.dp.toPx(), StrokeCap.Round)
                    drawLine(color, c, Offset(c.x + r * 0.48f, c.y - r * 0.12f), 1.5.dp.toPx(), StrokeCap.Round)
                }
            }

            else -> {
                val glyph = when (style) {
                    RoomClockStyle.DIGITAL -> "10"
                    RoomClockStyle.STACKED -> "10\n08"
                    RoomClockStyle.PLAYFUL -> "10!"
                    RoomClockStyle.DOT_MATRIX -> ":::"
                    RoomClockStyle.FLIP_CLOCK -> "[10]"
                    RoomClockStyle.NIXIE_TUBE -> "(10)"
                    RoomClockStyle.CYBER_SLANT -> "10/"
                    RoomClockStyle.HORIZON_GRID -> "10_"
                    RoomClockStyle.CAMCORDER_OSD -> "REC"
                    RoomClockStyle.SEGMENTED -> "88"
                }
                UmbraText(
                    text = glyph,
                    style = UmbraThemeTokens.typography.labelMedium.copy(
                        fontSize = if (style == RoomClockStyle.STACKED) 9.sp else 10.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = color,
                    maxLines = if (style == RoomClockStyle.STACKED) 2 else 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorldClockSubPage(
    settings: UmbraSettings,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    var citySearchQuery by remember { mutableStateOf("") }

    SettingsGroup(header = "SELECTED CITIES (${settings.worldClockCities.size}/3)") {
        if (settings.worldClockCities.isEmpty()) {
            UmbraText(
                text = "Tap any city below to add it to World Clock.",
                style = typo.bodyMedium,
                color = colors.muted
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                settings.worldClockCities.forEach { city ->
                    UmbraSurface(
                        shape = RoundedCornerShape(50),
                        color = colors.secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.secondary),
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        GroupHairline()
        ToggleRow(
            title = "Show Cities in Photo Frame",
            subtitle = "Adds selected cities to Photo Frame sidebar",
            checked = settings.worldClockEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(worldClockEnabled = v) } }
        )
    }

    SettingsGroup(header = "SEARCH GLOBAL TIMEZONES") {
        UmbraTextField(
            value = citySearchQuery,
            onValueChange = { citySearchQuery = it },
            label = "CITY OR IANA ZONE (e.g. Zurich, Pacific/Fiji)"
        )
        val results = remember(citySearchQuery) {
            WorldClockProvider.searchCitiesAndZones(citySearchQuery, limit = 18)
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
                    color = if (isSelected) colors.secondary.copy(alpha = 0.16f) else SettingsSubCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) colors.secondary else SettingsBorder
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
                            canAdd -> colors.muted
                            else -> colors.muted.copy(alpha = 0.4f)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoFrameSubPage(
    settings: UmbraSettings,
    immichStatus: ImmichConnectionStatus?,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit,
    onTestImmich: (String, String) -> Unit,
    onPickPhotos: () -> Unit,
    onPickFolder: () -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    var immichUrlDraft by remember(settings.immichServerUrl) { mutableStateOf(settings.immichServerUrl) }
    var immichKeyDraft by remember(settings.immichApiKey) { mutableStateOf(settings.immichApiKey) }

    SettingsGroup(header = "SOURCE & FRAMING") {
        LabeledSegmentedSection(
            label = "Photo Source",
            options = PhotoSourceMode.entries.map { it to it.label },
            selected = settings.photoSourceMode,
            onSelect = { mode -> onUpdateSettings { it.copy(photoSourceMode = mode) } }
        )
        GroupHairline()
        LabeledChipSection(
            label = "Expressive MD3 Mask",
            options = PhotoMaskStyle.entries.map { it to it.label },
            selected = settings.photoMaskStyle,
            onSelect = { mask -> onUpdateSettings { it.copy(photoMaskStyle = mask) } }
        )
        GroupHairline()
        LabeledSegmentedSection(
            label = "Slide Interval",
            options = listOf(10 to "10s", 18 to "18s", 30 to "30s", 60 to "60s"),
            selected = settings.photoFrameIntervalSeconds,
            onSelect = { seconds -> onUpdateSettings { it.copy(photoFrameIntervalSeconds = seconds) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Shuffle Photo Order",
            subtitle = "Randomizes playback order",
            checked = settings.shufflePhotos,
            onCheckedChange = { v -> onUpdateSettings { it.copy(shufflePhotos = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Hide Photo Frame in Night Mode",
            subtitle = "Hides photo frame below 5 lux",
            checked = settings.hidePhotoFrameInNightMode,
            onCheckedChange = { v -> onUpdateSettings { it.copy(hidePhotoFrameInNightMode = v) } }
        )
    }

    SettingsGroup(header = "MEDIA LIBRARY") {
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
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
                        color = if (immichStatus?.connected == true) colors.secondary else colors.muted,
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
                            color = if (allSelected) colors.secondary.copy(alpha = 0.14f) else SettingsSubCardSurface,
                            border = BorderStroke(1.dp, if (allSelected) colors.secondary else SettingsBorder),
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
                                color = if (isSelected) colors.secondary.copy(alpha = 0.14f) else SettingsSubCardSurface,
                                border = BorderStroke(1.dp, if (isSelected) colors.secondary else SettingsBorder),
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

@Composable
private fun OledPowerSubPage(
    settings: UmbraSettings,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography

    SettingsGroup(header = "OLED BURN-IN PROTECTION") {
        ToggleRow(
            title = "Elliptical Pixel Shifting",
            subtitle = "Shifts layout every 60s across ~16dp orbit",
            checked = settings.pixelShiftEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(pixelShiftEnabled = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Slow Opacity Breathing",
            subtitle = "10-second gentle cycle (70%–90%)",
            checked = settings.breathingOpacityEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(breathingOpacityEnabled = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Auto-Sleep in Darkness",
            subtitle = "Sleeps after idle; tap or wave to wake 15s",
            checked = settings.autoSleepInDarkness,
            onCheckedChange = { v -> onUpdateSettings { it.copy(autoSleepInDarkness = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Double-Tap to Sleep",
            subtitle = "Double-tap stand or use HUD Sleep for instant dark",
            checked = settings.doubleTapToSleepEnabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapToSleepEnabled = v) } }
        )
        GroupHairline()
        ToggleRow(
            title = "Always Show Corner Torch",
            subtitle = "When off, access Red Torch from the top HUD",
            checked = settings.showCornerTorchButton,
            onCheckedChange = { v -> onUpdateSettings { it.copy(showCornerTorchButton = v) } }
        )
    }

    SettingsGroup(header = "BRIGHTNESS & CHARGING") {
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
        GroupHairline()
        ToggleRow(
            title = "Charge Target Chime",
            subtitle = "Subtle chime once at target %",
            checked = settings.chargeAlertAt80Enabled,
            onCheckedChange = { v -> onUpdateSettings { it.copy(chargeAlertAt80Enabled = v) } }
        )
        if (settings.chargeAlertAt80Enabled) {
            GroupHairline()
            LabeledSegmentedSection(
                label = "Alert Threshold",
                options = listOf(80 to "80%", 85 to "85%", 90 to "90%"),
                selected = settings.chargeAlertThresholdPercent,
                onSelect = { pct -> onUpdateSettings { it.copy(chargeAlertThresholdPercent = pct) } }
            )
        }
    }
}

@Composable
private fun SystemPermissionsSubPage(
    settings: UmbraSettings,
    capabilities: PermissionCapabilities,
    onUpdateSettings: ((UmbraSettings) -> UmbraSettings) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestWriteSettings: () -> Unit,
    onRequestDndAccess: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenDreamSettings: () -> Unit,
    onSyncDockService: (Boolean) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography

    SettingsGroup(header = "DOCK & DISPLAY ACCESS") {
        ToggleRow(
            title = "Auto-Launch When Docked",
            subtitle = "Launches when charging in landscape",
            checked = settings.autoLaunchOnDock,
            onCheckedChange = { v ->
                onUpdateSettings { it.copy(autoLaunchOnDock = v) }
                onSyncDockService(v)
            }
        )
        GroupHairline()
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
        GroupHairline()
        PermissionRow(
            title = "Display Over Lock Screen",
            rationale = "Auto-launch above lock screen at night",
            granted = capabilities.canDrawOverlays,
            actionLabel = "GRANT",
            onAction = onRequestOverlayPermission
        )
        GroupHairline()
        PermissionRow(
            title = "Modify System Brightness",
            rationale = "Dim below system slider & restore on exit",
            granted = capabilities.canWriteSettings,
            actionLabel = "ALLOW",
            onAction = onRequestWriteSettings
        )
    }

    SettingsGroup(header = "WIDGET INTEGRATIONS") {
        PermissionRow(
            title = "Now Playing Media Bridge",
            rationale = "Spotify / YouTube Music metadata & controls",
            granted = capabilities.hasMediaAccess,
            actionLabel = "ENABLE",
            onAction = onRequestMediaAccess
        )
        GroupHairline()
        PermissionRow(
            title = "Calendar Agenda",
            rationale = "Next upcoming morning event",
            granted = capabilities.hasCalendarAccess,
            actionLabel = "ALLOW",
            onAction = onRequestCalendarPermission
        )
        GroupHairline()
        PermissionRow(
            title = "Local Weather (Hourly)",
            rationale = "Coarse location forecast cache",
            granted = capabilities.hasLocationAccess && settings.weatherEnabled,
            actionLabel = "ENABLE",
            onAction = onRequestLocationPermission
        )
    }

    SettingsGroup(header = "ANDROID SYSTEM") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDreamSettings)
                .padding(vertical = 4.dp),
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
                    text = "Choose Umbra in system Display → Screen saver",
                    style = typo.bodyMedium,
                    color = colors.muted
                )
            }
            ActionChip(label = "OPEN", onClick = onOpenDreamSettings)
        }
    }
}

@Composable
private fun SettingsGroup(
    header: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        UmbraText(
            text = header,
            style = typo.labelMedium,
            color = colors.secondary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SettingsCardSurface)
                .border(1.dp, SettingsBorder, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun GroupHairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(SettingsDivider)
    )
}

@Composable
private fun HubNavigationRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SettingsBadgeSurface),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            UmbraText(
                text = title,
                style = typo.titleMedium,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            UmbraText(
                text = subtitle,
                style = typo.bodyMedium,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        UmbraIcons.ChevronRight(color = colors.muted, size = 18.dp)
    }
}

@Composable
private fun UmbraEmblemMini(accent: Color) {
    Canvas(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceAmoledBlack)
    ) {
        val sw = 1.6.dp.toPx()
        drawRoundRect(
            color = accent.copy(alpha = 0.65f),
            topLeft = Offset(sw / 2f, sw / 2f),
            size = Size(size.width - sw, size.height - sw),
            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
            style = Stroke(width = sw)
        )
        drawArc(
            color = accent,
            startAngle = 35f,
            sweepAngle = 225f,
            useCenter = false,
            topLeft = Offset(size.width * 0.22f, size.height * 0.22f),
            size = Size(size.width * 0.56f, size.height * 0.56f),
            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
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

@Composable
private fun <T> LabeledSegmentedSection(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        UmbraText(text = label, style = typo.titleMedium, color = colors.primary)
        SegmentedPillRow(options = options, selected = selected, onSelect = onSelect)
    }
}

@Composable
private fun <T> SegmentedPillRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceAmoledBlack)
            .border(1.dp, SettingsBorder, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEach { (value, text) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        if (isSelected) colors.secondary.copy(alpha = 0.20f) else Color.Transparent
                    )
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) colors.secondary.copy(alpha = 0.65f) else Color.Transparent,
                        shape = RoundedCornerShape(9.dp)
                    )
                    .clickable { onSelect(value) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                UmbraText(
                    text = text,
                    style = typo.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (isSelected) colors.primary else colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> LabeledChipSection(
    label: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        UmbraText(text = label, style = typo.titleMedium, color = colors.primary)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (value, text) ->
                val isSelected = value == selected
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) colors.secondary.copy(alpha = 0.16f) else SettingsSubCardSurface,
                    border = BorderStroke(1.dp, if (isSelected) colors.secondary else SettingsBorder),
                    modifier = Modifier.clickable { onSelect(value) }
                ) {
                    UmbraText(
                        text = text,
                        style = typo.labelMedium,
                        color = if (isSelected) colors.primary else colors.muted,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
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
        color = if (highlighted) colors.secondary.copy(alpha = 0.14f) else SettingsSubCardSurface,
        border = BorderStroke(1.dp, if (highlighted) colors.secondary else SettingsBorder),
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
