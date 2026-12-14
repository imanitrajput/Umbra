package com.samsara.umbra.engine

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.sqrt

data class SensorSnapshot(
    val ambientLux: Float? = null,
    val isDarkEnvironment: Boolean = true,
    val isLandscapeDocked: Boolean = true,
    val isNearProximity: Boolean = false,
    val hasLightSensor: Boolean = false
)

class SensorEngine(context: Context) : SensorEventListener {

    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private val _state = MutableStateFlow(
        SensorSnapshot(hasLightSensor = lightSensor != null)
    )
    val state: StateFlow<SensorSnapshot> = _state.asStateFlow()

    private val _wakeEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val wakeEvents: SharedFlow<Unit> = _wakeEvents.asSharedFlow()

    private var lastAccelMagnitude = SensorManager.GRAVITY_EARTH
    private var lastWakeTimestampMs = 0L
    private var wasNear = false

    fun start(listenMotionForWake: Boolean) {
        val manager = sensorManager ?: return
        lightSensor?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        accelSensor?.let {
            val rate = if (listenMotionForWake) {
                SensorManager.SENSOR_DELAY_UI
            } else {
                SensorManager.SENSOR_DELAY_NORMAL
            }
            manager.registerListener(this, it, rate)
        }
        if (listenMotionForWake) {
            proximitySensor?.let {
                manager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            }
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        when (event.sensor.type) {
            Sensor.TYPE_LIGHT -> {
                val lux = event.values.firstOrNull() ?: return
                val currentDark = _state.value.isDarkEnvironment
                val nextDark = evaluateDarkModeHysteresis(lux, currentDark)
                _state.value = _state.value.copy(
                    ambientLux = lux,
                    isDarkEnvironment = nextDark,
                    hasLightSensor = true
                )
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (event.values.size < 3) return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val landscape = isLandscapeGravity(x, y, z)
                if (_state.value.isLandscapeDocked != landscape) {
                    _state.value = _state.value.copy(isLandscapeDocked = landscape)
                }

                val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
                val delta = abs(magnitude - lastAccelMagnitude)
                lastAccelMagnitude = magnitude
                if (isTapImpulse(delta)) {
                    emitWakeIfDebounced()
                }
            }

            Sensor.TYPE_PROXIMITY -> {
                val distance = event.values.firstOrNull() ?: return
                val maxRange = event.sensor.maximumRange
                val isNear = distance < maxRange && distance < 5f
                if (isNear && !wasNear) {
                    emitWakeIfDebounced()
                }
                wasNear = isNear
                _state.value = _state.value.copy(isNearProximity = isNear)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun emitWakeIfDebounced() {
        val now = System.currentTimeMillis()
        if (now - lastWakeTimestampMs > 1_200L) {
            lastWakeTimestampMs = now
            _wakeEvents.tryEmit(Unit)
        }
    }

    companion object {
        const val NIGHT_LUX_ENTER_THRESHOLD = 5.0f
        const val NIGHT_LUX_EXIT_THRESHOLD = 14.0f
        private const val TAP_ACCELERATION_DELTA_THRESHOLD = 1.6f

        /**
         * Hysteresis prevents rapid Day/Night flickering near the 5 lux threshold.
         */
        fun evaluateDarkModeHysteresis(lux: Float, currentlyDark: Boolean): Boolean =
            if (currentlyDark) {
                lux <= NIGHT_LUX_EXIT_THRESHOLD
            } else {
                lux < NIGHT_LUX_ENTER_THRESHOLD
            }

        fun isLandscapeGravity(x: Float, y: Float, z: Float): Boolean {
            // When flat on a table (|z| > 8), keep current dock assumption true
            if (abs(z) > 8.2f && abs(x) < 4.5f && abs(y) < 4.5f) return true
            return abs(x) >= abs(y)
        }

        fun isTapImpulse(accelDelta: Float): Boolean =
            accelDelta >= TAP_ACCELERATION_DELTA_THRESHOLD
    }
}
