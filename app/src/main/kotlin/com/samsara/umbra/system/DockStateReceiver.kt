package com.samsara.umbra.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import com.samsara.umbra.MainActivity
import com.samsara.umbra.data.UmbraPreferences

class DockStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val prefs = UmbraPreferences(context)
        if (!prefs.settings.value.autoLaunchOnDock) return

        when (action) {
            Intent.ACTION_POWER_CONNECTED -> {
                val isLandscape =
                    context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                if (isLandscape) {
                    val launchIntent = Intent(context, MainActivity::class.java).apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        )
                        putExtra(EXTRA_LAUNCHED_FROM_DOCK, true)
                    }
                    runCatching { context.startActivity(launchIntent) }
                }
            }

            Intent.ACTION_POWER_DISCONNECTED -> {
                context.sendBroadcast(
                    Intent(ACTION_UMBRA_UNDOCKED).setPackage(context.packageName)
                )
            }
        }
    }

    companion object {
        const val EXTRA_LAUNCHED_FROM_DOCK = "extra_launched_from_dock"
        const val ACTION_UMBRA_UNDOCKED = "com.samsara.umbra.ACTION_UNDOCKED"
    }
}
