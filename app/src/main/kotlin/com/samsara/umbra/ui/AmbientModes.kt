package com.samsara.umbra.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samsara.umbra.data.PhotoMaskStyle
import com.samsara.umbra.data.PhotoSourceMode
import com.samsara.umbra.engine.PhotoFrameItem
import com.samsara.umbra.engine.PhotoFrameRepository
import com.samsara.umbra.engine.TimerPreset
import com.samsara.umbra.engine.WorldClockProvider
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraThemeTokens
import kotlinx.coroutines.delay

@Composable
fun DualWidgetDashboardMode(
    uiState: UmbraUiState,
    hasCalendarPermission: Boolean,
    hasLocationPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    onEnableWeather: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleClockStyle: () -> Unit,
    onSelectTimerPreset: (TimerPreset) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val leftPager = rememberPagerState(pageCount = { 3 })
    val rightPager = rememberPagerState(pageCount = { 5 })
    var showLeftDots by remember { mutableStateOf(false) }
    var showRightDots by remember { mutableStateOf(false) }

    LaunchedEffect(leftPager.currentPage, leftPager.isScrollInProgress) {
        if (leftPager.isScrollInProgress) {
            showLeftDots = true
        } else {
            showLeftDots = true
            delay(2_000L)
            showLeftDots = false
        }
    }

    LaunchedEffect(rightPager.currentPage, rightPager.isScrollInProgress) {
        if (rightPager.isScrollInProgress) {
            showRightDots = true
        } else {
            showRightDots = true
            delay(2_000L)
            showRightDots = false
        }
    }

    LaunchedEffect(uiState.nowPlaying.isPlaying) {
        if (uiState.nowPlaying.isPlaying && rightPager.currentPage != 1) {
            rightPager.animateScrollToPage(1)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 32.dp)
    ) {
        val isLandscapeSplit = maxWidth >= 560.dp

        val leftSlotContent: @Composable (Modifier) -> Unit = { slotModifier ->
            Box(modifier = slotModifier) {
                VerticalPager(
                    state = leftPager,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(onClick = onCycleClockStyle),
                            contentAlignment = Alignment.Center
                        ) {
                            StyledClockFace(
                                style = uiState.settings.roomClockStyle,
                                clock = uiState.clock,
                                showSeconds = uiState.effectiveShowSeconds,
                                isOutlineMode = uiState.isOutlineDigits,
                                compact = true
                            )
                        }

                        1 -> AnalogClockWidget(
                            clock = uiState.clock,
                            showSeconds = uiState.effectiveShowSeconds,
                            isOutlineMode = uiState.isOutlineDigits,
                            dialSize = 216.dp,
                            modifier = Modifier.fillMaxSize()
                        )

                        else -> PomodoroTimerWidget(
                            timer = uiState.timer,
                            onSelectPreset = onSelectTimerPreset,
                            onToggleStartPause = onToggleTimer,
                            onReset = onResetTimer
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showLeftDots || uiState.isHudVisible,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        VerticalSlotDots(
                            pageCount = 3,
                            currentPage = leftPager.currentPage
                        )
                    }
                }
            }
        }

        val rightSlotContent: @Composable (Modifier) -> Unit = { slotModifier ->
            Box(modifier = slotModifier) {
                VerticalPager(
                    state = rightPager,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (page) {
                        0 -> AlarmAndDateWidget(
                            clock = uiState.clock,
                            nextAlarm = uiState.nextAlarm,
                            showAlarmCountdownText = uiState.settings.showAlarmCountdownText
                        )

                        1 -> NowPlayingSlotWidget(
                            media = uiState.nowPlaying,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                            onOpenNotificationAccess = onOpenNotificationAccess
                        )

                        2 -> BatteryTelemetryWidget(battery = uiState.battery)

                        3 -> CalendarAgendaWidget(
                            nextEvent = uiState.nextEvent,
                            hasCalendarPermission = hasCalendarPermission,
                            onRequestCalendarPermission = onRequestCalendarPermission
                        )

                        else -> WeatherWidget(
                            weather = uiState.weather,
                            weatherEnabled = uiState.settings.weatherEnabled,
                            hasLocationPermission = hasLocationPermission,
                            onEnableWeather = onEnableWeather
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 2.dp)
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showRightDots || uiState.isHudVisible,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        VerticalSlotDots(
                            pageCount = 5,
                            currentPage = rightPager.currentPage
                        )
                    }
                }
            }
        }

        if (isLandscapeSplit) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leftSlotContent(Modifier.weight(0.60f).fillMaxHeight())
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.58f)
                        .background(colors.outline.copy(alpha = 0.35f))
                )
                rightSlotContent(Modifier.weight(0.40f).fillMaxHeight().padding(start = 10.dp))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                leftSlotContent(Modifier.weight(0.54f).fillMaxWidth())
                UmbraDivider(
                    color = colors.outline.copy(alpha = 0.35f),
                    modifier = Modifier.fillMaxWidth(0.58f)
                )
                rightSlotContent(Modifier.weight(0.46f).fillMaxWidth().padding(top = 8.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OversizedRoomClockMode(
    uiState: UmbraUiState,
    isActivePage: Boolean,
    hasShownStyleCue: Boolean,
    onMarkStyleCueShown: () -> Unit,
    onCycleStyle: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    var showStyleCue by remember { mutableStateOf(false) }

    LaunchedEffect(isActivePage) {
        if (isActivePage && !hasShownStyleCue) {
            onMarkStyleCueShown()
            showStyleCue = true
            delay(2_600L)
            showStyleCue = false
        } else if (!isActivePage) {
            showStyleCue = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = onCycleStyle,
                onLongClick = onOpenSettings
            )
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 34.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                StyledClockFace(
                    style = uiState.settings.roomClockStyle,
                    clock = uiState.clock,
                    showSeconds = uiState.effectiveShowSeconds,
                    isOutlineMode = uiState.isOutlineDigits,
                    compact = false
                )
            }

            if (uiState.settings.showAlarmCountdownText && uiState.nextAlarm != null) {
                UmbraText(
                    text = uiState.nextAlarm.naturalCountdownText,
                    style = typo.bodyMedium,
                    color = colors.secondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UmbraText(
                    text = uiState.clock.dateText,
                    style = typo.labelMedium,
                    color = colors.muted
                )
                uiState.nextAlarm?.let { alarm ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UmbraIcons.Alarm(color = colors.muted, size = 14.dp)
                        Spacer(Modifier.width(5.dp))
                        UmbraText(
                            text = alarm.formattedTime,
                            style = typo.labelMedium,
                            color = colors.muted
                        )
                    }
                }
                UmbraText(
                    text = if (uiState.battery.isHighTemperature) {
                        "${uiState.battery.levelPercent}% · ${"%.1f".format(uiState.battery.temperatureC)}°C!"
                    } else {
                        "${uiState.battery.levelPercent}%"
                    },
                    style = typo.labelMedium,
                    color = if (uiState.battery.isHighTemperature) colors.primary else colors.muted
                )
            }
        }

        AnimatedVisibility(
            visible = showStyleCue,
            enter = fadeIn(animationSpec = tween(250)),
            exit = fadeOut(animationSpec = tween(500)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            UmbraSurface(
                shape = RoundedCornerShape(50),
                color = SurfaceAmoledBlack,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f))
            ) {
                UmbraText(
                    text = "TAP TO CYCLE STYLES · HOLD FOR SETTINGS · ${uiState.settings.roomClockStyle.label.uppercase()}",
                    style = typo.labelMedium,
                    color = colors.secondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
fun WorldClockAmbientMode(
    uiState: UmbraUiState,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val readings = WorldClockProvider.readingsFor(
        cities = uiState.settings.worldClockCities,
        epochMillis = uiState.clock.epochMillis,
        use24Hour = uiState.settings.use24HourFormat
    )

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(start = 40.dp, end = 40.dp, top = 26.dp, bottom = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        // Left: Calm Local Time & Date anchor
        Column(
            modifier = Modifier.weight(0.38f),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            UmbraText(
                text = "LOCAL",
                style = typo.labelMedium,
                color = colors.muted
            )
            Spacer(Modifier.height(4.dp))
            UmbraClockDigitsText(
                text = "${uiState.clock.hourText}:${uiState.clock.minuteText}",
                style = typo.displayMedium.copy(fontSize = 68.sp, lineHeight = 72.sp),
                color = colors.primary,
                isOutlineMode = uiState.isOutlineDigits,
                strokeWidth = 2.dp
            )
            if (uiState.clock.amPmText.isNotEmpty()) {
                UmbraText(
                    text = uiState.clock.amPmText,
                    style = typo.labelMedium,
                    color = colors.muted
                )
            }
            Spacer(Modifier.height(10.dp))
            UmbraText(
                text = uiState.clock.dateText,
                style = typo.titleMedium,
                color = colors.secondary
            )
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight(0.55f)
                .background(colors.outline.copy(alpha = 0.30f))
        )

        // Right: Clean vertical stack of up to 3 places (no stretched cards, no UTC, no alarm clutter)
        Box(
            modifier = Modifier
                .weight(0.62f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            if (readings.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UmbraText(
                        text = "No cities selected",
                        style = typo.headlineMedium,
                        color = colors.muted
                    )
                    PhotoActionButton(label = "CHOOSE UP TO 3 CITIES", onClick = onOpenSettings)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSettings),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    readings.forEachIndexed { idx, reading ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                                UmbraText(
                                    text = reading.city.cityName.uppercase(),
                                    style = typo.headlineMedium,
                                    color = colors.secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (reading.dayDeltaLabel != "TODAY") {
                                    UmbraText(
                                        text = reading.dayDeltaLabel,
                                        style = typo.labelMedium,
                                        color = colors.muted
                                    )
                                }
                            }
                            UmbraText(
                                text = reading.formattedTime,
                                style = typo.displaySmall,
                                color = colors.primary,
                                maxLines = 1
                            )
                        }
                        if (idx < readings.lastIndex) {
                            UmbraDivider(color = colors.outline.copy(alpha = 0.22f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoFrameAmbientMode(
    uiState: UmbraUiState,
    photoRepository: PhotoFrameRepository,
    onPickPhotos: () -> Unit,
    onPickFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleHud: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val settings = uiState.settings

    var playlist by remember { mutableStateOf<List<PhotoFrameItem>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var currentBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var prefetchedPair by remember { mutableStateOf<Pair<Int, ImageBitmap>?>(null) }

    LaunchedEffect(
        settings.photoSourceMode,
        settings.photoUriStrings,
        settings.photoFolderUri,
        settings.immichServerUrl,
        settings.immichApiKey,
        settings.immichAlbumId,
        settings.shufflePhotos
    ) {
        currentIndex = 0
        prefetchedPair = null
        playlist = photoRepository.resolvePlaylist(settings)
    }

    // Load current photo (or consume prefetched bitmap), prefetch next, and auto-advance per user interval
    LaunchedEffect(playlist, currentIndex, settings.photoFrameIntervalSeconds) {
        if (playlist.isEmpty()) {
            currentBitmap = null
            prefetchedPair = null
            return@LaunchedEffect
        }
        val idx = currentIndex % playlist.size
        val cached = prefetchedPair
        val loaded = if (cached != null && cached.first == idx) {
            cached.second
        } else {
            photoRepository.loadPhotoBitmap(playlist[idx])
        }
        if (loaded != null) {
            currentBitmap = loaded
        }

        if (playlist.size > 1) {
            val nextIdx = (idx + 1) % playlist.size
            val nextBmp = photoRepository.loadPhotoBitmap(playlist[nextIdx])
            prefetchedPair = if (nextBmp != null) nextIdx to nextBmp else null
        }

        delay(settings.photoFrameIntervalSeconds.coerceIn(10, 60) * 1_000L)
        if (playlist.isNotEmpty()) {
            currentIndex = (currentIndex + 1) % playlist.size
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceAmoledBlack)
            .pointerInput(playlist) {
                detectTapGestures(
                    onTap = { onToggleHud() },
                    onDoubleTap = {
                        if (playlist.size > 1) {
                            currentIndex = (currentIndex + 1) % playlist.size
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val bitmap = currentBitmap
        if (playlist.isEmpty() || bitmap == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UmbraText(
                    text = "AMBIENT PHOTO FRAME · ${settings.photoSourceMode.label.uppercase()}",
                    style = typo.labelMedium,
                    color = colors.muted
                )
                UmbraText(
                    text = when (settings.photoSourceMode) {
                        PhotoSourceMode.LOCAL_PHOTOS -> "Pick local photos for Google TV-style expressive framing"
                        PhotoSourceMode.LOCAL_FOLDER -> "Select a local folder to shuffle photos automatically"
                        PhotoSourceMode.IMMICH -> if (settings.immichServerUrl.isBlank()) {
                            "Configure your local Immich server in Settings"
                        } else {
                            "Loading photos from Immich…"
                        }
                    },
                    style = typo.titleMedium,
                    color = colors.secondary
                )
                if (uiState.settings.showAlarmCountdownText && uiState.nextAlarm != null) {
                    UmbraText(
                        text = uiState.nextAlarm.naturalCountdownText,
                        style = typo.bodyMedium,
                        color = colors.muted
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (settings.photoSourceMode) {
                        PhotoSourceMode.LOCAL_PHOTOS -> PhotoActionButton("CHOOSE PHOTOS", onPickPhotos)
                        PhotoSourceMode.LOCAL_FOLDER -> PhotoActionButton("CHOOSE FOLDER", onPickFolder)
                        PhotoSourceMode.IMMICH -> PhotoActionButton("IMMICH SETTINGS", onOpenSettings)
                    }
                    PhotoActionButton("SOURCE & MASKS", onOpenSettings)
                }
            }
        } else {
            // Pause 60Hz Ken Burns animation in Night Mode to keep overnight GPU wakeups minimal
            val scale = if (uiState.isNightMode) {
                1.0f
            } else {
                val transition = rememberInfiniteTransition(label = "kenBurns")
                val animated by transition.animateFloat(
                    initialValue = 1.0f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 16_000, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "kbScale"
                )
                animated
            }

            val photoAlpha = if (uiState.isNightMode) 0.16f else 0.88f
            val nightFilter = if (uiState.isNightMode) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else {
                null
            }

            if (settings.photoMaskStyle == PhotoMaskStyle.FULL_BLEED) {
                Crossfade(targetState = bitmap, animationSpec = tween(900), label = "fullPhoto") { bmp ->
                    Image(
                        bitmap = bmp,
                        contentDescription = "Ambient photo frame",
                        contentScale = ContentScale.Crop,
                        colorFilter = nightFilter,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .alpha(photoAlpha)
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(24.dp)
                        .background(SurfaceAmoledBlack.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    UmbraText(
                        text = "${uiState.clock.hourText}:${uiState.clock.minuteText}  ·  ${uiState.clock.dateText}",
                        style = typo.headlineMedium,
                        color = colors.primary
                    )
                    if (uiState.settings.showAlarmCountdownText && uiState.nextAlarm != null) {
                        UmbraText(
                            text = uiState.nextAlarm.naturalCountdownText,
                            style = typo.labelMedium,
                            color = colors.secondary
                        )
                    }
                }
            } else {
                val expressiveShape = ExpressivePhotoShapes.resolveShape(
                    style = settings.photoMaskStyle,
                    photoIndex = currentIndex
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(0.42f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.Start
                    ) {
                        UmbraClockDigitsText(
                            text = "${uiState.clock.hourText}:${uiState.clock.minuteText}",
                            style = typo.displayMedium,
                            color = colors.primary,
                            isOutlineMode = uiState.isOutlineDigits,
                            strokeWidth = 2.2.dp
                        )
                        Spacer(Modifier.height(6.dp))
                        UmbraText(
                            text = uiState.clock.dateText,
                            style = typo.titleMedium,
                            color = colors.secondary
                        )
                        uiState.nextAlarm?.let { alarm ->
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UmbraIcons.Alarm(color = colors.muted, size = 16.dp)
                                Spacer(Modifier.width(6.dp))
                                UmbraText(
                                    text = if (uiState.settings.showAlarmCountdownText) {
                                        alarm.naturalCountdownText
                                    } else {
                                        "${alarm.dayLabel} · ${alarm.formattedTime}"
                                    },
                                    style = typo.labelMedium,
                                    color = colors.muted
                                )
                            }
                        }
                        if (uiState.settings.worldClockEnabled && uiState.worldClockReadings.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            uiState.worldClockReadings.forEach { reading ->
                                UmbraText(
                                    text = "${reading.city.cityName.uppercase()}  ${reading.formattedTime}",
                                    style = typo.labelMedium,
                                    color = colors.muted
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        val sourceLabel = when (settings.photoSourceMode) {
                            PhotoSourceMode.LOCAL_PHOTOS -> "PHOTOS · ${currentIndex + 1}/${playlist.size}"
                            PhotoSourceMode.LOCAL_FOLDER -> "FOLDER · ${currentIndex + 1}/${playlist.size}"
                            PhotoSourceMode.IMMICH -> (settings.immichAlbumName ?: "IMMICH") +
                                " · ${currentIndex + 1}/${playlist.size}"
                        }
                        UmbraText(
                            text = "$sourceLabel · 2× TAP SKIP".uppercase(),
                            style = typo.labelMedium,
                            color = colors.muted.copy(alpha = 0.75f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.92f)
                                .aspectRatio(1.12f, matchHeightConstraintsFirst = true)
                                .clip(expressiveShape)
                                .border(1.5.dp, colors.outline.copy(alpha = 0.45f), expressiveShape)
                        ) {
                            Crossfade(
                                targetState = bitmap,
                                animationSpec = tween(900),
                                label = "maskedPhoto"
                            ) { bmp ->
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Expressive masked photo",
                                    contentScale = ContentScale.Crop,
                                    colorFilter = nightFilter,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .alpha(photoAlpha)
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
private fun PhotoActionButton(label: String, onClick: () -> Unit) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    UmbraSurface(
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, colors.primary),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        UmbraText(
            text = label,
            style = typo.labelMedium,
            color = colors.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun RedTorchOverlay(
    intensity: Float,
    onIntensityChange: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val lampColor = colors.primary.copy(alpha = intensity.coerceIn(0.15f, 1f))
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceAmoledBlack)
            .background(lampColor)
            .padding(28.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.55f)
                .background(SurfaceAmoledBlack.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            UmbraText(
                text = "NIGHT-VISION RED TORCH",
                style = typo.labelMedium,
                color = colors.primary
            )
            UmbraSlider(
                value = intensity,
                onValueChange = onIntensityChange,
                valueRange = 0.15f..1.0f
            )
            UmbraSurface(
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.primary),
                modifier = Modifier.clickable(onClick = onClose)
            ) {
                UmbraText(
                    text = "TURN OFF TORCH",
                    style = typo.labelMedium,
                    color = colors.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
