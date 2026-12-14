package com.samsara.umbra.system

import android.app.NotificationManager
import android.content.Context

class DndController(context: Context) {

    private val notificationManager =
        context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private var previousFilter: Int? = null

    fun hasPolicyAccess(): Boolean =
        notificationManager?.isNotificationPolicyAccessGranted == true

    fun setStandDndActive(active: Boolean) {
        val nm = notificationManager ?: return
        if (!nm.isNotificationPolicyAccessGranted) return

        if (active) {
            if (previousFilter == null) {
                previousFilter = nm.currentInterruptionFilter
            }
            if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALARMS) {
                runCatching {
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
                }
            }
        } else {
            restore()
        }
    }

    fun restore() {
        val nm = notificationManager ?: return
        val prior = previousFilter ?: return
        previousFilter = null
        if (!nm.isNotificationPolicyAccessGranted) return
        runCatching {
            nm.setInterruptionFilter(prior)
        }
    }
}
