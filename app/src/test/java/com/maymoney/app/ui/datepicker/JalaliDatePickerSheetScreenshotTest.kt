package com.maymoney.app.ui.datepicker

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.domain.JalaliDate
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
 * انتخابگر تاریخ بومی (۵ه-۳ب) در برابر `Nk` WebView (مرجع `tools/reference-capture/screens/datepicker.cjs`، ۱۸ آذر ۱۴۰۵): تاریخ در انتظار،
 * «تأیید تاریخ»، «امروز»، ماه قبل، سال‌ها و ×؛ تصویرها در `app/build/home-screenshots`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class JalaliDatePickerSheetScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = JalaliDate(1405, 9, 18)

    private fun save(name: String): Bitmap {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name.removeSuffix(".png"))
        return bitmap
    }

    @Test
    fun pendingDateIsReturnedOnlyOnConfirm() {
        val selected = mutableListOf<JalaliDate>()
        var dismissed = 0
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                JalaliDatePickerSheet(value = today, today = today, onDateSelected = { selected += it }, onDismiss = { dismissed++ })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("آذر").assertExists()
        compose.onNodeWithText("۱۴۰۵").assertExists()
        compose.onNodeWithText("تأیید تاریخ").assertExists()
        val bitmap = save("date-picker-dark.png")
        // زمینهٔ برگه (#181B20) نزدیک لبهٔ راست، کمی بالاتر از کارت تقویم.
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((390 * density).toInt(), (400 * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((0xFF181B20.toInt() shr s) and 0xFF)) <= 2 })

        // لمس روز فقط در انتظار می‌گذارد؛ روز آینده غیرفعال است.
        compose.onNodeWithText("۱۰").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(selected.isEmpty())
        // «تأیید تاریخ» تاریخ در انتظار را می‌دهد و می‌بندد؛ «امروز» دوباره ۱۸ آذر را در انتظار می‌گذارد.
        compose.onNodeWithText("تأیید تاریخ").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(JalaliDate(1405, 9, 10)), selected)
        assertEquals(1, dismissed)
        compose.onNodeWithText("امروز").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تأیید تاریخ").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(JalaliDate(1405, 9, 18), selected.last())
        // سال‌ها: لمس «۱۴۰۵» فهرست سال‌ها (۱۴۰۵ تا ۱۳۹۳)، انتخاب ۱۴۰۴ به روزهای آذر ۱۴۰۴ برمی‌گردد.
        compose.onNodeWithText("۱۴۰۵").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("انتخاب سال شمسی").assertExists()
        compose.onNodeWithText("۱۳۹۳").assertExists()
        compose.onNodeWithText("۱۴۰۴").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("۱۵").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تأیید تاریخ").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(JalaliDate(1404, 9, 15), selected.last())
        compose.onNodeWithText("×").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(3, selected.size)
        assertEquals(4, dismissed)
    }

    @Test
    fun lightThemeMatchesTheWebViewReference() {
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                // A-2: مرجع روشن (`tools/reference-capture/screens/datepicker.cjs`) فرم را زیر سال مالی فعالی که ۱۴۰۵/۰۹/۱۰ تمام
                // می‌شود باز می‌کند؛ پس تاریخ فرم (و روز در انتظار تقویم) همان حد ۱۰ آذر است، نه امروز (۱۸ آذر، غیرفعال).
                JalaliDatePickerSheet(
                    value = JalaliDate(1405, 9, 10), today = today, onDateSelected = {}, onDismiss = {},
                    maxDate = JalaliDate(1405, 9, 10), themeRaw = "light",
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("تأیید تاریخ").assertExists()
        val bitmap = save("date-picker-light.png")
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((390 * density).toInt(), (400 * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - 0xFF) <= 2 })
    }
}
