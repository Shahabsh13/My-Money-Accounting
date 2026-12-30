package com.maymoney.app.ui.feature.home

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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.maymoney.app.domain.model.HomeBreakdownChip
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * پنجرهٔ «هزینه‌ها و درآمدها» (4b، ۲۰۲۶-۱۲-۳۰): کامپوننت `D9` در 067 با نمایش اسکریپت 152 / CSS 151، تیره/روشن. سربرگ،
 * زبانه‌های «هزینه‌ها»/«درآمدها» با شمار، بازهٔ «امروز (…)»/«ماهانه (…)» (`hesabno:dashboardPeriod`)، نوار «مجموع …»،
 * ردیف‌ها (لمس ⇒ ویرایش سند) و پانویس «خالص امروز/ماه (درآمد − هزینه):». لمس بیرون کارت و Back می‌بندند. ابعاد از مرجع
 * `docs/references/phaseC/home-breakdown-{income,expense}-{dark,light}` (کارت ۳۶۳ × ۶۴۶).
 */
@Composable
internal fun HomeBreakdownModal(
    ui: HomeBreakdownUi,
    onClose: () -> Unit,
    onTab: (Boolean) -> Unit,
    onPeriod: (Boolean) -> Unit,
    onRow: (Int) -> Unit,
) {
    val p = BreakdownPalette(ui.light)
    BackHandler(onBack = onClose)
    Box(
        Modifier.fillMaxSize().background(Color(0xCC000000)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 15.dp).fillMaxWidth().height(646.dp).clip(RoundedCornerShape(22.5.dp)).background(p.card)
                .border(1.dp, p.cardBorder, RoundedCornerShape(22.5.dp)).padding(1.dp)
                .clickable(remember { MutableInteractionSource() }, null) {}.testTag("home-breakdown-modal"),
        ) {
            Header(p, onClose)
            Tabs(ui, p, onTab)
            Period(ui, p, onPeriod)
            Summary(ui, p)
            if (ui.rows.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 15.dp, vertical = 3.75.dp)) { Empty(ui, p) }
            } else {
                Column(
                    Modifier.fillMaxWidth().weight(1f).padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
                        .verticalScroll(rememberScrollState()).padding(vertical = 3.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) { ui.rows.forEach { r -> BreakdownRow(r, ui, p) { onRow(r.position) } } }
            }
            Footer(ui, p)
        }
    }
}

@Composable
private fun Header(p: BreakdownPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().height(49.dp).background(p.header)) {
        Row(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                Box(Modifier.size(26.25.dp).clip(RoundedCornerShape(7.5.dp)).background(p.iconBox).border(1.dp, p.line, RoundedCornerShape(7.5.dp)), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Receipt, 15.dp, p.amber)
                }
                WebText("هزینه‌ها و درآمدها", 13.125f, p.title, FontWeight.Black, lineHeight = 18.75f)
            }
            Box(
                Modifier.size(29.25.dp).clip(RoundedCornerShape(7.5.dp)).background(p.close).border(1.dp, p.line, RoundedCornerShape(7.5.dp))
                    .clickable(onClick = onClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 16.dp, p.closeIcon) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    }
}

@Composable
private fun Tabs(ui: HomeBreakdownUi, p: BreakdownPalette, onTab: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth().background(p.card).padding(start = 15.dp, end = 15.dp, top = 11.25.dp, bottom = 5.625.dp)) {
        Row(
            Modifier.fillMaxWidth().height(37.8.dp).clip(RoundedCornerShape(11.25.dp)).background(p.tabsWrap)
                .border(1.dp, p.line, RoundedCornerShape(11.25.dp)).padding(1.dp).padding(3.75.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            Tab("هزینه‌ها", Lucide.ArrowUpLeft, ui.expenseCount, ui.expense, true, p, Modifier.weight(1f)) { onTab(true) }
            Tab("درآمدها", Lucide.ArrowDownRight, ui.incomeCount, !ui.expense, false, p, Modifier.weight(1f)) { onTab(false) }
        }
    }
}

