package com.samsara.umbra.engine

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BurnInProtectionEngineTest {

    @Test
    fun `pixel shift stays bounded within maxRadius and wraps every 48 steps`() {
        val maxRadius = 32f
        for (step in 0 until 96) {
            val offset = BurnInProtectionEngine.computePixelShiftOffset(step, maxRadius)
            assertTrue("x out of bounds: ${offset.x}", abs(offset.x) <= maxRadius + 0.001f)
            assertTrue("y out of bounds: ${offset.y}", abs(offset.y) <= maxRadius + 0.001f)
        }
        assertEquals(
            BurnInProtectionEngine.computePixelShiftOffset(0, maxRadius),
            BurnInProtectionEngine.computePixelShiftOffset(48, maxRadius)
        )
        assertEquals(Offset.Zero, BurnInProtectionEngine.computePixelShiftOffset(5, 0f))
    }

    @Test
    fun `breathing alpha oscillates smoothly between 0_70 and 0_90`() {
        assertEquals(0.70f, BurnInProtectionEngine.computeBreathingAlpha(0f), 0.001f)
        assertEquals(0.90f, BurnInProtectionEngine.computeBreathingAlpha(0.5f), 0.001f)
        assertEquals(0.70f, BurnInProtectionEngine.computeBreathingAlpha(1f), 0.001f)
    }
}
