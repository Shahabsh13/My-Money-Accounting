package com.maymoney.app.ui.feature.transactions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.domain.usecase.reports.ReportRangePickerRules
import com.maymoney.app.ui.components.SemanticsBoundsDump
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * رندر واقعی «فیلتر تراکنش» فهرست تراکنش‌ها (فاز C، C-1c) روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با نام‌های مرجع موبایل WebView
 * (`tools/reference-capture/screens/transactions-filter.cjs`، seed9، امروز ۱۴۰۵/۰۹/۱۶): برگهٔ پایین (`tx-filter-sheet`،
 * `tx-filter-sheet-filled` با «انتقال» خاموش و بازهٔ ۱۰ تا ۱۶ آذر)، نمای پیشرفته (`tx-filter-advanced`، `-advanced-end` پس از
 * اسکرول تا پایان؛ B43)، انتخابگر بازه پس از لمس روز ۱۰ (`tx-filter-range`) و فهرست با دو فیلتر (`tx-filter-active`: دکمهٔ
 * کهربایی و نوار بنفش)، هر کدام تیره و روشن.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TransactionFilterScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun item(position: Int, title: String, kind: RecentKind, amount: String, emoji: String, struck: Boolean = false, reversal: String? = null, corrected: String? = null, check: String? = null) =
        TransactionListRowUi.Item(position, title, struck, kind, amount, false, false, reversal, corrected, check, TransactionListIcon.Emoji(emoji))

    /** seed9 با «انتقال» خاموش و بازهٔ ۱۴۰۵/۰۹/۱۰ تا ۱۴۰۵/۰۹/۱۶. */
    private val filteredRows = listOf(
        TransactionListRowUi.Day("1405/09/16", "امروز، ۱۶ آذر ۱۴۰۵", "۰ ریال"),
        item(4, "برگشت تاکسی", RecentKind.Reversal, "↺ ۱۲۰،۰۰۰ ریال", "📈", reversal = "عطف به #۴"),
        item(3, "تاکسی", RecentKind.Expense, "− ۱۲۰،۰۰۰ ریال", "📉", struck = true, corrected = "۵"),
        TransactionListRowUi.Day("1405/09/15", "دیروز، ۱۵ آذر ۱۴۰۵", "−۳۵۰٬۰۰۰ ریال"),
        item(1, "ناهار", RecentKind.Expense, "− ۳۵۰،۰۰۰ ریال", "🍔"),
        TransactionListRowUi.Day("1405/09/14", "شنبه، ۱۴ آذر ۱۴۰۵", "۵۰٬۰۰۰٬۰۰۰ ریال"),
        item(0, "حقوق آذر", RecentKind.Income, "+ ۵۰،۰۰۰،۰۰۰ ریال", "📈"),
        TransactionListRowUi.Day("1405/09/12", "پنجشنبه، ۱۲ آذر ۱۴۰۵", "−۳٬۰۰۰٬۰۰۰ ریال"),
        item(9, "چک اجاره", RecentKind.Expense, "− ۳،۰۰۰،۰۰۰ ریال", "🍔", check = "وضعیت چک: در جریان"),
        TransactionListRowUi.Day("1405/09/11", "چهارشنبه، ۱۱ آذر ۱۴۰۵", "−۹۰٬۰۰۰٬۰۰۰ ریال"),
        item(12, "بزرگ", RecentKind.Expense, "− ۹۰،۰۰۰،۰۰۰ ریال", "📉"),
    )

    private val base = TransactionsUiState(countText = "۱۳ سند مالی ثبت‌شده در سیستم", reversalCount = "۱")
    private val filled = TransactionAdvancedFilter(transfer = false, startDate = "1405/09/10", endDate = "1405/09/16")

    private var current by mutableStateOf(base)
    private var actions by mutableStateOf(TransactionFilterActions())
    private var started = false

    private fun render(state: TransactionsUiState) {
        current = state
        if (!started) {
            started = true
            compose.setContent {
                val flow = remember { flowOf(PagingData.from(filteredRows)) }
                TransactionsScreen(state = current, rows = flow.collectAsLazyPagingItems(), onFilter = {}, onQuery = {}, filterActions = actions)
            }
        }
        compose.waitForIdle()
    }

    private fun both(name: String, state: TransactionsUiState, before: () -> Unit = {}) {
        for (theme in listOf("dark", "light")) {
            render(state.copy(themeRaw = if (theme == "light") "light" else null))
            before()
            compose.waitForIdle()
            save("$name-$theme")
        }
    }

    /** انتخابگر پس از لمس «از تاریخ» و روز ۱۰ (مرحلهٔ ۲؛ امروز ۱۴۰۵/۰۹/۱۶). */
    private fun rangeAfterDay10() = run {
        val today = "1405/09/16"
        val opened = ReportRangePickerRules.open("", "", today)
        val (step2, range) = ReportRangePickerRules.tapDay(opened, 10)
        assertEquals(null, range)
        ReportsViewModel.pickerState(step2, today, JalaliDate(1405, 9, 16))
    }

    @Test
    fun sheetAndAdvancedMatchTheReference() {
        both("tx-filter-sheet", base.copy(filterPanel = TransactionFilterPanelUi()))
        compose.onNodeWithText("نشان دادن گزارش با بازه زمانی :").assertExists()
        compose.onNodeWithText("فیلتر پیشرفته").assertExists()
        both("tx-filter-sheet-filled", base.copy(filterPanel = TransactionFilterPanelUi(draft = filled)))
        compose.onNodeWithText("1405/09/10").assertExists()
        compose.onNodeWithText("1405/09/16").assertExists()
        both("tx-filter-advanced", base.copy(filterPanel = TransactionFilterPanelUi(advanced = true)))
        compose.onNodeWithText("همه پروژه‌ها").assertExists()
        compose.onNodeWithText("دسته‌بندی :").assertExists()
        both("tx-filter-advanced-end", base.copy(filterPanel = TransactionFilterPanelUi(advanced = true))) {
            compose.onNode(hasScrollAction() and hasAnyDescendant(hasText("دسته‌بندی :")), useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
        }
        compose.onNodeWithText("فقط دارای پیوست").assertExists()
        both("tx-filter-range", base.copy(filterPanel = TransactionFilterPanelUi(draft = TransactionAdvancedFilter(), picker = rangeAfterDay10())))
        compose.onNodeWithText("مرحله ۲ از ۲: انتخاب «تا تاریخ»").assertExists()
    }

    @Test
    fun activeFiltersShowTheAmberButtonAndPurpleBanner() {
        val active = base.copy(filterCount = 2, filterBanner = TransactionsViewModel.bannerText(2))
        both("tx-filter-active", active)
        compose.onNodeWithText("۲ فیلتر روی لیست اسناد اعمال شده است").assertExists()
        compose.onNodeWithText("پاک کردن فیلترها").assertExists()
        compose.onNodeWithContentDescription("فیلترهای فعال (برای ویرایش کلیک کنید)").assertExists()
    }

    @Test
    fun touchesReachTheirActions() {
        val log = mutableListOf<String>()
        actions = TransactionFilterActions(
            onOpen = { log += "open" }, onToggle = { log += "toggle:$it" }, onMode = { log += "mode:$it" }, onApply = { log += "apply" },
            onDates = { log += "dates" }, onClear = { log += "clear" }, onClose = { log += "close" },
        )
        render(base.copy(filterCount = 1, filterBanner = TransactionsViewModel.bannerText(1)))
        compose.onNodeWithContentDescription("فیلترهای فعال (برای ویرایش کلیک کنید)").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("پاک کردن فیلترها").performSemanticsAction(SemanticsActions.OnClick)
        render(base.copy(filterPanel = TransactionFilterPanelUi()))
        compose.onNodeWithContentDescription("انتقال").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("از تاریخ").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("فیلتر پیشرفته").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("اعمال فیلتر").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithContentDescription("بستن").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("open", "clear", "toggle:transfer", "dates", "mode:true", "apply", "close"), log)
    }

    private fun save(name: String) {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }
}