@Composable
private fun Tab(label: String, icon: Lucide, count: String, active: Boolean, expense: Boolean, p: BreakdownPalette, modifier: Modifier, onClick: () -> Unit) {
    val t = p.tab(expense, active)
    Row(
        modifier.height(28.25.dp).clip(RoundedCornerShape(7.5.dp)).background(t.bg).border(1.dp, t.border, RoundedCornerShape(7.5.dp))
            .clickable(onClick = onClick).padding(horizontal = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
    ) {
        LucideIcon(icon, 14.dp, t.icon)
        WebText(label, 11.25f, t.label, p.labelWeight, lineHeight = 15f)
        Box(Modifier.height(13.33.dp).clip(CircleShape).background(t.countBg).padding(horizontal = 5.625.dp), contentAlignment = Alignment.Center) {
            WebText(count, 10f, t.countText, FontWeight.Bold, lineHeight = 13.333f, mono = true)
        }
    }
}

@Composable
private fun Period(ui: HomeBreakdownUi, p: BreakdownPalette, onPeriod: (Boolean) -> Unit) {
    Box(Modifier.fillMaxWidth().background(p.card).padding(horizontal = 15.dp, vertical = 3.75.dp)) {
        Row(
            Modifier.fillMaxWidth().height(28.25.dp).clip(RoundedCornerShape(11.25.dp)).background(p.periodWrap)
                .border(1.dp, p.line, RoundedCornerShape(11.25.dp)).padding(1.dp).padding(1.875.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
        ) {
            PeriodButton("امروز (" + ui.todayLabel + ")", Lucide.Calendar, ui.today, p, Modifier.weight(1f)) { onPeriod(true) }
            PeriodButton("ماهانه (" + ui.monthName + ")", Lucide.CalendarRange, !ui.today, p, Modifier.weight(1f)) { onPeriod(false) }
        }
    }
}

@Composable
private fun PeriodButton(label: String, icon: Lucide, active: Boolean, p: BreakdownPalette, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(22.5.dp).clip(RoundedCornerShape(7.5.dp)).background(if (active) p.periodActive else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp, Alignment.CenterHorizontally),
    ) {
        LucideIcon(icon, 12.dp, if (active) p.periodActiveText else p.periodIcon)
        WebText(label, 11.25f, if (active) p.periodActiveText else p.periodText, p.labelWeight, lineHeight = 15f)
    }
}

@Composable
private fun Summary(ui: HomeBreakdownUi, p: BreakdownPalette) {
    val s = p.summary(ui.expense)
    Box(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 3.75.dp, bottom = 7.5.dp)) {
        Row(
            Modifier.fillMaxWidth().height(28.25.dp).clip(RoundedCornerShape(11.25.dp)).background(s.bg).border(1.dp, s.border, RoundedCornerShape(11.25.dp))
                .padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(if (ui.expense) Lucide.TrendingDown else Lucide.TrendingUp, 13.dp, s.icon)
                Spacer(Modifier.width(5.625.dp))
                WebText("مجموع " + (if (ui.expense) "هزینه‌ها" else "درآمدها") + ":", 11f, p.summaryLabel, p.summaryLabelWeight, lineHeight = 14.667f)
                Spacer(Modifier.width(5.625.dp + 3.75.dp))
                WebText(ui.totalText, 11.25f, s.amount, FontWeight.Black, lineHeight = 15f, mono = true)
            }
            WebText(ui.countText, 10f, p.summaryCount, lineHeight = 13.333f, mono = true)
        }
    }
}

@Composable
private fun Empty(ui: HomeBreakdownUi, p: BreakdownPalette) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(p.emptyBg).border(1.dp, p.emptyBorder, RoundedCornerShape(15.dp))
            .padding(horizontal = 15.dp, vertical = 30.dp),
        contentAlignment = Alignment.Center,
    ) {
        WebText(
            (if (ui.expense) "هیچ هزینه‌ای" else "هیچ درآمدی") + " در بازه " + (if (ui.today) "امروز" else "ماه جاری") + " ثبت نشده است.",
            11.25f, p.emptyText, FontWeight.Bold, lineHeight = 15f,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakdownRow(r: HomeBreakdownRowUi, ui: HomeBreakdownUi, p: BreakdownPalette, onClick: () -> Unit) {
    // DOM ردیف: سطر عنوان، سطر حساب، کادر «توضیحات:» (اگر باشد)، پانویس (اگر `D9` یا 152 ساخته باشد، حتی خالی و پنهان).
    // `space-y-1` (Tailwind v4) زیر هر فرزند جز آخرین ۳٫۷۵ می‌گذارد؛ `gap: 2px` فقط میان فرزندان دیدنی.
    val hasDescription = r.description.isNotEmpty()
    val footerVisible = r.chips.isNotEmpty()
    val accountIsLast = !hasDescription && !r.footerElement
    val descriptionIsLast = !r.footerElement
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.row).border(1.dp, p.rowBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).semantics { contentDescription = "مشاهده و ویرایش سند" }.testTag("home-breakdown-row"),
    ) {
        Column(Modifier.fillMaxWidth().padding(1.dp).padding(start = 10.dp, end = 10.dp, top = if (ui.today) 7.dp else 15.dp, bottom = 7.dp)) {
            TitleLine(r, ui.expense, p)
            // ۳٫۷۵ (space-y) + ۲ (gap) − ۳ (`margin-block-start: -3px` سطر حساب).
            Spacer(Modifier.height(2.75.dp))
            AccountLine(r, p)
            if (hasDescription || footerVisible) Spacer(Modifier.height((if (accountIsLast) 0f else 3.75f).dp + 2.dp))
            if (hasDescription) {
                Description(r.description, p)
                if (footerVisible) Spacer(Modifier.height((if (descriptionIsLast) 0f else 3.75f).dp + 2.dp))
            }
            if (footerVisible) {
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.footerLine))
                    FlowRow(
                        Modifier.fillMaxWidth().padding(top = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) { r.chips.forEach { Chip(it, p) } }
                }
            }
        }
        if (r.date.isNotEmpty()) {
            // `position: absolute; top: 4px; right: 10px` (داخل حاشیهٔ ۱).
            WebText(r.date, 9f, p.date, FontWeight.ExtraBold, lineHeight = 11.25f, ltr = true, mono = true, modifier = Modifier.align(Alignment.TopStart).padding(start = 11.dp, top = 5.dp))
        }
    }
}

