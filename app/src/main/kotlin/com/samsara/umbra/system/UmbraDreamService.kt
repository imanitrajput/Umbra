package com.samsara.umbra.system

import android.content.Intent
import android.service.dreams.DreamService
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.samsara.umbra.DreamSettingsActivity
import com.samsara.umbra.ui.UmbraStandController
import com.samsara.umbra.ui.UmbraStandScreen

/**
 * Native Android System Screensaver (Daydream) entry point.
 * Renders Umbra's AMOLED night-vision Jetpack Compose canvas directly inside the Dream window.
 */
class UmbraDreamService : DreamService() {

    private var controller: UmbraStandController? = null
    private var dreamOwner: DreamViewTreeOwner? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = false

        val standController = UmbraStandController(this).also { controller = it }
        val owner = DreamViewTreeOwner().also {
            it.onCreate()
            dreamOwner = it
        }

        val capabilities = UmbraSystemLaunchers.readCapabilities(this, standController)
        val appVersion = UmbraSystemLaunchers.readAppVersionName(this)

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                UmbraStandScreen(
                    controller = standController,
                    capabilities = capabilities,
                    appVersion = appVersion,
                    isDreamMode = true,
                    onOpenExternalSettings = {
                        val intent = Intent(this@UmbraDreamService, DreamSettingsActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { startActivity(intent) }
                        finish()
                    },
                    onExitStand = { finish() }
                )
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        dreamOwner?.onStart()
        controller?.start(window)
    }

    override fun onDreamingStopped() {
        controller?.stop()
        dreamOwner?.onStop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        controller?.destroy()
        controller = null
        dreamOwner?.onDestroy()
        dreamOwner = null
        super.onDetachedFromWindow()
    }

    private class DreamViewTreeOwner :
        LifecycleOwner,
        SavedStateRegistryOwner,
        ViewModelStoreOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun onCreate() {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        }

        fun onStart() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        fun onStop() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }

        fun onDestroy() {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            viewModelStore.clear()
        }
    }
}
