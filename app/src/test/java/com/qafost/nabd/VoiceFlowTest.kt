package com.qafost.nabd

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.screens.VoiceAskScreen
import com.qafost.nabd.ui.NabdTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The first-run voice question: nothing plays until a tap, and the pick is saved before the tour. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class VoiceFlowTest {

    @get:Rule
    val rule = createComposeRule()

    private fun prefs(): Prefs = Prefs(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun choicesAppearOnlyAfterTheQuestionIsRequested() {
        val p = prefs()
        p.voiceAsked = false
        rule.setContent { NabdTheme(dark = true) { VoiceAskScreen(p) { } } }
        rule.onNodeWithText("يلا نبدأ").assertExists()
        rule.onNodeWithText("راجل").assertDoesNotExist()
        rule.onNodeWithText("يلا نبدأ").performClick()
        rule.onNodeWithText("راجل").assertExists()
        rule.onNodeWithText("ست").assertExists()
    }

    @Test
    fun pickingMaleVoiceSavesItAndStartsTheTour() {
        val p = prefs()
        p.voiceAsked = false
        var chosen: String? = null
        rule.setContent { NabdTheme(dark = true) { VoiceAskScreen(p) { chosen = it } } }
        rule.onNodeWithText("يلا نبدأ").performClick()
        rule.onNodeWithText("راجل").performClick()
        assertEquals("male", p.voiceGender)
        assertTrue("الشاشة اتخطّت", p.voiceAsked)
        assertEquals("male", chosen)
    }

    @Test
    fun skippingSavesOffAndStartsTheTourWithoutSound() {
        val p = prefs()
        p.voiceAsked = false
        var chosen: String? = null
        rule.setContent { NabdTheme(dark = true) { VoiceAskScreen(p) { chosen = it } } }
        rule.onNodeWithText("من غير صوت").performClick()
        assertEquals("off", p.voiceGender)
        assertFalse("الصوت اتقفل", p.voiceOn)
        assertTrue(p.voiceAsked)
        assertEquals("off", chosen)
    }
}
