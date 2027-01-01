package com.qafost.nabd.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Chapter(val n: Int, val name: String, val ayat: Int, val page: Int, val makki: Boolean, val bismillah: Boolean)
data class Dhikr(val text: String, val repeat: Int)
data class Reciter(val id: String, val name: String, val dir: String, val bitrate: Int)

object Reciters {
    /** Murattal recordings only — no mujawwad, no teaching editions, one file per ayah. */
    val all = listOf(
        Reciter("dosari", "ياسر الدوسري", "Yasser_Ad-Dussary_128kbps", 128),
        Reciter("akhdar", "إبراهيم الأخضر", "Ibrahim_Akhdar_32kbps", 32),
        Reciter("maher", "ماهر المعيقلي", "MaherAlMuaiqly128kbps", 128),
        Reciter("sudais", "عبد الرحمن السديس", "Abdurrahmaan_As-Sudais_192kbps", 192),
        Reciter("shuraym", "سعود الشريم", "Saood_ash-Shuraym_128kbps", 128),
        Reciter("shatri", "أبو بكر الشاطري", "Abu_Bakr_Ash-Shaatree_128kbps", 128),
        Reciter("alafasy", "مشاري العفاسي", "Alafasy_128kbps", 128),
        Reciter("husary", "محمود خليل الحصري", "Husary_128kbps", 128),
        Reciter("minshawi", "محمد صديق المنشاوي", "Minshawy_Murattal_128kbps", 128),
        Reciter("basit", "عبد الباسط عبد الصمد", "Abdul_Basit_Murattal_192kbps", 192),
        Reciter("hudhaify", "علي الحذيفي", "Hudhaify_128kbps", 128),
        Reciter("ayyoub", "محمد أيوب", "Muhammad_Ayyoub_128kbps", 128),
        Reciter("bukhatir", "صلاح بوخاطر", "Salaah_AbdulRahman_Bukhatir_128kbps", 128),
        Reciter("qatami", "ناصر القطامي", "Nasser_Alqatami_128kbps", 128),
        Reciter("salamah", "ياسر سلامة", "Yaser_Salamah_128kbps", 128),
        Reciter("basfar", "عبد الله بصفر", "Abdullah_Basfar_192kbps", 192),
        Reciter("jibreel", "محمد جبريل", "Muhammad_Jibreel_128kbps", 128),
        Reciter("ajamy", "أحمد بن علي العجمي", "ahmed_ibn_ali_al_ajamy_128kbps", 128),
        Reciter("sahl", "سهل ياسين", "Sahl_Yassin_128kbps", 128),
        Reciter("abdulkareem", "محمد عبد الكريم", "Muhammad_AbdulKareem_128kbps", 128),
        Reciter("qasim", "محسن القاسم", "Muhsin_Al_Qasim_192kbps", 192),
        Reciter("suesy", "علي حجاج السويسي", "Ali_Hajjaj_AlSuesy_128kbps", 128),
        Reciter("juhaynee", "عبد الله عواد الجهني", "Abdullaah_3awwaad_Al-Juhaynee_128kbps", 128),
        Reciter("budair", "صلاح البدير", "Salah_Al_Budair_128kbps", 128),
        Reciter("alaqimy", "أكرم العلاقمي", "Akram_AlAlaqimy_128kbps", 128),
        Reciter("sowaid", "أيمن سويد", "Ayman_Sowaid_64kbps", 64),
        Reciter("abbad", "فارس عباد", "Fares_Abbad_64kbps", 64),
        Reciter("rifai", "هاني الرفاعي", "Hani_Rifai_192kbps", 192),
        Reciter("tablawi", "محمد الطبلاوي", "Mohammad_al_Tablaway_128kbps", 128),
        Reciter("neana", "أحمد نعينع", "Ahmed_Neana_128kbps", 128),
        Reciter("alili", "عزيز عليلي", "aziz_alili_128kbps", 128),
        Reciter("tunaiji", "خليفة الطنيجي", "khalefa_al_tunaiji_64kbps", 64),
        Reciter("jaber", "علي جابر", "Ali_Jaber_64kbps", 64),
    )

    fun byId(id: String?): Reciter = all.firstOrNull { it.id == id } ?: all.first()

    fun ayahUrl(r: Reciter, surah: Int, ayah: Int): String =
        "https://everyayah.com/data/${r.dir}/%03d%03d.mp3".format(surah, ayah)
}

