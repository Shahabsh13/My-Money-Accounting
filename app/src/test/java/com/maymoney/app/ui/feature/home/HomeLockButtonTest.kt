package com.maymoney.app.ui.feature.home

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * B213 (UI-M8): دکمهٔ قفل سربرگ خانه فقط با قفل روشن، کنار دکمهٔ تم با همان اندازه؛ لمس ⇒ پس از بسته شدن قلاب [HomeAction.LockNow].
 * تصویرها `home-header-lock-{dark,light}.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class HomeLockButtonTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private fun base(theme: String?, lock: Boolean) = HomeUiState(
        dateLabel = HomeFormatter.dateLabel(JalaliDate(1405, 10, 10)),
        themeRaw = theme,
        lockAvailable = lock,
    )

    @Test
    fun lockButtonOnlyWithALockAndItLocksAfterTheShackleCloses() {
        var state by mutableStateOf(base(null, lock = false))
        val actions = mutableListOf<HomeAction>()
        compose.setContent { HomeScreen(state, onToggleHidden = {}, onAction = { actions += it }) }
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(hasContentDescription("قفل برنامه")).fetchSemanticsNodes().isEmpty())
        for (theme in listOf("dark", "light")) {
            state = base(if (theme == "light") "light" else null, lock = true)
            capture("home-header-lock-$theme")
        }
        val lock = compose.onNodeWithTag("home-lock-button").getUnclippedBoundsInRoot()
        assertEquals(33.75f, lock.width.value, 0.5f)
        assertEquals(33.75f, lock.height.value, 0.5f)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("home-lock-button").performSemanticsAction(SemanticsActions.OnClick)
        compose.mainClock.advanceTimeBy(150)
        assertTrue("the lock waits for the shackle", actions.isEmpty())
        compose.mainClock.advanceTimeBy(600)
        assertEquals(listOf(HomeAction.LockNow), actions)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
