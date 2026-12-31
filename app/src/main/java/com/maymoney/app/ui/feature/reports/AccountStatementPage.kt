package com.maymoney.app.ui.feature.reports

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText

/**
 * صورتحساب تمام‌صفحهٔ بانک/صندوق (`A9` در 067 + لایه‌های 098 سربرگ، 156 کارت ردیف، 210 قاب تمام‌صفحه) تیره/روشن: سربرگ با لوگو،
 * نام بانک و «حساب بانکی»/«شماره حساب: …»/«صندوق نقدینگی»، دکمه‌های چیدمان، «PDF / اشتراک» و بستن؛ سطر جمع گردش باز/بسته
 * (مبلغ‌های بلند کوچک می‌شوند، B191)؛ راهنمای ستون‌ها؛ UI-M3: روزها با سربرگ چسبان و کارت ردیف‌های فشرده و ماندهٔ ابتدای دوره همان
 * فهرست «گزارش صورتحساب» ([statementDays]). ابعاد از مرجع
 * `docs/references/phaseC/home-account-statement{,-collapsed}-*`. «PDF / اشتراک» ([onPdf]) = `__hesabnoShareOrExportStatement` (خروجی C-9b، `StatementExportRules.accountStatementShare`).
 */
@Composable
internal fun AccountStatementPage(
    ui: AccountStatementPageUi,
    onClose: () -> Unit,
    onSort: () -> Unit,
    onSummary: () -> Unit,
    onRow: (Int) -> Unit,
    onPdf: () -> Unit = {},
) {
    val light = ui.themeRaw == "light"
    val p = LedgerReportsPalette.forTheme(ui.themeRaw)
    val s = PagePalette(light)
    BackHandler(onBack = onClose)
    Column(
        Modifier.fillMaxSize().background(s.page).clickable(remember { MutableInteractionSource() }, null) {}
            .windowInsetsPadding(WindowInsets.statusBars).padding(top = 7.5.dp).testTag("home-account-statement"),
    ) {
        Header(ui, s, onClose, onSort, onPdf)
        if (ui.expanded) Summary(ui, s, onSummary) else Collapsed(ui, s, onSummary)
        // UI-M3: به‌جای سه ستون «تاریخ / مبلغ گردش / مانده لحظه‌ای» راهنمای کوتاه؛ تاریخ در سربرگ چسبان هر روز است.
        Box(
            Modifier.padding(horizontal = 7.5.dp).fillMaxWidth().height(28.8.dp)
                .clip(RoundedCornerShape(bottomStart = 11.25.dp, bottomEnd = 11.25.dp)).background(p.ColumnsBg).padding(horizontal = 9.375.dp),
            contentAlignment = Alignment.Center,
        ) { StatementColumnsLegend(ui.themeRaw) }
        val opening = ui.opening
        val days = remember(ui.rows) { StatementDays.group(ui.rows) }
        // UI-M3: ردیف‌ها گروه‌بندی‌شده بر پایهٔ روز با سربرگ چسبان زیر سطر جمع/راهنما (LazyColumn، فقط ردیف‌های دیدنی ساخته می‌شوند).
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f).testTag("home-account-statement-list"),
            contentPadding = PaddingValues(bottom = 7.5.dp),
        ) {
            if (opening != null && !ui.desc) item(key = "opening", contentType = "opening") { OpeningRowCard(opening, ui.themeRaw, 7.5.dp) }
            statementDays(days, ui.themeRaw, s.page, 7.5.dp, onRow)
            if (opening != null && ui.desc) item(key = "opening", contentType = "opening") { OpeningRowCard(opening, ui.themeRaw, 7.5.dp) }
        }
    }
}

