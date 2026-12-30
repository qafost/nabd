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
import com.qafost.nabd.data.PrayerTime

import com.qafost.nabd.data.Prefs
import java.util.Calendar
/** أيقونة التطبيق الملوّنة كـlarge icon — نفس الشكل على أندرويد ٨ و١٢ و١٤. */
internal fun largeIcon(context: android.content.Context): android.graphics.Bitmap? = runCatching {
    android.graphics.BitmapFactory.decodeResource(context.resources, R.mipmap.ic_launcher)
}.getOrNull()

/**
 * One exact alarm per prayer time, plus one five minutes before each of them. Every alarm is
 * armed for today and for the same clock time tomorrow, and each alarm that fires arms itself
 * again a day later, so the call to prayer keeps coming on a phone that is never opened.
 */
object PrayerAlarms {
    const val CHANNEL = "adhan"
    const val CHANNEL_PRE = "adhan_pre"
    const val CHANNEL_PLAY = "adhan_play"
    const val PRE_MS = 5L * 60L * 1000L
    const val DAY_MS = 24L * 60L * 60L * 1000L
    const val KIND_ADHAN = "adhan"
    const val KIND_PRE = "pre"

    fun channels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه وقت الصلاة"
                },
            )
        }
        if (manager.getNotificationChannel(CHANNEL_PRE) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_PRE, "قبل الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه خمس دقايق قبل الأذان"
                },
            )
        }
        if (manager.getNotificationChannel(CHANNEL_PLAY) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_PLAY, "تشغيل الأذان", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "الشريط اللي بيشتغل مع صوت الأذان"
                    setSound(null, null)
                },
            )
        }
    }

    /** [time] as wall clock on the day of [now], moved [dayOffset] days forward. */
    fun atMillis(now: Calendar, time: String, dayOffset: Int): Long {
        val parts = time.split(":")
        if (parts.size < 2) return 0L
        val hour = parts[0].toIntOrNull() ?: return 0L
        val minute = parts[1].toIntOrNull() ?: return 0L
        val cal = now.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Stable per prayer, kind and day slot, so re-scheduling replaces an alarm instead of stacking. */
    fun requestCode(key: String, kind: String, dayOffset: Int): Int =
        31 * (31 * key.hashCode() + kind.hashCode()) + dayOffset

    /** Every prayer that has an adhan gets the five-minute warning; sunrise has none. */
    fun wantsPreAlert(key: String, preAlert: Boolean): Boolean =
        preAlert && key != "sunrise"

    /** The day we armed, kept on disk so a reboot can arm it again without the network. */
    fun saveTimes(context: Context, day: PrayerDay) {
        val line = day.times.joinToString("|") { "${it.key},${it.name},${it.time},${it.adhan}" }
        context.getSharedPreferences("nabd_alarms", Context.MODE_PRIVATE)
            .edit().putString("times", line).commit()
    }

    fun savedDay(context: Context): PrayerDay? {
        val line = context.getSharedPreferences("nabd_alarms", Context.MODE_PRIVATE)
            .getString("times", null) ?: return null
        val times = line.split("|").mapNotNull { part ->
            val bits = part.split(",")
            if (bits.size < 4) return@mapNotNull null
            PrayerTime(bits[0], bits[1], bits[2], bits[3].toBoolean())
        }
        if (times.isEmpty()) return null
        return PrayerDay(times, "", "", 0.0, 0.0)
    }

    fun schedule(context: Context, day: PrayerDay, enabled: Set<String>, preAlert: Boolean) {
        channels(context)
        saveTimes(context, day)
        val now = Calendar.getInstance()
        val current = System.currentTimeMillis()
        day.times.filter { it.key != "sunrise" && enabled.contains(it.key) }.forEach { prayer ->
            for (dayOffset in 0..1) {
                val at = atMillis(now, prayer.time, dayOffset)
                if (at > current) {
                    arm(context, prayer.key, prayer.name, prayer.time, KIND_ADHAN, dayOffset, at)
                }
                if (wantsPreAlert(prayer.key, preAlert)) {
                    val pre = at - PRE_MS
                    if (pre > current) {
                        arm(context, prayer.key, prayer.name, prayer.time, KIND_PRE, dayOffset, pre)
                    }
                }
            }
        }
    }

    /** Arm everything the current settings ask for, or clear it all when the adhan is off. */
    fun reschedule(context: Context, day: PrayerDay?, prefs: Prefs) {
        if (day == null) return
        if (!prefs.adhanEnabled) {
            cancelAll(context)
            return
        }
        val enabled = day.times.filter { prefs.adhanOn(it.key) }.map { it.key }.toSet()
        schedule(context, day, enabled, prefs.adhanPre)
    }

    fun cancelAll(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha").forEach { key ->
            listOf(KIND_ADHAN, KIND_PRE).forEach { kind ->
                for (dayOffset in 0..1) {
                    val intent = Intent(context, PrayerReceiver::class.java)
                    val pending = PendingIntent.getBroadcast(
                        context,
                        requestCode(key, kind, dayOffset),
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    runCatching { manager.cancel(pending) }
                    runCatching { pending.cancel() }
                }
            }
        }
    }

    fun arm(
        context: Context,
        key: String,
        name: String,
        time: String,
        kind: String,
        dayOffset: Int,
        atMillis: Long,
    ) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, PrayerReceiver::class.java).apply {
            putExtra("key", key)
            putExtra("name", name)
            putExtra("time", time)
            putExtra("kind", kind)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode(key, kind, dayOffset),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()
        runCatching {
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            }
        }
    }
}

