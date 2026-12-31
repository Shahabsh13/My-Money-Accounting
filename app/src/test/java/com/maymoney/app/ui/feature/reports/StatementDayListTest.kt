package com.maymoney.app.ui.feature.reports

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.theme.Vazirmatn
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
 * UI-M3 (تأیید مالک ۲۰۲۶-۱۲-۳۱): صورتحساب بانک/صندوق با روزهای گروه‌بندی‌شده (سربرگ روز چسبان)، ردیف‌های فشرده (توضیحات تک‌سطری با
 * باز شدن روی لمس)، مبلغ‌های سطر جمع که بریده نمی‌شوند (B191) و ارقام متناسب سراسری.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
class StatementDayListTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun capture(name: String) {
        compose.waitForIdle()
        val root = compose.activity.window.decorView.rootView
        val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { root.draw(Canvas(bitmap)) }
        val dir = File(System.getProperty("user.dir"), "build/home-screenshots").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun row(pos: Int, date: String, amount: String, tone: String, running: String, party: String, notes: String? = null) =
        StatementRowUi("$pos", pos, date, amount, tone, running, "بد", "bed", "🛍️", null, party, notes, emptyList(), false, false)

    private val longNote = "گلیج — توضیح بسیار بلند این سند که در یک سطر جا نمی‌شود و باید با سه نقطه کوتاه شود و با لمس کامل دیده شود"

    private fun page(theme: String?, rows: List<StatementRowUi>, inflow: String = "1,910,292,930 ریال", outflow: String = "1,936,718,540 ریال", final: String = "10,776,959 ریال") =
        AccountStatementPageUi(
            accountId = "1", themeRaw = theme, title = "بانک ملت", subtitle = "شماره حساب: …۳۵۹۱۹", logo = null, logoBackground = 0xFFFDECEF, icon = "🏦",
            desc = true, expanded = true, inflowText = inflow, outflowText = outflow, finalText = final,
            rows = rows, opening = StatementOpeningUi("+ 50,000,000 ریال", "emerald", "50,000,000 ریال", null, "bed", onTop = false),
        )

    private val sample = listOf(
        row(9, "۱۴۰۵/۰۶/۱۵", "- 9,779,842 ریال", "rose", "176,975,409 ریال", "اشخاص متفرقه", longNote),
        row(8, "۱۴۰۵/۰۶/۱۵", "- 1,363,000 ریال", "rose", "186,755,251 ریال", "اشخاص متفرقه", "گلیج"),
        row(7, "۱۴۰۵/۰۶/۱۵", "- 17,000 ریال", "rose", "189,577,251 ریال", "کارمزد انتقال و خدمات بانکی"),
        row(6, "۱۴۰۵/۰۶/۱۴", "- 30,000,000 ریال", "rose", "189,594,251 ریال", "تعمیر و سرویس دوره‌ای"),
        row(5, "۱۴۰۵/۰۶/۱۴", "+ 1,980,000 ریال", "emerald", "219,594,251 ریال", "حقوق"),
    )

