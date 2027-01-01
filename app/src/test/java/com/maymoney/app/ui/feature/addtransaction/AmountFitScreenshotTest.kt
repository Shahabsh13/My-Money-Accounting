package com.maymoney.app.ui.feature.addtransaction

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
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
 * B238 (۲۰۲۷-۰۱-۰۲): صفحه‌کلید مبلغ و فیلد «مبلغ تراکنش» فرم ثبت بی نوار تیرهٔ درونی؛ مبلغ بلند **کامل** (بی «…»، قلم کوچک‌شونده) و
 * **چپ‌چین**؛ «×» صفحه‌کلید سمت راست. تیره و روشن در `build/home-screenshots` (artifact `native-screenshots`).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AmountFitScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val long = "۹۹۹,۹۹۹,۹۹۹,۹۹۹,۹۹۹,۹۹۹,۹۹۹"

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
    }

    private fun state(theme: String?, keypad: Boolean, amount: String) = AddTransactionUiState(
        documentBadge = "سند #۱",
        dateRaw = "1405/10/12",
        dateLabel = "(امروز) جمعه ۱۲ دی ۱۴۰۵",
        amountText = amount,
        keypad = if (keypad) AmountKeypadUiState(1, long, "ریال") else null,
        themeRaw = theme,
    )

    private fun suffix(theme: String?) = if (theme == "light") "light" else "dark"

    private fun keypadCase(theme: String?) {
        compose.setContent { AddTransactionScreen(state = state(theme, keypad = true, amount = "")) }
        compose.waitForIdle()
        val screen = compose.onRoot().getUnclippedBoundsInRoot()
        val value = compose.onNodeWithTag(KEYPAD_VALUE_TAG, useUnmergedTree = true)
        assertEquals(long, value.fetchSemanticsNode().config[SemanticsProperties.Text].joinToString("") { it.text })
        val v = value.getUnclippedBoundsInRoot()
        val close = compose.onNodeWithTag(KEYPAD_CLOSE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        // «×» سمت راست صفحه و مبلغ کامل سمت چپ آن (درون صفحه).
        assertTrue("close on the right", close.left > (screen.left + screen.right) / 2)
        assertTrue("value left of close", v.right <= close.left)
        assertTrue("value on screen", v.left >= screen.left)
        capture("add-keypad-v203-long-${suffix(theme)}.png")
    }

    private fun texts(n: SemanticsNode, out: MutableList<SemanticsNode> = mutableListOf()): List<SemanticsNode> {
        if (SemanticsProperties.Text in n.config) out += n
        n.children.forEach { texts(it, out) }
        return out
    }

    private fun formLongCase(theme: String?) {
        compose.setContent { AddTransactionScreen(state = state(theme, keypad = false, amount = long)) }
        compose.waitForIdle()
        val node = compose.onNodeWithTag(FORM_AMOUNT_TAG, useUnmergedTree = true).fetchSemanticsNode()
        // متن کامل (بی «…»).
        assertEquals(long, texts(node).joinToString("") { n -> n.config[SemanticsProperties.Text].joinToString("") { it.text } })
        capture("add-form-v203-long-${suffix(theme)}.png")
    }

    private fun formShortCase(theme: String?) {
        compose.setContent { AddTransactionScreen(state = state(theme, keypad = false, amount = "۱,۲۳۴")) }
        compose.waitForIdle()
        val field = compose.onNodeWithTag(FORM_AMOUNT_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val node = compose.onNodeWithTag(FORM_AMOUNT_TAG, useUnmergedTree = true).fetchSemanticsNode()
        val density = compose.activity.resources.displayMetrics.density
        val left = texts(node).minOf { it.boundsInRoot.left } / density
        // چپ‌چین (پیش‌تر وسط فیلد).
        assertTrue("short amount sits at the left edge of the field ($left vs ${field.left})", left - field.left.value <= 2f)
        capture("add-form-v203-${suffix(theme)}.png")
    }

    @Test fun keypadLongAmountDark() = keypadCase(null)

    @Test fun keypadLongAmountLight() = keypadCase("light")

    @Test fun formLongAmountDark() = formLongCase(null)

    @Test fun formLongAmountLight() = formLongCase("light")

    @Test fun formShortAmountLeftDark() = formShortCase(null)

    @Test fun formShortAmountLeftLight() = formShortCase("light")
}
