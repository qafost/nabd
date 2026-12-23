package com.qafost.nabd

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.Backup
import com.qafost.nabd.data.Prefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The backup file must bring back every count and setting, and refuse a file that isn't ours. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BackupTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun exportThenImportRestoresCountsAndSettings() {
        val before = Prefs(ctx)
        before.tasbihCount = 42
        before.tasbihTotal = 900
        before.tasbihToday = 12
        before.wirdDays = 5
        before.streak = 4
        before.bestStreak = 9
        before.quranPagesToday = 3
        before.duaToday = true
        before.voiceGender = "male"
        before.voiceOn = false
        before.themeMode = "light"
        before.accent = "green"
        before.saveAdhkarCounts("2026-12-23", "morning", intArrayOf(1, 2, 3))

        val file = Backup.exportJson(ctx)
        assertTrue(file.contains("\"app\": \"nabd\""))
        assertTrue(file.contains("tasbih_total"))

        ctx.getSharedPreferences("nabd", Context.MODE_PRIVATE).edit().clear().commit()

        val applied = Backup.importJson(ctx, file)
        assertTrue("لازم يرجّع كل المفاتيح", applied >= 10)

        val after = Prefs(ctx)
        assertEquals(42, after.tasbihCount)
        assertEquals(900, after.tasbihTotal)
        assertEquals(12, after.tasbihToday)
        assertEquals(5, after.wirdDays)
        assertEquals(4, after.streak)
        assertEquals(9, after.bestStreak)
        assertEquals(3, after.quranPagesToday)
        assertTrue(after.duaToday)
        assertEquals("male", after.voiceGender)
        assertEquals(false, after.voiceOn)
        assertEquals("light", after.themeMode)
        assertEquals("green", after.accent)
        assertEquals(listOf(1, 2, 3), after.adhkarCounts("2026-12-23", "morning").toList())
    }

    @Test
    fun aFileFromAnotherAppIsRejected() {
        val error = runCatching { Backup.importJson(ctx, "{\"app\":\"other\",\"values\":{}}") }
        assertTrue(error.isFailure)
    }
}
