package com.samsara.umbra.ui

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import com.samsara.umbra.data.PhotoMaskStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/**
 * Material Design 3 Expressive organic photo masks inspired by Google TV Ambient Mode screensaver.
 */
object ExpressivePhotoShapes {

    private val cycleOrder = listOf(
        PhotoMaskStyle.SQUIRCLE,
        PhotoMaskStyle.FLOWER,
        PhotoMaskStyle.ARCH,
        PhotoMaskStyle.SCALLOP,
        PhotoMaskStyle.CLOVER
    )

    fun resolveShape(style: PhotoMaskStyle, photoIndex: Int): Shape {
        val effective = if (style == PhotoMaskStyle.AUTO_CYCLE) {
            cycleOrder[((photoIndex % cycleOrder.size) + cycleOrder.size) % cycleOrder.size]
        } else {
            style
        }
        return when (effective) {
            PhotoMaskStyle.FULL_BLEED -> RoundedCornerShapeMask
            PhotoMaskStyle.SQUIRCLE -> SquircleShape
            PhotoMaskStyle.FLOWER -> radialPolarShape(lobes = 8, amplitudeRatio = 0.085f)
            PhotoMaskStyle.SCALLOP -> radialPolarShape(lobes = 12, amplitudeRatio = 0.055f)
            PhotoMaskStyle.CLOVER -> radialPolarShape(lobes = 4, amplitudeRatio = 0.11f)
            PhotoMaskStyle.ARCH -> ArchShape
            PhotoMaskStyle.AUTO_CYCLE -> SquircleShape
        }
    }

    private val RoundedCornerShapeMask: Shape = GenericShape { size, _ ->
        addRoundRect(
            RoundRect(
                rect = Rect(0f, 0f, size.width, size.height),
                cornerRadius = CornerRadius(24f, 24f)
            )
        )
    }

    /**
     * Continuous superellipse (squircle) mask.
     */
    private val SquircleShape: Shape = GenericShape { size, _ ->
        addSuperellipse(size, exponent = 4.2f)
    }

    /**
     * Google TV Ambient expressive arch mask (semicircular dome top, softly rounded base).
     */
    private val ArchShape: Shape = GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val topRadius = min(w * 0.48f, h * 0.48f)
        val bottomRadius = min(w * 0.14f, h * 0.14f)
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                topLeftCornerRadius = CornerRadius(topRadius, topRadius),
                topRightCornerRadius = CornerRadius(topRadius, topRadius),
                bottomLeftCornerRadius = CornerRadius(bottomRadius, bottomRadius),
                bottomRightCornerRadius = CornerRadius(bottomRadius, bottomRadius)
            )
        )
    }

    private fun radialPolarShape(lobes: Int, amplitudeRatio: Float): Shape = GenericShape { size, _ ->
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = min(cx, cy)
        val baseR = maxR * (1f - amplitudeRatio)
        val ampR = maxR * amplitudeRatio
        val steps = 160
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseR + ampR * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private fun Path.addSuperellipse(size: Size, exponent: Float) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = cx
        val ry = cy
        val invExp = 2f / exponent
        val steps = 120
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val cosT = cos(theta).toFloat()
            val sinT = sin(theta).toFloat()
            val x = cx + rx * sign(cosT) * kotlin.math.abs(cosT).pow(invExp)
            val y = cy + ry * sign(sinT) * kotlin.math.abs(sinT).pow(invExp)
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
