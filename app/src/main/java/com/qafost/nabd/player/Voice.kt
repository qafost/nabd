package com.qafost.nabd.player

import android.content.Context
import android.media.MediaPlayer

/**
 * Plays the recorded voice lines that ship inside the APK (assets/voice/f*.wav and m*.wav).
 * Nothing here touches the network, and nothing plays unless a screen explicitly asks for it.
 */
object Voice {

    private var player: MediaPlayer? = null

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

    /** File for a tour step (1..3 = prayer, quran+adhkar, adhan+settings) in the chosen voice. */
    fun stepFile(gender: String, step: Int): String =
        (if (gender == "male") "m" else "f") + (step + 2)

    /** The sample line used by the settings "اسمعني" button. */
    fun sampleFile(gender: String): String = if (gender == "male") "m2" else "f2"

    fun isOn(gender: String): Boolean = gender != "off"
}
