package com.qafost.nabd.data

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Surah downloads: every ayah of the surah is fetched once and then played from the phone. */
object Downloads {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val progress = mutableStateMapOf<Int, Float>()
    val downloading = mutableStateMapOf<Int, Boolean>()

    private fun dir(context: Context, reciter: Reciter, surah: Int): File =
        File(context.filesDir, "audio/${reciter.id}/$surah")

    fun isDownloaded(context: Context, reciter: Reciter, surah: Int): Boolean {
        val d = dir(context, reciter, surah)
        val count = d.listFiles()?.count { it.length() > 0 } ?: 0
        return count > 0
    }

    fun downloadedSurahs(context: Context, reciter: Reciter): List<Int> {
        val root = File(context.filesDir, "audio/${reciter.id}")
        return root.listFiles()?.filter { it.isDirectory && (it.listFiles()?.isNotEmpty() == true) }
            ?.mapNotNull { it.name.toIntOrNull() }?.sorted() ?: emptyList()
    }

    fun localFile(context: Context, reciter: Reciter, surah: Int, ayah: Int): File =
        File(dir(context, reciter, surah), "%03d.mp3".format(ayah))

    fun uri(context: Context, reciter: Reciter, surah: Int, ayah: Int): String {
        val f = localFile(context, reciter, surah, ayah)
        return if (f.exists() && f.length() > 0) f.toURI().toString() else Reciters.ayahUrl(reciter, surah, ayah)
    }

    fun start(context: Context, reciter: Reciter, surah: Int, ayahCount: Int) {
        if (downloading[surah] == true) return
        downloading[surah] = true
        progress[surah] = 0f
        scope.launch {
            val d = dir(context, reciter, surah)
            d.mkdirs()
            var done = 0
            for (a in 1..ayahCount) {
                val target = localFile(context, reciter, surah, a)
                if (target.exists() && target.length() > 0) {
                    done++
                    continue
                }
                runCatching {
                    val conn = URL(Reciters.ayahUrl(reciter, surah, a)).openConnection() as HttpURLConnection
                    conn.connectTimeout = 20000
                    conn.readTimeout = 30000
                    conn.inputStream.use { input -> target.outputStream().use { input.copyTo(it) } }
                    conn.disconnect()
                }
                done++
                withContext(Dispatchers.Main) { progress[surah] = done.toFloat() / ayahCount }
            }
            withContext(Dispatchers.Main) {
                downloading[surah] = false
                progress[surah] = 1f
            }
        }
    }

    fun remove(context: Context, reciter: Reciter, surah: Int) {
        dir(context, reciter, surah).deleteRecursively()
        progress.remove(surah)
    }
}