@Composable
private fun TitleLine(r: HomeBreakdownRowUi, expense: Boolean, p: BreakdownPalette) {
    val boxed = r.picture != null
    Row(
        Modifier.fillMaxWidth().height(if (boxed) 30.dp else 15.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (boxed) {
                val c = p.icon(expense, r.compound)
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(c.first).border(1.dp, c.second, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    WebText(r.picture.orEmpty(), 16f, p.title, lineHeight = 16f)
                }
            } else {
                Box(Modifier.size(5.625.dp).clip(CircleShape).background(if (expense) p.dotExpense else p.dotIncome))
            }
            WebText(r.title, 11.25f, p.rowTitle, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        }
        WebText(r.amountText, 11.25f, if (expense) p.amountExpense else p.amountIncome, p.amountWeight, lineHeight = 15f, mono = true)
    }
}

@Composable
private fun AccountLine(r: HomeBreakdownRowUi, p: BreakdownPalette) {
    val account = r.account ?: return
    Row(Modifier.fillMaxWidth().padding(start = 37.dp), verticalAlignment = Alignment.CenterVertically) {
        val logo = r.accountLogo
        if (logo != null) {
            val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
            Box(Modifier.size(18.dp).clip(RoundedCornerShape(6.dp)).background(p.bankMark).border(1.dp, p.bankMarkBorder, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                if (bitmap != null) Image(bitmap, account, Modifier.size(12.dp), contentScale = ContentScale.Fit)
            }
            Spacer(Modifier.width(4.dp))
        }
        WebText(account, 10f, p.account, lineHeight = 14f, overflow = TextOverflow.Ellipsis, mono = true)
    }
}

@Composable
private fun Description(text: String, p: BreakdownPalette) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(p.noteBg).border(1.dp, p.noteBorder, RoundedCornerShape(9.dp))
            .padding(1.dp).padding(horizontal = 7.dp, vertical = 4.dp)
            .semantics { contentDescription = "توضیحات سند" },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        WebText("توضیحات:", 9f, p.noteLabel, FontWeight(850), lineHeight = 13.5f)
        WebText(text, 9f, p.noteText, FontWeight(650), lineHeight = 13.5f, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}

@Composable
private fun Chip(chip: HomeBreakdownChip, p: BreakdownPalette) {
    val c = p.chip(chip.kind)
    when (chip.kind) {
        "project" -> Row(
            Modifier.clip(RoundedCornerShape(3.75.dp)).background(c.bg).border(1.dp, c.border, RoundedCornerShape(3.75.dp))
                .padding(1.dp).padding(horizontal = 5.625.dp, vertical = 0.75.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.875.dp),
        ) {
            LucideIcon(Lucide.FolderKanban, 8.dp, c.text)
            WebText(chip.text, 9f, c.text, FontWeight.Bold, lineHeight = 12.6f)
        }
        "compound" -> Box(Modifier.clip(CircleShape).background(c.bg).border(1.dp, c.border, CircleShape).padding(1.dp).padding(horizontal = 6.dp, vertical = 2.dp)) {
            WebText(chip.text, 8f, c.text, FontWeight(850), lineHeight = 9.6f)
        }
        else -> Box(Modifier.clip(RoundedCornerShape(7.dp)).background(c.bg).border(1.dp, c.border, RoundedCornerShape(7.dp)).padding(1.dp).padding(horizontal = 6.dp, vertical = 2.dp)) {
            WebText(chip.text, 8f, c.text, FontWeight.ExtraBold, lineHeight = 10.8f, mono = true)
        }
    }
}

@Composable
private fun Footer(ui: HomeBreakdownUi, p: BreakdownPalette) {
    Column(Modifier.fillMaxWidth().height(42.dp).background(p.footer)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.footerBorder))
        Row(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WebText(if (ui.today) "خالص امروز (درآمد − هزینه):" else "خالص ماه (درآمد − هزینه):", 10f, p.footerLabel, FontWeight(750), lineHeight = 13.333f)
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(p.netBg).border(1.dp, p.netBorder, RoundedCornerShape(8.dp))
                    .padding(1.dp).padding(horizontal = 8.dp, vertical = 3.dp),
            ) { WebText(ui.netText, 11f, if (ui.netNegative) p.netNegative else p.netPositive, FontWeight.Black, lineHeight = 14.667f, mono = true) }
        }
    }
}

