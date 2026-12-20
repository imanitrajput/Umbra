package com.samsara.umbra.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.samsara.umbra.engine.ClockSnapshot
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraClockFontFamily
import com.samsara.umbra.ui.theme.UmbraThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun ScallopAnalogClockFace(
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
            val baseR = radius * 0.84f
            val ampR = radius * 0.085f
            val steps = 180
            val bezelPath = Path().apply {
                for (i in 0..steps) {
                    val theta = (2.0 * PI * i) / steps
                    val r = baseR + ampR * cos(12.0 * theta).toFloat()
                    val x = center.x + r * cos(theta).toFloat()
                    val y = center.y + r * sin(theta).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            if (!isOutlineMode) {
                drawPath(bezelPath, color = colors.primary.copy(alpha = 0.09f))
            }
            drawPath(
                bezelPath,
                color = colors.outline.copy(alpha = 0.7f),
                style = Stroke(width = 2.dp.toPx())
            )

            // Rounded expressive hour hand
            val hourAngle = (((clock.hour24 % 12) + clock.minute / 60f) * 30f - 90f) * PI / 180.0
            drawLine(
                color = colors.secondary,
                start = center,
                end = Offset(
                    center.x + (radius * 0.44f * cos(hourAngle)).toFloat(),
                    center.y + (radius * 0.44f * sin(hourAngle)).toFloat()
                ),
                strokeWidth = 10.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Rounded expressive minute hand
            val minAngle = ((clock.minute + if (showSeconds) clock.second / 60f else 0f) * 6f - 90f) * PI / 180.0
            drawLine(
                color = colors.primary,
                start = center,
                end = Offset(
                    center.x + (radius * 0.68f * cos(minAngle)).toFloat(),
                    center.y + (radius * 0.68f * sin(minAngle)).toFloat()
                ),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Orbiting dot for seconds (or subtle noon dot)
            if (showSeconds) {
                val secAngle = (clock.second * 6f - 90f) * PI / 180.0
                val dotCenter = Offset(
                    center.x + (radius * 0.74f * cos(secAngle)).toFloat(),
                    center.y + (radius * 0.74f * sin(secAngle)).toFloat()
                )
                drawCircle(colors.primary, radius = 5.dp.toPx(), center = dotCenter)
            }

            drawCircle(color = colors.primary, radius = 6.dp.toPx(), center = center)
        }
    }
}

@Composable
fun SquircleAnalogClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    dialSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(dialSize)) {
            val side = size.minDimension * 0.90f
            val left = (size.width - side) / 2f
            val top = (size.height - side) / 2f
            val corner = side * 0.28f
            val center = Offset(size.width / 2f, size.height / 2f)

            if (!isOutlineMode) {
                drawRoundRect(
                    color = colors.outline.copy(alpha = 0.08f),
                    topLeft = Offset(left, top),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(corner, corner)
                )
            }
            drawRoundRect(
                color = colors.outline.copy(alpha = 0.75f),
                topLeft = Offset(left, top),
                size = Size(side, side),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = 2.dp.toPx())
            )

            // 12 perimeter dashes/dots
            val insetR = side * 0.41f
            for (i in 0 until 12) {
                val rad = (i * 30.0 - 90.0) * PI / 180.0
                val isCardinal = i % 3 == 0
                if (isCardinal) {
                    val p1 = Offset(
                        center.x + ((insetR - 10.dp.toPx()) * cos(rad)).toFloat(),
                        center.y + ((insetR - 10.dp.toPx()) * sin(rad)).toFloat()
                    )
                    val p2 = Offset(
                        center.x + (insetR * cos(rad)).toFloat(),
                        center.y + (insetR * sin(rad)).toFloat()
                    )
                    drawLine(colors.primary, p1, p2, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                } else {
                    val pt = Offset(
                        center.x + (insetR * cos(rad)).toFloat(),
                        center.y + (insetR * sin(rad)).toFloat()
                    )
                    drawCircle(colors.muted, radius = 2.dp.toPx(), center = pt)
                }
            }

            drawStandardHands(
                clock = clock,
                showSeconds = showSeconds,
                radius = side / 2f,
                center = center,
                hourColor = colors.secondary,
                minuteColor = colors.primary,
                secondColor = colors.primary
            )
        }
    }
}

