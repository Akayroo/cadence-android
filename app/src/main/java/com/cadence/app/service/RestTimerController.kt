package com.cadence.app.service

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.cadence.app.domain.timer.RestTimerState
import com.cadence.app.domain.timer.RestTimerStateMachine
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class RestTimerController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val stateMachine = RestTimerStateMachine()
    private val _state = MutableStateFlow<RestTimerState>(RestTimerState.Idle)
    val state: StateFlow<RestTimerState> = _state.asStateFlow()

    fun start(durationSeconds: Int, exerciseName: String) {
        val now = SystemClock.elapsedRealtime()
        _state.value = stateMachine.start(
            nowElapsedMs = now,
            durationSeconds = durationSeconds,
            exerciseName = exerciseName,
        )
        runCatching {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_START_OR_SYNC
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    fun addSeconds(deltaSeconds: Int) {
        val now = SystemClock.elapsedRealtime()
        val updated = stateMachine.addSeconds(_state.value, now, deltaSeconds)
        _state.value = updated
        if (updated is RestTimerState.Idle) {
            stopService()
        }
    }

    fun skip() {
        _state.value = RestTimerState.Idle
        stopService()
    }

    internal fun tick(): Boolean {
        val current = _state.value
        if (current !is RestTimerState.Running) return false
        val updated = stateMachine.tick(current, SystemClock.elapsedRealtime())
        _state.value = updated
        return updated is RestTimerState.Idle
    }

    private fun stopService() {
        runCatching {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = RestTimerService.ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