private class BreakdownTabColors(val bg: Color, val border: Color, val icon: Color, val label: Color, val countBg: Color, val countText: Color)

private class BreakdownSummaryColors(val bg: Color, val border: Color, val icon: Color, val amount: Color)

private class BreakdownChipColors(val bg: Color, val border: Color, val text: Color)

/** رنگ‌های اندازه‌گیری‌شدهٔ مرجع (`getComputedStyle`) تیره/روشن؛ وزن متن‌های روشن مثل مرجع ۵۰۰ است. */
private class BreakdownPalette(val light: Boolean) {
    private fun c(dark: Long, light: Long) = Color(if (this.light) light else dark)
    private fun c(dark: Color, light: Color) = if (this.light) light else dark

    val card = c(0xFF181B20, 0xFFEEF3F6)
    val cardBorder = c(0xFF364152, 0xFFC8D5DE)
    val header = c(0xFF101214, 0xFFF1F5F9)
    val line = c(0xFF39414D, 0xFFC8D5DE)
    val title = c(0xFFF8FAFC, 0xFF26343E)
    val iconBox = c(0xFF20242B, 0xFFE6EDF1)
    val amber = c(0xFFFFB900, 0xFF986F14)
    val close = c(0xFF252A32, 0xFFE6EDF1)
    val closeIcon = c(0xFF94A3B8, 0xFF475569)
    val tabsWrap = c(0xFF101214, 0xFFD9E3E9)
    val labelWeight = if (light) FontWeight.Medium else FontWeight.Bold
    val periodWrap = c(0xFF101214, 0xFFF1F5F9)
    val periodActive = c(0xFFFE9A00, 0xFFB48A35)
    val periodActiveText = c(0xFF0C0A09, 0xFFFFFFFF)
    val periodText = c(0xFF94A3B8, 0xFF445266)
    val periodIcon = c(0xFF94A3B8, 0xFF475569)
    val summaryLabel = c(0xFFCBD5E1, 0xFF475569)
    val summaryLabelWeight = if (light) FontWeight.Medium else FontWeight.Normal
    val summaryCount = c(0xFF94A3B8, 0xFF475569)
    val row = c(0xFF171E27, 0xFFE6EDF1)
    val rowBorder = c(0xFF46515F, 0xFFC8D5DE)
    val rowTitle = c(0xFFE5E7EB, 0xFF475569)
    val amountExpense = c(0xFFFF637E, 0xFF911B32)
    val amountIncome = c(0xFF00D492, 0xFF055838)
    val amountWeight = if (light) FontWeight.Medium else FontWeight.Black
    val account = c(0xFFA8A29E, 0xFF475569)
    val date = c(0xFFB9CBD4, 0xFF475569)
    val dotExpense = c(0xFFFB7185, 0xFFC84F61)
    val dotIncome = c(0xFF00D492, 0xFF059669)
    val bankMark = c(0xFFD9EEF7, 0xFFE1F5FE)
    val bankMarkBorder = c(Color(0xFF94A3B8).copy(alpha = 0.45f), Color(0xFF94A3B8).copy(alpha = 0.35f))
    val noteBg = c(0xFF202B34, 0xFFF1F5F9)
    val noteBorder = c(0xFF40515D, 0xFFD4DEE5)
    val noteText = c(0xFFD2DDE2, 0xFF405563)
    val noteLabel = c(0xFF9AADB7, 0xFF718591)
    val footerLine = c(0xFF374652, 0xFFD8E1E7)
    val footer = c(0xFF1D2731, 0xFFF1F5F9)
    val footerBorder = c(0xFF374151, 0xFFC8D5DE)
    val footerLabel = c(0xFFA8B5BD, 0xFF526875)
    val netBg = c(0xFF111820, 0xFFFFFFFF)
    val netBorder = c(0xFF45515F, 0xFFCBD5E1)
    val netPositive = c(0xFF00D492, 0xFF04623B)
    val netNegative = c(0xFFFF637E, 0xFFBE123C)
    // حالت خالی مرجع ندارد: `bg-stone-850/30 border-stone-800 text-stone-300` با همان توکن‌های این کارت.
    val emptyBg = c(Color(0xFF20242B).copy(alpha = 0.3f), Color(0xFFE6EDF1))
    val emptyBorder = c(0xFF39414D, 0xFFC8D5DE)
    val emptyText = c(0xFFCBD5E1, 0xFF475569)

