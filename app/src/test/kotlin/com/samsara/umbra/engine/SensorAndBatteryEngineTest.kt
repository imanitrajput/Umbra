package com.samsara.umbra.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorAndBatteryEngineTest {

    @Test
    fun `lux hysteresis avoids flickering around 5 lux threshold`() {
        assertTrue(SensorEngine.evaluateDarkModeHysteresis(3.2f, currentlyDark = false))
        assertFalse(SensorEngine.evaluateDarkModeHysteresis(8.0f, currentlyDark = false))
        // Stays dark until > 14 lux
        assertTrue(SensorEngine.evaluateDarkModeHysteresis(10.0f, currentlyDark = true))
        assertFalse(SensorEngine.evaluateDarkModeHysteresis(18.0f, currentlyDark = true))
    }

    @Test
    fun `landscape gravity and tap impulse helpers classify accurately`() {
        assertTrue(SensorEngine.isLandscapeGravity(x = 9.7f, y = 0.5f, z = 0.3f))
        assertFalse(SensorEngine.isLandscapeGravity(x = 0.4f, y = 9.7f, z = 0.3f))
        assertTrue(SensorEngine.isTapImpulse(2.1f))
        assertFalse(SensorEngine.isTapImpulse(0.3f))
    }

    @Test
    fun `battery wattage normalizes microamps and milliamps`() {
        val wattsFromMicroAmps = BatteryTelemetryMonitor.computeWattage(
            voltageMv = 4200,
            currentRaw = 3_000_000,
            isCharging = true
        )!!
        assertEquals(12.6f, wattsFromMicroAmps, 0.05f)

        val wattsFromMilliAmps = BatteryTelemetryMonitor.computeWattage(
            voltageMv = 5000,
            currentRaw = -2_000,
            isCharging = true
        )!!
        assertEquals(10.0f, wattsFromMilliAmps, 0.05f)

        assertNull(BatteryTelemetryMonitor.computeWattage(4200, 1_500_000, isCharging = false))
    }

    @Test
    fun `battery telemetry flags high temperature only while charging`() {
        assertTrue(BatteryTelemetry(isCharging = true, temperatureC = 42.5f).isHighTemperature)
        assertFalse(BatteryTelemetry(isCharging = true, temperatureC = 38.0f).isHighTemperature)
        assertFalse(BatteryTelemetry(isCharging = false, temperatureC = 45.0f).isHighTemperature)
    }
}
