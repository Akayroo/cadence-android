package com.cadence.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.cadence.app.MainActivity
import com.cadence.app.R
import com.cadence.app.core.format.UnitFormatter
import com.cadence.app.data.preferences.UserPreferencesRepository
import com.cadence.app.domain.timer.RestTimerState
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class RestTimerService : Service() {

    @Inject
    lateinit var timerController: RestTimerController

    @Inject
    lateinit var preferencesRepository: UserPreferencesRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ADD_30S -> timerController.addSeconds(30)
            ACTION_SKIP, ACTION_STOP -> {
                timerController.skip()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
        }

        val currentState = timerController.state.value
        if (currentState !is RestTimerState.Running) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification(currentState))
        startTicker()
        return START_NOT_STICKY
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            var lastDisplayedSeconds = -1
            while (true) {
                val finishedNaturally = timerController.tick()
                val current = timerController.state.value
                if (finishedNaturally) {
                    onTimerCompleted()
                    stopForegroundAndSelf()
                    break
                }
                if (current !is RestTimerState.Running) {
                    stopForegroundAndSelf()
                    break
                }
                if (current.remainingSeconds != lastDisplayedSeconds) {
                    lastDisplayedSeconds = current.remainingSeconds
                    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    manager.notify(NOTIFICATION_ID, buildNotification(current))
                }
                delay(250L)
            }
        }
    }

    private suspend fun onTimerCompleted() {
        val prefs = runCatching { preferencesRepository.userPreferences.first() }.getOrNull()
        if (prefs?.restTimerVibrationEnabled != false) {
            triggerVibration()
        }
        if (prefs?.restTimerSoundEnabled != false) {
            triggerCompletionTone()
        }
    }

    private fun triggerVibration() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0L, 220L, 120L, 280L), -1),
            )
        }
    }

    private suspend fun triggerCompletionTone() {
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var focusRequest: AudioFocusRequest? = null
        runCatching {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .build()
                .also { audioManager.requestAudioFocus(it) }

            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
            delay(350L)
            tone.release()
        }
        focusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
    }

    private fun buildNotification(state: RestTimerState.Running): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val add30Intent = PendingIntent.getService(
            this,
            1,
            Intent(this, RestTimerService::class.java).apply { action = ACTION_ADD_30S },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val skipIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, RestTimerService::class.java).apply { action = ACTION_SKIP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val formattedRemaining = UnitFormatter.formatDuration(state.remainingSeconds)
        val contentText = if (state.exerciseName.isNotBlank()) {
            getString(R.string.timer_notification_body_with_exercise, formattedRemaining, state.exerciseName)
        } else {
            getString(R.string.timer_notification_body, formattedRemaining)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.timer_notification_title))
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.timer_action_add_30s), add30Intent)
            .addAction(0, getString(R.string.timer_action_skip), skipIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.timer_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.timer_channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun stopForegroundAndSelf() {
        tickerJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_OR_SYNC = "com.cadence.app.action.TIMER_START"
        const val ACTION_ADD_30S = "com.cadence.app.action.TIMER_ADD_30S"
        const val ACTION_SKIP = "com.cadence.app.action.TIMER_SKIP"
        const val ACTION_STOP = "com.cadence.app.action.TIMER_STOP"
        private const val CHANNEL_ID = "cadence_rest_timer"
        private const val NOTIFICATION_ID = 1001
    }
}
