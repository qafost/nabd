package com.qafost.nabd.updates

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.qafost.nabd.BuildConfig
import com.qafost.nabd.MainActivity
import com.qafost.nabd.R
import java.util.concurrent.TimeUnit

/**
 * Looks for a newer release every six hours even when the app is closed, and leaves a notification
 * so the update is one tap away. Anything that goes wrong here is swallowed: the app keeps working.
 */
class UpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val found = runCatching { Updates.latest() }.getOrNull() ?: return Result.success()
        if (found.versionCode <= BuildConfig.VERSION_CODE) return Result.success()
        runCatching { notify(applicationContext, found) }
        return Result.success()
    }

    companion object {
        private const val WORK = "nabd_update_check"
        private const val CHANNEL = "updates"

        fun schedule(context: Context) {
            runCatching {
                val request = PeriodicWorkRequestBuilder<UpdateWorker>(6, TimeUnit.HOURS).build()
                WorkManager.getInstance(context)
                    .enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
            }
        }

        fun notify(context: Context, latest: LatestRelease) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                manager.getNotificationChannel(CHANNEL) == null
            ) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL, "تحديثات التطبيق", NotificationManager.IMPORTANCE_DEFAULT),
                )
            }
            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_adhan)
                .setContentTitle("في تحديث جديد لنبض ${latest.versionName}")
                .setContentText("اضغط عشان تحدّث التطبيق")
                .setAutoCancel(true)
                .setContentIntent(open)
                .build()
            runCatching { manager.notify(7001, notification) }
        }
    }
}
