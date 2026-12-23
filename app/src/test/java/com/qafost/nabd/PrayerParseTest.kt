package com.qafost.nabd

import com.qafost.nabd.data.PrayerApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class PrayerParseTest {
    private val payload = """
    {"code":200,"status":"OK","data":{
      "timings":{"Fajr":"05:14 (EET)","Sunrise":"06:47 (EET)","Dhuhr":"11:54 (EET)",
                 "Asr":"14:41 (EET)","Maghrib":"17:00 (EET)","Isha":"18:23 (EET)"},
      "date":{"hijri":{"date":"13-07-1448","day":"13","month":{"number":7,"ar":"رجب"},"year":"1448"}},
      "meta":{"latitude":30.0444,"longitude":31.2357}
    }}
    """.trimIndent()

    @Test
    fun parsesTheFivePrayersPlusSunrise() {
        val day = PrayerApi.parse(payload)
        assertNotNull(day)
        day!!
        assertEquals(6, day.times.size)
        assertEquals("05:14", day.times.first().time)
        assertEquals("الشروق", day.times[1].name)
        assertEquals(false, day.times[1].adhan)
        assertEquals("18:23", day.times.last().time)
        assertEquals("13 رجب 1448", day.hijri)
        assertEquals(30.0444, day.lat, 0.0001)
        assertEquals(31.2357, day.lon, 0.0001)
    }

    @Test
    fun minutesAndOrderingAreCorrect() {
        val day = PrayerApi.parse(payload)!!
        assertEquals(314, day.minutesOf("05:14"))
        assertEquals(1103, day.minutesOf("18:23"))
        val prayerTimes = day.times.filter { it.key != "sunrise" }.map { day.minutesOf(it.time) }
        assertEquals(prayerTimes.sorted(), prayerTimes)
    }

    @Test
    fun brokenPayloadDoesNotCrash() {
        assertEquals(null, PrayerApi.parse("{not json"))
    }
}
