package com.qafost.nabd.updates

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qafost.nabd.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Watches for a newer release: checks when the app opens and every six hours while it runs, shows
 * an in-app bar, downloads with progress, checks the downloaded file is signed by this app's own
 * key, and only then opens the installer. A failed check never blocks or interrupts anything.
 */
object UpdateCenter {
    private const val SIX_HOURS = 6L * 60L * 60L * 1000L

    var latest by mutableStateOf<LatestRelease?>(null)
        private set
    var progress by mutableStateOf<Float?>(null)
        private set
    var status by mutableStateOf("")
        private set
    var checking by mutableStateOf(false)
        private set

    private var lastCheckAt = 0L

    fun isNewer(candidate: LatestRelease, installed: Int = BuildConfig.VERSION_CODE): Boolean =
        candidate.versionCode > installed

    suspend fun check(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastCheckAt < SIX_HOURS) return
        lastCheckAt = now
        checking = true
        val found = runCatching { Updates.latest() }.getOrNull()
        checking = false
        latest = if (found != null && isNewer(found)) found else null
    }

    suspend fun downloadAndInstall(context: Context) {
        val target = latest ?: return
        if (progress != null) return
        progress = 0f
        status = "جارٍ تنزيل ${target.versionName}…"
        val attempt = runCatching {
            Updates.download(context, target) { p -> progress = p }
        }
        val file = attempt.getOrNull()
        if (file == null) {
            progress = null
            status = "التنزيل فشل — " + reason(attempt.exceptionOrNull())
            return
        }
        val trusted = withContext(Dispatchers.IO) { signatureMatches(context, file) }
        if (!trusted) {
            runCatching { file.delete() }
            progress = null
            status = "الملف اللي نزل مش موقّع بنفس مفتاح التطبيق — اتمسح"
            return
        }
        progress = null
        status = ""
        val started = runCatching { Updates.install(context, file) }.isSuccess
        if (!started) status = "الملف جاهز — افتح التسطيب من الإشعار"
    }

    /** رسالة مفهومة بدل «جرب تاني» اللي مش بتقول حاجة. */
    private fun reason(error: Throwable?): String {
        val text = (error?.message ?: "").lowercase()
        return when {
            error is java.net.UnknownHostException -> "مفيش اتصال بالنت"
            error is java.net.SocketTimeoutException -> "الاتصال بطيء — جرّب تاني"
            error is java.net.MalformedURLException -> "رابط التحديث غلط"
            text.contains("404") -> "ملف التحديث مش موجود على السيرفر"
            text.contains("size mismatch") -> "الملف ناقص — نزّله تاني"
            text.contains("too small") -> "الملف اللي نزل مش صالح"
            else -> "جرّب تاني" + (error?.message?.let { " · $it" } ?: "")
        }
    }

    /**
     * True only when the downloaded file carries exactly the certificate the installed app is
     * signed with, so a tampered or swapped APK never reaches the installer.
     */
    fun signatureMatches(context: Context, file: File): Boolean = runCatching {
        val manager = context.packageManager
        val archive = manager.getPackageArchiveInfo(
            file.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES,
        ) ?: return false
        if (archive.packageName != context.packageName) return false
        val downloaded = certificates(archive)
        val installed = certificates(manager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES))
        downloaded.isNotEmpty() && downloaded == installed
    }.getOrDefault(false)

    @Suppress("DEPRECATION")
    private fun certificates(info: android.content.pm.PackageInfo): Set<String> {
        val signers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners
        } else {
            info.signatures
        } ?: return emptySet()
        return signers.map { sha256(it.toByteArray()) }.toSet()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
