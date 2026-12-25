package com.samsara.umbra.ui

import android.content.Context
import android.view.Window
import android.view.WindowManager
import com.samsara.umbra.data.OutlineClockMode
import com.samsara.umbra.data.UmbraPreferences
import com.samsara.umbra.data.UmbraSettings
import com.samsara.umbra.engine.AlarmAndCalendarProvider
import com.samsara.umbra.engine.BatteryTelemetry
import com.samsara.umbra.engine.BatteryTelemetryMonitor
import com.samsara.umbra.engine.CalendarEventInfo
import com.samsara.umbra.engine.ClockEngine
import com.samsara.umbra.engine.ClockSnapshot
import com.samsara.umbra.engine.DeskTimerState
import com.samsara.umbra.engine.ImmichClient
import com.samsara.umbra.engine.ImmichConnectionStatus
import com.samsara.umbra.engine.NextAlarmInfo
import com.samsara.umbra.engine.PhotoFrameRepository
import com.samsara.umbra.engine.PomodoroTimerEngine
import com.samsara.umbra.engine.SensorEngine
import com.samsara.umbra.engine.SensorSnapshot
import com.samsara.umbra.engine.TimerPreset
import com.samsara.umbra.engine.WeatherProvider
import com.samsara.umbra.engine.WeatherSnapshot
import com.samsara.umbra.engine.WorldClockProvider
import com.samsara.umbra.engine.WorldClockReading
import com.samsara.umbra.system.BrightnessController
import com.samsara.umbra.system.DndController
import com.samsara.umbra.system.MediaBridge
import com.samsara.umbra.system.NowPlayingState
import com.samsara.umbra.ui.theme.DisplayThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UmbraUiState(
    val settings: UmbraSettings = UmbraSettings(),
    val clock: ClockSnapshot = ClockEngine.snapshotFor(System.currentTimeMillis(), use24Hour = false),
    val worldClockReadings: List<WorldClockReading> = emptyList(),
    val sensor: SensorSnapshot = SensorSnapshot(),
    val battery: BatteryTelemetry = BatteryTelemetry(),
    val nextAlarm: NextAlarmInfo? = null,
    val nextEvent: CalendarEventInfo? = null,
    val weather: WeatherSnapshot? = null,
    val nowPlaying: NowPlayingState = NowPlayingState(),
    val timer: DeskTimerState = DeskTimerState(),
    val isTorchActive: Boolean = false,
    val torchIntensity: Float = 0.65f,
    val isAutoSleeping: Boolean = false,
    val isHudVisible: Boolean = false
) {
    val isNightMode: Boolean
        get() = when (settings.displayThemeMode) {
            DisplayThemeMode.AUTO -> sensor.isDarkEnvironment
            DisplayThemeMode.NIGHT -> true
            DisplayThemeMode.DAY -> false
        }

    val isOutlineDigits: Boolean
        get() = when (settings.outlineClockMode) {
            OutlineClockMode.AUTO_AFTER_MIDNIGHT -> clock.isDeepNightHours
            OutlineClockMode.ALWAYS -> true
            OutlineClockMode.OFF -> false
        }

    val effectiveShowSeconds: Boolean
        get() = settings.showSeconds && !(settings.autoHideSecondsInNightMode && isNightMode)
}

