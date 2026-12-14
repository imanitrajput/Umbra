package com.samsara.umbra.system

import android.content.Context
import android.provider.Settings
import android.view.Window
import android.view.WindowManager

class BrightnessController(private val context: Context) {

    private val appContext = context.applicationContext
    private var savedSystemBrightness: Int? = null
    private var savedBrightnessMode: Int? = null

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(appContext)

    /**
     * Applies per-window brightness (works immediately without special permissions)
     * and optionally overrides system minimum brightness when WRITE_SETTINGS is granted.
     */
    fun applyWindowAndOptionalSystemBrightness(
        window: Window?,
        isNightMode: Boolean,
        nightBrightness: Float,
        isTorchActive: Boolean,
        isAutoSleeping: Boolean
    ) {
        val targetWindowBrightness = when {
            isAutoSleeping -> 0.005f
            isTorchActive -> 0.35f
            isNightMode -> nightBrightness.coerceIn(0.01f, 0.10f)
            else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }

        window?.let { win ->
            val lp = win.attributes
            if (lp.screenBrightness != targetWindowBrightness) {
                lp.screenBrightness = targetWindowBrightness
                win.attributes = lp
            }
        }

        if (canWriteSystemSettings()) {
            if (isNightMode && !isTorchActive) {
                snapshotSystemBrightnessIfNeeded()
                val rawValue = (nightBrightness.coerceIn(0.01f, 0.10f) * 255f).toInt().coerceIn(1, 25)
                runCatching {
                    Settings.System.putInt(
                        appContext.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    )
                    Settings.System.putInt(
                        appContext.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS,
                        rawValue
                    )
                }
            } else {
                restoreSystemBrightnessIfNeeded()
            }
        }
    }

    private fun snapshotSystemBrightnessIfNeeded() {
        if (savedSystemBrightness != null) return
        runCatching {
            savedBrightnessMode = Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE
            )
            savedSystemBrightness = Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS
            )
        }
    }

    fun restoreSystemBrightnessIfNeeded() {
        val prevBrightness = savedSystemBrightness ?: return
        val prevMode = savedBrightnessMode
        savedSystemBrightness = null
        savedBrightnessMode = null
        if (!canWriteSystemSettings()) return
        runCatching {
            if (prevMode != null) {
                Settings.System.putInt(
                    appContext.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    prevMode
                )
            }
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                prevBrightness
            )
        }
    }
}
