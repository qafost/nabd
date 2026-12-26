package com.qafost.nabd.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import java.util.Locale

/**
 * مكان الجهاز: إحداثيات حقيقية من الـGPS/الشبكة، والبلد اللي بنختار بيه طريقة الحساب.
 * المواقيت بتتحسب من الإحداثيات دي، مش من مدينة ثابتة.
 */
data class Place(
    val lat: Double,
    val lon: Double,
    val country: String,
    val city: String,
    val method: Int,
) {
    val label: String
        get() = if (city.isNotBlank()) city else String.format(Locale.US, "%.2f، %.2f", lat, lon)

    /** بصمة المكان: بنعيد الحساب لما نتحرك أكتر من ~٢ كم أو تتغير طريقة الحساب. */
    fun key(): String = String.format(Locale.US, "%.2f_%.2f_%d", lat, lon, method)
}

object Places {
    private const val KEY_LAT = "place.lat"
    private const val KEY_LON = "place.lon"
    private const val KEY_COUNTRY = "place.country"
    private const val KEY_CITY = "place.city"

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** طريقة الحساب الرسمية للبلد (نفس اللي التطبيقات التانية بتستخدمه). */
    fun methodFor(country: String): Int = when (country.uppercase(Locale.US)) {
        "EG" -> 5      // Egyptian General Authority of Survey
        "SA" -> 4      // Umm al-Qura
        "AE" -> 16     // Dubai
        "KW", "QA", "BH", "OM" -> 4
        "PK", "IN", "BD", "AF", "LK" -> 1  // University of Islamic Sciences, Karachi
        "US", "CA" -> 2                    // ISNA
        "TR" -> 13                         // Diyanet
        "IR" -> 7
        "SG", "MY", "ID", "BN" -> 11       // Majlis Ugama Islam Singapura
        else -> 3                          // Muslim World League
    }

    @SuppressLint("MissingPermission")
    private fun bestFix(context: Context): Location? {
        if (!hasPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val candidates = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
        return candidates.maxByOrNull { it.time }
    }

    fun saved(context: Context): Place? {
        val sp = context.getSharedPreferences("nabd", Context.MODE_PRIVATE)
        if (!sp.contains(KEY_LAT)) return null
        val country = sp.getString(KEY_COUNTRY, "") ?: ""
        return Place(
            lat = sp.getFloat(KEY_LAT, 0f).toDouble(),
            lon = sp.getFloat(KEY_LON, 0f).toDouble(),
            country = country,
            city = sp.getString(KEY_CITY, "") ?: "",
            method = methodFor(country),
        )
    }

    fun save(context: Context, place: Place) {
        context.getSharedPreferences("nabd", Context.MODE_PRIVATE).edit()
            .putFloat(KEY_LAT, place.lat.toFloat())
            .putFloat(KEY_LON, place.lon.toFloat())
            .putString(KEY_COUNTRY, place.country)
            .putString(KEY_CITY, place.city)
            .apply()
    }

    /** بيقرا آخر موقع معروف، ويحوّله لبلد/مدينة، ويحفظه. بيرجّع المحفوظ لو مفيش فيكس. */
    fun refresh(context: Context): Place? {
        val fix = bestFix(context) ?: return saved(context)
        val geo = runCatching {
            @Suppress("DEPRECATION")
            Geocoder(context, Locale("ar")).getFromLocation(fix.latitude, fix.longitude, 1)?.firstOrNull()
        }.getOrNull()
        val country = geo?.countryCode ?: saved(context)?.country ?: ""
        val city = geo?.locality ?: geo?.subAdminArea ?: geo?.adminArea ?: ""
        val place = Place(fix.latitude, fix.longitude, country, city, methodFor(country))
        save(context, place)
        return place
    }
}
