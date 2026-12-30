package com.maymoney.app.ui.feature.transactions

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * N11/B188 (تست گوشی مالک ۲۰۲۶-۱۲-۳۰): پیام کوتاه پایین صفحه پیش از پایان زمانش با کشیدن افقی (هر دو سو، مثل `pointermove` اسکریپت
 * 078) یا رو به پایین بسته می‌شود. نوار پیشرفت ثابت است ([TransactionToast] با `progress`) تا زمان‌سنج خودش پیام را نبندد.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class ToastSwipeTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun swipeCloses(gesture: androidx.compose.ui.test.TouchInjectionScope.() -> Unit): Int {
        var done = 0
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                TransactionToast(
                    TransactionToastUi(TransactionToastUi.nextId(), "سند با موفقیت ثبت شد"),
                    onUndo = {},
                    onDone = { done++ },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    progress = 0.5f,
                )
            }
        }
        compose.waitForIdle()
        assertEquals(0, done)
        compose.onNodeWithTag(TOAST_TAG).performTouchInput(gesture)
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        return done
    }

    @Test
    fun swipeLeftDismisses() = assertEquals(1, swipeCloses { swipeLeft() })

    @Test
    fun swipeRightDismisses() = assertEquals(1, swipeCloses { swipeRight() })

    @Test
    fun swipeDownDismisses() = assertEquals(1, swipeCloses { swipeDown(startY = top, endY = bottom + 400f) })
}
