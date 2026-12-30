package com.qafost.nabd.data

import com.qafost.nabd.screens.arabicDigits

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

    /**
     * التقويم الهجري بتقويم أم القرى (اللي بيتعامل بيه في مصر والسعودية)، من ١٤٣٨ لـ١٥٠٠هـ.
     * الجدول متولّد من `java.time.chrono.HijrahDate` (islamic-umalqura) في JDK 17، وكل سطر:
     * يوم ١ محرم (باليوم اليولياني المحوّل لـepoch) + بتات أطوال الشهور (١ = ٣٠ يوم، ٠ = ٢٩).
     * الخوارزمية الحسابية القديمة (الكويتي) كانت بتفرق يومين عن أم القرى، فاتشالت.
     */
    private val UMALQURA = listOf(
        17076L to 1181,
        17430L to 2397,
        17785L to 698,
        18139L to 1461,
        18494L to 1450,
        18848L to 3413,
        19203L to 2714,
        19557L to 2350,
        19911L to 622,
        20265L to 1373,
        20620L to 2778,
        20975L to 1748,
        21329L to 1701,
        21683L to 2855,
        22038L to 2637,
        22392L to 1197,
        22746L to 1389,
        23101L to 2906,
        23456L to 1876,
        23810L to 3913,
        24165L to 3730,
        24519L to 3366,
        24873L to 2646,
        25227L to 854,
        25581L to 1717,
        25936L to 2986,
        26291L to 2962,
        26645L to 2853,
        26999L to 1675,
        27353L to 2715,
        27708L to 1370,
        28062L to 2778,
        28417L to 1460,
        28771L to 3497,
        29126L to 2898,
        29480L to 2714,
        29834L to 1334,
        30188L to 630,
        30542L to 1397,
        30897L to 2802,
        31252L to 1748,
        31606L to 1705,
        31960L to 1365,
        32314L to 685,
        32668L to 1213,
        33023L to 2490,
        33378L to 1396,
        33732L to 2921,
        34087L to 2898,
        34441L to 2709,
        34795L to 1325,
        35149L to 2653,
        35504L to 1242,
        35858L to 2777,
        36213L to 1714,
        36567L to 3733,
        36922L to 3626,
        37276L to 3222,
        37630L to 2350,
        37984L to 2733,
        38339L to 1386,
        38693L to 3429,
        39048L to 3402,
    )

    private val HIJRI_MONTHS = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    fun hijri(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val epochDay = julian(y, m, d).toInt() + 1 - 2440588
        var idx = -1
        for (i in UMALQURA.indices) if (epochDay >= UMALQURA[i].first) idx = i
        if (idx < 0) return fallbackHijri(y, m, d)
        var off = epochDay - UMALQURA[idx].first
        val bits = UMALQURA[idx].second
        for (month in 0 until 12) {
            val len = if ((bits shr month) and 1 == 1) 30 else 29
            if (off < len) {
                return "${off + 1} ${HIJRI_MONTHS[month]} ${1438 + idx}".arabicDigits()
            }
            off -= len
        }
        return fallbackHijri(y, m, d)
    }

    /** لو التاريخ بره مدى الجدول (قبل ١٤٣٨ أو بعد ١٥٠٠هـ) — الحساب التقريبي القديم. */
    private fun fallbackHijri(y: Int, m: Int, d: Int): String {
        var jd = julian(y, m, d).toInt()
        val l0 = jd - 1948440 + 10632
        val n = (l0 - 1) / 10631
        var l = l0 - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l) / 709
        val day = l - (709 * month) / 24
        val year = 30 * n + j - 30
        return "$day ${HIJRI_MONTHS.getOrElse(month - 1) { "" }} $year".arabicDigits()
    }
}
