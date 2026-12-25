package com.samsara.umbra.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samsara.umbra.data.RoomClockStyle
import com.samsara.umbra.engine.burnInProtection
import com.samsara.umbra.ui.theme.DisplayThemeMode
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraTheme
import com.samsara.umbra.ui.theme.UmbraThemeTokens

@Composable
fun UmbraStandScreen(
    controller: UmbraStandController,
    capabilities: PermissionCapabilities,
    appVersion: String = "1.1.0",
    isDreamMode: Boolean = false,
    onOpenExternalSettings: (() -> Unit)? = null,
    onRequestOverlayPermission: () -> Unit = {},
    onRequestWriteSettings: () -> Unit = {},
    onRequestDndAccess: () -> Unit = {},
    onRequestMediaAccess: () -> Unit = {},
    onRequestCalendarPermission: () -> Unit = {},
    onRequestLocationPermission: () -> Unit = {},
    onPickPhotos: () -> Unit = {},
    onPickFolder: () -> Unit = {},
    onOpenDreamSettings: () -> Unit = {},
    onOpenGithub: () -> Unit = {},
    onSyncDockService: (Boolean) -> Unit = {},
    onExitStand: () -> Unit = {}
) {
    val uiState by controller.uiState.collectAsStateWithLifecycle()
    val immichStatus by controller.immichStatus.collectAsStateWithLifecycle()
    var showSettings by remember { mutableStateOf(false) }
    var hasShownStyleCue by remember { mutableStateOf(false) }
    var showPageDots by remember { mutableStateOf(true) }

    val showPhotoFramePage = !(uiState.settings.hidePhotoFrameInNightMode && uiState.isNightMode)
    val pageCount = if (showPhotoFramePage) 4 else 3
    val initialPage = uiState.settings.defaultStartPage.pageIndex.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { pageCount })

    LaunchedEffect(pagerState.currentPage, pageCount) {
        if (pagerState.currentPage >= pageCount) {
            pagerState.scrollToPage(pageCount - 1)
        }
        showPageDots = true
        kotlinx.coroutines.delay(2_200L)
        showPageDots = false
    }

    val openSettings = {
        if (onOpenExternalSettings != null) {
            onOpenExternalSettings()
        } else {
            showSettings = true
        }
    }

    val cycleClockStyle = {
        controller.updateSettings { current ->
            val entries = RoomClockStyle.entries
            val nextIdx = (entries.indexOf(current.roomClockStyle) + 1) % entries.size
            current.copy(roomClockStyle = entries[nextIdx])
        }
    }

    UmbraTheme(
        isNightMode = uiState.isNightMode,
        nightPalette = uiState.settings.nightPalette
    ) {
        val colors = LocalUmbraColors.current
        val typo = UmbraThemeTokens.typography

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SurfaceAmoledBlack)
                .pointerInput(uiState.settings.doubleTapToSleepEnabled) {
                    detectTapGestures(
                        onTap = { controller.toggleHud() },
                        onDoubleTap = if (uiState.settings.doubleTapToSleepEnabled) {
                            { controller.enterManualSleep() }
                        } else {
                            null
                        }
                    )
                }
        ) {
            if (uiState.isAutoSleeping) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SurfaceAmoledBlack)
                        .clickable { controller.onUserInteraction() }
                )
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .burnInProtection(
                            pixelShiftEnabled = uiState.settings.pixelShiftEnabled,
                            breathingEnabled = uiState.settings.breathingOpacityEnabled
                        )
                ) { page ->
                    when (page) {
                        0 -> DualWidgetDashboardMode(
                            uiState = uiState,
                            hasCalendarPermission = capabilities.hasCalendarAccess,
                            hasLocationPermission = capabilities.hasLocationAccess,
                            onRequestCalendarPermission = onRequestCalendarPermission,
                            onEnableWeather = onRequestLocationPermission,
                            onOpenNotificationAccess = onRequestMediaAccess,
                            onTogglePlayPause = controller.mediaBridge::togglePlayPause,
                            onSkipPrevious = controller.mediaBridge::skipPrevious,
                            onSkipNext = controller.mediaBridge::skipNext,
                            onCycleClockStyle = cycleClockStyle,
                            onSelectTimerPreset = controller::selectTimerPreset,
                            onToggleTimer = controller::toggleTimer,
                            onResetTimer = controller::resetTimer
                        )

                        1 -> OversizedRoomClockMode(
                            uiState = uiState,
                            isActivePage = pagerState.currentPage == 1,
                            hasShownStyleCue = hasShownStyleCue,
                            onMarkStyleCueShown = { hasShownStyleCue = true },
                            onCycleStyle = cycleClockStyle,
                            onOpenSettings = openSettings
                        )

                        2 -> WorldClockAmbientMode(
                            uiState = uiState,
                            onOpenSettings = openSettings
                        )

                        else -> PhotoFrameAmbientMode(
                            uiState = uiState,
                            photoRepository = controller.photoRepository,
                            onPickPhotos = onPickPhotos,
                            onPickFolder = onPickFolder,
                            onOpenSettings = openSettings,
                            onToggleHud = controller::toggleHud
                        )
                    }
                }

                AnimatedVisibility(
                    visible = (showPageDots || uiState.isHudVisible) && !uiState.isTorchActive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(pageCount) { idx ->
                            val active = idx == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .size(if (active) 7.dp else 5.dp)
                                    .background(
                                        color = if (active) colors.primary else colors.muted.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }

                if (uiState.settings.showCornerTorchButton) {
                    UmbraSurface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(18.dp)
                            .size(40.dp)
                            .clickable { controller.toggleTorch() }
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            UmbraIcons.Torch(color = colors.muted, size = 18.dp)
                        }
                    }
                }

                AnimatedVisibility(
                    visible = uiState.isHudVisible && !uiState.isTorchActive,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modeNames = listOf("DASHBOARD", "ROOM CLOCK", "WORLD CLOCK", "PHOTO FRAME")
                        UmbraText(
                            text = "${modeNames[pagerState.currentPage]} · ${uiState.settings.roomClockStyle.label.uppercase()}",
                            style = typo.labelMedium,
                            color = colors.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            UmbraSurface(
                                shape = RoundedCornerShape(50),
                                color = SurfaceAmoledBlack,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.clickable {
                                    controller.updateSettings { current ->
                                        val nextMode = when (current.displayThemeMode) {
                                            DisplayThemeMode.AUTO -> DisplayThemeMode.NIGHT
                                            DisplayThemeMode.NIGHT -> DisplayThemeMode.DAY
                                            DisplayThemeMode.DAY -> DisplayThemeMode.AUTO
                                        }
                                        current.copy(displayThemeMode = nextMode)
                                    }
                                    controller.onUserInteraction()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (uiState.isNightMode) {
                                        UmbraIcons.Moon(color = colors.primary, size = 15.dp)
                                    } else {
                                        UmbraIcons.Sun(color = colors.primary, size = 15.dp)
                                    }
                                    Spacer(Modifier.width(5.dp))
                                    UmbraText(
                                        text = uiState.settings.displayThemeMode.name,
                                        style = typo.labelMedium,
                                        color = colors.primary
                                    )
                                }
                            }

                            if (!uiState.settings.showCornerTorchButton) {
                                UmbraSurface(
                                    shape = CircleShape,
                                    color = SurfaceAmoledBlack,
                                    border = BorderStroke(1.dp, colors.outline),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clickable {
                                            controller.toggleTorch()
                                        }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        UmbraIcons.Torch(color = colors.primary, size = 17.dp)
                                    }
                                }
                            }

                            UmbraSurface(
                                shape = CircleShape,
                                color = SurfaceAmoledBlack,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable {
                                        controller.onUserInteraction()
                                        openSettings()
                                    }
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    UmbraIcons.SettingsGear(color = colors.primary, size = 17.dp)
                                }
                            }

                            UmbraSurface(
                                shape = RoundedCornerShape(50),
                                color = SurfaceAmoledBlack,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.clickable { controller.enterManualSleep() }
                            ) {
                                UmbraText(
                                    text = "SLEEP",
                                    style = typo.labelMedium,
                                    color = colors.secondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }

                            UmbraSurface(
                                shape = RoundedCornerShape(50),
                                color = SurfaceAmoledBlack,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.clickable(onClick = onExitStand)
                            ) {
                                UmbraText(
                                    text = "EXIT",
                                    style = typo.labelMedium,
                                    color = colors.muted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
                // Dedicated bottom-edge swipe-up zone for effortless exit (even in DreamService)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.75f)
                        .height(34.dp)
                        .pointerInput(onExitStand) {
                            var totalDragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { totalDragY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    totalDragY += dragAmount
                                    if (totalDragY < -42f) {
                                        onExitStand()
                                    }
                                }
                            )
                        }
                )
            }

            if (uiState.isTorchActive) {
                RedTorchOverlay(
                    intensity = uiState.torchIntensity,
                    onIntensityChange = controller::setTorchIntensity,
                    onClose = controller::toggleTorch
                )
            }

            if (showSettings && !isDreamMode) {
                UmbraTheme(
                    isNightMode = false,
                    nightPalette = uiState.settings.nightPalette
                ) {
                    UmbraSettingsSheet(
                        settings = uiState.settings,
                        ambientLux = uiState.sensor.ambientLux,
                        appVersion = appVersion,
                        capabilities = capabilities,
                        immichStatus = immichStatus,
                        onDismiss = { showSettings = false },
                        onUpdateSettings = controller::updateSettings,
                        onTestImmich = controller::testImmichServer,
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
        }
    }
}