class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val key = intent.getStringExtra("key") ?: return
        val time = intent.getStringExtra("time") ?: ""
        val kind = intent.getStringExtra("kind") ?: PrayerAlarms.KIND_ADHAN
        PrayerAlarms.channels(context)
        val prefs = runCatching { Prefs(context) }.getOrNull()

        // Chain: the same alarm again a day later, so a phone that is never opened keeps calling.
        val next = PrayerAlarms.atMillis(Calendar.getInstance(), time, 1)
        if (next > System.currentTimeMillis()) {
            PrayerAlarms.arm(context, key, name, time, kind, 1, next)
        }

        if (kind == PrayerAlarms.KIND_PRE) {
            Notices.show(
                context,
                id = 1000 + PrayerAlarms.requestCode(key, kind, 0),
                channel = PrayerAlarms.CHANNEL_PRE,
                title = "قبل أذان $name بـ٥ دقايق",
                text = "الأذان $time — فاضل ٥ دقايق، جهّز نفسك",
            )
            return
        }

        val sound = prefs?.adhanSound ?: "1"
        if (sound == "off") {
            Notices.show(
                context,
                id = 2000 + PrayerAlarms.requestCode(key, kind, 0),
                channel = PrayerAlarms.CHANNEL,
                title = "الأذان · $name",
                text = "حان الآن وقت صلاة $name — $time",
                openAdhan = key,
            )
        } else {
            AdhanService.start(context, name, time, sound, key)
        }
    }
}

/** After a reboot or an update the alarms are gone, so put them back from the saved day. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val prefs = runCatching { Prefs(context) }.getOrNull() ?: return
        if (!prefs.adhanEnabled) return
        val day = PrayerAlarms.savedDay(context) ?: return
        PrayerAlarms.reschedule(context, day, prefs)
    }
}

/**
 * تغيير التوقيت أو تعديل ساعة الجهاز بيخلّي المواعيد القديمة غلط: نعيد الجدولة فورًا.
 */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_DATE_CHANGED
        ) return
        val prefs = runCatching { Prefs(context) }.getOrNull() ?: return
        val day = PrayerAlarms.savedDay(context) ?: return
        runCatching { PrayerAlarms.reschedule(context, day, prefs) }
    }
}

/** Small shared helper for the adhan and pre-adhan notifications. */
object Notices {
    /**
     * [openAdhan] is the prayer key when this notice is the call itself: the notification then
     * carries a full-screen intent, so the phone wakes and نبض opens on its own at adhan time,
     * even from the lock screen.
     */
    fun show(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        openAdhan: String? = null,
    ) {
        val target = Intent(context, MainActivity::class.java).apply {
            if (openAdhan != null) putExtra(MainActivity.EXTRA_OPEN_ADHAN, openAdhan)
        }
        val open = PendingIntent.getActivity(
            context,
            if (openAdhan == null) 0 else 7,
            target,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, channel)
            // أيقونة صغيرة مونوكروم (شرط أندرويد) + أيقونة التطبيق الملوّنة كبيرة على اليمين
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setLargeIcon(largeIcon(context))
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(if (openAdhan == null) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(open)
        if (openAdhan != null) {
            // الشاشة الكاملة للجهاز المقفول بس — أندرويد مش بيسمح بيها والتطبيق مفتوح.
            val locked = (context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager)
                ?.isKeyguardLocked == true
            if (locked) {
                builder.setFullScreenIntent(open, true)
            } else {
                val art = largeIcon(context)
                if (art != null) {
                    builder.setStyle(NotificationCompat.BigPictureStyle().bigPicture(art))
                }
            }
            // If the system shows the notice instead of the screen, one tap opens it.
            builder.addAction(0, "افتح شاشة الأذان", open)
        }
        val notification = builder.build()
        runCatching {
            context.getSystemService(NotificationManager::class.java)?.notify(id, notification)
        }
    }
}
