package com.qafost.nabd.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.qafost.nabd.data.Downloads
import com.qafost.nabd.data.QuranData
import com.qafost.nabd.data.Reciter
import com.qafost.nabd.data.Reciters

/**
 * One ExoPlayer for the whole app, shared with the MediaSession so playback keeps running
 * in the background and on the lock screen. Every ayah is its own item, so the reader always
 * knows which ayah is actually being recited.
 */
object Playback {
    lateinit var player: ExoPlayer
        private set
    private var ready = false

    @SuppressLint("StaticFieldLeak") // QuranData holds the application context only, never an Activity
    var quran: QuranData? = null

    var surah by mutableStateOf<Int?>(null)
        private set
    var ayah by mutableStateOf(1)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableStateOf(0L)
        private set
    var durationMs by mutableStateOf(0L)
        private set
    var speed by mutableStateOf(1f)
        private set
    var repeatSurah by mutableStateOf(false)
        private set
    var reciter by mutableStateOf(Reciters.all.first())
        private set

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (ready) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
                durationMs = player.duration.takeIf { it > 0 } ?: 0L
            }
            if (isPlaying) handler.postDelayed(this, 500)
        }
    }

    fun init(context: Context) {
        if (ready) return
        val app = context.applicationContext
        player = ExoPlayer.Builder(app).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
        }
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                handler.removeCallbacks(tick)
                if (playing) handler.post(tick)
            }

            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                ayah = player.currentMediaItemIndex + 1
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    durationMs = player.duration.takeIf { it > 0 } ?: 0L
                }
            }
        })
        ready = true
    }

    fun setReciter(context: Context, r: Reciter) {
        val current = surah
        reciter = r
        if (current != null) play(context, current, ayah - 1, keepPlaying = isPlaying)
    }

    fun play(context: Context, surahNumber: Int, startAyah: Int = 0, keepPlaying: Boolean = true) {
        init(context)
        // «اسمع سورة» on the home ticks itself the moment a surah actually starts playing.
        runCatching { com.qafost.nabd.data.Prefs(context).listenedDay = com.qafost.nabd.data.todayStamp() }
        val data = quran ?: return
        val chapter = data.chapter(surahNumber)
        val verses = data.versesOf(surahNumber)
        if (verses.isEmpty()) return
        surah = surahNumber
        val items = verses.indices.map { i ->
            MediaItem.Builder()
                .setUri(Downloads.uri(context, reciter, surahNumber, i + 1))
                .setMediaId("$surahNumber:${i + 1}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle("سورة ${chapter.name}")
                        .setArtist(reciter.name)
                        .setAlbumTitle("آية ${i + 1}")
                        .build(),
                )
                .build()
        }
        player.setMediaItems(items, startAyah.coerceIn(0, items.lastIndex), 0L)
        player.repeatMode = if (repeatSurah) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.setPlaybackSpeed(speed)
        player.prepare()
        if (keepPlaying) player.play()
        ayah = startAyah + 1
        context.applicationContext.startService(Intent(context, PlaybackService::class.java))
    }

    fun toggle() {
        if (!ready) return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun pause() {
        if (ready) player.pause()
    }

    fun next() {
        if (!ready) return
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    fun previous() {
        if (!ready) return
        if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
    }

    fun seekToAyah(index: Int) {
        if (!ready) return
        player.seekTo(index.coerceAtLeast(0), 0L)
    }

    fun updateSpeed(value: Float) {
        speed = value
        if (ready) player.setPlaybackSpeed(value)
    }

    fun toggleRepeat() {
        repeatSurah = !repeatSurah
        if (ready) player.repeatMode = if (repeatSurah) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    /** How far through the current surah we are, from the ayah actually playing. */
    fun progress(): Float {
        val data = quran ?: return 0f
        val s = surah ?: return 0f
        val count = data.versesOf(s).size.coerceAtLeast(1)
        val inAyah = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
        return ((ayah - 1 + inAyah) / count).coerceIn(0f, 1f)
    }

    /** Elapsed inside the surah, scaled to the measured surah duration. */
    fun elapsedSeconds(): Int {
        val data = quran ?: return 0
        val s = surah ?: return 0
        val total = data.durationOf(s) ?: return 0
        return (progress() * total).toInt()
    }
}

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        Playback.init(this)
        session = MediaSession.Builder(this, Playback.player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        Playback.pause()
        stopSelf()
    }

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }
}
