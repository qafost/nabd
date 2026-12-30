package com.qafost.nabd

import com.qafost.nabd.data.PrayerCalc
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

/** التاريخ الهجري لازم يطابق أم القرى، مش الحساب التقريبي. */
class HijriTest {

    private fun hijri(y: Int, m: Int, d: Int): String {
        val c = Calendar.getInstance()
        c.set(y, m - 1, d, 12, 0, 0)
        c.set(Calendar.MILLISECOND, 0)
        return PrayerCalc.hijri(c)
    }

    @Test
    fun matchesUmalqura() {
        // ١٦ يونيو ٢٠٢٦ = ١ محرم ١٤٤٨ (أم القرى)
        assertEquals("١ محرم ١٤٤٨", hijri(2026, 6, 16))
        // ٣١ ديسمبر ٢٠٢٦ = ٢٢ رجب ١٤٤٨
        assertEquals("٢٢ رجب ١٤٤٨", hijri(2026, 12, 31))
        // ٣٠ ديسمبر ٢٠٢٦ = ٢١ رجب ١٤٤٨
        assertEquals("٢١ رجب ١٤٤٨", hijri(2026, 12, 30))
    }
}
