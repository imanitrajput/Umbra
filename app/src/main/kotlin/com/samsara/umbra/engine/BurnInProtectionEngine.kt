package com.samsara.umbra.engine

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object BurnInProtectionEngine {

    private const val SHIFT_INTERVAL_MS = 60_000L
    private const val CYCLE_STEPS = 48

    /**
     * Computes a smooth figure-eight / elliptical pixel-shift offset in pixels.
     * Each 60-second step shifts by ~1-2px along the curve within [-maxRadiusPx, +maxRadiusPx],
     * rotating active OLED subpixels over a 48-minute cycle without noticeable visual jump.
     */
    fun computePixelShiftOffset(stepIndex: Int, maxRadiusPx: Float): Offset {
        if (maxRadiusPx <= 0f) return Offset.Zero
        val normalizedStep = ((stepIndex % CYCLE_STEPS) + CYCLE_STEPS) % CYCLE_STEPS
        val theta = (2.0 * PI * normalizedStep) / CYCLE_STEPS
        val x = (maxRadiusPx * sin(theta)).toFloat()
        val y = (maxRadiusPx * 0.65 * sin(2.0 * theta)).toFloat()
        return Offset(x, y)
    }

    /**
     * Computes an instantaneous ambient breathing alpha in [0.70f, 0.90f] for a 10s cycle.
     */
    fun computeBreathingAlpha(progress: Float): Float {
        val clamped = progress.coerceIn(0f, 1f)
        val wave = (0.5f - 0.5f * cos(clamped * 2f * PI.toFloat()))
        return 0.70f + (0.20f * wave)
    }
}

/**
 * Applies a 60-second elliptical pixel shift and optional 10-second subtle opacity breathing
 * directly in the graphics layer so Compose does not re-measure or re-layout children.
 */
fun Modifier.burnInProtection(
    pixelShiftEnabled: Boolean,
    breathingEnabled: Boolean,
    maxDisplacement: Dp = 16.dp
): Modifier = composed {
    val density = LocalDensity.current
    val maxRadiusPx = remember(maxDisplacement, density) {
        with(density) { maxDisplacement.toPx() }
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(pixelShiftEnabled) {
        if (!pixelShiftEnabled) {
            stepIndex = 0
            return@LaunchedEffect
        }
        while (true) {
            val now = System.currentTimeMillis()
            val delayMs = 60_000L - (now % 60_000L)
            delay(if (delayMs <= 0L) 60_000L else delayMs)
            stepIndex = (stepIndex + 1) % 48
        }
    }

    val targetOffset = if (pixelShiftEnabled) {
        BurnInProtectionEngine.computePixelShiftOffset(stepIndex, maxRadiusPx)
    } else {
        Offset.Zero
    }

    val animatedOffset by animateOffsetAsState(
        targetValue = targetOffset,
        animationSpec = tween(durationMillis = 1200, easing = LinearEasing),
        label = "burnInShift"
    )

    val breathingAlpha = if (breathingEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "umbraBreathing")
        val alpha by infiniteTransition.animateFloat(
            initialValue = 0.70f,
            targetValue = 0.90f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathingAlpha"
        )
        alpha
    } else {
        1f
    }

    this.graphicsLayer {
        translationX = animatedOffset.x
        translationY = animatedOffset.y
        alpha = breathingAlpha
    }
}
