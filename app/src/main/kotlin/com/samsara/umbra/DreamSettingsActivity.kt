package com.samsara.umbra

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samsara.umbra.data.PhotoSourceMode
import com.samsara.umbra.system.DockMonitorService
import com.samsara.umbra.system.UmbraSystemLaunchers
import com.samsara.umbra.ui.PermissionCapabilities
import com.samsara.umbra.ui.UmbraSettingsScreen
import com.samsara.umbra.ui.UmbraStandController
import com.samsara.umbra.ui.theme.SurfaceAmoledBlack
import com.samsara.umbra.ui.theme.UmbraTheme

/**
 * Launched directly from the Android Screen Saver settings gear icon
 * (res/xml/umbra_dream_info.xml -> android:settingsActivity).
 */
class DreamSettingsActivity : ComponentActivity() {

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
        controller = UmbraStandController(this)
        refreshCapabilities()
        val appVersion = UmbraSystemLaunchers.readAppVersionName(this)

        setContent {
            val uiState by controller.uiState.collectAsStateWithLifecycle()
            val immichStatus by controller.immichStatus.collectAsStateWithLifecycle()

            // Settings always render in readable Day Mode in portrait orientation.
            UmbraTheme(
                isNightMode = false,
                nightPalette = uiState.settings.nightPalette
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SurfaceAmoledBlack)
                        .systemBarsPadding()
                ) {
                    UmbraSettingsScreen(
                        settings = uiState.settings,
                        ambientLux = uiState.sensor.ambientLux,
                        appVersion = appVersion,
                        capabilities = capabilities,
                        immichStatus = immichStatus,
                        onDismiss = { finish() },
                        onUpdateSettings = controller::updateSettings,
                        onTestImmich = controller::testImmichServer,
                        onRequestOverlayPermission = { UmbraSystemLaunchers.openOverlayPermission(this@DreamSettingsActivity) },
                        onRequestWriteSettings = { UmbraSystemLaunchers.openWriteSettings(this@DreamSettingsActivity) },
                        onRequestDndAccess = { UmbraSystemLaunchers.openDndAccess(this@DreamSettingsActivity) },
                        onRequestMediaAccess = { UmbraSystemLaunchers.openNotificationListenerSettings(this@DreamSettingsActivity) },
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
                        onOpenDreamSettings = { UmbraSystemLaunchers.openDreamSettings(this@DreamSettingsActivity) },
                        onOpenGithub = { UmbraSystemLaunchers.openGithubPage(this@DreamSettingsActivity) },
                        onSyncDockService = { enabled ->
                            DockMonitorService.syncServiceState(this@DreamSettingsActivity, enabled)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        controller.preferences.refreshFromDisk()
        refreshCapabilities()
    }

    override fun onDestroy() {
        controller.destroy()
        super.onDestroy()
    }

    private fun refreshCapabilities() {
        capabilities = UmbraSystemLaunchers.readCapabilities(this, controller)
    }
}