/** Quran text, chapter index and measured surah durations, all from api.quran.com + the audio files themselves. */
class QuranData(context: Context) {
    val chapters: List<Chapter>
    private val context: Context = context.applicationContext
    private val cache = mutableMapOf<Int, List<String>>()
    val durations: Map<Int, Int>

    init {
        val chJson = JSONArray(context.assets.open("chapters.json").bufferedReader().readText())
        chapters = (0 until chJson.length()).map { i ->
            val o = chJson.getJSONObject(i)
            Chapter(o.getInt("n"), o.getString("name"), o.getInt("ayat"), o.getInt("page"), o.getBoolean("makki"), o.getBoolean("bismillah"))
        }
        val dJson = JSONObject(context.assets.open("durations.json").bufferedReader().readText())
        durations = dJson.keys().asSequence().associate { it.toInt() to dJson.getInt(it) }
    }

    /** One asset file per surah, read on demand, so startup only touches what the first screen needs. */
    fun versesOf(surah: Int): List<String> = cache.getOrPut(surah) {
        runCatching {
            val arr = JSONArray(context.assets.open("quran/$surah.json").bufferedReader().readText())
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }
    fun chapter(surah: Int): Chapter = chapters.first { it.n == surah }
    fun durationOf(surah: Int): Int? = durations[surah]
}

object Adhkar {
    fun load(context: Context): List<Dhikr> {
        val arr = JSONObject(context.assets.open("adhkar.json").bufferedReader().readText()).getJSONArray("items")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Dhikr(o.getString("t"), o.getInt("r"))
        }
    }
}

data class PrayerTime(val key: String, val name: String, val time: String, val adhan: Boolean)

/** What comes next: the prayer, the minutes left, and whether it is tomorrow's, not today's. */
data class NextPrayer(val prayer: PrayerTime, val minutesLeft: Int, val tomorrow: Boolean)

