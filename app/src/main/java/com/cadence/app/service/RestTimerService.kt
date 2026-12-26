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
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.withContext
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
    private var wakeLock: PowerManager.WakeLock? = null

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

        acquireWakeLock(currentState.totalDurationSeconds)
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
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        runCatching {
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attributes)
                .build()
                .also { audioManager.requestAudioFocus(it) }

            val pcm = withContext(Dispatchers.IO) { synthesizeCompletionChimePcm() }
            val audioFormat = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE_HZ)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(audioFormat)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                delay(CHIME_PLAYBACK_MS)
                runCatching { track.stop() }
            } finally {
                track.release()
            }
        }
        focusRequest?.let { req ->
            runCatching { audioManager.abandonAudioFocusRequest(req) }
        }
    }

    private fun synthesizeCompletionChimePcm(): ShortArray {
        val note1Samples = (SAMPLE_RATE_HZ * 0.14).toInt()
        val gapSamples = (SAMPLE_RATE_HZ * 0.07).toInt()
        val note2Samples = (SAMPLE_RATE_HZ * 0.22).toInt()
        val fadeSamples = (SAMPLE_RATE_HZ * 0.012).toInt()
        val total = note1Samples + gapSamples + note2Samples
        val pcm = ShortArray(total)
        val peak = 0.45 * Short.MAX_VALUE

        fun fillNote(start: Int, count: Int, freqHz: Double) {
            for (i in 0 until count) {
                val envIn = if (i < fadeSamples) {
                    0.5 * (1.0 - cos(PI * i / fadeSamples))
                } else {
                    1.0
                }
                val rem = count - 1 - i
                val envOut = if (rem < fadeSamples) {
                    0.5 * (1.0 - cos(PI * rem / fadeSamples))
                } else {
                    1.0
                }
                val sample = sin(2.0 * PI * freqHz * i / SAMPLE_RATE_HZ) * peak * envIn * envOut
                pcm[start + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        fillNote(0, note1Samples, 880.0)
        fillNote(note1Samples + gapSamples, note2Samples, 1174.66)
        return pcm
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
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(System.currentTimeMillis() + state.remainingSeconds * 1000L)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent)
            .addAction(0, getString(R.string.timer_action_add_30s), add30Intent)
            .addAction(0, getString(R.string.timer_action_skip), skipIntent)
            .build()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_ID) }
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.timer_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = getString(R.string.timer_channel_description)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun acquireWakeLock(totalDurationSeconds: Int) {
        runCatching {
            val timeoutMs = (totalDurationSeconds.coerceAtLeast(1) + 60) * 1000L
            val current = wakeLock
            if (current == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
                    setReferenceCounted(false)
                    acquire(timeoutMs)
                }
            } else {
                current.acquire(timeoutMs)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            wakeLock?.let { wl ->
                if (wl.isHeld) wl.release()
            }
        }
    }

    private fun stopForegroundAndSelf() {
        tickerJob?.cancel()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_OR_SYNC = "com.cadence.app.action.TIMER_START"
        const val ACTION_ADD_30S = "com.cadence.app.action.TIMER_ADD_30S"
        const val ACTION_SKIP = "com.cadence.app.action.TIMER_SKIP"
        const val ACTION_STOP = "com.cadence.app.action.TIMER_STOP"
        private const val LEGACY_CHANNEL_ID = "cadence_rest_timer"
        private const val CHANNEL_ID = "cadence_rest_timer_v2"
        private const val NOTIFICATION_ID = 1001
        private const val WAKELOCK_TAG = "cadence:rest_timer"
        private const val SAMPLE_RATE_HZ = 44100
        private const val CHIME_PLAYBACK_MS = 480L
    }
}
