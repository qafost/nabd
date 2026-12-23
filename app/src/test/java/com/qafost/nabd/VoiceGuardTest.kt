package com.qafost.nabd

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.player.Voice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The companion's rules: explains a screen once, never plays the same line twice in a row. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class VoiceGuardTest {

    private fun prefs(): Prefs = Prefs(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun explainsAScreenOnceThenStaysQuiet() {
        val p = prefs()
        p.voiceOn = true
        p.voiceGender = "female"
        assertEquals("f3", Voice.decide(p, "prayer", false, 1_000L, null, 0L))
        p.markHeard("prayer")
        assertNull(Voice.decide(p, "prayer", false, 60_000L, "f3", 1_000L))
    }

    @Test
    fun neverPlaysTheSameLineBackToBack() {
        val p = prefs()
        p.voiceOn = true
        p.voiceGender = "male"
        assertEquals("m3", Voice.decide(p, "prayer", true, 10_000L, null, 0L))
        assertNull(Voice.decide(p, "prayer", true, 12_000L, "m3", 10_000L))
        assertEquals("m3", Voice.decide(p, "prayer", true, 20_000L, "m3", 10_000L))
    }

    @Test
    fun staysSilentWhenTheVoiceIsOff() {
        val p = prefs()
        p.voiceOn = false
        assertNull(Voice.decide(p, "settings", true, 1_000L, null, 0L))
        p.voiceOn = true
        p.voiceGender = "off"
        assertNull(Voice.decide(p, "settings", true, 2_000L, null, 0L))
    }
}
