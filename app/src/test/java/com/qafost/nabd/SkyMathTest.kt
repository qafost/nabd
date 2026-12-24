package com.qafost.nabd

import com.qafost.nabd.data.NextPrayer
import com.qafost.nabd.data.PrayerDay
import com.qafost.nabd.data.PrayerTime
import com.qafost.nabd.screens.Sky
import com.qafost.nabd.screens.countdownText
import com.qafost.nabd.screens.secondsToNext
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/** The first screen's maths: which sky belongs to which prayer, and the countdown to the minute. */
class SkyMathTest {

    @Test
    fun eachPrayerHasItsSky() {
        assertEquals(Sky.FAJR, Sky.of("fajr"))
        assertEquals(Sky.SUNRISE, Sky.of("sunrise"))
        assertEquals(Sky.DAY, Sky.of("dhuhr"))
        assertEquals(Sky.DAY, Sky.of("asr"))
        assertEquals(Sky.SUNSET, Sky.of("maghrib"))
        assertEquals(Sky.NIGHT, Sky.of("isha"))
    }

    @Test
    fun theCountdownIsHoursMinutesSecondsInArabicDigits() {
        assertEquals("٠٠:٠٠:٠٥", countdownText(5))
        assertEquals("٠٠:٠٥:٠٠", countdownText(300))
        assertEquals("٠٢:٢٣:٤٠", countdownText(8620))
        assertEquals("٠٠:٠٠:٠٠", countdownText(-4))
    }

    @Test
    fun theCountdownCountsToTheMinuteAladhanGave() {
        val now = Calendar.getInstance().apply {
            set(2026, 11, 24, 11, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val day = PrayerDay(
            times = listOf(PrayerTime("dhuhr", "الظهر", "11:55", true)),
            hijri = "١٥ رجب ١٤٤٨",
            city = "Cairo",
            lat = 0.0,
            lon = 0.0,
        )
        assertEquals(55 * 60, secondsToNext(day, NextPrayer(day.times[0], 55, false), now))
    }
}
