package com.qafost.nabd.updates

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class LatestRelease(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val pageUrl: String,
    val size: Long,
)

/**
 * In-app updates from the repository's own "latest release" endpoint, so the URL always points at
 * the newest release. The comparison is by versionCode; the release carries a small version.json
 * asset with the real versionCode because a tag alone cannot be trusted for that.
 */
object Updates {
    const val RELEASES_PAGE = "https://github.com/qafost/nabd/releases/latest"
    private const val API = "https://api.github.com/repos/qafost/nabd/releases/latest"

    /**
     * The APK and its version.json also live on a branch of the repository, served straight from
     * raw.githubusercontent.com. Some networks refuse the release-asset host, so this is tried
     * first and the release API is the fallback.
     */
    private const val MIRROR = "https://raw.githubusercontent.com/qafost/nabd/dl/dl"

    suspend fun latest(): LatestRelease? = withContext(Dispatchers.IO) {
        fromMirror() ?: fromRelease()
    }

    private fun fromMirror(): LatestRelease? = runCatching {
        val meta = JSONObject(get("$MIRROR/version.json"))
        val code = meta.optInt("versionCode", 0)
        if (code <= 0) return@runCatching null
        LatestRelease(
            versionCode = code,
            versionName = meta.optString("versionName", "$code"),
            apkUrl = absoluteApk(meta.optString("apk", "")),
            pageUrl = RELEASES_PAGE,
            size = meta.optLong("size", 0L),
        )
    }.getOrNull()

    private fun fromRelease(): LatestRelease? = runCatching {
            val root = JSONObject(get(API))
            val tag = root.optString("tag_name").removePrefix("v")
            val page = root.optString("html_url").ifBlank { RELEASES_PAGE }
            val assets = root.optJSONArray("assets") ?: return@runCatching null
            var apk: String? = null
            var meta: String? = null
            var size = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apk = asset.optString("browser_download_url")
                    size = asset.optLong("size", 0L)
                }
                if (name == "version.json") meta = asset.optString("browser_download_url")
            }
            if (apk.isNullOrBlank()) return@runCatching null
            var code = versionCodeFromTag(tag)
            var name = tag
            if (!meta.isNullOrBlank()) {
                val m = JSONObject(get(meta))
                code = m.optInt("versionCode", code)
                name = m.optString("versionName", name)
            }
            LatestRelease(code, name, absoluteApk(apk!!), page, size)
        }.getOrNull()

    /**
     * version.json carries a repo-relative path like "releases/1.11.26/nabd.apk"; a bare
     * URL(relative) has no protocol and every download failed with it. Resolve it here.
     */
    internal fun absoluteApk(path: String): String = when {
        path.startsWith("http://") || path.startsWith("https://") -> path
        path.isBlank() -> "$MIRROR/nabd.apk"
        else -> "https://raw.githubusercontent.com/qafost/nabd/main/" + path.trimStart('/')
    }

    suspend fun download(context: Context, latest: LatestRelease, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "updates").apply { mkdirs() }
            val target = File(dir, "nabd-${latest.versionName}.apk")
            if (target.exists()) target.delete()
            val conn = URL(latest.apkUrl).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 20000
            conn.readTimeout = 60000
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var read = 0L
                    var lastPercent = -1
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        read += n
                        if (total > 0) {
                            val percent = (read * 100 / total).toInt()
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent / 100f)
                            }
                        }
                    }
                }
            }
            conn.disconnect()
            if (latest.size > 0 && target.length() != latest.size) {
                target.delete()
                throw java.io.IOException("size mismatch: ${target.length()} != ${latest.size}")
            }
            if (target.length() < 1024 * 1024) {
                target.delete()
                throw java.io.IOException("file too small")
            }
            target
        }

    /** v1.3 -> 103, used only when a release has no version.json asset. */
    internal fun versionCodeFromTag(tag: String): Int {
        val clean = tag.removePrefix("v")
        val parts = clean.split(".")
        val major = parts.getOrNull(0)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        val minor = parts.getOrNull(1)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        return major * 100 + minor
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openReleasePage(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 20000
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("User-Agent", "nabd-android")
        val text = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        return text
    }
}
