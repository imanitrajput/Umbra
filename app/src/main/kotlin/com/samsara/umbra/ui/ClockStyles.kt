package com.samsara.umbra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samsara.umbra.data.RoomClockStyle
import com.samsara.umbra.engine.ClockSnapshot
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraClockFontFamily
import com.samsara.umbra.ui.theme.UmbraThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StyledClockFace(
    style: RoomClockStyle,
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    when (style) {
        RoomClockStyle.DIGITAL -> DigitalClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.STACKED -> StackedClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.PLAYFUL -> PlayfulExpressiveClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.DOT_MATRIX -> DotMatrixClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.FLIP_CLOCK -> FlipClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.NIXIE_TUBE -> NixieTubeClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.CYBER_SLANT -> CyberSlantClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.HORIZON_GRID -> HorizonGridClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.CAMCORDER_OSD -> CamcorderOsdClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )

        RoomClockStyle.ANALOG -> AnalogClockWidget(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            dialSize = if (compact) 216.dp else 252.dp,
            modifier = modifier
        )

        RoomClockStyle.SWISS_ANALOG -> SwissRailwayAnalogClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            dialSize = if (compact) 216.dp else 252.dp,
            modifier = modifier
        )

        RoomClockStyle.ORBIT_ANALOG -> OrbitAnalogClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            dialSize = if (compact) 216.dp else 252.dp,
            modifier = modifier
        )

        RoomClockStyle.SCALLOP_ANALOG -> ScallopAnalogClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            dialSize = if (compact) 216.dp else 252.dp,
            modifier = modifier
        )

        RoomClockStyle.SQUIRCLE_ANALOG -> SquircleAnalogClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            dialSize = if (compact) 216.dp else 252.dp,
            modifier = modifier
        )

        RoomClockStyle.CLASSIC_NUMERAL_ANALOG -> ClassicNumeralAnalogClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            dialSize = if (compact) 216.dp else 252.dp,
            modifier = modifier
        )

        RoomClockStyle.ECLIPSE_RING -> EclipseRingClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            ringSize = if (compact) 224.dp else 262.dp,
            modifier = modifier
        )

        RoomClockStyle.SEGMENTED -> SegmentedLedClockFace(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            compact = compact,
            modifier = modifier
        )
    }
}