@Composable
private fun Header(ui: AccountStatementPageUi, s: PagePalette, onClose: () -> Unit, onSort: () -> Unit, onPdf: () -> Unit) {
    val top = RoundedCornerShape(topStart = 13.5.dp, topEnd = 13.5.dp)
    Row(
        Modifier.padding(horizontal = 7.5.dp).fillMaxWidth().height(64.3.dp).clip(top).background(s.header).border(1.dp, s.headerBorder, top)
            .padding(horizontal = 16.dp, vertical = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
            Box(Modifier.size(33.8.dp).clip(RoundedCornerShape(11.25.dp)).background(s.logoBox).border(1.dp, s.logoBoxBorder, RoundedCornerShape(11.25.dp)), contentAlignment = Alignment.Center) {
                val bitmap = remember(ui.logo) { ui.logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                if (bitmap != null) {
                    Box(Modifier.size(24.dp).clip(RoundedCornerShape(15.dp)).background(Color(ui.logoBackground ?: 0xFFF1F5F9)).padding(1.dp), contentAlignment = Alignment.Center) {
                        Image(bitmap, ui.title, Modifier.fillMaxSize().padding(1.875.dp), contentScale = ContentScale.Fit)
                    }
                } else WebText(ui.icon, 15f, Color.Unspecified, lineHeight = 18f)
            }
            Column {
                WebText(ui.title, 14.25f, s.title, FontWeight.Black, lineHeight = 20.6625f, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.9.dp))
                WebText(ui.subtitle, 10.8f, s.muted, FontWeight.ExtraBold, lineHeight = 16.2f, overflow = TextOverflow.Ellipsis, mono = true)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            Box(
                Modifier.width(30.dp).height(26.3.dp).clip(RoundedCornerShape(11.25.dp)).background(s.button).border(1.dp, s.line, RoundedCornerShape(11.25.dp))
                    .clickable(onClick = onSort).semantics { contentDescription = if (ui.desc) "مرتب‌سازی: جدید به قدیم" else "مرتب‌سازی: قدیم به جدید" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ArrowUpDown, 13.dp, s.amber) }
            Row(
                Modifier.height(27.9.dp).clip(RoundedCornerShape(11.25.dp)).background(s.pdfBg).border(1.dp, s.pdfBorder, RoundedCornerShape(11.25.dp))
                    .clickable(onClick = onPdf).padding(horizontal = 8.5.dp).semantics { contentDescription = "خروجی PDF و اشتراک‌گذاری صورتحساب" },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                LucideIcon(Lucide.FileText, 13.dp, s.pdfIcon)
                WebText("PDF / اشتراک", 11f, s.pdfText, if (s.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 14.6667f)
            }
            Box(
                Modifier.size(31.3.dp).clip(RoundedCornerShape(11.25.dp)).background(s.close).border(1.dp, s.line, RoundedCornerShape(11.25.dp))
                    .clickable(onClick = onClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, s.closeIcon) }
        }
    }
}

@Composable
private fun Summary(ui: AccountStatementPageUi, s: PagePalette, onToggle: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 7.5.dp).fillMaxWidth().height(48.1.dp).background(s.header).clickable(onClick = onToggle)
            .semantics { contentDescription = "برای بستن سطر جمع گردش کلیک کنید" },
    ) {
        Row(Modifier.fillMaxWidth().height(47.1.dp).padding(start = 31.dp, end = 8.5.dp, top = 8.25.dp, bottom = 8.25.dp)) {
            SummaryCell("واریز (بدهکار)", ui.inflowText, s.emerald, FontWeight.Bold, s, divider = true)
            SummaryCell("برداشت (بستانکار)", ui.outflowText, s.rose, FontWeight.Bold, s, divider = true)
            SummaryCell("مانده نهایی", ui.finalText, s.final, FontWeight.Black, s, divider = false)
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(s.line))
        Box(
            Modifier.align(Alignment.CenterStart).padding(start = 8.5.dp).size(19.5.dp).clip(RoundedCornerShape(7.5.dp)).background(s.close)
                .clickable(onClick = onToggle).semantics { contentDescription = "بستن این سطر" },
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.ChevronUp, 12.dp, s.muted) }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.SummaryCell(label: String, value: String, color: Color, weight: FontWeight, s: PagePalette, divider: Boolean) {
    Row(Modifier.weight(1f).fillMaxHeight()) {
        Column(Modifier.weight(1f).padding(horizontal = 3.75.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            WebText(label, 10f, s.muted, lineHeight = 13.3333f)
            Spacer(Modifier.height(2.25.dp))
            // B191 (UI-M3): مبلغ بلند (مثلاً «۱,۹۳۶,۷۱۸,۵۴۰ ریال») کوچک می‌شود تا کامل دیده شود، نه بریده.
            FitAmountText(value, 11.25f, color, weight, lineHeight = 15f)
        }
        if (divider) Box(Modifier.width(1.dp).fillMaxHeight().background(s.line))
    }
}

@Composable
private fun Collapsed(ui: AccountStatementPageUi, s: PagePalette, onToggle: () -> Unit) {
    Column(Modifier.padding(horizontal = 7.5.dp).fillMaxWidth().height(28.dp).background(s.collapsed).clickable(onClick = onToggle)
        .semantics { contentDescription = "برای باز کردن سطر جمع گردش کلیک کنید" }) {
        Row(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 11.25.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                LucideIcon(Lucide.ChevronDown, 13.dp, s.sky)
                WebText("نمایش سطر جمع واریز، برداشت و مانده", 10.5f, s.collapsedText, if (s.light) FontWeight.Medium else FontWeight.Normal, lineHeight = 15.75f)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebText("مانده: ", 11.25f, s.label, FontWeight.Bold, lineHeight = 15f)
                WebText(ui.finalText, 11.25f, s.final, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(s.line))
    }
}

/** رنگ‌های قاب صفحه (سربرگ، سطر جمع، سرستون) از computed style مرجع‌های تیره/روشن؛ کارت ردیف‌ها همان [LedgerReportsPalette]. */
private class PagePalette(val light: Boolean) {
    private fun c(dark: Long, light: Long) = Color(if (this.light) light else dark)
    val page = c(0xFF121519, 0xFFEEF3F6)
    val header = c(0xFF101214, 0xFFF1F5F9)
    val headerBorder = c(0xFF39414D, 0xFFA8BDC8)
    val line = c(0xFF39414D, 0xFFC8D5DE)
    val logoBox = c(0xFF252A32, 0xFFE1E8ED)
    val logoBoxBorder = c(0xFF46515F, 0xFFC8D5DE)
    val title = c(0xFFF8FAFC, 0xFF203D49)
    val muted = c(0xFF94A3B8, 0xFF475569)
    val label = c(0xFFCBD5E1, 0xFF475569)
    val button = c(0xFF2C323B, 0xFFE1E8ED)
    val close = c(0xFF252A32, 0xFFE1E8ED)
    val closeIcon = c(0xFFCBD5E1, 0xFF475569)
    val amber = c(0xFFFFB900, 0xFF986F14)
    val pdfBg = c(0x26FF2056, 0xFFF7E8E9)
    val pdfBorder = c(0x4DFF2056, 0xFFE2B4BA)
    val pdfIcon = c(0xFFFF637E, 0xFFC91C36)
    val pdfText = c(0xFFFFA1AD, 0xFF813041)
    val emerald = c(0xFF00D492, 0xFF055D39)
    val rose = c(0xFFFF637E, 0xFF9B1B33)
    val final = c(0xFFE5E7EB, 0xFF475569)
    val columns = c(0xFFD5E3E7, 0xFF345160)
    val sky = c(0xFF00BCFF, 0xFF2E6786)
    val collapsed = c(0xFF181B20, 0xFFF8FAFC)
    val collapsedText = c(0xFF94A3B8, 0xFF334155)
}
