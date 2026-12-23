package com.qafost.nabd.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.qafost.nabd.MainActivity
import com.qafost.nabd.R
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Morning and evening adhkar reminders, scheduled daily with WorkManager. */
object AdhkarNotifications {
    private const val CHANNEL = "adhkar"
    private const val MORNING_WORK = "adhkar_morning"
    private const val EVENING_WORK = "adhkar_evening"

    fun channel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "أذكار الصباح والمساء", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
    }

    fun schedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        wm.cancelUniqueWork(MORNING_WORK)
        wm.cancelUniqueWork(EVENING_WORK)
        if (!enabled) return
        channel(context)
        wm.enqueueUniquePeriodicWork(MORNING_WORK, ExistingPeriodicWorkPolicy.UPDATE, request(false, 6, 0))
        wm.enqueueUniquePeriodicWork(EVENING_WORK, ExistingPeriodicWorkPolicy.UPDATE, request(true, 17, 30))
    }

    private fun request(evening: Boolean, hour: Int, minute: Int): androidx.work.PeriodicWorkRequest {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1)
        return PeriodicWorkRequestBuilder<AdhkarWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(target.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("evening" to evening))
            .build()
    }
}

class AdhkarWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val evening = inputData.getBoolean("evening", false)
        val context = applicationContext
        AdhkarNotifications.channel(context)
        val open = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, "adhkar")
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(if (evening) "أذكار المساء" else "أذكار الصباح")
            .setContentText(if (evening) "وقت أذكار المساء — اضغط للقراءة" else "وقت أذكار الصباح — اضغط للقراءة")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(if (evening) 21 else 20, notification)
        return Result.success()
    }
}