@Composable
fun ClassicNumeralAnalogClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    dialSize: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val textMeasurer = rememberTextMeasurer()
    val numStyle = TextStyle(
        fontFamily = UmbraClockFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = if (dialSize < 230.dp) 14.sp else 17.sp,
        fontFeatureSettings = "tnum"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(dialSize)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = colors.outline.copy(alpha = 0.65f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = if (isOutlineMode) 1.5.dp.toPx() else 2.dp.toPx())
            )

            // 60 fine minute ticks
            for (i in 0 until 60) {
                val angle = (i * 6.0 - 90.0) * PI / 180.0
                val isHour = i % 5 == 0
                val innerR = if (isHour) radius * 0.85f else radius * 0.88f
                val outerR = radius * 0.91f
                drawLine(
                    color = if (isHour) colors.primary else colors.muted.copy(alpha = 0.55f),
                    start = Offset(
                        center.x + (innerR * cos(angle)).toFloat(),
                        center.y + (innerR * sin(angle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angle)).toFloat(),
                        center.y + (outerR * sin(angle)).toFloat()
                    ),
                    strokeWidth = if (isHour) 2.2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // 1..12 numerals
            val numR = radius * 0.72f
            for (h in 1..12) {
                val angle = (h * 30.0 - 90.0) * PI / 180.0
                val layout = textMeasurer.measure(
                    text = h.toString(),
                    style = numStyle.copy(color = colors.primary)
                )
                val x = center.x + (numR * cos(angle)).toFloat() - layout.size.width / 2f
                val y = center.y + (numR * sin(angle)).toFloat() - layout.size.height / 2f
                drawText(layout, topLeft = Offset(x, y))
            }

            drawStandardHands(
                clock = clock,
                showSeconds = showSeconds,
                radius = radius,
                center = center,
                hourColor = colors.secondary,
                minuteColor = colors.primary,
                secondColor = colors.secondary
            )
        }
    }
}

