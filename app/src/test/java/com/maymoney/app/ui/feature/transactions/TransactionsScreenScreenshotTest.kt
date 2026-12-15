package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.components.SemanticsBoundsDump
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.ui.feature.home.HomeAction
import kotlinx.coroutines.flow.flowOf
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
 * رندر واقعی صفحهٔ «دفتر تراکنش‌ها و اسناد» روی JVM (Robolectric، ۳۹۳×۸۷۳dp) با همان ردیف‌های مرجع WebView seed9
 * (`tx-dark.png`). تصویرها در `app/build/home-screenshots` کنار تصویرهای خانه منتشر می‌شوند.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TransactionsScreenScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun item(
        position: Int, title: String, kind: RecentKind, amount: String, fee: Boolean = false, struck: Boolean = false,
        reversal: String? = null, corrected: String? = null, check: String? = null, emoji: String? = null,
    ) = TransactionListRowUi.Item(
        position, title, struck, kind, amount, fee, false, reversal, corrected, check,
        emoji?.let { TransactionListIcon.Emoji(it) } ?: TransactionListIcon.Kind(kind, false),
    )

    // آیکون‌ها مثل اسکریپت 129 در مرجع موبایل (گذر میانی؛ `TransactionListRules.counterpartyIcon`).
    private val rows = listOf(
        TransactionListRowUi.Day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", "۷۱٬۷۴۵٬۰۰۰ ریال"),
        item(11, "هدیه", RecentKind.Income, "+ ۷۰،۰۰۰،۰۰۰ ریال", emoji = "📈"),
        item(10, "نان", RecentKind.Expense, "− ۵۰،۰۰۰ ریال", emoji = "📉"),
        item(7, "فروش", RecentKind.Income, "+ ۳،۰۰۰،۰۰۰ ریال", emoji = "📈"),
        item(6, "قبض برق", RecentKind.Expense, "− ۱،۲۰۵،۰۰۰ ریال", fee = true, emoji = "🍔"),
        TransactionListRowUi.Day("1405/09/16", "امروز، ۱۶ آذر ۱۴۰۵", "۰ ریال"),
        item(4, "برگشت تاکسی", RecentKind.Reversal, "↺ ۱۲۰،۰۰۰ ریال", reversal = "عطف به #۴", emoji = "📈"),
        item(3, "تاکسی", RecentKind.Expense, "− ۱۲۰،۰۰۰ ریال", struck = true, corrected = "۵", emoji = "📉"),
        item(2, "ملی", RecentKind.Transfer, "⇄ ۲،۰۰۰،۰۰۰ ریال", emoji = "📈"),
        TransactionListRowUi.Day("1405/09/15", "دیروز، ۱۵ آذر ۱۴۰۵", "−۳۵۰٬۰۰۰ ریال"),
        item(1, "ناهار", RecentKind.Expense, "− ۳۵۰،۰۰۰ ریال", emoji = "🍔"),
        TransactionListRowUi.Day("1405/09/12", "پنجشنبه، ۱۲ آذر ۱۴۰۵", "−۳٬۰۰۰٬۰۰۰ ریال"),
        item(9, "چک اجاره", RecentKind.Expense, "− ۳،۰۰۰،۰۰۰ ریال", check = "وضعیت چک: در جریان", emoji = "🍔"),
    )

    private val state = TransactionsUiState(countText = "۱۳ سند مالی ثبت‌شده در سیستم", reversalCount = "۱")

    @Test
    fun transactionsDarkMatchesTheWebViewReference() {
        var filter: TransactionListFilter? = null
        var opened: Int? = null
        var action: HomeAction? = null
        var home = 0
        compose.setContent {
            val items = flowOf(PagingData.from(rows)).collectAsLazyPagingItems()
            TransactionsScreen(
                state = state, rows = items, onFilter = { filter = it }, onQuery = {}, onAction = { action = it },
                onHome = { home++ }, onOpenTransaction = { opened = it },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithText("دفتر تراکنش‌ها و اسناد").assertExists()
        compose.onNodeWithText("۱۳ سند مالی ثبت‌شده در سیستم").assertExists()
        compose.onNodeWithText("سه\u200cشنبه، ۱۷ آذر ۱۴۰۵").assertExists()
        compose.onNodeWithText("۷۱٬۷۴۵٬۰۰۰ ریال").assertExists()
        compose.onNodeWithText("+ ۷۰،۰۰۰،۰۰۰ ریال").assertExists()
        compose.onNodeWithText("+کارمزد").assertExists()
        compose.onNodeWithText("عطف به #۴").assertExists()
        compose.onNodeWithText("اصلاح در # ۵ ↗").assertExists()
        val bitmap = capture()
        save("transactions-dark", bitmap)
        assertPixel(bitmap, 3f, 300f, 0xFF0B111A.toInt())
        compose.onNodeWithText("دریافت").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(TransactionListFilter.Income, filter)
        compose.onNodeWithText("نان").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(10, opened)
        compose.onAllNodesWithText("خانه").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, home)
        compose.onNodeWithText("گزارش‌ها").performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(action == HomeAction.TabReports)
    }

    @Test
    fun transactionsLightMatchesTheWebViewReference() {
        var filter: TransactionListFilter? = null
        compose.setContent {
            val items = flowOf(PagingData.from(rows)).collectAsLazyPagingItems()
            TransactionsScreen(state = state.copy(themeRaw = "light", filter = TransactionListFilter.Reversal), rows = items, onFilter = { filter = it }, onQuery = {})
        }
        compose.waitForIdle()
        compose.onNodeWithText("هدیه").assertExists()
        val bitmap = capture()
        save("transactions-light", bitmap)
        // زمینهٔ main روشن WebView (#E7EFF5).
        assertPixel(bitmap, 3f, 300f, 0xFFE7EFF5.toInt())
        compose.onNodeWithText("همه").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(TransactionListFilter.All, filter)
    }

    private fun capture(): Bitmap {
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        return bitmap
    }

    private fun assertPixel(bitmap: Bitmap, xDp: Float, yDp: Float, expected: Int) {
        val density = compose.activity.resources.displayMetrics.density
        val actual = bitmap.getPixel((xDp * density).toInt(), (yDp * density).toInt())
        val close = listOf(16, 8, 0).all { shift -> kotlin.math.abs(((actual shr shift) and 0xFF) - ((expected shr shift) and 0xFF)) <= 2 }
        assertTrue("pixel ${Integer.toHexString(actual)} != ${Integer.toHexString(expected)}", close)
    }

    private fun save(name: String, bitmap: Bitmap) {
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        SemanticsBoundsDump.write(compose, compose.activity.resources.displayMetrics.density, name)
    }
}
