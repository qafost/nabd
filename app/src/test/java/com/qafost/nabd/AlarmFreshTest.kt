package com.qafost.nabd

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.PrayerCalc
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.notify.PrayerAlarms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

/**
 * الأذان بيتسلّح من وقت محسوب دلوقتي، مش من نص محفوظ من يوم قديم — الاختبارات دي بتثبّت ده.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AlarmFreshTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun manualTuningShiftsAcrossMidnight() {
        assertEquals("05:15", PrayerAlarms.shift("05:12", 3))
        assertEquals("05:07", PrayerAlarms.shift("05:12", -5))
        assertEquals("00:03", PrayerAlarms.shift("23:58", 5))
        assertEquals("23:57", PrayerAlarms.shift("00:02", -5))
        assertEquals("05:12", PrayerAlarms.shift("05:12", 0))
    }

    @Test
    fun freshTimesMatchTheOfflineCalculationForToday() {
        val prefs = Prefs(ctx)
        val fresh = PrayerAlarms.computeTimes(ctx, prefs, 0)
        val cal = Calendar.getInstance()
        val raw = PrayerCalc.times(cal, 30.0444, 31.2357, PrayerCalc.params(prefs.calcMethod, prefs.asrSchool))
        listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha").forEach { key ->
            assertEquals("$key is computed, not remembered", raw[key], fresh[key])
        }
    }

    @Test
    fun tomorrowIsRecomputedAndIsNotJustACopy() {
        val prefs = Prefs(ctx)
        val today = PrayerAlarms.computeTimes(ctx, prefs, 0)
        val tomorrow = PrayerAlarms.computeTimes(ctx, prefs, 1)
        assertTrue(today.isNotEmpty())
        assertTrue(tomorrow.isNotEmpty())
        // بكره بيتحسب لبكره فعلاً (نفس الحساب الفلكي ليوم مختلف)، مش نسخة من نص النهارده
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val raw = PrayerCalc.times(cal, 30.0444, 31.2357, PrayerCalc.params(prefs.calcMethod, prefs.asrSchool))
        listOf("fajr", "dhuhr", "maghrib", "isha").forEach { key ->
            assertEquals("$key for tomorrow", raw[key], tomorrow[key])
        }
    }
}
