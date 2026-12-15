package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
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
 * رندر فرم ثبت سند (۵د، آزمایشی) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با وضعیت فرم «پرداخت» خالی seed9 (`add-dark-expense.png`
 * مرجع WebView)؛ تصویر در `app/build/home-screenshots` منتشر می‌شود.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class AddTransactionScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun expenseFormMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val state = AddTransactionUiState(
            documentBadge = "سند #۱۴",
            dateRaw = "1405/09/17",
            dateLabel = "(امروز) سه\u200cشنبه ۱۷ آذر ۱۴۰۵",
            showErrors = true,
            errors = listOf("مبلغ تراکنش مشخص نشده است.", "پرداخت به: انتخاب نشده است.", "از حساب: انتخاب نشده است."),
            // گذر میانی: مثل مرجع موبایل (فرم خالی، «ثبت»، بستن صفحه‌کلید)، خطاها درون فیلدها (067 + 054–056).
            fieldErrors = mapOf(
                "amount" to "لطفاً مبلغ تراکنش را وارد فرمایید.",
                "party" to "لطفاً پرداخت به: را انتخاب کنید.",
                "wallet" to "لطفاً از حساب: را مشخص کنید.",
            ),
        )
        compose.setContent {
            AddTransactionScreen(
                state = state,
                onClose = { events += "close" },
                onPreviousDay = { events += "prev" },
                onOpenPicker = { events += "picker$it" },
                onToggleFee = { events += "fee" },
                onSubmit = { events += "submit" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("ثبت پرداخت").assertExists()
        compose.onNodeWithText("سند #۱۴").assertExists()
        compose.onNodeWithText("ثبت هزینه‌ها و مبالغ پرداختی").assertExists()
        compose.onNodeWithText("پرداخت مرکب").assertExists()
        compose.onNodeWithText("(امروز) سه\u200cشنبه ۱۷ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("عادی (نقد / واریز بانکی)").assertExists()
        compose.onNodeWithText("مبلغ تراکنش").assertExists()
        compose.onNodeWithText("انتخاب سرفصل / شخص...").assertExists()
        compose.onNodeWithText("ثبت سند هزینه").assertExists()
        compose.onNodeWithText("لطفاً مبلغ تراکنش را وارد فرمایید.").assertExists()
        compose.onNodeWithText("لطفاً پرداخت به: را انتخاب کنید.", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("لطفاً از حساب: را مشخص کنید.", useUnmergedTree = true).assertExists()
        // فهرست جدای خطا (پیش از گذر میانی) دیگر نیست؛ متن دامنه فقط در وضعیت است.
        compose.onNodeWithText("مبلغ تراکنش مشخص نشده است.").assertDoesNotExist()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "add-expense-dark.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "add-expense-dark")
        // زمینهٔ صفحه (#0B111A) در حاشیهٔ چپ زیر سربرگ.
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((3 * density).toInt(), (130 * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((0xFF0B111A.toInt() shr s) and 0xFF)) <= 2 })

        compose.onNodeWithText("انتخاب سرفصل / شخص...").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("ثبت سند هزینه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("picker1", "submit"), events)
    }

    /** ۵ه-۳: صفحه‌کلید مبلغ (چیدمان 225/235) با پیش‌نویس «۱٬۲۳۴٬۵۶۷» (`kp-typed-dark` مرجع WebView). */
    @Test
    fun amountKeypadMatchesTheWebViewReference() {
        val events = mutableListOf<String>()
        val state = AddTransactionUiState(
            documentBadge = "سند #۱",
            dateRaw = "1405/09/18",
            dateLabel = "(امروز) چهارشنبه ۱۸ آذر ۱۴۰۵",
            keypad = AmountKeypadUiState(1, "۱٬۲۳۴٬۵۶۷", "ریال"),
        )
        compose.setContent {
            AddTransactionScreen(
                state = state,
                onSubmit = { events += "submit" },
                onKeypadDigits = { events += "d$it" },
                onKeypadBackspace = { events += "back" },
                onKeypadClear = { events += "clear" },
                onKeypadConfirm = { events += "ok" },
                onKeypadClose = { events += "close" },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("۱٬۲۳۴٬۵۶۷").assertExists()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "add-keypad-dark.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "add-keypad-dark")
        compose.onNodeWithText("۷").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("۰۰۰").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("⌫").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("C").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("تأیید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("×").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("d7", "d000", "back", "clear", "ok", "close"), events)
    }

    /** ۵ه-۳ج: فرم «پرداخت» در تم روشن با کارمزد روشن (`form-light`/`formfee` مرجع WebView). */
    @Test
    fun expenseFormLightMatchesTheWebViewReference() {
        var feeTaps = 0
        val state = AddTransactionUiState(
            documentBadge = "سند #۱",
            dateRaw = "1405/09/18",
            dateLabel = "(امروز) چهارشنبه ۱۸ آذر ۱۴۰۵",
            amountText = "۱،۲۳۴،۵۶۷",
            feeEnabled = true,
            themeRaw = "light",
        )
        compose.setContent { AddTransactionScreen(state = state, onOpenKeypad = { if (it == 2) feeTaps++ }) }
        compose.waitForIdle()
        compose.onNodeWithText("مبلغ کارمزد (ریال)").assertExists()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "add-expense-light.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, "add-expense-light")
        // زمینهٔ صفحه در تم روشن (#DFE8EE).
        val density = compose.activity.resources.displayMetrics.density
        val pixel = bitmap.getPixel((3 * density).toInt(), (130 * density).toInt())
        assertTrue(Integer.toHexString(pixel), listOf(16, 8, 0).all { s -> kotlin.math.abs(((pixel shr s) and 0xFF) - ((0xFFDFE8EE.toInt() shr s) and 0xFF)) <= 2 })
        compose.onNodeWithText("مبلغ کارمزد (ریال)").assertExists()
        assertEquals(0, feeTaps)
    }
}