data class PrayerDay(
    val times: List<PrayerTime>,
    val hijri: String,
    val city: String,
    val lat: Double,
    val lon: Double,
    /** Tomorrow's real Fajr from aladhan, so the «بكرة» case shows tomorrow's time, not today's. */
    val tomorrowFajr: PrayerTime? = null,
) {
    fun minutesOf(time: String): Int {
        val parts = time.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    fun nowMinutes(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    /**
     * The next prayer and the minutes left. Sunrise is not a prayer. After the last prayer of the
     * day the target is tomorrow's Fajr — with tomorrow's own time when aladhan gave it to us, and
     * flagged as tomorrow so the screen can say «بكرة» and mean it.
     */
    fun next(nowMin: Int = nowMinutes()): NextPrayer {
        val prayers = times.filter { it.key != "sunrise" }
        val upcoming = prayers.firstOrNull { minutesOf(it.time) > nowMin }
        if (upcoming != null) return NextPrayer(upcoming, minutesOf(upcoming.time) - nowMin, false)
        val target = tomorrowFajr ?: prayers.first()
        return NextPrayer(target, minutesOf(target.time) + 24 * 60 - nowMin, true)
    }
}

object PrayerApi {
    private const val CITY = "Cairo"
    private const val COUNTRY = "Egypt"
    private const val METHOD = 5

    private fun todayKey(): String {
        val c = Calendar.getInstance()
        return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun strip(t: String): String = t.substringBefore(" ").trim()

    /**
     * المواقيت بتتحسب على الجهاز نفسه (PrayerCalc) — مفيش نت مطلوب.
     * الـAPI بقى مش أساسي؛ لو الإحداثيات مش معروفة بنستخدم آخر مكان أو القاهرة.
     */
    suspend fun load(
        context: Context,
        place: Place? = null,
        force: Boolean = false,
        method: Int = 5,
        school: Int = 0,
        tune: String = "0,0,0,0,0,0,0,0,0",
    ): PrayerDay? = withContext(Dispatchers.IO) {
        runCatching {
        val lat = place?.lat ?: 30.0444
        val lon = place?.lon ?: 31.2357
        val params = PrayerCalc.params(method, school)
        val offsets = tune.split(",").map { it.trim().toIntOrNull() ?: 0 }
        fun off(i: Int) = offsets.getOrElse(i) { 0 }

        val today = Calendar.getInstance()
        val raw = PrayerCalc.times(today, lat, lon, params)
        fun t(key: String, name: String, index: Int, adhan: Boolean = true): PrayerTime? {
            val base = raw[key] ?: return null
            return PrayerTime(key, name, shift(base, off(index)), adhan)
        }
        val times = listOfNotNull(
            t("fajr", "الفجر", 1),
            t("sunrise", "الشروق", 2, adhan = false),
            t("dhuhr", "الظهر", 3),
            t("asr", "العصر", 4),
            t("maghrib", "المغرب", 5),
            t("isha", "العشاء", 7),
        )
        if (times.size < 6) return@withContext null

        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowFajr = PrayerCalc.times(tomorrow, lat, lon, params)["fajr"]
            ?.let { PrayerTime("fajr", "الفجر", shift(it, off(1)), true) }

        PrayerDay(
            times = times,
            hijri = PrayerCalc.hijri(today),
            city = place?.city?.takeIf { it.isNotBlank() } ?: CITY,
            lat = lat,
            lon = lon,
            tomorrowFajr = tomorrowFajr,
        )
        }.getOrNull()
    }

    /** يزوّد/ينقص دقايق على "HH:mm" ويرجّع نفس الشكل. */
    private fun shift(time: String, minutes: Int): String {
        if (minutes == 0) return time
        val h = time.substringBefore(":").toIntOrNull() ?: return time
        val m = time.substringAfter(":").toIntOrNull() ?: return time
        val total = ((h * 60 + m + minutes) % 1440 + 1440) % 1440
        return "%02d:%02d".format(total / 60, total % 60)
    }

    private fun dateFor(cal: Calendar, plusDays: Int): String {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, plusDays)
        return "%02d-%02d-%04d".format(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR))
    }

    private fun fetch(
        date: String,
        place: Place? = null,
        method: Int = 5,
        school: Int = 0,
        tune: String = "0,0,0,0,0,0,0,0,0",
    ): String? = runCatching {
        // بالموقع الحقيقي: إحداثيات الجهاز + طريقة الحساب الرسمية لبلده
        val url = if (place != null) {
            URL(
                "https://api.aladhan.com/v1/timings/$date?latitude=${place.lat}&longitude=${place.lon}" +
                    "&method=$method&school=$school&tune=$tune",
            )
        } else {
            URL(
                "https://api.aladhan.com/v1/timingsByCity/$date?city=$CITY&country=$COUNTRY" +
                    "&method=$method&school=$school&tune=$tune",
            )
        }
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.requestMethod = "GET"
        val text = conn.inputStream.bufferedReader().readText()
        conn.disconnect()
        text
    }.getOrNull()

    /** The cache holds both days; older cache files are a bare aladhan body and still parse. */
    private fun parseCached(text: String): PrayerDay? {
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: return parse(text)
        if (!obj.has("today")) return parse(text)
        return parse(obj.getString("today"), obj.optString("tomorrow").ifBlank { null })
    }

    internal fun parse(body: String, tomorrowBody: String? = null, cityName: String = CITY): PrayerDay? = runCatching {
        val root = JSONObject(body)
        val data = root.getJSONObject("data")
        val t = data.getJSONObject("timings")
        val times = listOf(
            PrayerTime("fajr", "الفجر", strip(t.getString("Fajr")), true),
            PrayerTime("sunrise", "الشروق", strip(t.getString("Sunrise")), false),
            PrayerTime("dhuhr", "الظهر", strip(t.getString("Dhuhr")), true),
            PrayerTime("asr", "العصر", strip(t.getString("Asr")), true),
            PrayerTime("maghrib", "المغرب", strip(t.getString("Maghrib")), true),
            PrayerTime("isha", "العشاء", strip(t.getString("Isha")), true),
        )
        val hijriObj = data.getJSONObject("date").getJSONObject("hijri")
        val hijri = "${hijriObj.getString("day")} ${hijriObj.getJSONObject("month").getString("ar")} ${hijriObj.getString("year")}"
        val meta = data.getJSONObject("meta")
        val tomorrowFajr = tomorrowBody?.let { b ->
            runCatching {
                val t2 = JSONObject(b).getJSONObject("data").getJSONObject("timings")
                PrayerTime("fajr", "الفجر", strip(t2.getString("Fajr")), true)
            }.getOrNull()
        }
        val latOut = meta.optDouble("latitude", 30.0444)
        val lonOut = meta.optDouble("longitude", 31.2357)
        PrayerDay(times, hijri, if (cityName.isNotBlank()) cityName else CITY, latOut, lonOut, tomorrowFajr)
    }.getOrNull()
}

object Qibla {
    private const val KAABA_LAT = 21.4225
    private const val KAABA_LON = 39.8262

    fun bearing(lat: Double, lon: Double): Double {
        val phi1 = Math.toRadians(lat)
        val phi2 = Math.toRadians(KAABA_LAT)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        val deg = Math.toDegrees(atan2(y, x))
        return (deg + 360.0) % 360.0
    }

    fun distanceKm(lat: Double, lon: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(KAABA_LAT - lat)
        val dLon = Math.toRadians(KAABA_LON - lon)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }
}

/** Pure date maths for the daily ring and the streak, so it can be unit-tested away from the device. */
object DayMath {
    fun offset(day: String, days: Int): String {
        val parts = day.split("-")
        if (parts.size != 3) return day
        val cal = Calendar.getInstance().apply {
            clear()
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            add(Calendar.DAY_OF_MONTH, days)
        }
        return "%04d-%02d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    /** Streak value after completing [today]; continues only when yesterday was completed too. */
    fun nextStreak(lastComplete: String, today: String, current: Int): Int = when (lastComplete) {
        today -> current.coerceAtLeast(1)
        offset(today, -1) -> current + 1
        else -> 1
    }

    /** Streak value when a new day starts; broken if the last completed day is older than yesterday. */
    fun streakAtDayStart(lastComplete: String, today: String, current: Int): Int {
        if (lastComplete.isEmpty()) return current
        if (lastComplete == today || lastComplete == offset(today, -1)) return current
        return 0
    }

    fun pagesPerDay(days: Int): Int {
        val d = days.coerceAtLeast(1)
        return (604 + d - 1) / d
    }
}

class Prefs(context: Context) {
    private val raw = context.getSharedPreferences("nabd", Context.MODE_PRIVATE)

    /**
     * Bumped on every write. Every pref READ goes through [sp], which touches it, so a screen that
     * reads a value during composition is subscribed to it: the write recomposes that screen in the
     * same frame. This is the single fix for "the switch only shows as off after a restart".
     */
    var revision by androidx.compose.runtime.mutableStateOf(0)
        private set

    private val sp: android.content.SharedPreferences
        get() {
            revision // subscribe the caller to every write
            return raw
        }

    private fun saved() { revision++ }

    /** طريقة الحساب عند aladhan: 5 مصرية (الافتراضي)، 3 رابطة العالم الإسلامي، 4 أم القرى، 1 كراتشي. */
    var calcMethod: Int
        get() = sp.getInt("calc_method", 5)
        set(v) { sp.edit().putInt("calc_method", v).commit(); saved() }

    /** مذهب العصر: 0 شافعي (الظل = مثله)، 1 حنفي (الظل = مثليه). */
    var asrSchool: Int
        get() = sp.getInt("asr_school", 0)
        set(v) { sp.edit().putInt("asr_school", v).commit(); saved() }

    /** ضبط يدوي بالدقايق لكل صلاة (سالب أو موجب). */
    fun tune(key: String): Int = sp.getInt("tune_$key", 0)
    fun setTune(key: String, v: Int) {
        sp.edit().putInt("tune_$key", v.coerceIn(-30, 30)).commit(); saved()
    }

    /** نص aladhan: imsak,fajr,sunrise,dhuhr,asr,maghrib,sunset,isha,midnight */
    fun tuneParam(): String {
        fun t(k: String) = tune(k)
        return listOf(0, t("fajr"), t("sunrise"), t("dhuhr"), t("asr"), t("maghrib"), 0, t("isha"), 0)
            .joinToString(",")
    }

    var reciterId: String
        get() = sp.getString("reciter", "maher") ?: "maher"
        set(v) { sp.edit().putString("reciter", v).commit(); saved() }

    var tasbihCount: Int
        get() = sp.getInt("tasbih_count", 0)
        set(v) { sp.edit().putInt("tasbih_count", v).commit(); saved() }

    var tasbihTarget: Int
        get() = sp.getInt("tasbih_target", 33)
        set(v) { sp.edit().putInt("tasbih_target", v).commit(); saved() }

    var khatmaPage: Int
        get() = sp.getInt("khatma", 4)
        set(v) { sp.edit().putInt("khatma", v.coerceIn(0, 604)).commit(); saved() }

    var accent: String
        get() = sp.getString("accent", "green") ?: "green"
        set(v) { sp.edit().putString("accent", v).commit(); saved() }

    /** "dark", "light" or "auto". */
    var themeMode: String
        get() = sp.getString("theme_mode", "light") ?: "light"
        set(v) { sp.edit().putString("theme_mode", v).commit(); saved() }

    var dark: Boolean
        get() = themeMode == "dark"
        set(v) { themeMode = if (v) "dark" else "light" }

    /** "female", "male" or "off" — the voice the app talks with. */
    var voiceGender: String
        get() = sp.getString("voice_gender", "female") ?: "female"
        set(v) { sp.edit().putString("voice_gender", v).commit(); saved() }

    /** True once the user answered (or skipped) the first-run voice question. */
    var voiceAsked: Boolean
        get() = sp.getBoolean("voice_asked", false)
        set(v) { sp.edit().putBoolean("voice_asked", v).commit(); saved() }

    /** «الصوت معاك» — the companion keeps explaining screens while this is on. */
    var voiceOn: Boolean
        get() = sp.getBoolean("voice_on", true)
        set(v) { sp.edit().putBoolean("voice_on", v).commit(); saved() }

    /** Screens whose spoken line was already played, comma separated. */
    var voiceHeard: String
        get() = sp.getString("voice_heard", "") ?: ""
        set(v) { sp.edit().putString("voice_heard", v).commit(); saved() }

    fun heard(key: String): Boolean = voiceHeard.split(",").contains(key)

    fun markHeard(key: String) {
        if (!heard(key)) {
            voiceHeard = (voiceHeard.split(",").filter { it.isNotBlank() } + key).joinToString(",")
        }
    }

    /** True once the spoken tour has been seen. */
    var tourDone: Boolean
        get() = sp.getBoolean("tour_done", false)
        set(v) { sp.edit().putBoolean("tour_done", v).commit(); saved() }

    var vibration: Boolean
        get() = sp.getBoolean("vibration", false)
        set(v) { sp.edit().putBoolean("vibration", v).commit(); saved() }

    var adhanEnabled: Boolean
        get() = sp.getBoolean("adhan", true)
        set(v) { sp.edit().putBoolean("adhan", v).commit(); saved() }

    /** Which bundled adhan plays at prayer time: "1", "2" or "off" for a notification only. */
    var adhanSound: String
        get() = sp.getString("adhan_sound", "1") ?: "1"
        set(v) { sp.edit().putString("adhan_sound", v).commit(); saved() }

    /** اتشرحله مرة واحدة إن الأذان محتاج منبهات دقيقة واستثناء بطارية. */
    var alarmSetupSeen: Boolean
        get() = sp.getBoolean("alarm_setup_seen", false)
        set(v) { sp.edit().putBoolean("alarm_setup_seen", v).commit(); saved() }

    /** Five-minute warning before every adhan. */
    var adhanPre: Boolean
        get() = sp.getBoolean("adhan_pre", true)
        set(v) { sp.edit().putBoolean("adhan_pre", v).commit(); saved() }

    var adhkarNotify: Boolean
        get() = sp.getBoolean("adhkar_notify", true)
        set(v) { sp.edit().putBoolean("adhkar_notify", v).commit(); saved() }

    var wifiOnly: Boolean
        get() = sp.getBoolean("wifi_only", true)
        set(v) { sp.edit().putBoolean("wifi_only", v).commit(); saved() }

    var quality: String
        get() = sp.getString("quality", "عالية") ?: "عالية"
        set(v) { sp.edit().putString("quality", v).commit(); saved() }

    var adhanFor: String
        get() = sp.getString("adhan_for", "fajr,dhuhr,asr,maghrib,isha") ?: ""
        set(v) { sp.edit().putString("adhan_for", v).commit(); saved() }

    fun adhanOn(key: String): Boolean = adhanFor.split(",").contains(key)
    fun setAdhan(key: String, on: Boolean) {
        val set = adhanFor.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (on) set.add(key) else set.remove(key)
        adhanFor = set.joinToString(",")
    }

    /** إقامة المسجد: one compact string for the five prayers, see [Iqama]. */
    var iqama: String
        get() = sp.getString("iqama", "") ?: ""
        set(v) { sp.edit().putString("iqama", v).commit(); saved() }

    /** The masjid name shown on the athan screen. */
    var masjid: String
        get() = sp.getString("masjid", "") ?: ""
        set(v) { sp.edit().putString("masjid", v).commit(); saved() }

    /** The day a surah was last started from the player, so «اسمع سورة» can tick itself. */
    var listenedDay: String
        get() = sp.getString("listened_day", "") ?: ""
        set(v) { sp.edit().putString("listened_day", v).commit(); saved() }

    var adhkarDay: String
        get() = sp.getString("adhkar_day", "") ?: ""
        set(v) { sp.edit().putString("adhkar_day", v).commit(); saved() }

    fun adhkarCounts(day: String, period: String): IntArray {
        val raw = if (adhkarDay == "$day:$period") sp.getString("adhkar_counts", "") ?: "" else ""
        if (raw.isBlank()) return IntArray(0)
        return raw.split(",").mapNotNull { it.toIntOrNull() }.toIntArray()
    }

    fun saveAdhkarCounts(day: String, period: String, counts: IntArray) {
        sp.edit().putString("adhkar_day", "$day:$period").putString("adhkar_counts", counts.joinToString(",")).commit()
    }

    var favorites: String
        get() = sp.getString("favorites", "") ?: ""
        set(v) { sp.edit().putString("favorites", v).commit(); saved() }

    fun isFavorite(n: Int): Boolean = favorites.split(",").contains(n.toString())

    fun toggleFavorite(n: Int) {
        val set = favorites.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (!set.add(n.toString())) set.remove(n.toString())
        favorites = set.joinToString(",")
    }

    var todayDay: String
        get() = sp.getString("today_day", "") ?: ""
        set(v) { sp.edit().putString("today_day", v).commit(); saved() }

    var quranPagesToday: Int
        get() = sp.getInt("quran_pages_today", 0)
        set(v) { sp.edit().putInt("quran_pages_today", v).commit(); saved() }

    /** آخر سورة فتحها القارئ — بيبني عليها سطر «كمّل من حيث وقفت» في شاشة القرآن. */
    var lastSurah: Int
        get() = sp.getInt("last_surah", 0)
        set(v) { sp.edit().putInt("last_surah", v).commit(); saved() }

    var tasbihToday: Int
        get() = sp.getInt("tasbih_today", 0)
        set(v) { sp.edit().putInt("tasbih_today", v).commit(); saved() }

    var duaToday: Boolean
        get() = sp.getBoolean("dua_today", false)
        set(v) { sp.edit().putBoolean("dua_today", v).commit(); saved() }

    var wirdDays: Int
        get() = sp.getInt("wird_days", 30)
        set(v) { sp.edit().putInt("wird_days", v).commit(); saved() }

    var streak: Int
        get() = sp.getInt("streak", 0)
        set(v) { sp.edit().putInt("streak", v).commit(); saved() }

    var bestStreak: Int
        get() = sp.getInt("best_streak", 0)
        set(v) { sp.edit().putInt("best_streak", v).commit(); saved() }

    var lastComplete: String
        get() = sp.getString("last_complete", "") ?: ""
        set(v) { sp.edit().putString("last_complete", v).commit(); saved() }

    private fun dayOffset(days: Int): String = DayMath.offset(todayStamp(), days)

    /** Rolls the daily counters over when a new day starts, and breaks the streak after a missed day. */
    fun rollDay(day: String) {
        if (todayDay == day) return
        todayDay = day
        quranPagesToday = 0
        tasbihToday = 0
        duaToday = false
        streak = DayMath.streakAtDayStart(lastComplete, day, streak)
    }

    fun completeDay(day: String) {
        if (lastComplete == day) return
        streak = DayMath.nextStreak(lastComplete, day, streak)
        if (streak > bestStreak) bestStreak = streak
        lastComplete = day
    }

    var tasbihTotal: Int
        get() = sp.getInt("tasbih_total", 0)
        set(v) { sp.edit().putInt("tasbih_total", v).commit(); saved() }
}

fun durationLabel(seconds: Int?): String =
    if (seconds == null || seconds <= 0) "—" else formatClock(seconds)

fun formatClock(seconds: Int): String {
    val s = abs(seconds)
    return "%02d:%02d".format(s / 60, s % 60)
}

fun todayStamp(): String {
    val c = Calendar.getInstance()
    return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
}
