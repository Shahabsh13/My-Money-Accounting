package com.maymoney.app.ui.feature.transactions

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.domain.model.TransactionListItem
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.ROW_TAGS_TAG
import kotlinx.coroutines.flow.flowOf
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * UI-M4 (نمونهٔ طراحی ۴، تأیید مالک ۲۰۲۶-۱۲-۳۱): فهرست تراکنش‌ها به زبان طراحی خانه/صورتحساب — سربرگ روز چسبان، خط برچسب‌ها زیر
 * عنوان که اگر جا نشود افقی پیمایش می‌شود، چیپ‌های پروژه و عضو خانواده (B192/N17) و باز/بسته شدن نرم کارت بی جابه‌جایی بخش بسته.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class TransactionsListDesignTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val density get() = compose.activity.resources.displayMetrics.density

    private fun item(
        position: Int, title: String, kind: RecentKind = RecentKind.Expense, amount: String = "− ۱۲۰,۰۰۰ ریال",
        fee: Boolean = false, compound: Boolean = false, reversal: String? = null, corrected: String? = null, check: String? = null,
        project: String? = null, family: String? = null,
    ) = TransactionListRowUi.Item(
        position, title, false, kind, amount, fee, compound, reversal, corrected, check, TransactionListIcon.Emoji("📉"), project, family,
    )

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun dayHeaderIsStickyAndTheNextDayPushesItAway() {
        val rows = buildList {
            add(TransactionListRowUi.Day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", "۷۱,۷۴۵,۰۰۰ ریال"))
            (0 until 25).forEach { add(item(100 - it, "سند روز اول $it")) }
            add(TransactionListRowUi.Day("1405/09/16", "دوشنبه، ۱۶ آذر ۱۴۰۵", "−۳۵۰,۰۰۰ ریال"))
            (0 until 20).forEach { add(item(60 - it, "سند روز دوم $it")) }
        }
        compose.setContent {
            val items = remember { flowOf(PagingData.from(rows)) }.collectAsLazyPagingItems()
            TransactionsScreen(state = TransactionsUiState(countText = "۴۵ سند مالی ثبت‌شده در سیستم"), rows = items, onFilter = {}, onQuery = {})
        }
        compose.waitForIdle()
        val list = compose.onNodeWithTag(TRANSACTIONS_LIST_TAG, useUnmergedTree = true)
        // گره معنایی سربرگ درون padding بالای ۱۰dp آن است؛ سربرگ چسبیده ⇒ لبهٔ بالای جعبه‌اش = لبهٔ بالای فهرست.
        val listTop = list.fetchSemanticsNode().boundsInRoot.top + 10f * density
        // فهرست: [سرصفحه، جست‌وجو، روز اول (۲)، ۲۵ کارت (۳..۲۷)، روز دوم (۲۸)، ۲۰ کارت]. کارتی از روز اول بالای فهرست ⇒ سربرگش چسبیده.
        list.performScrollToIndex(12)
        compose.waitForIdle()
        val first = compose.onNode(hasContentDescription("روز سه\u200cشنبه، ۱۷ آذر ۱۴۰۵"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(listTop, first.top, 1.5f)
        capture("transactions-sticky-day-dark")
        // روز دوم به بالا رسید ⇒ سربرگ آن جای سربرگ روز اول را می‌گیرد.
        list.performScrollToIndex(35)
        compose.waitForIdle()
        val second = compose.onNode(hasContentDescription("روز دوشنبه، ۱۶ آذر ۱۴۰۵"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(listTop, second.top, 1.5f)
        assertEquals(1, compose.onAllNodesWithTag(TX_DAY_HEADER_TAG, useUnmergedTree = true).fetchSemanticsNodes().count { it.boundsInRoot.top <= listTop + 1.5f })
    }

    @Test
    fun tagsSitOnTheirOwnLineUnderTheTitleAndScrollWhenTheyDoNotFit() {
        var chip: Pair<Int, Boolean>? = null
        val rows = listOf(
            TransactionListRowUi.Day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", "۰ ریال"),
            item(
                7, "قبض برق ساختمان", fee = true, compound = true, reversal = "عطف به #۴", corrected = "۵", check = "وضعیت چک: در جریان",
                project = "بازسازی آشپزخانهٔ خانهٔ پدری", family = "سارا محمدی",
            ),
            item(6, "نان"),
        )
        var themeRaw by mutableStateOf<String?>(null)
        compose.setContent {
            val items = remember { flowOf(PagingData.from(rows)) }.collectAsLazyPagingItems()
            TransactionsScreen(
                state = TransactionsUiState(themeRaw = themeRaw), rows = items, onFilter = {}, onQuery = {},
                actions = TransactionCardActions(onChip = { p, r -> chip = p to r }),
            )
        }
        for (theme in listOf<String?>(null, "light")) {
            themeRaw = theme
            compose.waitForIdle()
            capture("transactions-tags-line-${if (theme == null) "dark" else "light"}")
            // فقط کارتی که برچسب دارد خط برچسب دارد.
            val lines = compose.onAllNodesWithTag(ROW_TAGS_TAG, useUnmergedTree = true).fetchSemanticsNodes()
            assertEquals(1, lines.size)
            val line = lines.single()
            // خط برچسب‌ها زیر عنوان است (سطر خودش)، نه کنار آن.
            val title = compose.onNodeWithText("قبض برق ساختمان", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue("tags line (${line.boundsInRoot.top}) under title (${title.bottom})", line.boundsInRoot.top >= title.bottom - 0.5f)
            // تک‌سطری: ارتفاع یک چیپ، نه دو سطر شکسته.
            assertTrue("single line: ${line.boundsInRoot.height / density}dp", line.boundsInRoot.height <= 20f * density)
            // جا نمی‌شود ⇒ پیمایش افقی دارد (هیچ چیپی بریده یا شکسته نمی‌شود).
            val range = line.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange)
            assertTrue("horizontal scroll", range != null && range.maxValue() > 0f)
            // B192 (N17): چیپ پروژه و عضو خانواده با متن کامل در توضیح دسترس‌پذیری.
            compose.onNode(hasContentDescription("پروژه: بازسازی آشپزخانهٔ خانهٔ پدری"), useUnmergedTree = true).assertExists()
            compose.onNode(hasContentDescription("عضو خانواده: سارا محمدی"), useUnmergedTree = true).assertExists()
            // چیپ معنای متن خودش را دارد (clearAndSetSemantics)؛ در درخت ادغام‌شده (همان که دسترس‌پذیری می‌بیند) دقیقاً یک گره.
            compose.onNodeWithText("+کارمزد").assertExists()
            compose.onNodeWithText("سند مرکب").assertExists()
        }
        // لمس «اصلاح در # ۵ ↗» همان کار قبلی را می‌کند (سند اصلاحی را باز و نمایان می‌کند).
        compose.onNodeWithText("اصلاح در # ۵ ↗").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(7 to false, chip)
        compose.onNodeWithText("عطف به #۴").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(7 to true, chip)
    }

    @Test
    fun projectAndFamilyComeFromTheDocumentAndHideWhenAbsent() {
        val settings = HomeSettings(numberFormatRaw = "standard")
        val withMeta = TransactionsFormatter.item(
            TransactionListItem(6, "قبض برق", RecentKind.Expense, 1_205_000, false, false, null, null, null, false, TransactionListIcon.Emoji("🍔"), "بازسازی", "سارا"),
            settings,
        )
        assertEquals("بازسازی", withMeta.project)
        assertEquals("سارا", withMeta.family)
        assertTrue(withMeta.hasTags)
        val tags = transactionTags(withMeta, TransactionCardActions())
        assertEquals(listOf("بازسازی", "سارا"), tags.map { it.text })
        assertEquals(listOf("پروژه: بازسازی", "عضو خانواده: سارا"), tags.map { it.description })
        val plain = TransactionsFormatter.item(
            TransactionListItem(5, "نان", RecentKind.Expense, 50_000, false, false, null, null, null, false, TransactionListIcon.Emoji("🍔")),
            settings,
        )
        assertNull(plain.project)
        assertNull(plain.family)
        assertFalse(plain.hasTags)
        assertTrue(transactionTags(plain, TransactionCardActions()).isEmpty())
    }

    private fun card(position: Int) = TransactionCardUi(
        position = position, flowFrom = "ملت", flowTo = "خوراک", flowTransfer = false, fromTone = "name", toTone = "expense", bankMarks = emptyMap(),
        documentNumber = "#۷", methodKey = "cash", methodLabel = "نقدی", feeText = null, project = null, member = null, compound = false,
        description = "خرید نان و لبنیات", legsFromLabel = null, legsFrom = emptyList(), legsToLabel = null, legsTo = emptyList(), attachmentLabel = null,
        reversalNote = null, correctedNote = null, check = null, locked = false, correctionLabel = "اصلاحی", linkedLabel = null, linkedPosition = null,
        deleteLabel = "حذف", cancel = false,
    )

    @Test
    fun expandAndCollapseSlideSmoothlyWithoutMovingTheCollapsedPart() {
        val rows = listOf(
            TransactionListRowUi.Day("1405/09/17", "سه\u200cشنبه، ۱۷ آذر ۱۴۰۵", "۰ ریال"),
            item(7, "نان"),
            item(6, "شیر"),
        )
        var state by mutableStateOf(TransactionsUiState())
        compose.setContent {
            val items = remember { flowOf(PagingData.from(rows)) }.collectAsLazyPagingItems()
            TransactionsScreen(state = state, rows = items, onFilter = {}, onQuery = {})
        }
        compose.waitForIdle()
        fun titleTop() = compose.onNodeWithText("نان", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        fun nextTop() = compose.onNodeWithText("شیر", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        fun details() = compose.onAllNodesWithTag(TX_DETAILS_TAG, useUnmergedTree = true).fetchSemanticsNodes()
        val titleBefore = titleTop()
        val nextBefore = nextTop()
        assertTrue(details().isEmpty())

        compose.mainClock.autoAdvance = false
        // ساعت ایستاده: تغییر حالت را صریح به Recomposer برسان (اعلان snapshot) و سپس فقط با فریم‌های ساعت جلو برو تا زمان‌بندی قطعی باشد.
        fun change(next: TransactionsUiState) {
            compose.runOnUiThread { state = next }
            Snapshot.sendApplyNotifications()
            compose.waitForIdle()
        }
        change(TransactionsUiState(expanded = 7, card = card(7)))
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        // در میانهٔ باز شدن: جزئیات هست ولی هنوز کوتاه‌تر از اندازهٔ نهایی؛ ردیف بعد کمی پایین رفته، نه یک‌باره.
        val midHeight = details().single().boundsInRoot.height
        val midNext = nextTop()
        assertEquals("collapsed part never moves", titleBefore, titleTop(), 0.5f)
        compose.mainClock.advanceTimeBy(1_500)
        val fullHeight = details().single().boundsInRoot.height
        val fullNext = nextTop()
        assertTrue("expanding: mid $midHeight < full $fullHeight", midHeight > 0f && midHeight < fullHeight)
        assertTrue("next row moves gradually: $nextBefore < $midNext < $fullNext", midNext > nextBefore && midNext < fullNext)
        assertEquals(titleBefore, titleTop(), 0.5f)

        // بسته شدن: جزئیات با همان محتوا جمع می‌شود (نه یک‌باره خالی) و ردیف بعد نرم بالا می‌آید.
        change(TransactionsUiState())
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(64)
        val closing = details()
        assertEquals(1, closing.size)
        assertTrue("collapsing: ${closing.single().boundsInRoot.height} < $fullHeight", closing.single().boundsInRoot.height < fullHeight)
        assertTrue(nextTop() < fullNext && nextTop() > nextBefore)
        assertEquals(titleBefore, titleTop(), 0.5f)
        compose.mainClock.advanceTimeBy(1_500)
        assertTrue(details().isEmpty())
        assertEquals(nextBefore, nextTop(), 0.5f)
        compose.mainClock.autoAdvance = true
    }
}
