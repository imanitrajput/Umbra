package com.samsara.umbra

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.samsara.umbra.data.PhotoSourceMode
import com.samsara.umbra.system.DockMonitorService
import com.samsara.umbra.system.DockStateReceiver
import com.samsara.umbra.ui.PermissionCapabilities
import com.samsara.umbra.ui.UmbraStandController
import com.samsara.umbra.ui.UmbraStandScreen

class MainActivity : ComponentActivity() {

    private lateinit var controller: UmbraStandController
    private var capabilities by mutableStateOf(
        PermissionCapabilities(
            canDrawOverlays = false,
            canWriteSettings = false,
            hasDndAccess = false,
            hasMediaAccess = false,
            hasCalendarAccess = false,
            hasLocationAccess = false
        )
    )
    private var undockReceiverRegistered = false

    private val undockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == DockStateReceiver.ACTION_UMBRA_UNDOCKED) {
                finish()
            }
        }
    }

    private val calendarPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            refreshCapabilities()
            if (granted) controller.refreshContextData()
        }

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            refreshCapabilities()
            if (granted) {
                controller.updateSettings { it.copy(weatherEnabled = true) }
                controller.refreshContextData()
            }
        }

    private val photoPickerLauncher =
        registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(maxItems = 24)) { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach { uri ->
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
                controller.updateSettings { current ->
                    current.copy(
                        photoSourceMode = PhotoSourceMode.LOCAL_PHOTOS,
                        photoUriStrings = uris.map { it.toString() }
                    )
                }
            }
        }

    private val folderPickerLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
            if (treeUri != null) {
                runCatching {
                    contentResolver.takePersistableUriPermission(
                        treeUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                controller.updateSettings { current ->
                    current.copy(
                        photoSourceMode = PhotoSourceMode.LOCAL_FOLDER,
                        photoFolderUri = treeUri.toString()
                    )
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenAndImmersiveWindow()

        controller = UmbraStandController(this)
        refreshCapabilities()

        if (controller.preferences.settings.value.autoLaunchOnDock) {
            DockMonitorService.syncServiceState(this, true)
        }

        val resolvedVersion = readAppVersionName()

        setContent {
            UmbraStandScreen(
                controller = controller,
                capabilities = capabilities,
                appVersion = resolvedVersion,
                isDreamMode = false,
                onRequestOverlayPermission = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    runCatching { startActivity(intent) }
                },
                onRequestWriteSettings = {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_WRITE_SETTINGS,
                        Uri.parse("package:$packageName")
                    )
                    runCatching { startActivity(intent) }
                },
                onRequestDndAccess = {
                    runCatching {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                    }
                },
                onRequestMediaAccess = {
                    runCatching {
                        startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }
                },
                onRequestCalendarPermission = {
                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                },
                onRequestLocationPermission = {
                    if (capabilities.hasLocationAccess) {
                        controller.updateSettings { it.copy(weatherEnabled = true) }
                        controller.refreshContextData()
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                },
                onPickPhotos = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickFolder = {
                    folderPickerLauncher.launch(null)
                },
                onOpenDreamSettings = {
                    runCatching { startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                },
                onOpenGithub = {
                    runCatching {
                        startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/imanitrajput/Umbra"))
                        )
                    }
                },
                onSyncDockService = { enabled ->
                    DockMonitorService.syncServiceState(this, enabled)
                },
                onExitStand = { finish() }
            )
        }
    }

    override fun onStart() {
        super.onStart()
        registerUndockReceiver()
        controller.start(window)
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        refreshCapabilities()
        controller.mediaBridge.start()
        controller.refreshContextData()
    }

    override fun onStop() {
        super.onStop()
        unregisterUndockReceiver()
        controller.stop()
    }

    override fun onDestroy() {
        controller.destroy()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun configureLockScreenAndImmersiveWindow() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        hideSystemBars()
    }

    private fun hideSystemBars() {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
    }

    private fun readAppVersionName(): String = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0-beta"
    }.getOrDefault("1.0.0-beta")

    private fun refreshCapabilities() {
        capabilities = PermissionCapabilities(
            canDrawOverlays = Settings.canDrawOverlays(this),
            canWriteSettings = controller.brightnessController.canWriteSystemSettings(),
            hasDndAccess = controller.dndController.hasPolicyAccess(),
            hasMediaAccess = controller.mediaBridge.hasNotificationListenerAccess(),
            hasCalendarAccess = controller.alarmCalendarProvider.hasCalendarPermission(),
            hasLocationAccess = controller.weatherProvider.hasLocationPermission()
        )
    }

    private fun registerUndockReceiver() {
        if (undockReceiverRegistered) return
        val filter = IntentFilter(DockStateReceiver.ACTION_UMBRA_UNDOCKED)
        ContextCompat.registerReceiver(
            this,
            undockReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        undockReceiverRegistered = true
    }

    private fun unregisterUndockReceiver() {
        if (!undockReceiverRegistered) return
        runCatching { unregisterReceiver(undockReceiver) }
        undockReceiverRegistered = false
    }
}
