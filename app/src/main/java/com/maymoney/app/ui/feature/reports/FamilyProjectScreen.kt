package com.maymoney.app.ui.feature.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText

/**
 * «اعضای خانواده و پروژه‌ها» (لایهٔ دیدنی 109 `#hesabno-family-project-report`، بند 9-6) تیره/روشن: پنجرهٔ تمام‌صفحه (بی نوار
 * پایین) با سربرگ «×»، دو زبانه، «نمای کلی» (چهار KPI و «مقایسه گردش»)، فهرست موردها و «جزئیات «X»» زیر فهرست. ابعاد از computed
 * style مرجع‌های `reports-{projects,family}{,-detail}-*` (CSS بستهٔ ۲۳۵)؛ فقط-خواندنی.
 */
@Composable
fun FamilyProjectScreen(
    state: FamilyProjectUiState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onTab: (String) -> Unit = {},
    onSelect: (String) -> Unit = {},
) {
    val density = LocalDensity.current
    val p = FamilyPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        val main = p.mainSolid
        // UI-M4 (نمونهٔ طراحی ۴، تأیید مالک ۲۰۲۶-۱۲-۳۱): یک `LazyColumn` تا ردیف‌های «جزئیات X» به قالب صورتحساب با سربرگ روز چسبان
        // بیایند؛ سربرگ، زبانه‌ها، نمای کلی و فهرست موردها همان قبل‌اند.
        Box(modifier.fillMaxSize().background(p.Shell)) {
            LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).background(main).testTag(FAMILY_LIST_TAG)) {
                if (state.loaded) {
                    item(key = "family-head") { Header(state, p, onClose) }
                    item(key = "family-body") {
                        Column(Modifier.fillMaxWidth().background(p.Main).padding(start = 14.dp, end = 14.dp, top = 15.dp, bottom = 6.dp)) {
                            Tabs(state.project, p, onTab)
                            Spacer(Modifier.height(13.dp))
                            Overview(state, p)
                            Spacer(Modifier.height(13.dp))
                            ListCard(state, p, onSelect)
                        }
                    }
                    state.detail?.takeIf { it.emptyText == null && it.rows.isNotEmpty() }?.let { detail ->
                        statementDays(familyDays(detail), state.themeRaw, main, 14.dp, onRow = null, keyPrefix = "family")
                    }
                    item(key = "family-end") { Spacer(Modifier.height(24.dp)) }
                } else {
                    // N25 (B206): اسکلت تا رسیدن دادهٔ اول (به‌جای صفحهٔ خالی).
                    item(key = "skeleton", contentType = "skeleton") { com.maymoney.app.ui.feature.home.ScreenSkeleton(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 15.dp)) }
                }
            }
        }
    }
}

/** رنگ‌های لایهٔ 109 (CSS بستهٔ ۲۳۵) در دو تم از مرجع‌های `reports-*-detail-{dark,light}`؛ سازندهٔ تک‌پارامتری. */
internal class FamilyPalette private constructor(private val light: Boolean) {
    private fun c(dark: Long, light: Long) = Color(if (this.light) light else dark)

    /** وزن متن ثانوی در تم روشن (CSS روشن ۵۰۰ می‌کند). */
    fun w(dark: FontWeight): FontWeight = if (light) FontWeight.Medium else dark

    val Shell = c(0xFF20262D, 0xFFEDF4F7)
    val Main = c(0x0020262D, 0xFFDFE8EE)

