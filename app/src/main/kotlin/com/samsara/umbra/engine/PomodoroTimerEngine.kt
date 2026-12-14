package com.samsara.umbra.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class TimerPreset(val label: String, val durationSeconds: Int) {
    WIND_DOWN("WIND DOWN", 15 * 60),
    POMODORO("FOCUS", 25 * 60),
    SHORT_BREAK("BREAK", 5 * 60)
}

data class DeskTimerState(
    val preset: TimerPreset = TimerPreset.WIND_DOWN,
    val totalSeconds: Int = TimerPreset.WIND_DOWN.durationSeconds,
    val remainingSeconds: Int = TimerPreset.WIND_DOWN.durationSeconds,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else remainingSeconds.toFloat() / totalSeconds.toFloat()

    val formattedRemaining: String
        get() {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            return "%02d:%02d".format(mins, secs)
        }
}

class PomodoroTimerEngine(
    private val scope: CoroutineScope,
    private val onFinished: () -> Unit = {}
) {
    private val _state = MutableStateFlow(DeskTimerState())
    val state: StateFlow<DeskTimerState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    fun selectPreset(preset: TimerPreset) {
        tickerJob?.cancel()
        _state.value = DeskTimerState(
            preset = preset,
            totalSeconds = preset.durationSeconds,
            remainingSeconds = preset.durationSeconds,
            isRunning = false,
            isFinished = false
        )
    }

    fun toggleStartPause() {
        val current = _state.value
        if (current.isRunning) {
            tickerJob?.cancel()
            _state.value = current.copy(isRunning = false)
        } else {
            val startFrom = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
            _state.value = current.copy(
                remainingSeconds = startFrom,
                isRunning = true,
                isFinished = false
            )
            startTicker()
        }
    }

    fun reset() {
        tickerJob?.cancel()
        val current = _state.value
        _state.value = current.copy(
            remainingSeconds = current.totalSeconds,
            isRunning = false,
            isFinished = false
        )
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (_state.value.isRunning && _state.value.remainingSeconds > 0) {
                delay(1_000L)
                val next = (_state.value.remainingSeconds - 1).coerceAtLeast(0)
                val finished = next == 0
                _state.value = _state.value.copy(
                    remainingSeconds = next,
                    isRunning = !finished,
                    isFinished = finished
                )
                if (finished) {
                    onFinished()
                }
            }
        }
    }
}
