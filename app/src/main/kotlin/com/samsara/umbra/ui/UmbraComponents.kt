package com.samsara.umbra.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.samsara.umbra.ui.theme.LocalUmbraColors
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraThemeTokens

@Composable
fun UmbraText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = UmbraThemeTokens.typography.bodyMedium,
    color: Color = UmbraThemeTokens.colors.primary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = overflow,
        softWrap = softWrap
    )
}

@Composable
fun UmbraSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    color: Color = Color.Transparent,
    border: BorderStroke? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val base = modifier
        .clip(shape)
        .background(color, shape)
        .let { m -> if (border != null) m.border(border, shape) else m }
    Box(modifier = base, content = content)
}

@Composable
fun UmbraDivider(
    color: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

@Composable
fun UmbraSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = tween(durationMillis = 160),
        label = "switchThumb"
    )
    val uncheckedBorder = if (colors.isNightActive) colors.outline else Color(0xFF44444E)
    Box(
        modifier = modifier
            .width(46.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(50))
            .background(if (checked) colors.secondary else SurfaceAmoledBlack)
            .border(
                width = 1.dp,
                color = if (checked) colors.secondary else uncheckedBorder,
                shape = RoundedCornerShape(50)
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .background(
                    color = if (checked) SurfaceAmoledBlack else colors.muted,
                    shape = CircleShape
                )
        )
    }
}

@Composable
fun UmbraSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    val colors = LocalUmbraColors.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(valueRange) {
                detectTapGestures { offset ->
                    val nextFrac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + nextFrac * span)
                }
            }
            .pointerInput(valueRange) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val nextFrac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + nextFrac * span)
                }
            }
    ) {
        val cy = size.height / 2f
        val pad = 10.dp.toPx()
        val trackW = (size.width - pad * 2f).coerceAtLeast(1f)
        val thumbX = pad + trackW * fraction

        drawLine(
            color = colors.outline.copy(alpha = 0.4f),
            start = Offset(pad, cy),
            end = Offset(size.width - pad, cy),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = colors.primary,
            start = Offset(pad, cy),
            end = Offset(thumbX, cy),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = colors.primary,
            radius = 8.dp.toPx(),
            center = Offset(thumbX, cy)
        )
    }
}

@Composable
fun UmbraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false
) {
    val colors = LocalUmbraColors.current
    val typo = UmbraThemeTokens.typography
    Column(modifier = modifier.fillMaxWidth()) {
        UmbraText(
            text = label,
            style = typo.labelMedium,
            color = colors.muted,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        val fieldBorder = if (colors.isNightActive) colors.outline else Color(0xFF3A3A44)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceAmoledBlack)
                .border(1.dp, fieldBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = typo.bodyMedium.copy(color = colors.primary),
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = if (isPassword) {
                    PasswordVisualTransformation()
                } else {
                    VisualTransformation.None
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Pure-black scrim modal overlay sheet (eliminates Material3 gray scrim OLED glow).
 */
@Composable
fun UmbraPureBlackSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalUmbraColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(SurfaceAmoledBlack)
                .border(
                    width = 1.dp,
                    color = colors.outline.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.outline.copy(alpha = 0.6f))
            )
            content()
        }
    }
}