    /** UI-M4: زمینهٔ کدر بخش اصلی (در تیره [Main] شفاف است و پوسته دیده می‌شود) برای سربرگ چسبان روزها و نوار پایین سیستم. */
    val mainSolid: Color get() = if (Main.alpha == 0f) Shell else Main
    val Header = c(0xFF252D35, 0xFFF7FBFC)
    val HeaderLine = c(0xFF3B4650, 0xFFC0D0D9)
    val Close = Color(0xFF303A43)
    val CloseBorder = Color(0xFF46535E)
    val CloseText = Color(0xFFD7E0E5)
    val Title = c(0xFFE6EDF2, 0xFF263746)
    val Strong = c(0xFFE6EDF2, 0xFF17212B)
    val Sub = c(0xFF9EABB5, 0xFF485262)
    val Tabs = c(0xFF2A333C, 0xFFDFE9EE)
    val TabsBorder = c(0xFF46535E, 0xFFBDCED8)
    val Tab = c(0xFFAEBBC4, 0xFF3B4C5E)
    val TabActive = c(0xFFDFF1F3, 0xFFFFFFFF)
    val TabActiveText = c(0xFF17222A, 0xFF24404D)
    val Overview = c(0x00000000, 0xFFE8F0F3)
    val OverviewBorder = c(0xFF43515B, 0xFFC2D2DC)
    val Small = c(0xFF9EABB5, 0xFF617683)
    val Badge = c(0xFF35434D, 0xFFD5E3E8)
    val BadgeText = c(0xFFC4D3DA, 0xFF617683)
    val BadgeDigits = c(0xFFC4D3DA, 0xFF384757)
    val Kpi = c(0xFF202A32, 0xFFF7FBFC)
    val KpiBorder = c(0xFF394852, 0xFFCBD9E0)
    val Income = c(0xFF65D6A3, 0xFF167A5B)
    val Expense = c(0xFFFF9A9A, 0xFFB44046)
    val Net = c(0xFF88D4E2, 0xFF246987)
    val Docs = c(0xFFF2CB79, 0xFF8C6518)
    val Compare = c(0x6B141B21, 0xFFF3F7F9)
    val CompareMuted = c(0xFF91A2AD, 0xFF617683)
    val ChartName = c(0xFFC7D1D7, 0xFF425865)
    val ChartUnit = c(0xFFEDF4F5, 0xFF263746)
    val Track = c(0xFF182129, 0xFFD6E1E6)
    val BarIncome = Color(0xFF39BB83)
    val BarExpense = Color(0xFFF17172)
    val Legend = c(0xFFAAB8C2, 0xFF454F5F)
    val Card = c(0xFF28323B, 0xFFF7FBFC)
    val CardBorder = c(0xFF46535E, 0xFFBDCED8)
    val Item = c(0xFF222B33, 0xFFFFFFFF)
    val ItemBorder = c(0xFF43515B, 0xFFC4D4DC)
    val ItemText = c(0xFFEDF4F5, 0xFF263746)
    val ItemSmall = c(0xFF91A2AD, 0xFF4A5665)
    val Icon = Color(0xFF33414A)
    val ItemIncome = c(0xFF73D8B6, 0xFF325B5B)
    val ItemExpense = c(0xFFF59A9A, 0xFF6B4B57)
    val DetailLine = Color(0xFF46535E)
    val DetailKpi = c(0xFF28333C, 0xFFF0F5F7)
    val DetailIncomeDigits = c(0xFF65D6A3, 0xFF145C4C)
    val DetailExpenseDigits = c(0xFFFF9A9A, 0xFF8B363F)
    val DetailNetDigits = c(0xFF88D4E2, 0xFF1F5570)
    val RowLine = Color(0xFF3B4650)
    val RowDate = c(0xFFB9CBD4, 0xFF526875)
    val Amber = c(0xFFFFB900, 0xFF986F14)

    companion object {
        private val DARK = FamilyPalette(false)
        private val LIGHT = FamilyPalette(true)

        fun forTheme(themeRaw: String?): FamilyPalette = if (themeRaw == "light") LIGHT else DARK
    }
}

private fun Modifier.bottomLine(color: Color, width: Dp = 1.dp): Modifier = this.drawBehind {
    val w = width.toPx()
    drawRect(color, topLeft = Offset(0f, size.height - w), size = Size(size.width, w))
}

private fun Modifier.topLine(color: Color, width: Dp = 1.dp): Modifier = this.drawBehind {
    drawRect(color, topLeft = Offset.Zero, size = Size(size.width, width.toPx()))
}

@Composable
private fun Invalid(p: FamilyPalette, size: Float) {
    WebText("⚠", size, p.Amber, FontWeight.Black, lineHeight = size * 1.5f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
}

// ── سربرگ و زبانه‌ها ──

@Composable
private fun Header(state: FamilyProjectUiState, p: FamilyPalette, onClose: () -> Unit) {
    // `.hfr-head`: padding ۱۴/۱۶، دکمهٔ ۳۸، عنوان ۲۲٫۵ + ۳ + زیرعنوان ۱۵، خط پایین ۱ ⇒ ۶۹٫۵.
    Row(
        Modifier.fillMaxWidth().height(69.5.dp).background(p.Header).bottomLine(p.HeaderLine).padding(start = 16.dp, end = 16.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).box(p.Close, p.CloseBorder, 13.dp).tap(onClose).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
            WebText("×", 20f, p.CloseText, lineHeight = 30f)
        }
        Column {
            WebText(state.title, 15f, p.Title, FontWeight.Black, lineHeight = 22.5f)
            Spacer(Modifier.height(3.dp))
            WebText("دریافت، هزینه و خالص گردش در یک نگاه", 10f, p.Sub, lineHeight = 15f)
        }
    }
}

