package com.qafost.nabd

import com.qafost.nabd.data.DayMath
import org.junit.Assert.assertEquals
import org.junit.Test

class DayMathTest {
    @Test
    fun offsetWithinMonth() {
        assertEquals("2026-12-24", DayMath.offset("2026-12-23", 1))
        assertEquals("2026-12-22", DayMath.offset("2026-12-23", -1))
    }

    @Test
    fun offsetAcrossMonthAndYear() {
        assertEquals("2027-01-01", DayMath.offset("2026-12-31", 1))
        assertEquals("2026-12-31", DayMath.offset("2027-01-01", -1))
        assertEquals("2026-03-01", DayMath.offset("2026-02-28", 1))
        assertEquals("2028-02-29", DayMath.offset("2028-02-28", 1))
    }

    @Test
    fun streakContinuesOnlyFromYesterday() {
        assertEquals(4, DayMath.nextStreak("2026-12-22", "2026-12-23", 3))
        assertEquals(1, DayMath.nextStreak("2026-12-20", "2026-12-23", 9))
        assertEquals(1, DayMath.nextStreak("", "2026-12-23", 0))
    }

    @Test
    fun completingTwiceInADayKeepsTheStreak() {
        assertEquals(5, DayMath.nextStreak("2026-12-23", "2026-12-23", 5))
    }

    @Test
    fun streakBreaksAfterAMissedDay() {
        assertEquals(0, DayMath.streakAtDayStart("2026-12-20", "2026-12-23", 7))
        assertEquals(7, DayMath.streakAtDayStart("2026-12-22", "2026-12-23", 7))
        assertEquals(7, DayMath.streakAtDayStart("2026-12-23", "2026-12-23", 7))
        assertEquals(0, DayMath.streakAtDayStart("", "2026-12-23", 0))
    }

    @Test
    fun pagesPerDaySplitsTheMushaf() {
        assertEquals(21, DayMath.pagesPerDay(30))
        assertEquals(11, DayMath.pagesPerDay(60))
        assertEquals(7, DayMath.pagesPerDay(90))
        assertEquals(604, DayMath.pagesPerDay(1))
        assertEquals(604, DayMath.pagesPerDay(0))
    }
}
