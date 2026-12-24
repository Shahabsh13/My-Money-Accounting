package com.maymoney.app.ui.feature.addtransaction

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import com.maymoney.app.ui.components.SemanticsBoundsDump
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * فاز C (C-4b): روش «چک صیادی» فرم سند با همان دادهٔ مرجع WebView (`tools/reference-capture/screens/check-form.cjs`، seed9، سند #۱۴،
 * امروز دوشنبه ۱۶ آذر ۱۴۰۵): فرم پرداخت پس از لمس «چک صیادی» (`check-form-expense`)، بخش «مشخصات چک صیادی» پرداخت و دریافت
 * (`check-form-section`، `check-form-income-section`) و ثبت خالی با خطاهای درون‌فیلد (`check-form-errors`)، تیره و روشن، با `.bounds.txt`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class CheckFormScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun save(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }

    private val shown = mutableStateOf<AddTransactionUiState?>(null)
    private var actions = DocumentFormActions()

    private fun show(state: AddTransactionUiState) {
        val first = shown.value == null
        shown.value = state
        if (first) compose.setContent { val current by shown; current?.let { AddTransactionScreen(state = it, actions = actions) } }
        compose.waitForIdle()
    }

    private val themes = listOf(null to "dark", "light" to "light")
    private val refDate = "(امروز) دوشنبه ۱۶ آذر ۱۴۰۵"

    private fun check(income: Boolean) = CheckFormUi(
        chip = if (income) null else "چک صادرشده (پرداختی)",
        systemName = if (income) "اسناد دریافتنی" else "اسناد پرداختنی",
        systemPicture = if (income) "📄" else "🧾",
        systemHint = if (income) CheckFormUi.SYSTEM_HINT else null,
        dueBadge = "سررسید: ۱۴۰۵/۰۹/۱۶",
        dueLabel = refDate,
    )

    private fun state(theme: String?, income: Boolean = false, errors: Map<String, String> = emptyMap()) = AddTransactionUiState(
        type = if (income) "income" else "expense",
        title = if (income) "ثبت دریافت" else "ثبت پرداخت",
        subtitle = (if (income) "ثبت وجوه دریافتی یا واریزی به حساب‌ها" else "ثبت هزینه‌ها و مبالغ پرداختی") + " (با چک صیادی)",
        documentBadge = "سند #۱۴",
        dateLabel = refDate,
        partyLabel = if (income) "دریافت از:" else "پرداخت به:",
        walletLabel = if (income) "به حساب:" else "از حساب:",
        submitLabel = if (income) "ثبت سند درآمد" else "ثبت سند هزینه",
        compoundLabel = if (income) "دریافت مرکب" else "پرداخت مرکب",
        themeRaw = theme,
        method = "check",
        check = check(income),
        showErrors = errors.isNotEmpty(),
        fieldErrors = errors,
    )

    @Test
    fun expenseFormLikeReference() {
        for ((theme, suffix) in themes) {
            show(state(theme))
            compose.onNodeWithText("مبلغ چک").assertExists()
            compose.onNodeWithText("اسناد پرداختنی").assertExists()
            compose.onNodeWithText("در جریان").assertExists()
            compose.onNodeWithText("این عملیات کارمزد دارد").assertDoesNotExist()
            save("check-form-expense-$suffix")
        }
    }

    @Test
    fun expenseSectionLikeReference() {
        for ((theme, suffix) in themes) {
            show(state(theme))
            compose.onNodeWithText("انتخاب حساب بانکی دسته‌چک...").performScrollTo()
            compose.waitForIdle()
            compose.onNodeWithText("چک صادرشده (پرداختی)").assertExists()
            compose.onNodeWithText("سررسید: ۱۴۰۵/۰۹/۱۶").assertExists()
            compose.onNodeWithText("+۶ ماه").assertExists()
            save("check-form-section-$suffix")
        }
    }

    @Test
    fun incomeSectionLikeReference() {
        for ((theme, suffix) in themes) {
            show(state(theme, income = true))
            compose.onNodeWithText("(الزامی)").performScrollTo()
            compose.waitForIdle()
            compose.onNodeWithText("چک صادرشده (پرداختی)").assertDoesNotExist()
            compose.onNodeWithText("اسناد دریافتنی").assertExists()
            compose.onNodeWithText(CheckFormUi.SYSTEM_HINT).assertExists()
            save("check-form-income-section-$suffix")
        }
    }

    @Test
    fun errorsLikeReference() {
        val errors = mapOf(
            "amount" to "لطفاً مبلغ چک را وارد فرمایید.",
            "party" to "لطفاً پرداخت به: را انتخاب کنید.",
            "checkNumber" to "شماره برگ چک الزامی است.",
            "checkBank" to "لطفاً حساب بانکی صاحب دسته‌چک را انتخاب فرمایید.",
        )
        for ((theme, suffix) in themes) {
            show(state(theme, errors = errors))
            compose.onNodeWithText("شماره برگ چک الزامی است.").performScrollTo()
            compose.waitForIdle()
            compose.onNodeWithText("لطفاً حساب بانکی صاحب دسته‌چک را انتخاب فرمایید.").assertExists()
            save("check-form-errors-$suffix")
        }
    }

    @Test
    fun actionsReachTheViewModel() {
        val events = mutableListOf<String>()
        actions = DocumentFormActions(
            onMethod = { events += "method:$it" },
            onQuickDue = { events += "due:$it" },
            onDuePicker = { events += "picker" },
            onDueNext = { events += "next" },
            onCheckBank = { events += "bank" },
        )
        show(state(null))
        compose.onNodeWithText("عادی (نقد / واریز بانکی)").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("+۳ ماه").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("روز بعد سررسید").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("حساب بانکی صاحب دسته‌چک").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("method:normal", "due:3", "next", "bank"), events)
    }
}
