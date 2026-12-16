package com.samsara.umbra.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.samsara.umbra.ui.PermissionCapabilities
import com.samsara.umbra.ui.UmbraStandController

object UmbraSystemLaunchers {

    private const val GITHUB_URL = "https://github.com/imanitrajput/Umbra"

    fun readCapabilities(context: Context, controller: UmbraStandController): PermissionCapabilities =
        PermissionCapabilities(
            canDrawOverlays = Settings.canDrawOverlays(context),
            canWriteSettings = controller.brightnessController.canWriteSystemSettings(),
            hasDndAccess = controller.dndController.hasPolicyAccess(),
            hasMediaAccess = controller.mediaBridge.hasNotificationListenerAccess(),
            hasCalendarAccess = controller.alarmCalendarProvider.hasCalendarPermission(),
            hasLocationAccess = controller.weatherProvider.hasLocationPermission()
        )

    fun readAppVersionName(context: Context): String = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0-beta"
    }.getOrDefault("1.0.0-beta")

    fun openOverlayPermission(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        runCatching { context.startActivity(intent) }
    }

    fun openWriteSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        runCatching { context.startActivity(intent) }
    }

    fun openDndAccess(context: Context) {
        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
    }

    fun openNotificationListenerSettings(context: Context) {
        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    fun openDreamSettings(context: Context) {
        runCatching { context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
    }

    fun openGithubPage(context: Context) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))) }
    }
}