private fun DrawScope.drawStandardHands(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    radius: Float,
    center: Offset,
    hourColor: Color,
    minuteColor: Color,
    secondColor: Color
) {
    val hourAngle = (((clock.hour24 % 12) + clock.minute / 60f) * 30f - 90f) * PI / 180.0
    drawLine(
        color = hourColor,
        start = center,
        end = Offset(
            center.x + (radius * 0.46f * cos(hourAngle)).toFloat(),
            center.y + (radius * 0.46f * sin(hourAngle)).toFloat()
        ),
        strokeWidth = 5.dp.toPx(),
        cap = StrokeCap.Round
    )

    val minAngle = ((clock.minute + if (showSeconds) clock.second / 60f else 0f) * 6f - 90f) * PI / 180.0
    drawLine(
        color = minuteColor,
        start = center,
        end = Offset(
            center.x + (radius * 0.69f * cos(minAngle)).toFloat(),
            center.y + (radius * 0.69f * sin(minAngle)).toFloat()
        ),
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    if (showSeconds) {
        val secAngle = (clock.second * 6f - 90f) * PI / 180.0
        drawLine(
            color = secondColor,
            start = Offset(
                center.x - (radius * 0.14f * cos(secAngle)).toFloat(),
                center.y - (radius * 0.14f * sin(secAngle)).toFloat()
            ),
            end = Offset(
                center.x + (radius * 0.79f * cos(secAngle)).toFloat(),
                center.y + (radius * 0.79f * sin(secAngle)).toFloat()
            ),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
    drawCircle(color = minuteColor, radius = 4.5.dp.toPx(), center = center)
}

@Composable
fun FlipClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val cardWidth = if (compact) 136.dp else 174.dp
    val cardHeight = if (compact) 142.dp else 180.dp
    val digitStyle = TextStyle(
        fontFamily = UmbraClockFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = if (compact) 86.sp else 112.sp,
        lineHeight = if (compact) 86.sp else 112.sp,
        fontFeatureSettings = "tnum"
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 18.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            FlipCard(
                text = clock.hourText.padStart(2, '0'),
                style = digitStyle,
                color = colors.primary,
                outlineColor = colors.outline,
                isOutlineMode = isOutlineMode,
                width = cardWidth,
                height = cardHeight
            )
            FlipCard(
                text = clock.minuteText,
                style = digitStyle,
                color = colors.primary,
                outlineColor = colors.outline,
                isOutlineMode = isOutlineMode,
                width = cardWidth,
                height = cardHeight
            )
            if (showSeconds) {
                FlipCard(
                    text = clock.secondText,
                    style = digitStyle.copy(fontSize = if (compact) 46.sp else 58.sp),
                    color = colors.secondary,
                    outlineColor = colors.outline,
                    isOutlineMode = isOutlineMode,
                    width = if (compact) 76.dp else 94.dp,
                    height = if (compact) 84.dp else 102.dp
                )
            }
        }
        if (clock.amPmText.isNotEmpty()) {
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
private fun FlipCard(
    text: String,
    style: TextStyle,
    color: Color,
    outlineColor: Color,
    isOutlineMode: Boolean,
    width: Dp,
    height: Dp
) {
    UmbraSurface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceAmoledBlack,
        border = BorderStroke(1.5.dp, outlineColor.copy(alpha = 0.65f)),
        modifier = Modifier.size(width = width, height = height)
    ) {
        Box(modifier = Modifier.size(width = width, height = height), contentAlignment = Alignment.Center) {
            UmbraClockDigitsText(
                text = text,
                style = style,
                color = color,
                isOutlineMode = isOutlineMode,
                strokeWidth = 2.4.dp
            )
            // Center mechanical split seam
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(SurfaceAmoledBlack)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(outlineColor.copy(alpha = 0.45f))
            )
        }
    }
}

@Composable
fun NixieTubeClockFace(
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
    val tubeW = if (compact) 62.dp else 80.dp
    val tubeH = if (compact) 114.dp else 146.dp
    val digitStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = if (compact) 62.sp else 82.sp,
        lineHeight = if (compact) 62.sp else 82.sp,
        fontFeatureSettings = "tnum"
    )
    val glowStrokePx = with(LocalDensity.current) { 5.dp.toPx() }
    val coreStrokePx = with(LocalDensity.current) { 2.dp.toPx() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            listOf(hours[0], hours[1], ':', mins[0], mins[1]).forEach { ch ->
                if (ch == ':') {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(colors.secondary, RoundedCornerShape(50))
                        )
                        Box(
                            Modifier
                                .size(7.dp)
                                .background(colors.secondary, RoundedCornerShape(50))
                        )
                    }
                } else {
                    UmbraSurface(
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                        color = if (isOutlineMode) SurfaceAmoledBlack else colors.primary.copy(alpha = 0.05f),
                        border = BorderStroke(1.2.dp, colors.outline.copy(alpha = 0.55f)),
                        modifier = Modifier.size(width = tubeW, height = tubeH)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(tubeW, tubeH)) {
                            if (!isOutlineMode) {
                                UmbraClockDigitsText(
                                    text = ch.toString(),
                                    style = digitStyle.copy(drawStyle = Stroke(width = glowStrokePx)),
                                    color = colors.primary.copy(alpha = 0.28f),
                                    isOutlineMode = false
                                )
                            }
                            UmbraClockDigitsText(
                                text = ch.toString(),
                                style = digitStyle.copy(drawStyle = Stroke(width = coreStrokePx)),
                                color = colors.primary,
                                isOutlineMode = false
                            )
                        }
                    }
                }
            }
        }

        if (clock.amPmText.isNotEmpty() || showSeconds) {
            Spacer(Modifier.height(10.dp))
            val sub = buildList {
                if (clock.amPmText.isNotEmpty()) add(clock.amPmText)
                if (showSeconds) add(clock.secondText)
            }.joinToString(" · ")
            UmbraText(
                text = sub,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
fun CyberSlantClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val textMeasurer = rememberTextMeasurer()
    val displayStr = if (showSeconds) {
        "${clock.hourText}:${clock.minuteText}:${clock.secondText}"
    } else {
        "${clock.hourText}:${clock.minuteText}"
    }
    val textStyle = TextStyle(
        fontFamily = UmbraClockFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = when {
            compact && showSeconds -> 64.sp
            compact -> 84.sp
            showSeconds -> 86.sp
            else -> 114.sp
        },
        letterSpacing = 2.sp,
        fontFeatureSettings = "tnum"
    )
    val canvasW = if (compact) 360.dp else 520.dp
    val canvasH = if (compact) 118.dp else 150.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = canvasW, height = canvasH)) {
            val strokePx = if (compact) 2.dp.toPx() else 2.8.dp.toPx()
            val measured = textMeasurer.measure(
                text = displayStr,
                style = if (isOutlineMode) {
                    textStyle.copy(color = colors.primary, drawStyle = Stroke(width = strokePx))
                } else {
                    textStyle.copy(color = colors.primary)
                }
            )
            val tx = (size.width - measured.size.width) / 2f + measured.size.height * 0.12f
            val ty = (size.height - measured.size.height) / 2f - 6.dp.toPx()

            drawContext.canvas.nativeCanvas.apply {
                save()
                translate(tx, ty)
                skew(-0.24f, 0f)
                restore()
            }
            drawContext.canvas.nativeCanvas.save()
            drawContext.canvas.nativeCanvas.skew(-0.24f, 0f)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(tx + ty * 0.24f, ty)
            )
            drawContext.canvas.nativeCanvas.restore()

            // Angular cyber baseline accent bar
            val barY = size.height - 8.dp.toPx()
            drawLine(
                color = colors.secondary,
                start = Offset(size.width * 0.18f, barY),
                end = Offset(size.width * 0.72f, barY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Butt
            )
            drawLine(
                color = colors.primary,
                start = Offset(size.width * 0.75f, barY),
                end = Offset(size.width * 0.84f, barY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Butt
            )
        }
        if (clock.amPmText.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            UmbraText(
                text = clock.amPmText,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
fun HorizonGridClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val digitStyle = TextStyle(
        fontFamily = UmbraClockFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = if (compact) 84.sp else 112.sp,
        lineHeight = if (compact) 84.sp else 112.sp,
        letterSpacing = 4.sp,
        fontFeatureSettings = "tnum"
    )
    val strokePx = with(LocalDensity.current) { 2.2.dp.toPx() }
    val glowStrokePx = with(LocalDensity.current) { 5.dp.toPx() }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!isOutlineMode) {
                UmbraClockDigitsText(
                    text = "${clock.hourText}:${clock.minuteText}",
                    style = digitStyle.copy(drawStyle = Stroke(width = glowStrokePx)),
                    color = colors.primary.copy(alpha = 0.24f),
                    isOutlineMode = false
                )
            }
            UmbraClockDigitsText(
                text = "${clock.hourText}:${clock.minuteText}",
                style = digitStyle.copy(drawStyle = Stroke(width = strokePx)),
                color = colors.primary,
                isOutlineMode = false
            )
        }

        // Subtle perspective synthwave horizon grid
        Canvas(
            modifier = Modifier
                .width(if (compact) 310.dp else 440.dp)
                .height(if (compact) 42.dp else 56.dp)
        ) {
            val horizonColor = colors.secondary.copy(alpha = 0.65f)
            val gridColor = colors.outline.copy(alpha = 0.45f)
            drawLine(horizonColor, Offset(0f, 2.dp.toPx()), Offset(size.width, 2.dp.toPx()), strokeWidth = 1.5.dp.toPx())

            // Perspective horizontal rows
            val rows = listOf(0.22f, 0.48f, 0.78f, 1.0f)
            rows.forEach { frac ->
                val y = size.height * frac
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }

            // Converging perspective rays
            val vanishX = size.width / 2f
            val rayCount = 8
            for (i in 0..rayCount) {
                val bottomX = (size.width * i) / rayCount.toFloat()
                val topX = vanishX + (bottomX - vanishX) * 0.45f
                drawLine(gridColor, Offset(topX, 2.dp.toPx()), Offset(bottomX, size.height), strokeWidth = 1.dp.toPx())
            }
        }

        if (clock.amPmText.isNotEmpty() || showSeconds) {
            Spacer(Modifier.height(6.dp))
            val sub = buildList {
                if (clock.amPmText.isNotEmpty()) add(clock.amPmText)
                if (showSeconds) add(clock.secondText)
            }.joinToString(" · ")
            UmbraText(
                text = sub,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}

@Composable
fun CamcorderOsdClockFace(
    clock: ClockSnapshot,
    showSeconds: Boolean,
    isOutlineMode: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    val bracketColor = colors.secondary.copy(alpha = 0.65f)
    val boxW = if (compact) 355.dp else 490.dp
    val boxH = if (compact) 136.dp else 170.dp

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(width = boxW, height = boxH),
            contentAlignment = Alignment.Center
        ) {
            // Subtle viewfinder corner brackets
            Canvas(modifier = Modifier.size(width = boxW, height = boxH)) {
                val arm = 18.dp.toPx()
                val sw = 2.dp.toPx()
                // Top-left
                drawLine(bracketColor, Offset(0f, 0f), Offset(arm, 0f), sw)
                drawLine(bracketColor, Offset(0f, 0f), Offset(0f, arm), sw)
                // Top-right
                drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width - arm, 0f), sw)
                drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width, arm), sw)
                // Bottom-left
                drawLine(bracketColor, Offset(0f, size.height), Offset(arm, size.height), sw)
                drawLine(bracketColor, Offset(0f, size.height), Offset(0f, size.height - arm), sw)
                // Bottom-right
                drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width - arm, size.height), sw)
                drawLine(bracketColor, Offset(size.width, size.height), Offset(size.width, size.height - arm), sw)
            }

            BitmapClockCanvas(
                clock = clock,
                showSeconds = showSeconds,
                isOutlineMode = isOutlineMode,
                squarePixels = true,
                width = if (compact) 320.dp else 430.dp,
                height = if (compact) 96.dp else 124.dp
            )
        }

        if (clock.amPmText.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            UmbraText(
                text = clock.amPmText,
                style = if (compact) typo.labelMedium else typo.titleMedium,
                color = colors.muted
            )
        }
    }
}
