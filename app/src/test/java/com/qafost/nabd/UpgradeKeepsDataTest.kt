package com.qafost.nabd

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Updating the app must never lose the user's counts. This pins the storage keys and value types
 * that version 1.9.2 writes: if a key is renamed or its type changes, this test fails before a
 * release can ship, because the update would silently wipe that value on the user's phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UpgradeKeepsDataTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    /** Exactly the keys shipped in 1.9.2. Do not edit without a migration. */
    private val frozenKeys = setOf(
        "accent", "adhan", "adhan_for", "adhan_pre", "adhan_sound", "adhkar_counts", "adhkar_day", "adhkar_notify",
        "best_streak", "dua_today", "favorites", "khatma", "last_complete", "last_surah", "quality",
        "quran_pages_today", "reciter", "streak", "tasbih_count", "tasbih_target",
        "tasbih_today", "tasbih_total", "theme_mode", "today_day", "tour_done", "vibration",
        "voice_asked", "voice_gender", "voice_heard", "voice_on", "wifi_only", "wird_days",
        // جديد في 1.11.22 — مفتاح إضافي، مفيش هجرة مطلوبة
        "alarm_setup_seen",
    )

    @Test
    fun valuesWrittenByThePreviousVersionAreStillRead() {
        val sp = ctx.getSharedPreferences("nabd", Context.MODE_PRIVATE)
        sp.edit()
            .putInt("tasbih_count", 42)
            .putInt("tasbih_total", 900)
            .putInt("tasbih_target", 33)
            .putInt("wird_days", 5)
            .putInt("quran_pages_today", 3)
            .putInt("streak", 4)
            .putBoolean("dua_today", true)
            .putBoolean("voice_on", false)
            .putString("voice_gender", "male")
            .putString("adhkar_day", "2026-12-23:morning")
            .putString("adhkar_counts", "1,2,3")
            .putString("theme_mode", "light")
            .putString("accent", "green")
            .apply()

        val prefs = Prefs(ctx)
        assertEquals(42, prefs.tasbihCount)
        assertEquals(900, prefs.tasbihTotal)
        assertEquals(33, prefs.tasbihTarget)
        assertEquals(5, prefs.wirdDays)
        assertEquals(3, prefs.quranPagesToday)
        assertEquals(4, prefs.streak)
        assertTrue(prefs.duaToday)
        assertFalse(prefs.voiceOn)
        assertEquals("male", prefs.voiceGender)
        assertEquals("light", prefs.themeMode)
        assertEquals("green", prefs.accent)
        assertEquals(listOf(1, 2, 3), prefs.adhkarCounts("2026-12-23", "morning").toList())
    }

    @Test
    fun writingEverySettingOnlyTouchesTheFrozenKeys() {
        val prefs = Prefs(ctx)
        prefs.reciterId = "maher"
        prefs.tasbihCount = 1
        prefs.tasbihTarget = 33
        prefs.khatmaPage = 10
        prefs.accent = "pink"
        prefs.themeMode = "dark"
        prefs.voiceGender = "female"
        prefs.voiceAsked = true
        prefs.voiceOn = true
        prefs.tourDone = true
        prefs.vibration = true
        prefs.adhanEnabled = true
        prefs.adhanSound = "1"
        prefs.adhanPre = true
        prefs.adhkarNotify = true
        prefs.wifiOnly = true
        prefs.quality = "عالية"
        prefs.adhanFor = "fajr,dhuhr"
        prefs.adhkarDay = "2026-12-23:morning"
        prefs.favorites = "1,2"
        prefs.todayDay = "2026-12-23"
        prefs.quranPagesToday = 1
        prefs.tasbihToday = 2
        prefs.duaToday = true
        prefs.wirdDays = 1
        prefs.streak = 1
        prefs.bestStreak = 1
        prefs.lastComplete = "2026-12-23"
        prefs.tasbihTotal = 3
        prefs.lastSurah = 18
        prefs.saveAdhkarCounts("2026-12-23", "morning", intArrayOf(1, 2))
        prefs.markHeard("home")
        prefs.alarmSetupSeen = true

        val written = ctx.getSharedPreferences("nabd", Context.MODE_PRIVATE).all.keys
        assertEquals(frozenKeys, written)
    }
}
