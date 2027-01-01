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
    const val CHANNEL_FALLBACK = "adhan_fallback"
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
        if (manager.getNotificationChannel(CHANNEL_FALLBACK) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_FALLBACK, "أذان (احتياطي)", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "بيشتغل لو النظام رفض يشغّل خدمة الأذان في الخلفية"
                    setSound(
                        android.net.Uri.parse("android.resource://" + context.packageName + "/" + R.raw.adhan_1),
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    enableVibration(true)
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

    /**
     * المواقيت محسوبة **من جديد** للساعة دي ولليوم المطلوب: المكان المحفوظ + طريقة الحساب + ضبط
     * الدقايق، بحساب فلكي محلي. مفيش نص محفوظ من يوم قديم بيتستخدم في التسليح تاني.
     */
    fun computeTimes(context: Context, prefs: Prefs, dayOffset: Int): Map<String, String> {
        val place = runCatching { com.qafost.nabd.data.Places.saved(context) }.getOrNull()
        val lat = place?.lat ?: 30.0444
        val lon = place?.lon ?: 31.2357
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
        val raw = runCatching {
            com.qafost.nabd.data.PrayerCalc.times(
                cal, lat, lon,
                com.qafost.nabd.data.PrayerCalc.params(prefs.calcMethod, prefs.asrSchool),
            )
        }.getOrNull() ?: return emptyMap()
        return raw.mapValues { (key, time) -> shift(time, prefs.tune(key)) }
    }

    /** "HH:MM" مزحزح بعدد دقايق (سالب أو موجب) — للضبط اليدوي. */
    fun shift(time: String, minutes: Int): String {
        if (minutes == 0) return time
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return time
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return time
        val total = (((h * 60 + m + minutes) % 1440) + 1440) % 1440
        return "%02d:%02d".format(total / 60, total % 60)
    }

    /** هل النظام سامح لنا بمنبهات دقيقة؟ (أندرويد ١٢+ لازم يسأله) */
    fun exactAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return runCatching { manager.canScheduleExactAlarms() }.getOrDefault(false)
    }

    /** هل التطبيق مستثنى من توفير البطارية؟ (شاومي/أوبو/فيفو بيمنعوا الأذان من غيره) */
    fun batteryAllowed(context: Context): Boolean {
        val pm = context.getSystemService(android.os.PowerManager::class.java) ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)
    }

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
        val prefs = runCatching { Prefs(context) }.getOrNull()
        val now = Calendar.getInstance()
        val current = System.currentTimeMillis()
        for (dayOffset in 0..1) {
            // الأوقات بتتحسب من جديد للنهارده وبكرة — مش من النص اللي جاي من الشبكة ولا المحفوظ
            val fresh = if (prefs == null) emptyMap() else computeTimes(context, prefs, dayOffset)
            day.times.filter { it.key != "sunrise" && enabled.contains(it.key) }.forEach { prayer ->
                val time = fresh[prayer.key] ?: prayer.time
                val at = atMillis(now, time, dayOffset)
                if (at > current) {
                    arm(context, prayer.key, prayer.name, time, KIND_ADHAN, dayOffset, at)
                }
                if (wantsPreAlert(prayer.key, preAlert)) {
                    val pre = at - PRE_MS
                    if (pre > current) {
                        arm(context, prayer.key, prayer.name, time, KIND_PRE, dayOffset, pre)
                    }
                }
            }
        }
    }

    private const val SP = "nabd_alarms"

    /** آخر منبه اتظبط فعليًا — بيتكتب بعد ما AlarmManager يقبل الطلب، مش قبله. */
    fun recordArmed(context: Context, label: String, atMillis: Long) {
        context.getSharedPreferences(SP, Context.MODE_PRIVATE).edit()
            .putLong("last_armed_at", atMillis)
            .putString("last_armed_label", label)
            .apply()
    }

    /** آخر أذان وصل فعليًا (الريسيفر اتنادى). */
    fun recordFired(context: Context, label: String) {
        context.getSharedPreferences(SP, Context.MODE_PRIVATE).edit()
            .putLong("last_fired_at", System.currentTimeMillis())
            .putString("last_fired_label", label)
            .apply()
    }

    /** فحص ذاتي صادق: إيه اللي اتظبط، إيه اللي وصل، وإيه الجاي — عشان اليوزر يشوف مش يخمّن. */
    data class Health(
        val exactOk: Boolean,
        val batteryOk: Boolean,
        val lastArmedLabel: String?,
        val lastArmedAt: Long,
        val lastFiredLabel: String?,
        val lastFiredAt: Long,
        val nextLabel: String?,
        val nextAt: Long,
    )

    fun health(context: Context, prefs: Prefs): Health {
        val sp = context.getSharedPreferences(SP, Context.MODE_PRIVATE)
        var nextLabel: String? = null
        var nextAt = 0L
        val now = System.currentTimeMillis()
        for (offset in 0..1) {
            val times = runCatching { computeTimes(context, prefs, offset) }.getOrDefault(emptyMap())
            times.filter { it.key != "sunrise" }.forEach { (key, time) ->
                val at = atMillis(Calendar.getInstance(), time, offset)
                if (at > now && (nextAt == 0L || at < nextAt)) {
                    nextAt = at
                    nextLabel = "${arabicName(key)} $time"
                }
            }
        }
        return Health(
            exactOk = exactAllowed(context),
            batteryOk = batteryAllowed(context),
            lastArmedLabel = sp.getString("last_armed_label", null),
            lastArmedAt = sp.getLong("last_armed_at", 0L),
            lastFiredLabel = sp.getString("last_fired_label", null),
            lastFiredAt = sp.getLong("last_fired_at", 0L),
            nextLabel = nextLabel,
            nextAt = nextAt,
        )
    }

    private fun arabicName(key: String): String = when (key) {
        "fajr" -> "الفجر"
        "dhuhr" -> "الظهر"
        "asr" -> "العصر"
        "maghrib" -> "المغرب"
        "isha" -> "العشاء"
        else -> "الشروق"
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
        val armed = runCatching {
            if (exact) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            } else {
                // من غير إذن المنبهات الدقيقة، setExact بترمي SecurityException على أندرويد ١٢+،
                // فبنروح على setAndAllowWhileIdle اللي بيشتغل بس ممكن يتأخر دقايق.
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
            }
        }.isSuccess
        if (armed && kind == KIND_ADHAN) {
            recordArmed(context, "$name $time", atMillis)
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

        // إعادة التسليح: بنحسب المواقيت من جديد (النهارده + بكره) بدل نص الساعة القديم،
        // فالأذان بيفضل في وقته حتى لو التطبيق مقفول أسابيع أو الساعة/التوقيت اتغيّروا.
        runCatching { prefs?.let { PrayerAlarms.reschedule(context, PrayerAlarms.savedDay(context), it) } }
        // والوقت اللي بيظهر في التنبيه هو الوقت المحسوب دلوقتي، مش اللي اتسجّل وقت التسليح
        val shown = prefs?.let { PrayerAlarms.computeTimes(context, it, 0)[key] } ?: time

        if (kind != PrayerAlarms.KIND_PRE) {
            PrayerAlarms.recordFired(context, "$name $shown")
        }

        if (kind == PrayerAlarms.KIND_PRE) {
            Notices.show(
                context,
                id = 1000 + PrayerAlarms.requestCode(key, kind, 0),
                channel = PrayerAlarms.CHANNEL_PRE,
                title = "قبل أذان $name بـ٥ دقايق",
                text = "الأذان $shown — فاضل ٥ دقايق، جهّز نفسك",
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
                text = "حان الآن وقت صلاة $name — $shown",
                openAdhan = key,
            )
        } else {
            AdhanService.start(context, name, shown, sound, key)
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
    /** آخر حل: تنبيه بصوت الأذان نفسه، لو النظام رفض تشغيل الخدمة في الخلفية. */
    fun showWithSound(context: Context, id: Int, title: String, text: String, openAdhan: String? = null) {
        show(context, id, PrayerAlarms.CHANNEL_FALLBACK, title, text, openAdhan)
    }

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
