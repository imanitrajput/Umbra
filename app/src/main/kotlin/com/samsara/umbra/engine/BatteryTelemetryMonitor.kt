package com.samsara.umbra.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.BatteryManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

enum class ChargeSource(val label: String) {
    NONE("ON BATTERY"),
    AC("AC FAST"),
    USB("USB"),
    WIRELESS("WIRELESS"),
    DOCK("DOCK")
}

data class BatteryTelemetry(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeSource: ChargeSource = ChargeSource.NONE,
    val wattageWatts: Float? = null,
    val temperatureC: Float = 0f,
    val timeToFullMinutes: Int? = null
) {
    val isHighTemperature: Boolean
        get() = isCharging && temperatureC >= HIGH_TEMP_THRESHOLD_C

    companion object {
        const val HIGH_TEMP_THRESHOLD_C = 42.0f
    }
}

class BatteryTelemetryMonitor(private val context: Context) {

    private val appContext = context.applicationContext
    private val batteryManager =
        appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    private val _telemetry = MutableStateFlow(BatteryTelemetry())
    val telemetry: StateFlow<BatteryTelemetry> = _telemetry.asStateFlow()

    private var alertTriggeredThisSession = false
    private var isRegistered = false

    var onChargeAlertEnabled: Boolean = false
    var alertThresholdPercent: Int = 80

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent != null) updateFromIntent(intent)
        }
    }

    fun start() {
        if (isRegistered) return
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = appContext.registerReceiver(receiver, filter)
        isRegistered = true
        if (sticky != null) {
            updateFromIntent(sticky)
        }
    }

    fun stop() {
        if (!isRegistered) return
        runCatching { appContext.unregisterReceiver(receiver) }
        isRegistered = false
    }

    private fun updateFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0

        val source = when {
            plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> ChargeSource.WIRELESS
            plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> ChargeSource.AC
            plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> ChargeSource.USB
            plugged and BatteryManager.BATTERY_PLUGGED_DOCK != 0 -> ChargeSource.DOCK
            else -> ChargeSource.NONE
        }

        val voltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val currentMicroAmps = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE }

        val watts = computeWattage(voltageMv, currentMicroAmps, isCharging)
        val timeToFullMinutes = if (isCharging && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val ms = batteryManager?.computeChargeTimeRemaining() ?: -1L
            if (ms > 0L) (ms / 60_000L).toInt().coerceAtLeast(1) else null
        } else {
            null
        }

        if (!isCharging || pct < alertThresholdPercent - 1) {
            alertTriggeredThisSession = false
        } else if (onChargeAlertEnabled && pct >= alertThresholdPercent && !alertTriggeredThisSession) {
            alertTriggeredThisSession = true
            playSubtleChime()
        }

        _telemetry.value = BatteryTelemetry(
            levelPercent = pct,
            isCharging = isCharging,
            chargeSource = source,
            wattageWatts = watts,
            temperatureC = tempTenths / 10f,
            timeToFullMinutes = timeToFullMinutes
        )
    }

    private fun playSubtleChime() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 35)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 220)
        }
    }

    companion object {
        fun computeWattage(voltageMv: Int, currentRaw: Int?, isCharging: Boolean): Float? {
            if (!isCharging || voltageMv <= 0 || currentRaw == null || currentRaw == 0) return null
            // Android reports CURRENT_NOW in microamperes on almost all HALs; some legacy HALs use mA.
            val currentAmps = if (abs(currentRaw) > 10_000) {
                abs(currentRaw) / 1_000_000f
            } else {
                abs(currentRaw) / 1_000f
            }
            val volts = voltageMv / 1_000f
            val watts = volts * currentAmps
            return if (watts in 0.2f..150f) watts else null
        }
    }
}
