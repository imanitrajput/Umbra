package com.samsara.umbra.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight, vector-crisp Canvas icons keeping Umbra dependency-free (no material-icons-extended bloat).
 */
object UmbraIcons {

    @Composable
    fun Alarm(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val stroke = Stroke(width = this.size.minDimension * 0.11f, cap = StrokeCap.Round)
            val r = this.size.minDimension * 0.34f
            val c = Offset(this.size.width / 2f, this.size.height * 0.54f)
            drawCircle(color = color, radius = r, center = c, style = stroke)
            // Clock hands inside alarm
            drawLine(color, c, Offset(c.x, c.y - r * 0.55f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            drawLine(color, c, Offset(c.x + r * 0.4f, c.y + r * 0.18f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            // Top bells
            drawLine(
                color,
                Offset(c.x - r * 0.95f, c.y - r * 0.95f),
                Offset(c.x - r * 0.55f, c.y - r * 1.25f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
            drawLine(
                color,
                Offset(c.x + r * 0.95f, c.y - r * 0.95f),
                Offset(c.x + r * 0.55f, c.y - r * 1.25f),
                strokeWidth = stroke.width,
                cap = StrokeCap.Round
            )
        }
    }

    @Composable
    fun Bolt(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.58f, h * 0.10f)
                lineTo(w * 0.24f, h * 0.55f)
                lineTo(w * 0.50f, h * 0.55f)
                lineTo(w * 0.42f, h * 0.90f)
                lineTo(w * 0.76f, h * 0.44f)
                lineTo(w * 0.50f, h * 0.44f)
                close()
            }
            drawPath(path, color = color)
        }
    }

    @Composable
    fun Torch(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.1f
            // Rays
            drawLine(color, Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.24f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.26f, h * 0.20f), Offset(w * 0.34f, h * 0.30f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.74f, h * 0.20f), Offset(w * 0.66f, h * 0.30f), sw, StrokeCap.Round)
            // Torch head + handle
            val body = Path().apply {
                moveTo(w * 0.30f, h * 0.38f)
                lineTo(w * 0.70f, h * 0.38f)
                lineTo(w * 0.60f, h * 0.54f)
                lineTo(w * 0.60f, h * 0.88f)
                lineTo(w * 0.40f, h * 0.88f)
                lineTo(w * 0.40f, h * 0.54f)
                close()
            }
            drawPath(body, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
        }
    }

    @Composable
    fun Moon(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            drawArc(
                color = color,
                startAngle = 35f,
                sweepAngle = 220f,
                useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.18f),
                size = Size(w * 0.64f, h * 0.64f),
                style = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
            )
        }
    }

    @Composable
    fun Sun(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val c = Offset(w / 2f, h / 2f)
            val sw = w * 0.1f
            drawCircle(color, radius = w * 0.20f, center = c, style = Stroke(width = sw))
            val offsets = listOf(
                Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f)
            )
            offsets.forEach { d ->
                drawLine(
                    color,
                    Offset(c.x + d.x * w * 0.31f, c.y + d.y * h * 0.31f),
                    Offset(c.x + d.x * w * 0.42f, c.y + d.y * h * 0.42f),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    @Composable
    fun SettingsGear(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val c = Offset(w / 2f, w / 2f)
            val sw = w * 0.1f
            drawCircle(color, radius = w * 0.18f, center = c, style = Stroke(width = sw))
            drawCircle(color, radius = w * 0.34f, center = c, style = Stroke(width = sw * 0.85f))
        }
    }

    @Composable
    fun PlayPause(isPlaying: Boolean, color: Color, modifier: Modifier = Modifier, size: Dp = 28.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            if (isPlaying) {
                val barW = w * 0.18f
                drawRoundRect(color, Offset(w * 0.24f, h * 0.18f), Size(barW, h * 0.64f), CornerRadius(4f, 4f))
                drawRoundRect(color, Offset(w * 0.58f, h * 0.18f), Size(barW, h * 0.64f), CornerRadius(4f, 4f))
            } else {
                val path = Path().apply {
                    moveTo(w * 0.28f, h * 0.18f)
                    lineTo(w * 0.82f, h * 0.50f)
                    lineTo(w * 0.28f, h * 0.82f)
                    close()
                }
                drawPath(path, color = color)
            }
        }
    }

    @Composable
    fun Skip(forward: Boolean, color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                if (forward) {
                    moveTo(w * 0.20f, h * 0.22f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.20f, h * 0.78f)
                } else {
                    moveTo(w * 0.80f, h * 0.22f)
                    lineTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.80f, h * 0.78f)
                }
                close()
            }
            drawPath(path, color = color)
            val barX = if (forward) w * 0.68f else w * 0.20f
            drawRoundRect(color, Offset(barX, h * 0.22f), Size(w * 0.12f, h * 0.56f), CornerRadius(3f, 3f))
        }
    }

    @Composable
    fun BackArrow(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.11f
            drawLine(color, Offset(w * 0.78f, h * 0.50f), Offset(w * 0.24f, h * 0.50f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.48f, h * 0.24f), Offset(w * 0.22f, h * 0.50f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.48f, h * 0.76f), Offset(w * 0.22f, h * 0.50f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun ChevronRight(color: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.12f
            drawLine(color, Offset(w * 0.36f, h * 0.24f), Offset(w * 0.64f, h * 0.50f), sw, StrokeCap.Round)
            drawLine(color, Offset(w * 0.64f, h * 0.50f), Offset(w * 0.36f, h * 0.76f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun ClockOutline(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val c = Offset(w / 2f, w / 2f)
            val sw = w * 0.10f
            drawCircle(color, radius = w * 0.36f, center = c, style = Stroke(width = sw))
            drawLine(color, c, Offset(c.x, c.y - w * 0.20f), sw, StrokeCap.Round)
            drawLine(color, c, Offset(c.x + w * 0.15f, c.y + w * 0.08f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun Globe(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val c = Offset(w / 2f, w / 2f)
            val sw = w * 0.095f
            drawCircle(color, radius = w * 0.36f, center = c, style = Stroke(width = sw))
            drawLine(color, Offset(w * 0.16f, c.y), Offset(w * 0.84f, c.y), sw * 0.85f)
            drawOval(
                color = color,
                topLeft = Offset(w * 0.33f, w * 0.14f),
                size = Size(w * 0.34f, w * 0.72f),
                style = Stroke(width = sw * 0.85f)
            )
        }
    }

    @Composable
    fun PhotoFrameIcon(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.095f
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.14f, h * 0.18f),
                size = Size(w * 0.72f, h * 0.64f),
                cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                style = Stroke(width = sw)
            )
            drawCircle(color, radius = w * 0.07f, center = Offset(w * 0.34f, h * 0.38f))
            val mountain = Path().apply {
                moveTo(w * 0.22f, h * 0.72f)
                lineTo(w * 0.44f, h * 0.50f)
                lineTo(w * 0.58f, h * 0.63f)
                lineTo(w * 0.69f, h * 0.52f)
                lineTo(w * 0.78f, h * 0.72f)
            }
            drawPath(mountain, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    @Composable
    fun ShieldCheck(color: Color, modifier: Modifier = Modifier, size: Dp = 20.dp) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val sw = w * 0.095f
            val shield = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.80f, h * 0.25f)
                lineTo(w * 0.78f, h * 0.55f)
                quadraticTo(w * 0.72f, h * 0.76f, w * 0.50f, h * 0.86f)
                quadraticTo(w * 0.28f, h * 0.76f, w * 0.22f, h * 0.55f)
                lineTo(w * 0.20f, h * 0.25f)
                close()
            }
            drawPath(shield, color = color, style = Stroke(width = sw, join = StrokeJoin.Round))
        }
    }
}
