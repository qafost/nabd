package com.qafost.nabd.data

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
    val all = listOf(
        Reciter("maher", "ماهر المعيقلي", "MaherAlMuaiqly128kbps", 128),
        Reciter("alafasy", "مشاري العفاسي", "Alafasy_128kbps", 128),
        Reciter("husary", "محمود خليل الحصري", "Husary_128kbps", 128),
        Reciter("basit", "عبد الباسط عبد الصمد", "Abdul_Basit_Murattal_192kbps", 192),
        Reciter("minshawi", "محمد صديق المنشاوي", "Minshawy_Murattal_128kbps", 128),
        Reciter("sudais", "عبد الرحمن السديس", "Sudais_128kbps", 128),
        Reciter("shatri", "أبو بكر الشاطري", "Shatri_128kbps", 128),
    )

    fun byId(id: String?): Reciter = all.firstOrNull { it.id == id } ?: all.first()

    fun ayahUrl(r: Reciter, surah: Int, ayah: Int): String =
        "https://everyayah.com/data/${r.dir}/%03d%03d.mp3".format(surah, ayah)
}

/** Quran text, chapter index and measured surah durations, all from api.quran.com + the audio files themselves. */
class QuranData(context: Context) {
    val chapters: List<Chapter>
    private val verses: Map<Int, List<String>>
    val durations: Map<Int, Int>

    init {
        val chJson = JSONArray(context.assets.open("chapters.json").bufferedReader().readText())
        chapters = (0 until chJson.length()).map { i ->
            val o = chJson.getJSONObject(i)
            Chapter(o.getInt("n"), o.getString("name"), o.getInt("ayat"), o.getInt("page"), o.getBoolean("makki"), o.getBoolean("bismillah"))
        }
        val vJson = JSONObject(context.assets.open("quran.json").bufferedReader().readText())
        verses = vJson.keys().asSequence().associate { key ->
            val arr = vJson.getJSONArray(key)
            key.toInt() to (0 until arr.length()).map { arr.getString(it) }
        }
        val dJson = JSONObject(context.assets.open("durations.json").bufferedReader().readText())
        durations = dJson.keys().asSequence().associate { it.toInt() to dJson.getInt(it) }
    }

    fun versesOf(surah: Int): List<String> = verses[surah] ?: emptyList()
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

data class PrayerDay(
    val times: List<PrayerTime>,
    val hijri: String,
    val city: String,
    val lat: Double,
    val lon: Double,
) {
    fun minutesOf(time: String): Int {
        val parts = time.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    fun nowMinutes(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    /** the next prayer (sunrise is not a prayer) and minutes left. */
    fun next(): Pair<PrayerTime, Int> {
        val now = nowMinutes()
        val prayers = times.filter { it.key != "sunrise" }
        val upcoming = prayers.firstOrNull { minutesOf(it.time) > now }
        val target = upcoming ?: prayers.first()
        var left = minutesOf(target.time) - now
        if (left < 0) left += 24 * 60
        return target to left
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

    suspend fun load(context: Context, force: Boolean = false): PrayerDay? = withContext(Dispatchers.IO) {
        val cacheFile = java.io.File(context.filesDir, "prayer-${todayKey()}.json")
        val cached = if (!force && cacheFile.exists()) runCatching { parse(cacheFile.readText()) }.getOrNull() else null
        if (cached != null) return@withContext cached

        val cal = Calendar.getInstance()
        val date = "%02d-%02d-%04d".format(cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.YEAR))
        val url = URL("https://api.aladhan.com/v1/timingsByCity/$date?city=$CITY&country=$COUNTRY&method=$METHOD")
        val body = runCatching {
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 15000
            conn.requestMethod = "GET"
            val text = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            text
        }.getOrNull() ?: return@withContext cached
        runCatching { cacheFile.writeText(body) }
        parse(body)
    }

    private fun parse(body: String): PrayerDay? = runCatching {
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
        PrayerDay(times, hijri, CITY, meta.getDouble("latitude"), meta.getDouble("longitude"))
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

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("nabd", Context.MODE_PRIVATE)

    var reciterId: String
        get() = sp.getString("reciter", "maher") ?: "maher"
        set(v) { sp.edit().putString("reciter", v).apply() }

    var tasbihCount: Int
        get() = sp.getInt("tasbih_count", 0)
        set(v) { sp.edit().putInt("tasbih_count", v).apply() }

    var tasbihTarget: Int
        get() = sp.getInt("tasbih_target", 33)
        set(v) { sp.edit().putInt("tasbih_target", v).apply() }

    var khatmaPage: Int
        get() = sp.getInt("khatma", 4)
        set(v) { sp.edit().putInt("khatma", v.coerceIn(0, 604)).apply() }

    var dark: Boolean
        get() = sp.getBoolean("dark", true)
        set(v) { sp.edit().putBoolean("dark", v).apply() }

    var vibration: Boolean
        get() = sp.getBoolean("vibration", false)
        set(v) { sp.edit().putBoolean("vibration", v).apply() }

    var adhanEnabled: Boolean
        get() = sp.getBoolean("adhan", true)
        set(v) { sp.edit().putBoolean("adhan", v).apply() }

    var adhkarNotify: Boolean
        get() = sp.getBoolean("adhkar_notify", true)
        set(v) { sp.edit().putBoolean("adhkar_notify", v).apply() }

    var wifiOnly: Boolean
        get() = sp.getBoolean("wifi_only", true)
        set(v) { sp.edit().putBoolean("wifi_only", v).apply() }

    var quality: String
        get() = sp.getString("quality", "عالية") ?: "عالية"
        set(v) { sp.edit().putString("quality", v).apply() }

    var adhanFor: String
        get() = sp.getString("adhan_for", "fajr,dhuhr,asr,maghrib,isha") ?: ""
        set(v) { sp.edit().putString("adhan_for", v).apply() }

    fun adhanOn(key: String): Boolean = adhanFor.split(",").contains(key)
    fun setAdhan(key: String, on: Boolean) {
        val set = adhanFor.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (on) set.add(key) else set.remove(key)
        adhanFor = set.joinToString(",")
    }

    var adhkarDay: String
        get() = sp.getString("adhkar_day", "") ?: ""
        set(v) { sp.edit().putString("adhkar_day", v).apply() }

    fun adhkarCounts(day: String, period: String): IntArray {
        val raw = if (adhkarDay == "$day:$period") sp.getString("adhkar_counts", "") ?: "" else ""
        if (raw.isBlank()) return IntArray(0)
        return raw.split(",").mapNotNull { it.toIntOrNull() }.toIntArray()
    }

    fun saveAdhkarCounts(day: String, period: String, counts: IntArray) {
        sp.edit().putString("adhkar_day", "$day:$period").putString("adhkar_counts", counts.joinToString(",")).apply()
    }

    var favorites: String
        get() = sp.getString("favorites", "") ?: ""
        set(v) { sp.edit().putString("favorites", v).apply() }

    fun isFavorite(n: Int): Boolean = favorites.split(",").contains(n.toString())

    fun toggleFavorite(n: Int) {
        val set = favorites.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (!set.add(n.toString())) set.remove(n.toString())
        favorites = set.joinToString(",")
    }

    var tasbihTotal: Int
        get() = sp.getInt("tasbih_total", 0)
        set(v) { sp.edit().putInt("tasbih_total", v).apply() }
}

fun formatClock(seconds: Int): String {
    val s = abs(seconds)
    return "%02d:%02d".format(s / 60, s % 60)
}

fun todayStamp(): String {
    val c = Calendar.getInstance()
    return "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
}