    @androidx.compose.runtime.Composable
    private fun frame(content: @androidx.compose.runtime.Composable () -> Unit) {
        val density = compose.activity.resources.displayMetrics.density
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalDensity provides Density(density, fontScale = 1f),
            LocalWebTextMetrics provides true,
            LocalWebTabularDigits provides true,
        ) { Box(Modifier.fillMaxSize().background(Color(0xFF0B111A))) { content() } }
    }

    @Test
    fun groupsConsecutiveRowsByDateKeepingOrderAndNamesWeekday() {
        val days = StatementDays.group(sample)
        assertEquals(listOf("۱۴۰۵/۰۶/۱۵", "۱۴۰۵/۰۶/۱۴"), days.map { it.dateText })
        assertEquals(listOf(listOf(9, 8, 7), listOf(6, 5)), days.map { d -> d.rows.map { it.position } })
        assertEquals(sample.map { it.position }, days.flatMap { d -> d.rows.map { it.position } })
        // ۱۴۰۵/۰۶/۱۵ = ۶ سپتامبر ۲۰۲۶ = یکشنبه؛ ۱۴۰۵/۰۱/۰۱ = ۲۱ مارس ۲۰۲۶ = شنبه.
        assertEquals("یکشنبه", StatementDays.weekday("۱۴۰۵/۰۶/۱۵"))
        assertEquals("شنبه", StatementDays.weekday("1405/01/01"))
        assertNull(StatementDays.weekday("نامعتبر"))
        assertTrue(StatementDays.group(emptyList()).isEmpty())
    }

    // صفحهٔ صورتحساب کل خود را `clickable` (بی‌اثر، برای نگه داشتن لمس) می‌کند و فرزندان بی لمسِ خود در درخت ادغام‌شده در آن ادغام
    // می‌شوند؛ سربرگ روزها و متن مبلغ‌ها در درخت ادغام‌نشده خوانده می‌شوند (ردیف‌ها و توضیحات لمس خود را دارند).
    @Test
    fun dayHeadersOnceCompactRowsNotesExpandAndSummaryAmountsNeverClip() {
        var ui by mutableStateOf(page(null, sample))
        val tapped = mutableListOf<Int>()
        compose.setContent { frame { AccountStatementPage(ui, onClose = {}, onSort = {}, onSummary = {}, onRow = { tapped += it }) } }
        for (theme in listOf("dark", "light")) {
            ui = page(if (theme == "light") "light" else null, sample)
            capture("home-account-statement-days-$theme")
            // تاریخ هر روز یک بار، در سربرگ روز (نه در هر ردیف).
            assertEquals(2, compose.onAllNodesWithTag(DAY_HEADER_TAG, useUnmergedTree = true).fetchSemanticsNodes().size)
            compose.onNode(hasContentDescription("تاریخ ۱۴۰۵/۰۶/۱۵"), useUnmergedTree = true).assertExists()
            // B191: سه مبلغ سطر جمع کامل دیده می‌شوند (بی سرریز افقی).
            val fits = compose.onAllNodesWithTag(FIT_AMOUNT_TAG, useUnmergedTree = true).fetchSemanticsNodes()
            assertEquals(3, fits.size)
            fits.forEach { node ->
                val results = mutableListOf<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
                assertTrue("layout of summary amount", results.isNotEmpty())
                assertFalse("summary amount clipped: ${results[0].layoutInput.text}", results[0].didOverflowWidth)
            }
        }
        ui = page(null, sample)
        compose.waitForIdle()
        val density = compose.activity.resources.displayMetrics.density
        // ردیف فشرده: بی توضیحات ≤ ۵۲dp و با توضیحات ≤ ۶۶dp (پیش‌تر ۷۷٫۲۵ و ۱۰۷٫۲dp بی فاصله‌ها) ⇒ حدود دو برابر ردیف در صفحه.
        val rowNodes = compose.onAllNodesWithTag("statement-row").fetchSemanticsNodes()
        assertEquals(5, rowNodes.size)
        assertTrue(rowNodes[2].boundsInRoot.height <= 52f * density)
        assertTrue(rowNodes[1].boundsInRoot.height <= 66f * density)
        // توضیحات بلند: تک‌سطری؛ لمس خود توضیحات ⇒ متن کامل (بلندتر)، بی باز شدن سند.
        val notes = compose.onAllNodesWithTag("statement-row-notes")[0]
        val before = notes.fetchSemanticsNode().boundsInRoot.height
        notes.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        val after = compose.onAllNodesWithTag("statement-row-notes")[0].fetchSemanticsNode().boundsInRoot.height
        assertTrue("notes expand ($before → $after)", after > before * 1.5f)
        assertTrue(tapped.isEmpty())
        // لمس ردیف همان سند را باز می‌کند (ترتیب ردیف‌ها همان ترتیب ViewModel).
        compose.onAllNodesWithTag("statement-row")[3].performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf(6), tapped)
    }

    @Test
    fun dayHeaderStaysPinnedWhileItsRowsScroll() {
        val many = (0 until 40).map { i -> row(100 - i, if (i < 25) "۱۴۰۵/۰۶/۲۰" else "۱۴۰۵/۰۶/۱۹", "- ${i + 1},000 ریال", "rose", "${500 - i},000 ریال", "ردیف $i") }
        compose.setContent { frame { AccountStatementPage(page(null, many), onClose = {}, onSort = {}, onSummary = {}, onRow = {}) } }
        compose.waitForIdle()
        val list = compose.onNodeWithTag("home-account-statement-list", useUnmergedTree = true)
        // گره معنایی سربرگ درون padding بالای ۶dp آن است؛ سربرگ چسبیده ⇒ لبهٔ بالای جعبه‌اش = لبهٔ بالای فهرست.
        val listTop = list.fetchSemanticsNode().boundsInRoot.top + 6f * compose.activity.resources.displayMetrics.density
        // فهرست: [سربرگ ۲۰، کارت ۲۰، سربرگ ۱۹، کارت ۱۹، ابتدای دوره]. کارت روز ۲۰ بالای فهرست ⇒ سربرگش هنوز همان‌جا چسبیده است.
        list.performScrollToIndex(1)
        compose.waitForIdle()
        val pinned = compose.onNode(hasContentDescription("تاریخ ۱۴۰۵/۰۶/۲۰"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(listTop, pinned.top, 1.5f)
        capture("home-account-statement-sticky-dark")
        // روز بعد به بالا رسید ⇒ سربرگ آن جای سربرگ قبلی را می‌گیرد.
        list.performScrollToIndex(3)
        compose.waitForIdle()
        val next = compose.onNode(hasContentDescription("تاریخ ۱۴۰۵/۰۶/۱۹"), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertEquals(listTop, next.top, 1.5f)
    }

    // UI-M4 (N15): ترازنامهٔ آزمایشی هم متناسب است، پس استثنای «جدول ستونی» دیگر نیست (نام قبلی آزمون:
    // digitsAreProportionalExceptInColumnTables؛ همان سنجش، با «tnum» صریح به‌جای ثابت حذف‌شدهٔ TABLE_DIGITS).
    @Test
    fun digitsAreProportionalEverywhere() {
        assertNull(PROPORTIONAL_DIGITS)
        // «۱,۰۰۰,۰۰۰» با ارقام متناسب باریک‌تر از جدول‌وار است (فاصله‌های «۰/۱» از میان رفته‌اند).
        compose.setContent {}
        val measurer = TextMeasurer(
            androidx.compose.ui.text.font.createFontFamilyResolver(compose.activity),
            Density(compose.activity), LayoutDirection.Rtl,
        )
        fun width(features: String?) = measurer.measure(
            "۱,۰۰۰,۱۱۱ ریال", TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 12.sp, fontFeatureSettings = features),
        ).size.width
        assertTrue(width(PROPORTIONAL_DIGITS) < width("tnum"))
    }

    /**
     * UI-M4 (N18): سطر ۲ توضیحات خاکستری تک‌سطری و سطر ۳ برچسب‌ها در خط خودشان؛ خط برچسب‌ها نمی‌شکند و اگر جا نشود افقی پیمایش
     * می‌شود؛ پیشوند «پروژه:»/«عضو خانواده:» آیکون شده و متن کامل در توضیح دسترس‌پذیری است.
     */
    @Test
    fun notesOnLineTwoAndChipsOnTheirOwnScrollingLineThree() {
        val chips = listOf(
            StatementChipUi("project", "پروژه: بازسازی آشپزخانهٔ خانهٔ پدری"), StatementChipUi("family", "عضو خانواده: سارا محمدی"),
            StatementChipUi("reversal", "اصلاحیه # ۱۴"), StatementChipUi("check", "چک ۱۲۳۴۵۶"),
        )
        val rows = listOf(
            StatementRowUi("9", 9, "۱۴۰۵/۰۶/۱۵", "- 9,779,842 ریال", "rose", "176,975,409 ریال", "بد", "bed", "🛍️", null, "اشخاص متفرقه", longNote, chips, false, false),
            row(8, "۱۴۰۵/۰۶/۱۵", "- 1,363,000 ریال", "rose", "186,755,251 ریال", "اشخاص متفرقه", "گلیج"),
        )
        compose.setContent { frame { AccountStatementPage(page(null, rows), onClose = {}, onSort = {}, onSummary = {}, onRow = {}) } }
        compose.waitForIdle()
        capture("home-account-statement-tags-line-dark")
        val lines = compose.onAllNodesWithTag(com.maymoney.app.ui.feature.home.ROW_TAGS_TAG, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(1, lines.size)
        val line = lines.single().boundsInRoot
        val notes = compose.onAllNodesWithTag("statement-row-notes", useUnmergedTree = true).fetchSemanticsNodes()[0].boundsInRoot
        assertTrue("chips line ($line) below notes ($notes)", line.top >= notes.bottom - 0.5f)
        val density = compose.activity.resources.displayMetrics.density
        assertTrue("single line", line.height <= 20f * density)
        val range = lines.single().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.HorizontalScrollAxisRange)
        assertTrue("horizontal scroll", range != null && range.maxValue() > 0f)
        compose.onNode(hasContentDescription("پروژه: بازسازی آشپزخانهٔ خانهٔ پدری"), useUnmergedTree = true).assertExists()
        compose.onNode(hasContentDescription("عضو خانواده: سارا محمدی"), useUnmergedTree = true).assertExists()
        assertEquals("بازسازی آشپزخانهٔ خانهٔ پدری", statementTag(chips[0]).text)
        assertEquals("سارا محمدی", statementTag(chips[1]).text)
    }

    @Test
    fun fitSizeShrinksUntilTheTextFits() {
        // پهنای ساختگی: ۱۰px به ازای هر واحد اندازه.
        assertEquals(11.25f, fitSizeFor({ (it * 10).toInt() }, 200, 11.25f), 0f)
        assertEquals(8f, fitSizeFor({ (it * 10).toInt() }, 80, 11.25f), 0f)
        assertEquals(7.5f, fitSizeFor({ (it * 10).toInt() }, 10, 11.25f), 0f)
    }
}