@Composable
private fun Tabs(project: Boolean, p: FamilyPalette, onTab: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).box(p.Tabs, p.TabsBorder, 17.dp).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        listOf("project" to "پروژه‌ها", "family" to "اعضای خانواده").forEach { (key, label) ->
            val active = (key == "project") == project
            Box(
                Modifier.weight(1f).fillMaxHeight().box(if (active) p.TabActive else Color.Transparent, null, 12.dp).tap { onTab(key) }.testTag("family-tab-$key"),
                contentAlignment = Alignment.Center,
            ) { WebText(label, 12f, if (active) p.TabActiveText else p.Tab, FontWeight.ExtraBold, lineHeight = 18f) }
        }
    }
}

// ── نمای کلی ──

@Composable
private fun Overview(state: FamilyProjectUiState, p: FamilyPalette) {
    val kpiRow1 = if (state.kpis.take(2).any { it.negative }) 60.dp else 56.7.dp
    val kpiRow2 = if (state.kpis.drop(2).any { it.negative }) 60.dp else 56.7.dp
    EiStack(
        0.dp, Modifier.fillMaxWidth().box(p.Overview, p.OverviewBorder, 19.dp).padding(14.dp),
        heights = listOf(36.dp, 10.dp, kpiRow1, 8.dp, kpiRow2, 10.dp, null),
    ) {
        Row(Modifier.fillMaxWidth().height(36.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WebText("نمای کلی", 9f, p.Small, lineHeight = 13.5f)
                WebText(state.overviewTitle, 13f, p.Title, FontWeight.Bold, lineHeight = 19.5f)
            }
            Row(Modifier.height(23.5.dp).box(p.Badge, null, 999.dp).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(state.badgeCount, 9f, p.BadgeDigits, p.w(FontWeight.Normal), lineHeight = 13.5f)
                WebText(" مورد دارای گردش", 9f, p.BadgeText, p.w(FontWeight.Normal), lineHeight = 13.5f)
            }
        }
        Spacer(Modifier.height(10.dp))
        KpiRow(state.kpis.take(2), kpiRow1, p)
        Spacer(Modifier.height(8.dp))
        KpiRow(state.kpis.drop(2), kpiRow2, p)
        Spacer(Modifier.height(10.dp))
        Compare(state, p)
    }
}

/** عدد منفی fa-IR («‎−N»): مرورگر در متن راست‌به‌چپ علامت را سمت راست عدد می‌نشاند («N−»). */
private fun visual(digits: String): Pair<String, Boolean> =
    if (digits.startsWith("\u200e−")) "${digits.removePrefix("\u200e−")}−" to true else digits to false

@Composable
private fun Digits(digits: String, size: Float, color: Color, line: Float, modifier: Modifier = Modifier) {
    val (text, ltr) = visual(digits)
    WebText(text, size, color, FontWeight.Bold, lineHeight = line, ltr = ltr, modifier = modifier)
}

private fun FamilyPalette.tone(tone: String): Color = when (tone) { "income" -> Income; "expense" -> Expense; "net" -> Net; else -> Docs }

@Composable
private fun KpiRow(kpis: List<FamilyKpiUi>, height: Dp, p: FamilyPalette) {
    Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        kpis.forEach { k ->
            Column(Modifier.weight(1f).fillMaxHeight().box(p.Kpi, p.KpiBorder, 14.dp).padding(11.dp)) {
                WebText(k.label, 9f, p.Small, p.w(FontWeight.Normal), lineHeight = 13.5f)
                Spacer(Modifier.height(5.dp))
                // `strong` ۱۲px با عدد font-mono ۹px کم‌رنگ (لایهٔ ارقام) و «ریال» به رنگ KPI.
                Row(Modifier.height(16.2.dp), verticalAlignment = Alignment.Bottom) {
                    Digits(k.digits, 9f, p.Small, 12.15f, Modifier.padding(bottom = 1.dp))
                    if (k.unit.isNotEmpty()) WebText(" ${k.unit}", 12f, p.tone(k.tone), FontWeight.Bold, lineHeight = 16.2f)
                }
            }
        }
    }
}

