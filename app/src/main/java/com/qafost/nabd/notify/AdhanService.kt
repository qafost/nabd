package com.qafost.nabd.notify

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.qafost.nabd.MainActivity
import com.qafost.nabd.R
import com.qafost.nabd.data.Prefs

/**
 * Plays the chosen adhan from res/raw as a foreground service, so the phone keeps calling to
 * prayer even if the app is closed. The notification carries a stop button and the adhan stops
 * on its own when the recording ends.
 */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var wake: android.os.PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopPlayback()
            return START_NOT_STICKY
        }
        val name = intent?.getStringExtra(EXTRA_NAME) ?: "الصلاة"
        val time = intent?.getStringExtra(EXTRA_TIME) ?: ""
        val sound = intent?.getStringExtra(EXTRA_SOUND) ?: "1"
        val key = intent?.getStringExtra(EXTRA_KEY) ?: ""
        active = key
        // النوع لازم يتطابق مع المانيفست: mediaPlayback على أندرويد ١٠+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification(name, time, key),
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification(name, time, key))
        }
        play(sound)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        active = null
        stopPlayback()
        super.onDestroy()
    }

    private fun play(which: String) {
        stopPlayback()
        // الويك لوك بيتاخد وقت الصوت بس، وبيتساب أول ما الأذان يخلص أو يتوقف
        wake = runCatching {
            (getSystemService(android.os.PowerManager::class.java))
                ?.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "nabd:adhan")
                ?.apply {
                    setReferenceCounted(false)
                    acquire(12L * 60L * 1000L)
                }
        }.getOrNull()
        val res = if (which == "2") R.raw.adhan_2 else R.raw.adhan_1
        val audio = getSystemService(AudioManager::class.java)
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attributes)
                .build()
            focus = request
            audio?.requestAudioFocus(request)
        }
        player = runCatching {
            MediaPlayer.create(this, res)?.apply {
                setAudioAttributes(attributes)
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ ->
                    stopSelf()
                    true
                }
                start()
            }
        }.getOrNull()
        if (player == null) stopSelf()
    }

    private fun stopPlayback() {
        active = null
        runCatching { if (wake?.isHeld == true) wake?.release() }
        wake = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        val audio = getSystemService(AudioManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focus?.let { audio?.abandonAudioFocusRequest(it) }
        }
        focus = null
    }

    /**
     * The playing notification carries a full-screen intent: the phone wakes, the screen turns on
     * and نبض opens on the adhan screen by itself, over the lock screen — the call must be seen,
     * not only heard.
     */
    internal fun notification(name: String, time: String, key: String = ""): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_ADHAN, key),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, AdhanService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, PrayerAlarms.CHANNEL_PLAY)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setLargeIcon(com.qafost.nabd.notify.largeIcon(this))
            .setContentTitle("الأذان · $name")
            .setContentText(if (time.isBlank()) "حان الآن وقت الصلاة" else "حان الآن وقت صلاة $name — $time")
            .setOngoing(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open)
            .addAction(0, "إيقاف الأذان", stop)
            .build()
    }

    companion object {
        const val ACTION_STOP = "com.qafost.nabd.action.STOP_ADHAN"
        const val EXTRA_NAME = "name"
        const val EXTRA_TIME = "time"
        const val EXTRA_SOUND = "sound"
        const val EXTRA_KEY = "key"
        private const val NOTIFICATION_ID = 4242

        /** مفتاح الصلاة اللي الأذان شغّال عليها دلوقتي، أو null لو مفيش أذان شغّال. */
        private val activeState = androidx.compose.runtime.mutableStateOf<String?>(null)
        var active: String?
            get() = activeState.value
            internal set(v) { activeState.value = v }

        /** Stop the adhan from anywhere in the app (the athan screen's «إيقاف الأذان»). */
        fun stop(context: Context) {
            val intent = Intent(context, AdhanService::class.java).setAction(ACTION_STOP)
            runCatching { context.startService(intent) }
            runCatching {
                context.getSystemService(android.app.NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
            }
        }

        /** Start playback; if Android refuses a background start, fall back to a notification. */
        fun start(context: Context, name: String, time: String, sound: String, key: String = "") {
            val intent = Intent(context, AdhanService::class.java).apply {
                putExtra(EXTRA_NAME, name)
                putExtra(EXTRA_TIME, time)
                putExtra(EXTRA_SOUND, sound)
                putExtra(EXTRA_KEY, key)
            }
            val started = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }.isSuccess
            if (!started) {
                // أندرويد ١٤+ بيرفض يبدأ خدمة من الخلفية في حالات. بدل ما الأذان يضيع،
                // بنبعت تنبيه قناته فيها صوت الأذان نفسه — بيسمع من الشاشة المقفولة.
                Notices.showWithSound(
                    context,
                    id = 3000 + name.hashCode(),
                    title = "الأذان · $name",
                    text = if (time.isBlank()) "حان الآن وقت الصلاة" else "حان الآن وقت صلاة $name — $time",
                    openAdhan = key.ifBlank { null },
                )
            }
        }
    }
}
