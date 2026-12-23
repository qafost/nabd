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
        rule.onNodeWithText("اسمع السؤال").assertExists()
        rule.onNodeWithText("صوت راجل").assertDoesNotExist()
        rule.onNodeWithText("اسمع السؤال").performClick()
        rule.onNodeWithText("صوت راجل").assertExists()
        rule.onNodeWithText("صوت ست").assertExists()
    }

    @Test
    fun pickingMaleVoiceSavesItAndStartsTheTour() {
        val p = prefs()
        p.voiceAsked = false
        var chosen: String? = null
        rule.setContent { NabdTheme(dark = true) { VoiceAskScreen(p) { chosen = it } } }
        rule.onNodeWithText("اسمع السؤال").performClick()
        rule.onNodeWithText("صوت راجل").performClick()
        rule.onNodeWithText("يلا نبدأ").performClick()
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
        assertTrue(p.voiceAsked)
        assertEquals("off", chosen)
    }
}