@Composable
private fun DigitalClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val mainStyle = if (compact) {
        typo.displayMedium.copy(fontSize = 104.sp, lineHeight = 108.sp)
    } else {
        typo.displayLarge
    }
    val secStyle = if (compact) typo.headlineMedium else typo.displaySmall

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            UmbraClockDigitsText(
                text = "${clock.hourText}:${clock.minuteText}",
                style = mainStyle,
                color = colors.primary,
                isOutlineMode = isOutlineMode,
                strokeWidth = if (compact) 2.2.dp else 3.dp
            )
            if (showSeconds) {
                Spacer(Modifier.width(if (compact) 6.dp else 10.dp))
                UmbraClockDigitsText(
                    text = clock.secondText,
                    style = secStyle,
                    color = colors.secondary,
                    isOutlineMode = isOutlineMode,
                    strokeWidth = 1.8.dp,
                    modifier = Modifier.padding(bottom = if (compact) 10.dp else 18.dp)
                )
            }
        }
        if (clock.amPmText.isNotEmpty()) {
            Spacer(Modifier.height(if (compact) 4.dp else 6.dp))
            UmbraText(
                text = clock.amPmText,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
private fun StackedClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val digitSize = if (compact) 92.sp else 116.sp
    val digitStyle = TextStyle(
        fontFamily = UmbraClockFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = digitSize,
        lineHeight = digitSize * 0.88f,
        letterSpacing = (-3).sp,
        fontFeatureSettings = "tnum"
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        UmbraClockDigitsText(
            text = clock.hourText.padStart(2, '0'),
            style = digitStyle,
            color = colors.primary,
            isOutlineMode = isOutlineMode,
            strokeWidth = if (compact) 2.2.dp else 3.dp
        )
        UmbraClockDigitsText(
            text = clock.minuteText,
            style = digitStyle,
            color = colors.secondary,
            isOutlineMode = isOutlineMode,
            strokeWidth = if (compact) 2.2.dp else 3.dp,
            modifier = Modifier.offset(y = if (compact) (-8).dp else (-10).dp)
        )
        if (clock.amPmText.isNotEmpty() || showSeconds) {
            val footerParts = buildList {
                if (clock.amPmText.isNotEmpty()) add(clock.amPmText)
                if (showSeconds) add(clock.secondText)
            }.joinToString(" · ")
            UmbraText(
                text = footerParts,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
private fun PlayfulExpressiveClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val hours = clock.hourText.padStart(2, '0')
    val mins = clock.minuteText
    val tileSize = if (compact) 78.dp else 98.dp
    val digitSize = if (compact) 52.sp else 68.sp
    val digitStyle = TextStyle(
        fontFamily = UmbraClockFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = digitSize,
        lineHeight = digitSize,
        fontFeatureSettings = "tnum"
    )

    val specs = listOf(
        Triple(hours[0].toString(), -5.5f, colors.primary),
        Triple(hours[1].toString(), 4.5f, colors.primary),
        Triple(mins[0].toString(), -3.5f, colors.secondary),
        Triple(mins[1].toString(), 5.5f, colors.secondary)
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            specs.forEachIndexed { idx, (ch, tilt, accent) ->
                if (idx == 2) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        UmbraSurface(
                            shape = RoundedCornerShape(50),
                            color = if (isOutlineMode) SurfaceAmoledBlack else colors.primary,
                            border = BorderStroke(2.dp, colors.primary),
                            modifier = Modifier.size(if (compact) 9.dp else 12.dp)
                        ) {}
                        UmbraSurface(
                            shape = RoundedCornerShape(50),
                            color = if (isOutlineMode) SurfaceAmoledBlack else colors.secondary,
                            border = BorderStroke(2.dp, colors.secondary),
                            modifier = Modifier.size(if (compact) 9.dp else 12.dp)
                        ) {}
                    }
                }
                val shape = when (idx % 2) {
                    0 -> RoundedCornerShape(24.dp)
                    else -> RoundedCornerShape(topStart = 30.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 30.dp)
                }
                UmbraSurface(
                    shape = shape,
                    color = if (isOutlineMode) SurfaceAmoledBlack else accent.copy(alpha = 0.14f),
                    border = BorderStroke(2.dp, accent.copy(alpha = if (isOutlineMode) 0.9f else 0.55f)),
                    modifier = Modifier
                        .size(tileSize)
                        .graphicsLayer { rotationZ = tilt }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(tileSize)) {
                        UmbraClockDigitsText(
                            text = ch,
                            style = digitStyle,
                            color = accent,
                            isOutlineMode = isOutlineMode,
                            strokeWidth = 2.dp
                        )
                    }
                }
            }
        }

        if (clock.amPmText.isNotEmpty() || showSeconds) {
            Spacer(Modifier.height(if (compact) 12.dp else 16.dp))
            val subText = buildList {
                if (clock.amPmText.isNotEmpty()) add(clock.amPmText)
                if (showSeconds) add(clock.secondText)
            }.joinToString(" · ")
            UmbraSurface(
                shape = RoundedCornerShape(50),
                color = SurfaceAmoledBlack,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.5f))
            ) {
                UmbraText(
                    text = subText,
                    style = typo.labelMedium,
                    color = colors.secondary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun DotMatrixClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val heightDp = if (compact) 114.dp else 142.dp
    val widthDp = if (compact) {
        if (showSeconds) 375.dp else 295.dp
    } else {
        if (showSeconds) 535.dp else 400.dp
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BitmapClockCanvas(
            clock = clock,
            showSeconds = showSeconds,
            isOutlineMode = isOutlineMode,
            squarePixels = false,
            width = widthDp,
            height = heightDp
        )

        if (clock.amPmText.isNotEmpty() && !showSeconds) {
            Spacer(Modifier.height(10.dp))
            UmbraText(
                text = clock.amPmText,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
internal fun BitmapClockCanvas(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    squarePixels: Boolean,
    width: Dp,
    height: Dp
) {
    val colors = LocalUmbraColors.current
    val hourStr = clock.hourText.padStart(2, ' ')
    val minStr = clock.minuteText
    val chars = buildList {
        add(hourStr[0])
        add(hourStr[1])
        add(':')
        add(minStr[0])
        add(minStr[1])
        if (showSeconds) {
            add(':')
            add(clock.secondText[0])
            add(clock.secondText[1])
        }
    }

    Canvas(modifier = Modifier.size(width = width, height = height)) {
        val rows = 7
        val colsPerDigit = 5
        val colsPerColon = 2
        val totalCols = chars.sumOf { if (it == ':') colsPerColon else colsPerDigit } + (chars.size - 1)
        val cellSize = minOf(size.width / totalCols.toFloat(), size.height / rows.toFloat())
        val dotRadius = cellSize * 0.37f
        val pixelSide = cellSize * 0.82f
        val pixelInset = (cellSize - pixelSide) / 2f
        val totalGridWidth = totalCols * cellSize
        var startX = (size.width - totalGridWidth) / 2f
        val startY = (size.height - rows * cellSize) / 2f
        val outlineStroke = Stroke(width = 1.4.dp.toPx())

        chars.forEach { ch ->
            val pattern = DOT_MATRIX_FONT[ch]
            val cols = if (ch == ':') colsPerColon else colsPerDigit
            val dotColor = if (ch == ':') colors.secondary else colors.primary
            if (pattern != null) {
                for (r in 0 until rows) {
                    val rowBits = pattern[r]
                    for (c in 0 until cols) {
                        val bit = (cols - 1) - c
                        if ((rowBits and (1 shl bit)) != 0) {
                            if (squarePixels) {
                                val topLeft = Offset(startX + c * cellSize + pixelInset, startY + r * cellSize + pixelInset)
                                val blockSize = Size(pixelSide, pixelSide)
                                if (isOutlineMode) {
                                    drawRect(dotColor, topLeft, blockSize, style = outlineStroke)
                                } else {
                                    drawRect(dotColor, topLeft, blockSize)
                                }
                            } else {
                                val cx = startX + (c + 0.5f) * cellSize
                                val cy = startY + (r + 0.5f) * cellSize
                                if (isOutlineMode) {
                                    drawCircle(dotColor, dotRadius, Offset(cx, cy), style = outlineStroke)
                                } else {
                                    drawCircle(dotColor, dotRadius, Offset(cx, cy))
                                }
                            }
                        }
                    }
                }
            }
            startX += (cols + 1) * cellSize
        }
    }
}

@Composable
private fun SwissRailwayAnalogClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    dialSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(dialSize)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = colors.outline.copy(alpha = 0.65f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )

            // 60 precision railway minute ticks + heavy hour batons
            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val isHour = i % 5 == 0
                val innerR = if (isHour) radius * 0.72f else radius * 0.83f
                val outerR = radius * 0.90f
                drawLine(
                    color = if (isHour) colors.primary else colors.muted.copy(alpha = 0.7f),
                    start = Offset(
                        center.x + (innerR * cos(angle)).toFloat(),
                        center.y + (innerR * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angle)).toFloat(),
                        center.y + (outerR * sin(angle)).toFloat()
                    ),
                    strokeWidth = if (isHour) 4.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }

            // Hour hand with counterweight tail
            val hourAngle = (((clock.hour24 % 12) + clock.minute / 60f) * 30f - 90f) * PI / 180.0
            drawLine(
                color = colors.secondary,
                start = Offset(
                    center.x - (radius * 0.14f * cos(hourAngle)).toFloat(),
                    center.y - (radius * 0.14f * sin(hourAngle)).toFloat()
                ),
                end = Offset(
                    center.x + (radius * 0.52f * cos(hourAngle)).toFloat(),
                    center.y + (radius * 0.52f * sin(hourAngle)).toFloat()
                ),
                strokeWidth = if (isOutlineMode) 4.dp.toPx() else 7.dp.toPx(),
                cap = StrokeCap.Butt
            )

            // Minute hand with counterweight tail
            val minAngle = ((clock.minute + if (showSeconds) clock.second / 60f else 0f) * 6f - 90f) * PI / 180.0
            drawLine(
                color = colors.primary,
                start = Offset(
                    center.x - (radius * 0.16f * cos(minAngle)).toFloat(),
                    center.y - (radius * 0.16f * sin(minAngle)).toFloat()
                ),
                end = Offset(
                    center.x + (radius * 0.77f * cos(minAngle)).toFloat(),
                    center.y + (radius * 0.77f * sin(minAngle)).toFloat()
                ),
                strokeWidth = if (isOutlineMode) 3.dp.toPx() else 5.dp.toPx(),
                cap = StrokeCap.Butt
            )

            // Iconic railway paddle second hand
            if (showSeconds) {
                val secAngle = (clock.second * 6f - 90f) * PI / 180.0
                val tipX = center.x + (radius * 0.66f * cos(secAngle)).toFloat()
                val tipY = center.y + (radius * 0.66f * sin(secAngle)).toFloat()
                drawLine(
                    color = colors.primary,
                    start = Offset(
                        center.x - (radius * 0.22f * cos(secAngle)).toFloat(),
                        center.y - (radius * 0.22f * sin(secAngle)).toFloat()
                    ),
                    end = Offset(tipX, tipY),
                    strokeWidth = 1.8.dp.toPx()
                )
                drawCircle(
                    color = colors.primary,
                    radius = 5.5.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }

            drawCircle(color = colors.primary, radius = 4.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun OrbitAnalogClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    dialSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(dialSize)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val hourOrbitR = radius * 0.50f
            val minOrbitR = radius * 0.80f
            val secOrbitR = radius * 0.94f

            // Orbital tracks
            drawCircle(
                color = colors.outline.copy(alpha = 0.28f),
                radius = minOrbitR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = colors.outline.copy(alpha = 0.24f),
                radius = hourOrbitR,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 4 cardinal markers
            for (q in 0 until 4) {
                val rad = (q * 90.0 - 90.0) * PI / 180.0
                drawCircle(
                    color = colors.muted,
                    radius = 2.5.dp.toPx(),
                    center = Offset(
                        center.x + (minOrbitR * cos(rad)).toFloat(),
                        center.y + (minOrbitR * sin(rad)).toFloat()
                    )
                )
            }

            // Hour planet on inner orbit
            val hourAngle = (((clock.hour24 % 12) + clock.minute / 60f) * 30f - 90f) * PI / 180.0
            val hourPos = Offset(
                center.x + (hourOrbitR * cos(hourAngle)).toFloat(),
                center.y + (hourOrbitR * sin(hourAngle)).toFloat()
            )
            drawLine(
                color = colors.secondary.copy(alpha = 0.6f),
                start = center,
                end = hourPos,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (isOutlineMode) {
                drawCircle(SurfaceAmoledBlack, 10.dp.toPx(), hourPos)
                drawCircle(colors.secondary, 10.dp.toPx(), hourPos, style = Stroke(2.5.dp.toPx()))
            } else {
                drawCircle(colors.glow, 16.dp.toPx(), hourPos)
                drawCircle(colors.secondary, 10.dp.toPx(), hourPos)
            }

            // Minute planet on outer orbit
            val minAngle = ((clock.minute + if (showSeconds) clock.second / 60f else 0f) * 6f - 90f) * PI / 180.0
            val minPos = Offset(
                center.x + (minOrbitR * cos(minAngle)).toFloat(),
                center.y + (minOrbitR * sin(minAngle)).toFloat()
            )
            drawLine(
                color = colors.primary.copy(alpha = 0.55f),
                start = center,
                end = minPos,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            if (isOutlineMode) {
                drawCircle(SurfaceAmoledBlack, 8.dp.toPx(), minPos)
                drawCircle(colors.primary, 8.dp.toPx(), minPos, style = Stroke(2.dp.toPx()))
            } else {
                drawCircle(colors.glow, 13.dp.toPx(), minPos)
                drawCircle(colors.primary, 7.5.dp.toPx(), minPos)
            }

            // Optional sweeping seconds satellite
            if (showSeconds) {
                val secAngle = (clock.second * 6f - 90f) * PI / 180.0
                val secPos = Offset(
                    center.x + (secOrbitR * cos(secAngle)).toFloat(),
                    center.y + (secOrbitR * sin(secAngle)).toFloat()
                )
                drawCircle(colors.primary, 3.5.dp.toPx(), secPos)
            }

            // Central eclipse sun core
            drawCircle(
                color = colors.primary,
                radius = 5.dp.toPx(),
                center = center,
                style = if (isOutlineMode) Stroke(2.dp.toPx()) else androidx.compose.ui.graphics.drawscope.Fill
            )
        }
    }
}

@Composable
private fun EclipseRingClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    ringSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val hourProgress = ((clock.hour24 % 12) + clock.minute / 60f) / 12f
    val minuteProgress = (clock.minute + if (showSeconds) clock.second / 60f else 0f) / 60f
    val secondProgress = clock.second / 60f

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val outerStroke = 8.dp.toPx()
            val innerStroke = 5.dp.toPx()
            val outerPad = outerStroke / 2f
            val innerInset = outerStroke + 12.dp.toPx()

            drawArc(
                color = colors.outline.copy(alpha = 0.25f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerPad, outerPad),
                size = Size(size.width - outerStroke, size.height - outerStroke),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.primary,
                startAngle = -90f,
                sweepAngle = (360f * minuteProgress).coerceAtLeast(4f),
                useCenter = false,
                topLeft = Offset(outerPad, outerPad),
                size = Size(size.width - outerStroke, size.height - outerStroke),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )

            drawArc(
                color = colors.outline.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.secondary,
                startAngle = -90f,
                sweepAngle = (360f * hourProgress).coerceAtLeast(4f),
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )

            if (showSeconds) {
                val secInset = innerInset + innerStroke + 8.dp.toPx()
                drawArc(
                    color = colors.primary.copy(alpha = 0.55f),
                    startAngle = -90f,
                    sweepAngle = 360f * secondProgress,
                    useCenter = false,
                    topLeft = Offset(secInset, secInset),
                    size = Size(size.width - secInset * 2f, size.height - secInset * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            UmbraClockDigitsText(
                text = "${clock.hourText}:${clock.minuteText}",
                style = if (ringSize < 228.dp) {
                    typo.displaySmall
                } else {
                    typo.displayMedium.copy(fontSize = 60.sp, lineHeight = 64.sp)
                },
                color = colors.primary,
                isOutlineMode = isOutlineMode,
                strokeWidth = 2.dp
            )
            if (showSeconds || clock.amPmText.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                UmbraText(
                    text = if (showSeconds) clock.secondText else clock.amPmText,
                    style = typo.labelMedium,
                    color = colors.muted
                )
            }
        }
    }
}

@Composable
private fun SegmentedLedClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val hourStr = clock.hourText.padStart(2, ' ')
    val minStr = clock.minuteText
    val chars = buildList {
        add(hourStr[0])
        add(hourStr[1])
        add(':')
        add(minStr[0])
        add(minStr[1])
        if (showSeconds) {
            add(':')
            add(clock.secondText[0])
            add(clock.secondText[1])
        }
    }

    val heightDp = if (compact) 114.dp else 140.dp
    val widthDp = if (compact) {
        if (showSeconds) 365.dp else 290.dp
    } else {
        if (showSeconds) 520.dp else 390.dp
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = widthDp, height = heightDp)) {
            val totalSlots = chars.sumOf { if (it == ':') 1L else 2L }.toFloat()
            val unitW = size.width / totalSlots
            val gap = unitW * 0.20f
            var cursorX = 0f

            chars.forEach { ch ->
                if (ch == ':') {
                    val colonW = unitW
                    val cx = cursorX + colonW / 2f
                    val dotR = (size.height * 0.055f).coerceAtLeast(3f)
                    if (isOutlineMode) {
                        drawCircle(colors.secondary, dotR, Offset(cx, size.height * 0.34f), style = Stroke(2.dp.toPx()))
                        drawCircle(colors.secondary, dotR, Offset(cx, size.height * 0.66f), style = Stroke(2.dp.toPx()))
                    } else {
                        drawCircle(colors.secondary, dotR, Offset(cx, size.height * 0.34f))
                        drawCircle(colors.secondary, dotR, Offset(cx, size.height * 0.66f))
                    }
                    cursorX += colonW
                } else {
                    val digitW = unitW * 2f - gap
                    drawSevenSegmentDigit(
                        digit = ch,
                        left = cursorX + gap * 0.5f,
                        top = 0f,
                        width = digitW,
                        height = size.height,
                        activeColor = colors.primary,
                        isOutlineMode = isOutlineMode
                    )
                    cursorX += unitW * 2f
                }
            }
        }
        if (clock.amPmText.isNotEmpty() && !showSeconds) {
            Spacer(Modifier.height(8.dp))
            UmbraText(
                text = clock.amPmText,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

private val DOT_MATRIX_FONT: Map<Char, IntArray> = mapOf(
    '0' to intArrayOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110),
    '1' to intArrayOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
    '2' to intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111),
    '3' to intArrayOf(0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110),
    '4' to intArrayOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010),
    '5' to intArrayOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110),
    '6' to intArrayOf(0b01110, 0b10000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110),
    '7' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000),
    '8' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110),
    '9' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00001, 0b01110),
    ':' to intArrayOf(0b00, 0b00, 0b11, 0b00, 0b11, 0b00, 0b00),
    ' ' to intArrayOf(0, 0, 0, 0, 0, 0, 0)
)

private val SEGMENT_MASK_MAP = mapOf(
    '0' to 0b1111110,
    '1' to 0b0110000,
    '2' to 0b1101101,
    '3' to 0b1111001,
    '4' to 0b0110011,
    '5' to 0b1011011,
    '6' to 0b1011111,
    '7' to 0b1110000,
    '8' to 0b1111111,
    '9' to 0b1111011,
    ' ' to 0b0000000
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSevenSegmentDigit(
    digit: Char,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    activeColor: Color,
    isOutlineMode: Boolean
) {
    val mask = SEGMENT_MASK_MAP[digit] ?: 0
    val t = (width * 0.21f).coerceAtMost(height * 0.12f)
    val bevel = t * 0.5f
    val pad = t * 0.15f
    val midY = top + height / 2f

    fun hSeg(y: Float): Path = Path().apply {
        val x1 = left + bevel + pad
        val x2 = left + width - bevel - pad
        moveTo(x1, y)
        lineTo(x1 + bevel, y - bevel)
        lineTo(x2 - bevel, y - bevel)
        lineTo(x2, y)
        lineTo(x2 - bevel, y + bevel)
        lineTo(x1 + bevel, y + bevel)
        close()
    }

    fun vSeg(x: Float, yStart: Float, yEnd: Float): Path = Path().apply {
        val y1 = yStart + pad
        val y2 = yEnd - pad
        moveTo(x, y1)
        lineTo(x + bevel, y1 + bevel)
        lineTo(x + bevel, y2 - bevel)
        lineTo(x, y2)
        lineTo(x - bevel, y2 - bevel)
        lineTo(x - bevel, y1 + bevel)
        close()
    }

    val segments = listOf(
        hSeg(top + bevel),
        vSeg(left + width - bevel, top + bevel, midY),
        vSeg(left + width - bevel, midY, top + height - bevel),
        hSeg(top + height - bevel),
        vSeg(left + bevel, midY, top + height - bevel),
        vSeg(left + bevel, top + bevel, midY),
        hSeg(midY)
    )

    val outlineStroke = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
    segments.forEachIndexed { idx, path ->
        val bit = 6 - idx
        if ((mask and (1 shl bit)) != 0) {
            if (isOutlineMode) {
                drawPath(path, color = activeColor, style = outlineStroke)
            } else {
                drawPath(path, color = activeColor)
            }
        }
    }
}
