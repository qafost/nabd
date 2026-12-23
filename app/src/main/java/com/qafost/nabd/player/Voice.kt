package com.qafost.nabd.player

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qafost.nabd.data.Prefs

/**
 * The recorded voice lines that ship inside the APK (assets/voice/f*.wav and m*.wav).
 * Nothing here touches the network, and nothing plays unless a screen asks for it.
 */
object Voice {

    /** True while a line is actually playing — the blob uses it to switch to its talking state. */
    var speaking by mutableStateOf(false)
        private set

    private var player: MediaPlayer? = null
    private var last: String? = null
    private var lastAt = 0L

    fun play(context: Context, name: String) {
        stop()
        runCatching {
            context.assets.openFd("voice/$name.wav").use { afd ->
                val mp = MediaPlayer()
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                mp.prepare()
                mp.setOnCompletionListener { speaking = false }
                mp.setOnErrorListener { _, _, _ -> speaking = false; true }
                mp.start()
                speaking = true
                player = mp
            }
        }
    }

    fun stop() {
        runCatching { player?.let { if (it.isPlaying) it.stop(); it.release() } }
        player = null
        speaking = false
    }

    fun isOn(gender: String): Boolean = gender != "off"

    /** Which recorded line explains each screen: 2 = welcome/home, 3 = prayer, 4 = Quran+adhkar, 5 = adhan+settings. */
    private fun clipFor(key: String): String? = when (key) {
        "home" -> "2"
        "prayer", "qibla" -> "3"
        "quran", "reader", "library", "adhkar", "tasbih", "dua" -> "4"
        "settings" -> "5"
        else -> null
    }

    /**
     * The companion explains a screen the first time the user opens it, and again whenever the
     * floating button asks. The same line never plays twice in a row within a few seconds.
     */
    fun explain(context: Context, prefs: Prefs, key: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        val name = decide(prefs, key, force, now, last, lastAt) ?: return
        play(context, name)
        last = name
        lastAt = now
        prefs.markHeard(key)
    }

    /**
     * The rule behind [explain], kept pure so it can be tested: which line (if any) should play now.
     * Null when the voice is off, the screen was already explained, or the same line just played —
     * so the app never repeats itself back to back.
     */
    fun decide(
        prefs: Prefs,
        key: String,
        force: Boolean,
        now: Long,
        lastPlayed: String?,
        lastPlayedAt: Long,
    ): String? {
        if (!prefs.voiceOn) return null
        val gender = prefs.voiceGender
        if (!isOn(gender)) return null
        if (!force && prefs.heard(key)) return null
        val clip = clipFor(key) ?: return null
        val name = (if (gender == "male") "m" else "f") + clip
        if (name == lastPlayed && now - lastPlayedAt < 6000) return null
        return name
    }

    fun sampleFile(gender: String): String = if (gender == "male") "m2" else "f2"
}
