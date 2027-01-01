package com.qafost.nabd

import com.qafost.nabd.data.PrayerCalc
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/** بيطبع مواقيت القاهرة النهاردة من نفس كود التطبيق — للمقارنة بمصدر موثوق. */
class CairoTimesProbeTest {
    @Test
    fun printCairoToday() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo"))
        val raw = PrayerCalc.times(cal, 30.0444, 31.2357, PrayerCalc.params(5, 0))
        println("CAIRO " + cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1) + "-" + cal.get(Calendar.DAY_OF_MONTH))
        listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha").forEach {
            println("  $it = " + raw[it])
        }
    }
}
