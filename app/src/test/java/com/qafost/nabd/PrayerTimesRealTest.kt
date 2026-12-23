package com.qafost.nabd

import com.qafost.nabd.data.PrayerApi
import com.qafost.nabd.screens.formatClock
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The exact body api.aladhan.com returns for Cairo on 23-12-2026 (method=5, الهيئة المصرية العامة
 * للمساحة), captured on that day. It pins the whole chain: what aladhan sends, what the app parses,
 * and what the screen writes in Arabic — so a wrong afternoon time can never pass unnoticed again.
 */
class PrayerTimesRealTest {

    private val body = """
        {"code":200,"status":"OK","data":{
          "timings":{"Fajr":"05:15","Sunrise":"06:48","Dhuhr":"11:54","Asr":"14:42","Sunset":"17:00","Maghrib":"17:00","Isha":"18:24","Imsak":"05:05","Midnight":"23:54","Firstthird":"21:36","Lastthird":"02:12"},
          "date":{"readable":"23 Dec 2026","timestamp":"1798002000",
            "hijri":{"date":"14-07-1448","day":"14","weekday":{"en":"Al Arba'a","ar":"الاربعاء"},
              "month":{"number":7,"en":"Rajab","ar":"رجب"},"year":"1448"}},
          "meta":{"latitude":30.0444,"longitude":31.2357,"timezone":"Africa/Cairo","method":{"id":5,"name":"Egyptian General Authority of Survey"}}
        }}
    """.trimIndent()

    @Test
    fun parsesAladhanExactly() {
        val day = PrayerApi.parse(body)!!
        val byKey = day.times.associate { it.key to it.time }
        assertEquals("05:15", byKey["fajr"])
        assertEquals("06:48", byKey["sunrise"])
        assertEquals("11:54", byKey["dhuhr"])
        assertEquals("14:42", byKey["asr"])
        assertEquals("17:00", byKey["maghrib"])
        assertEquals("18:24", byKey["isha"])
        assertEquals("14 رجب 1448", day.hijri)
    }

    @Test
    fun showsThemTheWayTheScreenDoes() {
        val day = PrayerApi.parse(body)!!
        val shown = day.times.associate { it.key to formatClock(it.time) }
        assertEquals("٥:١٥ ص", shown["fajr"])
        assertEquals("٦:٤٨ ص", shown["sunrise"])
        assertEquals("١١:٥٤ ص", shown["dhuhr"])
        assertEquals("٢:٤٢ م", shown["asr"])
        assertEquals("٥:٠٠ م", shown["maghrib"])
        assertEquals("٦:٢٤ م", shown["isha"])
    }

    @Test
    fun afternoonTimesAreNotShifted() {
        // the bug the user caught: 14:42 must never read as ٩:١٠ م
        assertEquals("٢:٤٢ م", formatClock("14:42"))
        assertEquals("١٢:٠٥ م", formatClock("12:05"))
        assertEquals("١٢:٣٠ ص", formatClock("00:30"))
    }
}
