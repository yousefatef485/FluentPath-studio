package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class CommuteAudioItem(
    val english: String,
    val arabic: String,
    val example: String = ""
)

data class CommuteState(
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val currentEnglish: String = "",
    val currentArabic: String = ""
)

class CommuteAudioService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var loopJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var mediaSession: MediaSessionCompat? = null
    private var playlist: List<CommuteAudioItem> = emptyList()
    private var currentIndex = 0
    private var isPaused = false
    private var accentCode = "US"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        mediaSession = MediaSessionCompat(this, "FluentPathCommuteSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = togglePause(false)
                override fun onPause() = togglePause(true)
                override fun onSkipToNext() = skipNext()
                override fun onStop() = stopCommute()
            })
            isActive = true
        }
        tts = TextToSpeech(this) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {}
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {}
            })
            if (ttsReady && playlist.isNotEmpty() && loopJob == null) {
                startLoop()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val enList = intent.getStringArrayListExtra(EXTRA_EN_LIST).orEmpty()
                val arList = intent.getStringArrayListExtra(EXTRA_AR_LIST).orEmpty()
                val exList = intent.getStringArrayListExtra(EXTRA_EX_LIST).orEmpty()
                accentCode = intent.getStringExtra(EXTRA_ACCENT) ?: "US"
                playlist = enList.indices.map { i ->
                    CommuteAudioItem(
                        english = enList[i],
                        arabic = arList.getOrElse(i) { "" },
                        example = exList.getOrElse(i) { "" }
                    )
                }
                currentIndex = 0
                isPaused = false
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                publishState()
                if (ttsReady) startLoop()
            }
            ACTION_TOGGLE_PAUSE -> togglePause(!isPaused)
            ACTION_NEXT -> skipNext()
            ACTION_STOP -> stopCommute()
        }
        return START_NOT_STICKY
    }

    private fun startLoop() {
        loopJob?.cancel()
        if (playlist.isEmpty()) return
        loopJob = serviceScope.launch {
            while (true) {
                if (isPaused) {
                    delay(400)
                    continue
                }
                val item = playlist[currentIndex % playlist.size]
                publishState()
                updateNotification()

                // Speak English word + short pause + optional example
                val enLocale = if (accentCode.equals("UK", ignoreCase = true)) Locale.UK else Locale.US
                tts?.language = enLocale
                tts?.setSpeechRate(0.92f)
                val enPhrase = if (item.example.isNotBlank()) "${item.english}. ${item.example}" else item.english
                tts?.speak(enPhrase, TextToSpeech.QUEUE_FLUSH, null, "commute_en_$currentIndex")
                delay((enPhrase.length * 68L).coerceIn(2200L, 6500L))
                if (isPaused) continue

                // Speak Arabic meaning if Arabic TTS voice is installed; pause briefly regardless
                if (item.arabic.isNotBlank()) {
                    val arStatus = tts?.setLanguage(Locale("ar"))
                    if (arStatus != TextToSpeech.LANG_MISSING_DATA && arStatus != TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.setSpeechRate(0.95f)
                        tts?.speak(item.arabic, TextToSpeech.QUEUE_FLUSH, null, "commute_ar_$currentIndex")
                        delay((item.arabic.length * 80L).coerceIn(2000L, 4500L))
                    } else {
                        delay(1500L)
                    }
                }
                delay(1200L)
                if (!isPaused) {
                    currentIndex = (currentIndex + 1) % playlist.size
                }
            }
        }
    }

    private fun togglePause(pause: Boolean) {
        isPaused = pause
        if (pause) tts?.stop()
        publishState()
        updateNotification()
    }

    private fun skipNext() {
        if (playlist.isEmpty()) return
        tts?.stop()
        currentIndex = (currentIndex + 1) % playlist.size
        isPaused = false
        publishState()
        updateNotification()
        startLoop()
    }

    private fun stopCommute() {
        loopJob?.cancel()
        loopJob = null
        tts?.stop()
        _state.value = CommuteState(isRunning = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun publishState() {
        val current = playlist.getOrNull(currentIndex % playlist.size.coerceAtLeast(1))
        _state.value = CommuteState(
            isRunning = playlist.isNotEmpty(),
            isPaused = isPaused,
            currentIndex = currentIndex,
            totalCount = playlist.size,
            currentEnglish = current?.english.orEmpty(),
            currentArabic = current?.arabic.orEmpty()
        )
        val pbState = if (isPaused) PlaybackStateCompat.STATE_PAUSED else PlaybackStateCompat.STATE_PLAYING
        mediaSession?.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                        PlaybackStateCompat.ACTION_STOP
                )
                .setState(pbState, 0L, 1f)
                .build()
        )
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val current = playlist.getOrNull(currentIndex % playlist.size.coerceAtLeast(1))
        val title = current?.english?.ifBlank { getString(R.string.commute_mode_title) }
            ?: getString(R.string.commute_mode_title)
        val subtitle = current?.arabic?.ifBlank { getString(R.string.commute_mode_subtitle) }
            ?: getString(R.string.commute_mode_subtitle)

        val openPi = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val playPausePi = PendingIntent.getService(
            this,
            11,
            Intent(this, CommuteAudioService::class.java).setAction(ACTION_TOGGLE_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nextPi = PendingIntent.getService(
            this,
            12,
            Intent(this, CommuteAudioService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getService(
            this,
            13,
            Intent(this, CommuteAudioService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("🎧 $title")
            .setContentText(subtitle)
            .setContentIntent(openPi)
            .setOngoing(!isPaused)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                if (isPaused) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause,
                if (isPaused) getString(R.string.play) else getString(R.string.pause),
                playPausePi
            )
            .addAction(android.R.drawable.ic_media_next, getString(R.string.next), nextPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.stop), stopPi)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession?.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.commute_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        loopJob?.cancel()
        serviceScope.cancel()
        tts?.stop()
        tts?.shutdown()
        mediaSession?.release()
        _state.value = CommuteState(isRunning = false)
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "fluentpath_commute_audio"
        private const val NOTIFICATION_ID = 4301
        const val ACTION_START = "com.example.action.COMMUTE_START"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.COMMUTE_TOGGLE_PAUSE"
        const val ACTION_NEXT = "com.example.action.COMMUTE_NEXT"
        const val ACTION_STOP = "com.example.action.COMMUTE_STOP"
        private const val EXTRA_EN_LIST = "extra_en_list"
        private const val EXTRA_AR_LIST = "extra_ar_list"
        private const val EXTRA_EX_LIST = "extra_ex_list"
        private const val EXTRA_ACCENT = "extra_accent"

        private val _state = MutableStateFlow(CommuteState())
        val state: StateFlow<CommuteState> = _state.asStateFlow()

        fun start(context: Context, items: List<CommuteAudioItem>, accentCode: String) {
            if (items.isEmpty()) return
            val intent = Intent(context, CommuteAudioService::class.java).apply {
                action = ACTION_START
                putStringArrayListExtra(EXTRA_EN_LIST, ArrayList(items.map { it.english }))
                putStringArrayListExtra(EXTRA_AR_LIST, ArrayList(items.map { it.arabic }))
                putStringArrayListExtra(EXTRA_EX_LIST, ArrayList(items.map { it.example }))
                putExtra(EXTRA_ACCENT, accentCode)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun togglePause(context: Context) {
            context.startService(Intent(context, CommuteAudioService::class.java).setAction(ACTION_TOGGLE_PAUSE))
        }

        fun skipNext(context: Context) {
            context.startService(Intent(context, CommuteAudioService::class.java).setAction(ACTION_NEXT))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, CommuteAudioService::class.java).setAction(ACTION_STOP))
        }
    }
}
