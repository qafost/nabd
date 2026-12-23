package com.qafost.nabd.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.qafost.nabd.MainActivity
import com.qafost.nabd.R
import com.qafost.nabd.data.PrayerDay
import java.util.Calendar

/** One alarm per prayer time, a notification with the phone's notification sound when it fires. */
object PrayerAlarms {
    private const val CHANNEL = "adhan"

    fun channel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL) == null) {
            val channel = NotificationChannel(CHANNEL, "الأذان", NotificationManager.IMPORTANCE_HIGH)
            channel.description = "تنبيه وقت الصلاة"
            manager.createNotificationChannel(channel)
        }
    }

    fun schedule(context: Context, day: PrayerDay, enabled: Set<String>) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        day.times.filter { it.key != "sunrise" && enabled.contains(it.key) }.forEach { prayer ->
            val parts = prayer.time.split(":")
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, parts[0].toInt())
                set(Calendar.MINUTE, parts[1].toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= System.currentTimeMillis()) return@forEach
            val intent = Intent(context, PrayerReceiver::class.java).apply {
                putExtra("name", prayer.name)
                putExtra("time", prayer.time)
                putExtra("key", prayer.key)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                prayer.key.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pending)
            }
        }
    }
}

class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val time = intent.getStringExtra("time") ?: ""
        PrayerAlarms.channel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, "adhan")
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle("الأذان · $name")
            .setContentText("حان الآن وقت صلاة $name — $time")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(name.hashCode(), notification)
    }
}