@Composable
private fun Compare(state: FamilyProjectUiState, p: FamilyPalette) {
    Column(Modifier.fillMaxWidth().box(p.Compare, p.KpiBorder, 16.dp).padding(13.dp)) {
        Row(Modifier.fillMaxWidth().height(16.5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WebText("مقایسه گردش", 11f, p.Title, FontWeight.Bold, lineHeight = 16.5f)
            WebText("دریافت در برابر هزینه", 9f, p.CompareMuted, p.w(FontWeight.Normal), lineHeight = 13.5f)
        }
        Spacer(Modifier.height(11.dp))
        if (state.chart.isEmpty()) {
            WebText("پس از ثبت سند مرتبط، نمودار مقایسه اینجا نمایش داده می‌شود.", 10f, p.CompareMuted, lineHeight = 15f)
        } else {
            EiStack(10.dp, heights = state.chart.map { 33.dp }) {
                state.chart.forEach { ChartRow(it, p) }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.height(13.5.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(p.BarIncome to "دریافت", p.BarExpense to "هزینه").forEach { (color, label) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(color))
                        WebText(label, 9f, p.Legend, p.w(FontWeight.Normal), lineHeight = 13.5f)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartRow(row: FamilyChartRowUi, p: FamilyPalette) {
    Column(Modifier.fillMaxWidth().height(33.dp).testTag("family-chart-row")) {
        Box(Modifier.fillMaxWidth().height(19.dp)) {
            WebText(row.name, 10f, p.ChartName, p.w(FontWeight.Normal), lineHeight = 15f, modifier = Modifier.align(Alignment.CenterStart))
            Row(Modifier.align(Alignment.TopEnd)) {
                WebText(row.digits, 9f, p.ChartName, FontWeight.Bold, lineHeight = 13.5f)
                // عکس مرجع: «ریال» ~۴٫۳ پایین‌تر از عدد می‌نشیند (جوهر ۳۹۲…۴۰۱ در برابر ۳۸۷…۳۹۴؛ `strong` ۱۹ بلند). به احتمال زیاد از
                // `.hfr-chart-label span { overflow: hidden }` که به span عدد درون `strong` هم می‌رسد و خط پایه‌اش را لبهٔ پایین می‌کند.
                WebText(" ریال", 9f, p.ChartUnit, FontWeight.Bold, lineHeight = 13.5f, modifier = Modifier.offset(y = 4.33.dp))
            }
        }
        Spacer(Modifier.height(5.dp))
        Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(p.Track)) {
            // `.hfr-chart-total` از راست به پهنای سهم کل؛ درونش دریافت (راست) و هزینه.
            Row(Modifier.fillMaxWidth(row.totalShare.coerceIn(0f, 100f) / 100f).fillMaxHeight().clip(CircleShape)) {
                if (row.incomeShare > 0f) Box(Modifier.fillMaxWidth(row.incomeShare.coerceAtMost(100f) / 100f).fillMaxHeight().background(p.BarIncome))
                if (row.expenseShare > 0f) {
                    val rest = (100f - row.incomeShare.coerceIn(0f, 100f)).coerceAtLeast(0.0001f)
                    Box(Modifier.fillMaxWidth((row.expenseShare / rest).coerceAtMost(1f)).fillMaxHeight().background(p.BarExpense))
                }
            }
        }
    }
}

// ── فهرست و جزئیات ──

@Composable
private fun ListCard(state: FamilyProjectUiState, p: FamilyPalette, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().box(p.Card, p.CardBorder, 19.dp).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp)) {
        Row(Modifier.fillMaxWidth().height(19.5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WebText(state.listTitle, 13f, p.Strong, p.w(FontWeight.Black), lineHeight = 19.5f)
            WebText("${state.listCount} مورد", 10f, p.Sub, p.w(FontWeight.Black), lineHeight = 15f)
        }
        Spacer(Modifier.height(10.dp))
        if (state.items.isEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WebText("هنوز موردی تعریف نشده است.", 12f, p.ItemText, FontWeight.Bold, lineHeight = 18f)
                androidx.compose.material3.Text(
                    "پس از تعریف عضو خانواده یا پروژه و ثبت سند مرتبط، دریافت، هزینه و مقایسهٔ گردش اینجا نمایش داده می‌شود.",
                    style = androidx.compose.ui.text.TextStyle(fontFamily = com.maymoney.app.ui.theme.Vazirmatn, fontSize = androidx.compose.ui.unit.TextUnit(10f, androidx.compose.ui.unit.TextUnitType.Sp), color = p.ItemSmall),
                )
            }
        } else {
            EiStack(8.dp, heights = state.items.map { 57.dp }) {
                state.items.forEach { Item(it, state.icon, p, onSelect) }
            }
        }
        state.detail?.let { Detail(it, p) }
    }
}

@Composable
private fun Item(item: FamilyItemUi, icon: String, p: FamilyPalette, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(57.dp).box(p.Item, p.ItemBorder, 14.dp).tap { onSelect(item.name) }.testTag("family-item").padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(35.dp).box(p.Icon, null, 11.dp), contentAlignment = Alignment.Center) { WebText(icon, 18f, p.ItemText, lineHeight = 27f) }
        Column(Modifier.weight(1f)) {
            WebText(item.name, 12f, p.ItemText, FontWeight.Bold, lineHeight = 18f)
            Spacer(Modifier.height(3.dp))
            WebText("${item.count} سند مرتبط", 9f, p.ItemSmall, p.w(FontWeight.Normal), lineHeight = 13.5f)
        }
        Column(horizontalAlignment = Alignment.Start) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.invalidAmount) Invalid(p, 10f)
                WebText("دریافت: ${item.incomeDigits} ریال", 10f, p.ItemIncome, p.w(FontWeight.Normal), lineHeight = 17f)
            }
            WebText("هزینه: ${item.expenseDigits} ریال", 10f, p.ItemExpense, p.w(FontWeight.Normal), lineHeight = 17f)
        }
    }
}

