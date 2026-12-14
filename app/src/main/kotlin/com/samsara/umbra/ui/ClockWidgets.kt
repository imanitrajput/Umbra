package com.samsara.umbra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.samsara.umbra.engine.BatteryTelemetry
import com.samsara.umbra.engine.CalendarEventInfo
import com.samsara.umbra.engine.ClockSnapshot
import com.samsara.umbra.engine.DeskTimerState
import com.samsara.umbra.engine.NextAlarmInfo
import com.samsara.umbra.engine.TimerPreset
import com.samsara.umbra.engine.WeatherSnapshot
import com.samsara.umbra.engine.WorldClockReading
import com.samsara.umbra.system.NowPlayingState
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.UmbraThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun UmbraClockDigitsText(
    text: String,
    style: TextStyle,
    color: Color,
    isOutlineMode: Boolean,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp
) {
    val strokePx = with(LocalDensity.current) { strokeWidth.toPx() }
    val resolvedStyle = if (isOutlineMode) {
        style.copy(
            color = color,
            drawStyle = Stroke(width = strokePx)
        )
    } else {
        style.copy(color = color)
    }

    BasicText(
        text = text,
        style = resolvedStyle,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
    )
}

@Composable
fun DigitalClockWidget(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            UmbraClockDigitsText(
                text = "${clock.hourText}:${clock.minuteText}",
                style = typo.displayMedium,
                color = colors.primary,
                isOutlineMode = isOutlineMode
            )
            if (showSeconds) {
                Spacer(Modifier.width(8.dp))
                UmbraClockDigitsText(
                    text = clock.secondText,
                    style = typo.headlineMedium,
                    color = colors.secondary,
                    isOutlineMode = isOutlineMode,
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }
        }
        if (clock.amPmText.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            UmbraText(
                text = clock.amPmText,
                style = typo.labelMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
fun AnalogClockWidget(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    dialSize: Dp = 188.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(dialSize)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val rimStroke = if (isOutlineMode) 2.dp.toPx() else 3.dp.toPx()

            drawCircle(
                color = colors.glow,
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = rimStroke * 2.2f)
            )
            drawCircle(
                color = colors.outline,
                radius = radius * 0.92f,
                center = center,
                style = Stroke(width = rimStroke)
            )

            for (i in 0 until 12) {
                val angle = (i * 30.0 - 90.0) * PI / 180.0
                val innerR = if (i % 3 == 0) radius * 0.76f else radius * 0.83f
                val outerR = radius * 0.88f
                drawLine(
                    color = if (i % 3 == 0) colors.primary else colors.muted,
                    start = Offset(
                        center.x + (innerR * cos(angle)).toFloat(),
                        center.y + (innerR * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angle)).toFloat(),
                        center.y + (outerR * sin(angle)).toFloat()
                    ),
                    strokeWidth = if (i % 3 == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val hourAngleDeg = ((clock.hour24 % 12) + clock.minute / 60f) * 30f - 90f
            val hourRad = hourAngleDeg * PI / 180.0
            drawLine(
                color = colors.secondary,
                start = center,
                end = Offset(
                    center.x + (radius * 0.48f * cos(hourRad)).toFloat(),
                    center.y + (radius * 0.48f * sin(hourRad)).toFloat()
                ),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round
            )

            val minAngleDeg = (clock.minute + if (showSeconds) clock.second / 60f else 0f) * 6f - 90f
            val minRad = minAngleDeg * PI / 180.0
            drawLine(
                color = colors.primary,
                start = center,
                end = Offset(
                    center.x + (radius * 0.72f * cos(minRad)).toFloat(),
                    center.y + (radius * 0.72f * sin(minRad)).toFloat()
                ),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            if (showSeconds) {
                val secAngleDeg = clock.second * 6f - 90f
                val secRad = secAngleDeg * PI / 180.0
                drawLine(
                    color = colors.primary.copy(alpha = 0.75f),
                    start = center,
                    end = Offset(
                        center.x + (radius * 0.80f * cos(secRad)).toFloat(),
                        center.y + (radius * 0.80f * sin(secRad)).toFloat()
                    ),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = colors.primary,
                radius = 4.5.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
fun PomodoroTimerWidget(
    timer: DeskTimerState,
    onSelectPreset: (TimerPreset) -> Unit,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(136.dp)
                .clickable(onClick = onToggleStartPause),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 5.dp.toPx()
                val pad = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(
                    color = colors.outline.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawArc(
                    color = colors.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * timer.progress,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                UmbraText(
                    text = timer.preset.label,
                    style = typo.labelMedium,
                    color = colors.muted
                )
                UmbraText(
                    text = timer.formattedRemaining,
                    style = typo.headlineMedium,
                    color = colors.primary
                )
                UmbraText(
                    text = when {
                        timer.isFinished -> "DONE"
                        timer.isRunning -> "TAP PAUSE"
                        else -> "TAP START"
                    },
                    style = typo.labelMedium,
                    color = colors.secondary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TimerPreset.entries.forEach { preset ->
                val selected = preset == timer.preset
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (selected) colors.primary else colors.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.clickable { onSelectPreset(preset) }
                ) {
                    UmbraText(
                        text = "${preset.durationSeconds / 60}M",
                        style = typo.labelMedium,
                        color = if (selected) colors.primary else colors.muted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            UmbraSurface(
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f)),
                modifier = Modifier.clickable(onClick = onReset)
            ) {
                UmbraText(
                    text = "RST",
                    style = typo.labelMedium,
                    color = colors.muted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun AlarmAndDateWidget(
    clock: ClockSnapshot,
    nextAlarm: NextAlarmInfo?,
    showAlarmCountdownText: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        UmbraText(
            text = "DATE",
            style = typo.labelMedium,
            color = colors.muted
        )
        Spacer(Modifier.height(4.dp))
        UmbraText(
            text = clock.dateText,
            style = typo.displaySmall,
            color = colors.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            UmbraIcons.Alarm(color = colors.secondary, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            UmbraText(
                text = if (nextAlarm != null) {
                    "${nextAlarm.dayLabel} · ${nextAlarm.formattedTime}"
                } else {
                    "NO ALARM SCHEDULED"
                },
                style = typo.titleMedium,
                color = if (nextAlarm != null) colors.secondary else colors.muted
            )
        }
        if (nextAlarm != null && showAlarmCountdownText) {
            Spacer(Modifier.height(6.dp))
            UmbraText(
                text = nextAlarm.naturalCountdownText,
                style = typo.bodyMedium,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NowPlayingSlotWidget(
    media: NowPlayingState,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        UmbraText(
            text = when {
                !media.hasNotificationAccess -> "MEDIA BRIDGE"
                media.isPlaying -> "NOW PLAYING"
                media.isActiveSession -> "PAUSED"
                else -> "NOW PLAYING"
            },
            style = typo.labelMedium,
            color = colors.muted
        )
        Spacer(Modifier.height(8.dp))
        when {
            !media.hasNotificationAccess -> {
                UmbraText(
                    text = "Grant access for Spotify & YouTube Music",
                    style = typo.titleMedium,
                    color = colors.secondary
                )
                Spacer(Modifier.height(12.dp))
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.clickable(onClick = onOpenNotificationAccess)
                ) {
                    UmbraText(
                        text = "ENABLE MEDIA",
                        style = typo.labelMedium,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            !media.isActiveSession -> {
                UmbraText(
                    text = "No active playback",
                    style = typo.headlineMedium,
                    color = colors.secondary
                )
                Spacer(Modifier.height(4.dp))
                UmbraText(
                    text = "Start music or a podcast",
                    style = typo.bodyMedium,
                    color = colors.muted
                )
            }

            else -> {
                UmbraText(
                    text = media.title,
                    style = typo.headlineMedium,
                    color = colors.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (media.artist.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    UmbraText(
                        text = media.artist,
                        style = typo.bodyMedium,
                        color = colors.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UmbraSurface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onSkipPrevious)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            UmbraIcons.Skip(forward = false, color = colors.primary, size = 18.dp)
                        }
                    }

                    UmbraSurface(
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, colors.primary),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onTogglePlayPause)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            UmbraIcons.PlayPause(isPlaying = media.isPlaying, color = colors.primary, size = 22.dp)
                        }
                    }

                    UmbraSurface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable(onClick = onSkipNext)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            UmbraIcons.Skip(forward = true, color = colors.primary, size = 18.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BatteryTelemetryWidget(
    battery: BatteryTelemetry,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            UmbraIcons.Bolt(
                color = if (battery.isCharging) colors.primary else colors.muted,
                size = 20.dp
            )
            Spacer(Modifier.width(6.dp))
            UmbraText(
                text = battery.chargeSource.label,
                style = typo.labelMedium,
                color = colors.muted
            )
        }
        Spacer(Modifier.height(6.dp))
        UmbraText(
            text = "${battery.levelPercent}%",
            style = typo.displayMedium,
            color = colors.primary
        )
        Spacer(Modifier.height(8.dp))
        val wattsText = battery.wattageWatts?.let { "%.1f W".format(it) }
        val etaText = battery.timeToFullMinutes?.let { mins ->
            val h = mins / 60
            val m = mins % 60
            if (h > 0) "${h}H ${m}M TO FULL" else "${m}M TO FULL"
        }
        val detail = listOfNotNull(
            wattsText,
            etaText,
            "${"%.1f".format(battery.temperatureC)}°C"
        ).joinToString(" · ")
        UmbraText(
            text = detail,
            style = typo.bodyMedium,
            color = colors.secondary
        )
        if (battery.isHighTemperature) {
            Spacer(Modifier.height(8.dp))
            UmbraSurface(
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.primary)
            ) {
                UmbraText(
                    text = "HIGH TEMP · ${"%.1f".format(battery.temperatureC)}°C",
                    style = typo.labelMedium,
                    color = colors.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun CalendarAgendaWidget(
    nextEvent: CalendarEventInfo?,
    hasCalendarPermission: Boolean,
    onRequestCalendarPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        UmbraText(
            text = "UPCOMING AGENDA",
            style = typo.labelMedium,
            color = colors.muted
        )
        Spacer(Modifier.height(8.dp))
        when {
            !hasCalendarPermission -> {
                UmbraText(
                    text = "Calendar access optional",
                    style = typo.titleMedium,
                    color = colors.secondary
                )
                Spacer(Modifier.height(10.dp))
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.clickable(onClick = onRequestCalendarPermission)
                ) {
                    UmbraText(
                        text = "ENABLE CALENDAR",
                        style = typo.labelMedium,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            nextEvent == null -> {
                UmbraText(
                    text = "Clear schedule for next 24h",
                    style = typo.headlineMedium,
                    color = colors.secondary
                )
            }

            else -> {
                UmbraText(
                    text = nextEvent.timeLabel,
                    style = typo.titleMedium,
                    color = colors.secondary
                )
                Spacer(Modifier.height(4.dp))
                UmbraText(
                    text = nextEvent.title,
                    style = typo.headlineMedium,
                    color = colors.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!nextEvent.location.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    UmbraText(
                        text = nextEvent.location,
                        style = typo.bodyMedium,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherWidget(
    weather: WeatherSnapshot?,
    weatherEnabled: Boolean,
    hasLocationPermission: Boolean,
    onEnableWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        UmbraText(
            text = "LOCAL WEATHER",
            style = typo.labelMedium,
            color = colors.muted
        )
        Spacer(Modifier.height(8.dp))
        when {
            !weatherEnabled || !hasLocationPermission -> {
                UmbraText(
                    text = "Hourly cached conditions",
                    style = typo.titleMedium,
                    color = colors.secondary
                )
                Spacer(Modifier.height(10.dp))
                UmbraSurface(
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.clickable(onClick = onEnableWeather)
                ) {
                    UmbraText(
                        text = "ENABLE WEATHER",
                        style = typo.labelMedium,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            weather == null -> {
                UmbraText(
                    text = "Waiting for coarse location…",
                    style = typo.titleMedium,
                    color = colors.muted
                )
            }

            else -> {
                UmbraText(
                    text = "${weather.temperatureCelsius}°",
                    style = typo.displayMedium,
                    color = colors.primary
                )
                Spacer(Modifier.height(4.dp))
                val range = if (weather.highCelsius != null && weather.lowCelsius != null) {
                    " · H ${weather.highCelsius}° / L ${weather.lowCelsius}°"
                } else {
                    ""
                }
                UmbraText(
                    text = "${weather.conditionLabel}$range",
                    style = typo.titleMedium,
                    color = colors.secondary
                )
            }
        }
    }
}

@Composable
fun VerticalSlotDots(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(pageCount) { index ->
            Box(
                modifier = Modifier
                    .size(if (index == currentPage) 6.dp else 4.dp)
                    .background(
                        color = if (index == currentPage) colors.primary else colors.muted.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
            )
        }
    }
}
