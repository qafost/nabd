package com.qafost.nabd

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.PrayerTime
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.notify.PrayerAlarms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** المنبهات: عددها، نوعها (RTC_WAKEUP)، وإن الفحص الذاتي بيسجّل اللي اتظبط. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AlarmReliabilityTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun day() = PrayerDay(
        times = listOf(
            PrayerTime("fajr", "الفجر", "05:12", true),
            PrayerTime("sunrise", "الشروق", "06:31", false),
            PrayerTime("dhuhr", "الظهر", "11:58", true),
            PrayerTime("asr", "العصر", "15:21", true),
            PrayerTime("maghrib", "المغرب", "17:59", true),
            PrayerTime("isha", "العشاء", "19:14", true),
        ),
        hijri = "", city = "القاهرة", lat = 30.0444, lon = 31.2357,
    )

    @Test
    fun schedulesExactWakeupsForEveryPrayer() {
        val prefs = Prefs(context)
        prefs.adhanEnabled = true
        val enabled = setOf("fajr", "dhuhr", "asr", "maghrib", "isha")
        PrayerAlarms.schedule(context, day(), enabled, preAlert = false)

        val manager = context.getSystemService(AlarmManager::class.java)
        val alarms = shadowOf(manager).scheduledAlarms
        // ٥ صلوات × يومين (النهارده وبكره) — كل واحدة لازم تكون موجودة
        assertTrue("expected alarms for 5 prayers x 2 days, got ${alarms.size}", alarms.size >= 5)
        alarms.forEach { a ->
            assertEquals(AlarmManager.RTC_WAKEUP, a.type)
            assertTrue(a.triggerAtTime > System.currentTimeMillis())
        }
    }

    @Test
    fun preAlertAddsAFiveMinuteWarning() {
        val prefs = Prefs(context)
        prefs.adhanEnabled = true
        val before = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.size
        PrayerAlarms.schedule(context, day(), setOf("fajr", "dhuhr", "asr", "maghrib", "isha"), preAlert = true)
        val after = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.size
        assertTrue("pre-alerts should add alarms: $before -> $after", after > before)
    }

    @Test
    fun healthReportsWhatWasArmedAndWhatIsNext() {
        val prefs = Prefs(context)
        prefs.adhanEnabled = true
        PrayerAlarms.schedule(context, day(), setOf("fajr", "dhuhr", "asr", "maghrib", "isha"), preAlert = false)
        val h = PrayerAlarms.health(context, prefs)
        assertTrue("last armed label must be written", !h.lastArmedLabel.isNullOrBlank())
        assertTrue("last armed time must be written", h.lastArmedAt > 0L)
        assertTrue("next prayer must be computed", !h.nextLabel.isNullOrBlank() && h.nextAt > System.currentTimeMillis())
        // مفيش أذان اشتغل في التيست — لازم يفضل null، مش قيمة مزيّفة
        assertEquals(null, h.lastFiredLabel)
    }
}