@Composable
private fun Detail(detail: FamilyDetailUi, p: FamilyPalette) {
    val negative = detail.kpis.any { it.negative }
    Spacer(Modifier.height(13.dp))
    Column(Modifier.fillMaxWidth().topLine(p.DetailLine).padding(top = 13.dp).testTag("family-detail")) {
        Row(Modifier.fillMaxWidth().height(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WebText(detail.title, 12f, p.Strong, lineHeight = 18f)
            WebText("${detail.count} سند", 9f, p.Sub, p.w(FontWeight.Normal), lineHeight = 13.5f)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().height(if (negative) 50.5.dp else 45.5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            detail.kpis.forEach { k ->
                val digits = when (k.tone) { "income" -> p.DetailIncomeDigits; "expense" -> p.DetailExpenseDigits; else -> p.DetailNetDigits }
                Column(Modifier.weight(1f).fillMaxHeight().box(p.DetailKpi, null, 11.dp).padding(8.dp)) {
                    WebText(k.label, 8f, p.Small, lineHeight = 12f)
                    Spacer(Modifier.height(if (k.negative) 6.dp else 4.dp))
                    Row {
                        Digits(k.digits, 9f, digits, 13.5f)
                        WebText(" ${k.unit}", 9f, p.tone(k.tone), FontWeight.Bold, lineHeight = 13.5f)
                    }
                }
            }
        }
        val empty = detail.emptyText
        if (empty != null) {
            Spacer(Modifier.height(10.dp))
            WebText(empty, 10f, p.Sub, lineHeight = 15f)
        }
        // UI-M4: ردیف‌ها زیر همین کارت به قالب صورتحساب ([familyDays]، سربرگ روز چسبان) می‌آیند.
    }
}

/** برچسب آزمون فهرست «اعضای خانواده و پروژه‌ها». */
internal const val FAMILY_LIST_TAG = "family-list"

/** B193: رنگ پایین «اعضای خانواده و پروژه‌ها» برای نوار پایین سیستم (D1) بیرون از بسته. */
object FamilyProjectScreenColors {
    fun bottom(themeRaw: String?): Color = FamilyPalette.forTheme(themeRaw).mainSolid
}

/**
 * UI-M4: ردیف‌های «جزئیات X» به قالب صورتحساب — تاریخ نسبی (۱۰۵) سربرگ روز، عنوان سند سطر ۱، مبلغ با علامت (+ سبز، − قرمز، ⇄ خنثی)
 * و ⚠ مبلغ نامعتبر؛ بی ماندهٔ لحظه‌ای و بی لمس (مثل WebView).
 */
internal fun familyDays(detail: FamilyDetailUi): List<StatementDay> = StatementDays.group(
    detail.rows.mapIndexed { i, r ->
        val tone = when (r.sign) { "+" -> "emerald"; "−", "-" -> "rose"; else -> "zero" }
        val icon = when (r.sign) { "+" -> "📈"; "−", "-" -> "📉"; else -> "🔁" }
        StatementRowUi(
            key = "family-${r.position}-$i", position = r.position, dateText = r.date, amountText = "${r.sign} ${r.digits} ریال", amountTone = tone,
            runningText = "", natureText = null, natureTone = "", partyIcon = icon, partyLogo = null, partyName = r.title,
            notes = null, chips = emptyList(), reversal = false, invalidAmount = r.invalidAmount,
        )
    },
)