/**
 * Shared state controller used by both MainActivity and UmbraDreamService.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class UmbraStandController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val preferences = UmbraPreferences(appContext)
    val sensorEngine = SensorEngine(appContext)
    val batteryMonitor = BatteryTelemetryMonitor(appContext)
    val alarmCalendarProvider = AlarmAndCalendarProvider(appContext)
    val weatherProvider = WeatherProvider(appContext)
    val mediaBridge = MediaBridge(appContext)
    val brightnessController = BrightnessController(appContext)
    val dndController = DndController(appContext)
    val immichClient = ImmichClient(
        previewCacheDir = java.io.File(appContext.cacheDir, "immich_previews")
    )
    val photoRepository = PhotoFrameRepository(appContext, immichClient)
    val timerEngine = PomodoroTimerEngine(scope)

    private val _nextAlarm = MutableStateFlow<NextAlarmInfo?>(null)
    private val _nextEvent = MutableStateFlow<CalendarEventInfo?>(null)
    private val _weather = MutableStateFlow<WeatherSnapshot?>(null)
    private val _isTorchActive = MutableStateFlow(false)
    private val _torchIntensity = MutableStateFlow(0.65f)
    private val _isAutoSleeping = MutableStateFlow(false)
    private val _isHudVisible = MutableStateFlow(false)
    private val _immichStatus = MutableStateFlow<ImmichConnectionStatus?>(null)
    val immichStatus: StateFlow<ImmichConnectionStatus?> = _immichStatus.asStateFlow()

    private var sleepJob: Job? = null
    private var hudJob: Job? = null
    private var periodicDataJob: Job? = null
    private var attachedWindow: Window? = null

    private val clockFlow: StateFlow<ClockSnapshot> = combine(
        preferences.settings,
        sensorEngine.state
    ) { settings, sensor ->
        val isNight = when (settings.displayThemeMode) {
            DisplayThemeMode.AUTO -> sensor.isDarkEnvironment
            DisplayThemeMode.NIGHT -> true
            DisplayThemeMode.DAY -> false
        }
        val tickSec = settings.showSeconds && !(settings.autoHideSecondsInNightMode && isNight)
        settings.use24HourFormat to tickSec
    }
        .distinctUntilChanged()
        .flatMapLatest { (use24, showSec) ->
            ClockEngine.observeClock(use24Hour = use24, tickSeconds = showSec)
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = ClockEngine.snapshotFor(System.currentTimeMillis(), false)
        )

    private val auxStateFlow = combine(
        _nextAlarm,
        _nextEvent,
        _weather,
        mediaBridge.state,
        timerEngine.state
    ) { alarm, event, weather, media, timer ->
        AuxSnapshot(alarm, event, weather, media, timer)
    }

    private val overlayStateFlow = combine(
        _isTorchActive,
        _torchIntensity,
        _isAutoSleeping,
        _isHudVisible
    ) { torch, intensity, sleeping, hud ->
        OverlaySnapshot(torch, intensity, sleeping, hud)
    }

    val uiState: StateFlow<UmbraUiState> = combine(
        preferences.settings,
        clockFlow,
        sensorEngine.state,
        batteryMonitor.telemetry,
        auxStateFlow,
        overlayStateFlow
    ) { args ->
        val settings = args[0] as UmbraSettings
        val clock = args[1] as ClockSnapshot
        val sensor = args[2] as SensorSnapshot
        val battery = args[3] as BatteryTelemetry
        val aux = args[4] as AuxSnapshot
        val overlay = args[5] as OverlaySnapshot

        val worldReadings = if (settings.worldClockEnabled) {
            WorldClockProvider.readingsFor(
                cities = settings.worldClockCities,
                epochMillis = clock.epochMillis,
                use24Hour = settings.use24HourFormat
            )
        } else {
            emptyList()
        }

        val liveAlarm = aux.alarm?.let { alarm ->
            val remaining = alarm.triggerEpochMillis - clock.epochMillis
            if (remaining > 0L) {
                alarm.copy(
                    naturalCountdownText = AlarmAndCalendarProvider.formatNaturalTimeUntilAlarm(remaining)
                )
            } else {
                null
            }
        }

        UmbraUiState(
            settings = settings,
            clock = clock,
            worldClockReadings = worldReadings,
            sensor = sensor,
            battery = battery,
            nextAlarm = liveAlarm,
            nextEvent = aux.event,
            weather = aux.weather,
            nowPlaying = aux.media,
            timer = aux.timer,
            isTorchActive = overlay.torch,
            torchIntensity = overlay.intensity,
            isAutoSleeping = overlay.sleeping,
            isHudVisible = overlay.hud
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = UmbraUiState()
    )

    init {
        scope.launch {
            sensorEngine.wakeEvents.collect {
                wakeFromAutoSleep(durationSeconds = 15)
            }
        }
        scope.launch {
            uiState.collect { state ->
                batteryMonitor.onChargeAlertEnabled = state.settings.chargeAlertAt80Enabled
                batteryMonitor.alertThresholdPercent = state.settings.chargeAlertThresholdPercent
                applyWindowHardwareEffects(state)
            }
        }
    }

    fun start(window: Window?) {
        attachedWindow = window
        preferences.refreshFromDisk()
        val settings = preferences.settings.value

        sensorEngine.start(listenMotionForWake = settings.autoSleepInDarkness)
        batteryMonitor.start()
        mediaBridge.start()
        if (settings.dndSyncEnabled) {
            dndController.setStandDndActive(true)
        }
        startPeriodicTelemetryRefresh()
        resetAutoSleepTimer()
        applyWindowHardwareEffects(uiState.value)
    }

    fun stop() {
        periodicDataJob?.cancel()
        sleepJob?.cancel()
        hudJob?.cancel()
        sensorEngine.stop()
        batteryMonitor.stop()
        mediaBridge.stop()
        brightnessController.restoreSystemBrightnessIfNeeded()
        dndController.restore()
        attachedWindow = null
    }

    fun destroy() {
        stop()
        scope.cancel()
    }

    fun onUserInteraction() {
        if (_isAutoSleeping.value) {
            wakeFromAutoSleep(durationSeconds = 15)
            return
        }
        resetAutoSleepTimer()
        showHudTemporarily()
    }

    fun toggleHud() {
        if (_isAutoSleeping.value) {
            wakeFromAutoSleep(durationSeconds = 15)
            return
        }
        val next = !_isHudVisible.value
        _isHudVisible.value = next
        hudJob?.cancel()
        if (next) {
            hudJob = scope.launch {
                delay(4_500L)
                _isHudVisible.value = false
            }
        }
        resetAutoSleepTimer()
    }

    fun showHudTemporarily() {
        _isHudVisible.value = true
        hudJob?.cancel()
        hudJob = scope.launch {
            delay(4_500L)
            _isHudVisible.value = false
        }
    }

    fun toggleTorch() {
        _isTorchActive.value = !_isTorchActive.value
        _isAutoSleeping.value = false
        resetAutoSleepTimer()
    }

    fun enterManualSleep() {
        sleepJob?.cancel()
        _isTorchActive.value = false
        _isHudVisible.value = false
        _isAutoSleeping.value = true
    }

    fun setTorchIntensity(intensity: Float) {
        _torchIntensity.value = intensity.coerceIn(0.15f, 1.0f)
    }

    fun testImmichServer(serverUrl: String, apiKey: String) {
        scope.launch {
            _immichStatus.value = ImmichConnectionStatus(false, "Connecting…")
            _immichStatus.value = immichClient.testConnectionAndFetchAlbums(serverUrl, apiKey)
        }
    }

    fun updateSettings(transform: (UmbraSettings) -> UmbraSettings) {
        preferences.update(transform)
        val latest = preferences.settings.value
        sensorEngine.stop()
        sensorEngine.start(listenMotionForWake = latest.autoSleepInDarkness)
        dndController.setStandDndActive(latest.dndSyncEnabled)
        refreshContextData()
        resetAutoSleepTimer()
    }

    fun selectTimerPreset(preset: TimerPreset) = timerEngine.selectPreset(preset)
    fun toggleTimer() = timerEngine.toggleStartPause()
    fun resetTimer() = timerEngine.reset()

    fun refreshContextData() {
        val use24 = preferences.settings.value.use24HourFormat
        _nextAlarm.value = alarmCalendarProvider.readNextAlarm(use24)
        scope.launch {
            _nextEvent.value = alarmCalendarProvider.readNextCalendarEvent(use24)
            if (preferences.settings.value.weatherEnabled) {
                _weather.value = weatherProvider.fetchHourlyCachedWeather()
            }
        }
    }

    private fun startPeriodicTelemetryRefresh() {
        periodicDataJob?.cancel()
        periodicDataJob = scope.launch {
            while (true) {
                refreshContextData()
                delay(5 * 60_000L)
            }
        }
    }

    private fun wakeFromAutoSleep(durationSeconds: Int) {
        _isAutoSleeping.value = false
        resetAutoSleepTimer(overrideTimeoutSeconds = durationSeconds)
    }

    private fun resetAutoSleepTimer(overrideTimeoutSeconds: Int? = null) {
        sleepJob?.cancel()
        val state = uiState.value
        if (!state.settings.autoSleepInDarkness || !state.isNightMode || state.isTorchActive) {
            _isAutoSleeping.value = false
            return
        }
        val seconds = (overrideTimeoutSeconds ?: state.settings.autoSleepTimeoutSeconds).coerceAtLeast(10)
        sleepJob = scope.launch {
            delay(seconds * 1_000L)
            val latest = uiState.value
            if (latest.settings.autoSleepInDarkness && latest.isNightMode && !latest.isTorchActive) {
                _isAutoSleeping.value = true
                _isHudVisible.value = false
            }
        }
    }

    private fun applyWindowHardwareEffects(state: UmbraUiState) {
        val win = attachedWindow ?: return
        if (state.isAutoSleeping) {
            win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        brightnessController.applyWindowAndOptionalSystemBrightness(
            window = win,
            isNightMode = state.isNightMode,
            nightBrightness = state.settings.nightBrightnessOverride,
            isTorchActive = state.isTorchActive,
            isAutoSleeping = state.isAutoSleeping
        )
    }

    private data class AuxSnapshot(
        val alarm: NextAlarmInfo?,
        val event: CalendarEventInfo?,
        val weather: WeatherSnapshot?,
        val media: NowPlayingState,
        val timer: DeskTimerState
    )

    private data class OverlaySnapshot(
        val torch: Boolean,
        val intensity: Float,
        val sleeping: Boolean,
        val hud: Boolean
    )
}
