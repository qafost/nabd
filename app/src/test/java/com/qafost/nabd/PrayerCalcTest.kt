package com.qafost.nabd

import com.qafost.nabd.data.PrayerCalc
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * الحساب الأوفلاين لازم يطابق اللي aladhan رجّعه للقاهرة (٢٣-١٢-٢٠٢٦، method=5) في حدود دقيقتين.
 * الأرقام دي من رد aladhan الحقيقي، مش مخترعة.
 */
class PrayerCalcTest {

    private fun cairoDay(y: Int, m: Int, d: Int): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
            clear()
            set(y, m - 1, d, 12, 0, 0)
        }

    private fun minutes(t: String): Int = t.substringBefore(":").toInt() * 60 + t.substringAfter(":").toInt()

    @Test
    fun cairoMatchesAladhanWithinTwoMinutes() {
        val got = PrayerCalc.times(cairoDay(2026, 12, 23), 30.0444, 31.2357, PrayerCalc.params(5, 0))
        val expected = mapOf(
            "fajr" to "05:15", "sunrise" to "06:48", "dhuhr" to "11:54",
            "asr" to "14:42", "maghrib" to "17:00", "isha" to "18:24",
        )
        expected.forEach { (key, want) ->
            val have = got[key] ?: error("missing $key")
            val diff = kotlin.math.abs(minutes(have) - minutes(want))
            assertTrueMsg("$key: got $have want $want", diff <= 2)
        }
    }

    @Test
    fun hanafiAsrIsLaterThanShafii() {
        val shafii = PrayerCalc.times(cairoDay(2026, 12, 23), 30.0444, 31.2357, PrayerCalc.params(5, 0))
        val hanafi = PrayerCalc.times(cairoDay(2026, 12, 23), 30.0444, 31.2357, PrayerCalc.params(5, 1))
        assertTrueMsg("hanafi asr after shafii", minutes(hanafi["asr"]!!) > minutes(shafii["asr"]!!))
    }

    @Test
    fun worksFarFromEgyptToo() {
        // مكة: الفجر والعشاء لازم يكونوا موجودين ومعقولين
        val makkah = PrayerCalc.times(cairoDay(2026, 6, 1), 21.4225, 39.8262, PrayerCalc.params(4, 0))
        assertEquals(setOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"), makkah.keys)
        assertTrueMsg("isha after maghrib", minutes(makkah["isha"]!!) > minutes(makkah["maghrib"]!!))
    }

    private fun assertTrueMsg(msg: String, v: Boolean) {
        if (!v) throw AssertionError(msg)
    }
}
