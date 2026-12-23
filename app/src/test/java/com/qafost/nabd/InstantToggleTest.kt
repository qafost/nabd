package com.qafost.nabd

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.qafost.nabd.data.Prefs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The bug محمد reported: a switch writes its value but the screen keeps showing the old state
 * until the app is killed and reopened. These tests click the control and assert the SAME screen
 * shows the new value without any recreation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class InstantToggleTest {

    @get:Rule
    val rule = createComposeRule()

    private fun prefs(): Prefs =
        Prefs(ApplicationProvider.getApplicationContext<Context>())

    @Test
    fun switchShowsNewValueImmediately() {
        val p = prefs()
        p.vibration = false
        rule.setContent {
            Column {
                Switch(
                    checked = p.vibration,
                    onCheckedChange = { p.vibration = it },
                    modifier = Modifier.testTag("sw"),
                )
                Text(if (p.vibration) "مفعّل" else "مقفول")
            }
        }
        rule.onNodeWithText("مقفول").assertExists()
        rule.onNodeWithTag("sw").performClick()
        rule.onNodeWithText("مفعّل").assertExists()
        assertTrue("القيمة اتكتبت", p.vibration)
    }

    @Test
    fun counterShowsNewValueImmediately() {
        val p = prefs()
        p.tasbihCount = 0
        rule.setContent {
            Column {
                Text("${p.tasbihCount}", modifier = Modifier.testTag("count"))
                Switch(
                    checked = false,
                    onCheckedChange = { p.tasbihCount = p.tasbihCount + 1 },
                    modifier = Modifier.testTag("plus"),
                )
            }
        }
        rule.onNodeWithText("0").assertExists()
        rule.onNodeWithTag("plus").performClick()
        rule.onNodeWithText("1").assertExists()
    }
}
