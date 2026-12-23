package com.qafost.nabd.player

import android.content.Context
import android.media.MediaPlayer
import com.qafost.nabd.data.Prefs

/**
 * The recorded voice lines that ship inside the APK (assets/voice/f*.wav and m*.wav).
 * Nothing here touches the network, and nothing plays unless a screen asks for it.
 */
object Voice {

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
                mp.start()
                player = mp
            }
        }
    }

    fun stop() {
        runCatching { player?.let { if (it.isPlaying) it.stop(); it.release() } }
        player = null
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
        if (!prefs.voiceOn) return
        val gender = prefs.voiceGender
        if (!isOn(gender)) return
        if (!force && prefs.heard(key)) return
        val clip = clipFor(key) ?: return
        val name = (if (gender == "male") "m" else "f") + clip
        val now = System.currentTimeMillis()
        if (!force && name == last && now - lastAt < 6000) return
        play(context, name)
        last = name
        lastAt = now
        prefs.markHeard(key)
    }

    fun sampleFile(gender: String): String = if (gender == "male") "m2" else "f2"
}