    fun tab(expense: Boolean, active: Boolean): BreakdownTabColors = when {
        !active -> BreakdownTabColors(
            Color.Transparent, Color.Transparent, c(0xFF64748B, 0xFF8796A3),
            if (expense) c(0xFF94A3B8, 0xFF792E3F) else c(0xFF94A3B8, 0xFF3C495C),
            c(0xFF20242B, 0xFFE6EDF1), c(0xFF94A3B8, 0xFF475569),
        )
        expense -> BreakdownTabColors(
            c(Color(0x33FF2056), Color(0xFFF7E8E9)), c(Color(0x66FF2056), Color(0xFFE2B4BA)), c(0xFFFF637E, 0xFFC91C36),
            c(0xFFFFA1AD, 0xFF813041), c(Color(0x4DFF2056), Color(0xFFF7E8E9)), c(0xFFFFCCD3, 0xFF813041),
        )
        else -> BreakdownTabColors(
            c(Color(0x3300BC7D), Color(0xFFE3F1EB)), c(Color(0x6600BC7D), Color(0xFF9BCFBA)), c(0xFF00D492, 0xFF007B40),
            c(0xFF5EE9B5, 0xFF414F63), c(Color(0x4D00BC7D), Color(0xFFE3F1EB)), c(0xFFA4F4CF, 0xFF14574A),
        )
    }

    fun summary(expense: Boolean): BreakdownSummaryColors = if (expense) {
        BreakdownSummaryColors(c(Color(0x1AFF2056), Color(0xFFF7E8E9)), c(Color(0x33FF2056), Color(0xFFE2B4BA)), c(0xFFFF637E, 0xFFC91C36), c(0xFFFFA1AD, 0xFF813041))
    } else {
        BreakdownSummaryColors(c(Color(0x1A00BC7D), Color(0xFFE3F1EB)), c(Color(0x3300BC7D), Color(0xFF9BCFBA)), c(0xFF00D492, 0xFF007B40), c(0xFF5EE9B5, 0xFF14574A))
    }

    /** کاشی سرفصل `[data-hesabno-period-category-icon]`: (زمینه، حاشیه). */
    fun icon(expense: Boolean, compound: Boolean): Pair<Color, Color> = when {
        compound -> c(0xFF292641, 0xFFF2EFFF) to c(0xFF554F78, 0xFFD7D1F1)
        expense -> c(0xFF3B2026, 0xFFFFF1F2) to c(0xFF74404A, 0xFFFECDD3)
        else -> c(0xFF12362F, 0xFFECFDF5) to c(0xFF276253, 0xFFA7F3D0)
    }

    fun chip(kind: String): BreakdownChipColors = when (kind) {
        "compound" -> BreakdownChipColors(c(0xFF292641, 0xFFF2EFFF), c(0xFF554F78, 0xFFD7D1F1), c(0xFFD2C7FF, 0xFF51458B))
        "project" -> BreakdownChipColors(c(0xFF17313D, 0xFFEAF3F8), c(0xFF32677D, 0xFFBFD7E4), c(0xFFB9DEEC, 0xFF315B70))
        "family" -> BreakdownChipColors(c(0xFF26333B, 0xFFEDF3F6), c(0xFF45545F, 0xFFD2DDE4), c(0xFFD0DBE0, 0xFF405C6A))
        "reversed" -> BreakdownChipColors(c(0xFF342327, 0xFFFFF1F2), c(0xFF70464D, 0xFFF0C2C7), c(0xFFF0B1BA, 0xFF9F3844))
        else -> BreakdownChipColors(c(0xFF332B20, 0xFFFFF7E8), c(0xFF6C5637, 0xFFE7C995), c(0xFFF2C77C, 0xFF714E1A))
    }
}
