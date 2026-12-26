package com.qafost.nabd.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * حساب المواقيت على الجهاز نفسه، من غير نت.
 *
 * المعادلات الفلكية القياسية (موضع الشمس: ميلها ومعادلة الزمن) زي ما بتستخدمها مكتبات
 * PrayTimes/Adhan: الظهر = ١٢ + فرق التوقيت − خط الطول/١٥ − معادلة الزمن، والشروق والغروب
 * على ارتفاع −٠.٨٣٣°، والفجر والعشاء على زاوية الطريقة، والعصر بمعامل الظل (١ شافعي، ٢ حنفي).
 * الحساب بيتكرر مرتين عشان موضع الشمس يتصحح عند الوقت الناتج.
 */
object PrayerCalc {

    /** زوايا الطريقة + مذهب العصر. ishaMinutes > 0 يعني «بعد المغرب بكذا دقيقة» بدل زاوية. */
    data class Params(
        val fajrAngle: Double,
        val ishaAngle: Double = 0.0,
        val ishaMinutes: Int = 0,
        val asrFactor: Double = 1.0,
    )

    fun params(method: Int, school: Int): Params {
        val asr = if (school == 1) 2.0 else 1.0
        return when (method) {
            5 -> Params(19.5, 17.5, 0, asr)     // الهيئة المصرية العامة للمساحة
            3 -> Params(18.0, 17.0, 0, asr)     // رابطة العالم الإسلامي
            4 -> Params(18.5, 0.0, 90, asr)     // أم القرى: العشاء بعد المغرب ٩٠ دقيقة
            1 -> Params(18.0, 18.0, 0, asr)     // كراتشي
            2 -> Params(15.0, 15.0, 0, asr)     // ISNA
            13 -> Params(18.0, 17.0, 0, asr)    // ديانت تركيا
            11 -> Params(20.0, 18.0, 0, asr)    // سنغافورة/ماليزيا
            else -> Params(18.0, 17.0, 0, asr)
        }
    }

    private fun dtr(d: Double) = d * Math.PI / 180.0
    private fun rtd(r: Double) = r * 180.0 / Math.PI
    private fun fixAngle(a: Double): Double { var x = a % 360.0; if (x < 0) x += 360.0; return x }
    private fun fixHour(a: Double): Double { var x = a % 24.0; if (x < 0) x += 24.0; return x }

    private fun julian(y: Int, m: Int, d: Int): Double {
        var year = y
        var month = m
        if (month <= 2) { year -= 1; month += 12 }
        val a = floor(year / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + d + b - 1524.5
    }

    /** ميل الشمس ومعادلة الزمن عند لحظة جوليان معيّنة. */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(dtr(g)) + 0.020 * sin(dtr(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = fixHour(rtd(atan2(cos(dtr(e)) * sin(dtr(l)), cos(dtr(l)))) / 15.0)
        val decl = rtd(asin(sin(dtr(e)) * sin(dtr(l))))
        val eqt = q / 15.0 - ra
        return decl to eqt
    }

    /** ساعات الوقت لزاوية ارتفاع معيّنة (الفجر/الشروق/العصر...). */
    private fun hourAngle(angle: Double, decl: Double, lat: Double): Double? {
        val c = (-sin(dtr(angle)) - sin(dtr(decl)) * sin(dtr(lat))) / (cos(dtr(decl)) * cos(dtr(lat)))
        if (c > 1.0 || c < -1.0) return null
        return rtd(acos(c)) / 15.0
    }

    /**
     * المواقيت لليوم المحدد، بالتوقيت المحلي للجهاز (نفس التاريخ اللي في التقويم).
     * بيرجّع خرائط مفتاح → "HH:mm".
     */
    fun times(
        cal: Calendar,
        lat: Double,
        lon: Double,
        params: Params,
        tzOffsetHours: Double = cal.timeZone.getOffset(cal.timeInMillis) / 3600000.0,
    ): Map<String, String> {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        var jd = julian(y, m, d) - lon / (15.0 * 24.0)
        var (decl, eqt) = sunPosition(jd)
        var dhuhr = fixHour(12.0 + tzOffsetHours - lon / 15.0 - eqt)

        // تصحيح مرتين: نعيد حساب موضع الشمس عند وقت الظهر الناتج
        repeat(2) {
            jd = julian(y, m, d) + dhuhr / 24.0 - lon / (15.0 * 24.0)
            val sp = sunPosition(jd)
            decl = sp.first
            eqt = sp.second
            dhuhr = fixHour(12.0 + tzOffsetHours - lon / 15.0 - eqt)
        }

        val riseSet = hourAngle(0.833, decl, lat)
        val fajrHa = hourAngle(params.fajrAngle, decl, lat)
        val asrAlt = rtd(atan(1.0 / (params.asrFactor + tan(dtr(abs(lat - decl))))))
        // PrayTimes بيستخدم سالب الزاوية للعصر: الناتج بيتضاف على الظهر
        val asrHa = hourAngle(-asrAlt, decl, lat)

        val out = LinkedHashMap<String, String>()
        fun put(key: String, h: Double?) {
            if (h == null) return
            out[key] = clock(fixHour(h))
        }
        put("fajr", fajrHa?.let { dhuhr - it })
        put("sunrise", riseSet?.let { dhuhr - it })
        put("dhuhr", dhuhr)
        put("asr", asrHa?.let { dhuhr + it })
        put("maghrib", riseSet?.let { dhuhr + it })
        if (params.ishaMinutes > 0) {
            put("isha", riseSet?.let { dhuhr + it + params.ishaMinutes / 60.0 })
        } else {
            put("isha", hourAngle(params.ishaAngle, decl, lat)?.let { dhuhr + it })
        }
        return out
    }

    private fun clock(h: Double): String {
        val total = Math.round(h * 60.0).toInt()
        val hh = (total / 60) % 24
        val mm = total % 60
        return String.format(Locale.US, "%02d:%02d", hh, mm)
    }

    /** التاريخ الهجري (خوارزمية الكويتي) — تقريبي بيوم واحد زي أي تقويم حسابي. */
    fun hijri(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        var jd = julian(y, m, d).toInt()
        val l0 = jd - 1948440 + 10632
        val n = (l0 - 1) / 10631
        var l = l0 - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l) / 709
        val day = l - (709 * month) / 24
        val year = 30 * n + j - 30
        val names = listOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
        )
        val name = names.getOrElse(month - 1) { "" }
        return "$day $name $year"
    }
}
