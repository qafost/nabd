package com.qafost.nabd

import com.qafost.nabd.notify.PrayerAlarms
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/** The adhan maths: which moment each alarm points at, and that they never collide. */
class AdhanScheduleTest {

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    @Test
    fun aTimeOnTheSameDay() {
        val now = at(2026, 12, 23, 5, 0)
        val expected = at(2026, 12, 23, 6, 33).timeInMillis
        assertEquals(expected, PrayerAlarms.atMillis(now, "06:33", 0))
    }

    @Test
    fun tomorrowIsExactlyOneDayLater() {
        val now = at(2026, 12, 23, 5, 0)
        val today = PrayerAlarms.atMillis(now, "19:44", 0)
        val tomorrow = PrayerAlarms.atMillis(now, "19:44", 1)
        assertEquals(PrayerAlarms.DAY_MS, tomorrow - today)
    }

    @Test
    fun theWarningIsFiveMinutesBefore() {
        val now = at(2026, 12, 23, 1, 0)
        val fajr = PrayerAlarms.atMillis(now, "05:14", 0)
        assertEquals(300_000L, PrayerAlarms.PRE_MS)
        assertEquals(5, PrayerAlarms.PRE_MS / 60_000L)
        assertEquals(fajr - 300_000L, fajr - PrayerAlarms.PRE_MS)
    }

    @Test
    fun everyPrayerGetsAWarningButSunriseDoesNot() {
        listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { key ->
            assertTrue("$key needs the five-minute warning", PrayerAlarms.wantsPreAlert(key, true))
        }
        assertFalse("sunrise has no adhan", PrayerAlarms.wantsPreAlert("sunrise", true))
        assertFalse("off means off", PrayerAlarms.wantsPreAlert("fajr", false))
    }

    @Test
    fun everyAlarmHasItsOwnSlot() {
        val fajrToday = PrayerAlarms.requestCode("fajr", PrayerAlarms.KIND_ADHAN, 0)
        val fajrTomorrow = PrayerAlarms.requestCode("fajr", PrayerAlarms.KIND_ADHAN, 1)
        val fajrWarning = PrayerAlarms.requestCode("fajr", PrayerAlarms.KIND_PRE, 0)
        val ishaToday = PrayerAlarms.requestCode("isha", PrayerAlarms.KIND_ADHAN, 0)
        assertEquals(4, setOf(fajrToday, fajrTomorrow, fajrWarning, ishaToday).size)
        assertEquals(fajrToday, PrayerAlarms.requestCode("fajr", PrayerAlarms.KIND_ADHAN, 0))
        assertNotEquals(fajrToday, ishaToday)
    }

    @Test
    fun aBrokenTimeNeverSchedules() {
        val now = at(2026, 12, 23, 5, 0)
        assertEquals(0L, PrayerAlarms.atMillis(now, "", 0))
        assertEquals(0L, PrayerAlarms.atMillis(now, "--", 0))
        assertEquals(0L, PrayerAlarms.atMillis(now, "aa:bb", 0))
    }
}
