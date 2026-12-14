package com.cadence.app.domain.timer

import kotlin.math.ceil

sealed interface RestTimerState {
    data object Idle : RestTimerState

    data class Running(
        val endElapsedRealtimeMs: Long,
        val totalDurationSeconds: Int,
        val remainingSeconds: Int,
        val exerciseName: String,
    ) : RestTimerState
}

/** Pure monotonic-clock state machine for the workout rest timer. */
class RestTimerStateMachine {

    fun start(
        nowElapsedMs: Long,
        durationSeconds: Int,
        exerciseName: String,
    ): RestTimerState {
        val safeDuration = durationSeconds.coerceAtLeast(1)
        return RestTimerState.Running(
            endElapsedRealtimeMs = nowElapsedMs + safeDuration * 1_000L,
            totalDurationSeconds = safeDuration,
            remainingSeconds = safeDuration,
            exerciseName = exerciseName,
        )
    }

    fun addSeconds(
        current: RestTimerState,
        nowElapsedMs: Long,
        deltaSeconds: Int,
    ): RestTimerState {
        if (current !is RestTimerState.Running) return current
        val newEndMs = current.endElapsedRealtimeMs + deltaSeconds * 1_000L
        val remainingMs = newEndMs - nowElapsedMs
        if (remainingMs <= 0L) return RestTimerState.Idle

        val remainingSec = ceil(remainingMs / 1_000.0).toInt().coerceAtLeast(1)
        val newTotal = (current.totalDurationSeconds + deltaSeconds).coerceAtLeast(remainingSec)
        return current.copy(
            endElapsedRealtimeMs = newEndMs,
            totalDurationSeconds = newTotal,
            remainingSeconds = remainingSec,
        )
    }

    fun tick(
        current: RestTimerState,
        nowElapsedMs: Long,
    ): RestTimerState {
        if (current !is RestTimerState.Running) return current
        val remainingMs = current.endElapsedRealtimeMs - nowElapsedMs
        if (remainingMs <= 0L) return RestTimerState.Idle

        val remainingSec = ceil(remainingMs / 1_000.0).toInt().coerceAtLeast(1)
        return if (remainingSec == current.remainingSeconds) {
            current
        } else {
            current.copy(remainingSeconds = remainingSec)
        }
    }
}
