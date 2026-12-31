package com.maymoney.app.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B198 (N23): فقط یک صفحه‌کلید — باز شدن صفحه‌کلید مبلغ فوکوس فیلد متنی را برمی‌دارد (صفحه‌کلید سیستم بسته) بی آنکه خودش را ببندد، و
 * فوکوس گرفتن یک فیلد متنی هنگام باز بودن صفحه‌کلید مبلغ آن را می‌بندد (مثل `handleFocusIn` در 214).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class KeypadImeGuardTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun openingKeypadClearsTextFocusAndTextFocusClosesKeypad() {
        var open by mutableStateOf(false)
        var closes by mutableIntStateOf(0)
        val description = FocusRequester()
        compose.setContent {
            KeypadImeGuard(open)
            Column(Modifier.closeKeypadOnTextFocus(open) { closes++; open = false }) {
                BasicTextField("", {}, Modifier.fillMaxWidth().focusRequester(description).testTag("description"))
            }
        }
        // کاربر شرح را می‌نویسد (صفحه‌کلید سیستم باز).
        compose.runOnIdle { description.requestFocus() }
        compose.onNodeWithTag("description").assertIsFocused()
        // لمس مبلغ ⇒ صفحه‌کلید برنامه باز: فوکوس شرح (و صفحه‌کلید سیستم) برداشته می‌شود و صفحه‌کلید مبلغ باز می‌ماند.
        compose.runOnIdle { open = true }
        compose.waitForIdle()
        compose.onNodeWithTag("description").assertIsNotFocused()
        compose.runOnIdle { assertEquals(0, closes); assertEquals(true, open) }
        // لمس دوبارهٔ شرح ⇒ صفحه‌کلید مبلغ بسته می‌شود و فقط صفحه‌کلید سیستم می‌ماند.
        compose.runOnIdle { description.requestFocus() }
        compose.waitForIdle()
        compose.onNodeWithTag("description").assertIsFocused()
        compose.runOnIdle { assertEquals(1, closes); assertEquals(false, open) }
    }
}
