package com.qafost.nabd

import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.PrayerTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «بكرة» has to mean tomorrow. Two consecutive days with different Fajr times, so the old
 * "today's Fajr plus 24 hours" shortcut cannot pass this again.
 */
class NextPrayerTest {

    private fun day(tomorrowFajr: PrayerTime?) = PrayerDay(
        times = listOf(
            PrayerTime("fajr", "الفجر", "05:15", true),
            PrayerTime("sunrise", "الشروق", "06:48", false),
            PrayerTime("dhuhr", "الظهر", "11:54", true),
            PrayerTime("asr", "العصر", "14:42", true),
            PrayerTime("maghrib", "المغرب", "17:00", true),
            PrayerTime("isha", "العشاء", "18:24", true),
        ),
        hijri = "١٤ رجب ١٤٤٨",
        city = "Cairo",
        lat = 30.0444,
        lon = 31.2357,
        tomorrowFajr = tomorrowFajr,
    )

    @Test
    fun beforeFajrTheNextIsToday() {
        val next = day(PrayerTime("fajr", "الفجر", "05:20", true)).next(nowMin = 3 * 60)
        assertEquals("fajr", next.prayer.key)
        assertEquals("05:15", next.prayer.time)
        assertFalse(next.tomorrow)
        assertEquals(135, next.minutesLeft)
    }

    @Test
    fun middayPointsAtTheComingPrayer() {
        val next = day(null).next(nowMin = 13 * 60)
        assertEquals("asr", next.prayer.key)
        assertEquals(102, next.minutesLeft) // 14:42 - 13:00
        assertFalse(next.tomorrow)
    }

    @Test
    fun afterIshaItIsTomorrowsFajrNotTodays() {
        val next = day(PrayerTime("fajr", "الفجر", "05:20", true)).next(nowMin = 21 * 60)
        assertEquals("fajr", next.prayer.key)
        assertEquals("tomorrow's own time, not today's 05:15", "05:20", next.prayer.time)
        assertTrue(next.tomorrow)
        assertEquals(8 * 60 + 20, next.minutesLeft) // 21:00 → 05:20 next day
    }

    @Test
    fun withoutTomorrowsDataItStillSaysTomorrow() {
        val next = day(null).next(nowMin = 21 * 60)
        assertTrue(next.tomorrow)
        assertEquals("fajr", next.prayer.key)
        assertEquals(8 * 60 + 15, next.minutesLeft)
    }

    @Test
    fun atTheExactMinuteThePrayerHasStarted() {
        // 18:24 exactly: Isha has begun, so the next is tomorrow's Fajr
        val next = day(PrayerTime("fajr", "الفجر", "05:20", true)).next(nowMin = 18 * 60 + 24)
        assertEquals("fajr", next.prayer.key)
        assertTrue(next.tomorrow)
    }
}
