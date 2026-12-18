package com.maymoney.app.ui.feature.reports

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeBottomNav
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * «گزارش صورتحساب» (`mS` + لایهٔ 156، بند 9-5) تیره/روشن: نوار بالا، کارت انتخاب و «مانده کل فعلی»، بازه و پنج گزینهٔ سریع،
 * جست‌وجو و چیدمان، حالت خالی با «انتخاب سریع گروه‌های اصلی»، ستون‌ها، کارت ردیف‌ها (طرف حساب، توضیحات، برچسب‌ها) و ماندهٔ ابتدای
 * دوره، برگهٔ انتخاب حساب و «تنظیمات پیشرفته صورتحساب». ابعاد از مرجع `reports-statement{,-empty}-*`؛ فقط-خواندنی.
 */
@Composable
fun StatementScreen(
    state: StatementUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onExport: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onCloseSettings: () -> Unit = {},
    onFamily: (String) -> Unit = {},
    onProject: (String) -> Unit = {},
    onToggleNotes: () -> Unit = {},
    onToggleMeta: () -> Unit = {},
    onToggleOpening: () -> Unit = {},
    onOpenPicker: () -> Unit = {},
    onClosePicker: () -> Unit = {},
    onPickerGroup: (String) -> Unit = {},
    onPickAccount: (String) -> Unit = {},
    onGroup: (String) -> Unit = {},
    onPeriod: (String) -> Unit = {},
    onSearch: (String) -> Unit = {},
    onSort: () -> Unit = {},
    onDocument: (Int) -> Unit = {},
    onAction: (HomeAction) -> Unit = {},
    onHome: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = LedgerReportsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        Box(modifier.fillMaxSize().background(p.Page)) {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp + 90.dp),
            ) {
                if (state.loaded) {
                    TopBar(p, onBack, onOpenSettings, onExport)
                    Spacer(Modifier.height(7.5.dp))
                    SelectionCard(state, p, onOpenPicker)
                    Spacer(Modifier.height(7.5.dp))
                    PeriodBlock(state, p, onPeriod, onSearch, onSort)
                    Spacer(Modifier.height(7.5.dp))
                    if (state.head == null) EmptyState(p, onGroup, onOpenPicker) else Rows(state, p, onDocument)
                }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 2, onHome = onHome)
            state.picker?.let { Picker(it, p, onClosePicker, onPickerGroup, onPickAccount, onGroup) }
            state.settings?.let { Settings(it, p, onCloseSettings, onFamily, onProject, onToggleNotes, onToggleMeta, onToggleOpening) }
        }
    }
}

@Composable
private fun IconButton(icon: Lucide, color: Color, label: String, p: LedgerReportsPalette, onClick: () -> Unit) {
    Box(Modifier.size(30.dp).box(p.Button, p.CardBorder, 11.25.dp).tap(onClick).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        LucideIcon(icon, 16.dp, color)
    }
}

@Composable
private fun TopBar(p: LedgerReportsPalette, onBack: () -> Unit, onSettings: () -> Unit, onExport: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(46.dp).background(p.Box900).padding(horizontal = 11.25.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(Lucide.ArrowRight, p.Text300, "بازگشت به گزارشات", p, onBack)
            WebText("گزارش صورتحساب", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            IconButton(Lucide.SlidersHorizontal, p.EmeraldIcon, "فیلترهای پیشرفته", p, onSettings)
            IconButton(Lucide.FileSpreadsheet, p.EmeraldIcon, "خروجی اکسل (Excel)", p, onExport)
            IconButton(Lucide.FileText, p.RoseIcon, "خروجی PDF و اشتراک‌گذاری", p, onExport)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
}

@Composable
private fun Logo(bytes: ByteArray?, size: Dp, fallback: String, fallbackSize: Float) {
    val bitmap = remember(bytes) { bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    if (bitmap != null) Image(bitmap, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Fit)
    else WebText(fallback, fallbackSize, Color.Unspecified, lineHeight = fallbackSize * 1.5f)
}

@Composable
private fun NatureBadge(text: String, tone: String, p: LedgerReportsPalette, size: Float = 9f) {
    val (bg, fg) = when (tone) { "bed" -> p.EmeraldBg to p.Emerald; "bes" -> p.RoseBg to p.Rose; else -> p.Box850 to p.Muted }
    Box(Modifier.box(bg, null, 3.75.dp).padding(horizontal = 3.75.dp), contentAlignment = Alignment.Center) { WebText(text, size, fg, FontWeight.Bold, lineHeight = size * 1.5f) }
}

@Composable
private fun SelectionCard(state: StatementUiState, p: LedgerReportsPalette, onOpenPicker: () -> Unit) {
    val head = state.head
    Row(
        Modifier.padding(horizontal = 11.25.dp).fillMaxWidth().box(p.Card, p.Line, 15.dp).tap(onOpenPicker).padding(10.375.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(37.5.dp).box(p.Card, p.Line, 11.25.dp), contentAlignment = Alignment.Center) {
                if (head == null) LucideIcon(Lucide.Landmark, 20.dp, p.SkyIcon) else Logo(head.logo, 30.dp, head.icon, 16.875f)
            }
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                    WebText(head?.name ?: "انتخاب حساب", 11.25f, p.Title, FontWeight.Black, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                    if (head != null) Box(Modifier.box(p.Card, p.CardBorder, 5.625.dp).padding(horizontal = 6.625.dp), contentAlignment = Alignment.Center) {
                        WebText(head.badge, 9f, p.Muted, FontWeight.Bold, lineHeight = 13.5f)
                    }
                }
                if (head != null) {
                    Spacer(Modifier.height(1.875.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(head.balanceText, 10f, p.Text200, FontWeight.Bold, lineHeight = 15f, mono = true)
                        head.natureText?.let { NatureBadge(it, head.natureTone, p) }
                    }
                }
            }
        }
        Row(
            Modifier.height(26.dp).box(p.EmeraldBg, p.EmeraldBorder, 11.25.dp).padding(horizontal = 10.375.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText(if (head == null) "انتخاب حساب" else "تغییر انتخاب", 11f, p.Emerald, FontWeight.Bold, lineHeight = 16.5f)
            LucideIcon(Lucide.ChevronDown, 13.dp, p.Emerald)
        }
    }
}

private val CHIPS = listOf("today" to "امروز", "month" to "ماه جاری", "quarter" to "۳ ماهه", "year" to "سال جاری", "all" to "همه")

@Composable
private fun PeriodBlock(state: StatementUiState, p: LedgerReportsPalette, onPeriod: (String) -> Unit, onSearch: (String) -> Unit, onSort: () -> Unit) {
    Column(Modifier.padding(horizontal = 11.25.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
        Row(Modifier.fillMaxWidth().height(16.5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.Calendar, 13.dp, p.EmeraldIcon)
                WebText("بازه زمانی:", 11f, p.Muted, FontWeight.Bold, lineHeight = 16.5f)
                WebText(state.periodLabel, 10f, p.Emerald, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
            Row(Modifier.tap { onPeriod("custom") }, horizontalArrangement = Arrangement.spacedBy(1.875.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText("تنظیم دستی تاریخ", 10f, p.Muted, FontWeight.Bold, lineHeight = 15f)
                LucideIcon(Lucide.ChevronLeft, 12.dp, p.Muted)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.625.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            CHIPS.forEach { (id, label) ->
                val on = state.periodKind == id
                Box(
                    Modifier.weight(1f).height(24.5.dp).box(if (on) p.ChipActive else p.Box850, if (on) p.ChipActiveBorder else p.Line, 7.5.dp).tap { onPeriod(id) },
                    contentAlignment = Alignment.Center,
                ) { WebText(label, 10f, if (on) p.White else p.Muted, if (on) FontWeight.Black else FontWeight.Bold, lineHeight = 15f) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 1.875.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(26.dp).box(p.Box900, p.Line, 11.25.dp).padding(horizontal = 9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.Search, 12.dp, p.Muted500)
                Spacer(Modifier.width(7.5.dp))
                Box(Modifier.weight(1f)) {
                    if (state.search.isEmpty()) WebText("جستجو", 11f, p.Muted500, lineHeight = 16.5f)
                    BasicTextField(
                        state.search, onSearch, singleLine = true, cursorBrush = SolidColor(p.EmeraldIcon), modifier = Modifier.fillMaxWidth().testTag("statement-search"),
                        textStyle = TextStyle(fontFamily = Vazirmatn, fontSize = 11.sp, color = p.Text200),
                    )
                }
            }
            Row(
                Modifier.height(24.5.dp).box(p.Card, p.Line, 11.25.dp).tap(onSort).padding(horizontal = 8.5.dp)
                    .semantics { contentDescription = if (state.desc) "چیدمان: از جدید به قدیم" else "چیدمان: از قدیم به جدید" },
                horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.ArrowUpDown, 12.dp, p.Text300)
                WebText(if (state.desc) "جدید به قدیم" else "قدیم به جدید", 10f, p.Text300, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

private val QUICK = listOf(
    Triple("group:expense", "کل هزینه‌ها", Lucide.TrendingDown), Triple("group:income", "کل درآمدها", Lucide.TrendingUp),
    Triple("group:bank", "کل حساب‌های بانکی", Lucide.Landmark), Triple("group:cash", "کل صندوق‌ها و نقدینگی", Lucide.Banknote),
)

@Composable
private fun EmptyState(p: LedgerReportsPalette, onGroup: (String) -> Unit, onOpenPicker: () -> Unit) {
    Column(
        Modifier.padding(horizontal = 11.25.dp).fillMaxWidth().box(p.Card, p.CardBorder, 22.5.dp).padding(horizontal = 22.5.dp, vertical = 22.5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(52.5.dp).box(p.VioletSoft, null, 15.dp), contentAlignment = Alignment.Center) { LucideIcon(Lucide.Layers, 26.dp, p.Purple) }
        Spacer(Modifier.height(15.dp))
        WebText("حساب یا گروهی انتخاب نشده است", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
        Spacer(Modifier.height(7.5.dp))
        Text(
            "صورت‌حساب به‌صورت پیش‌فرض خالی است. می‌توانید کل یک گروه را انتخاب کنید یا حسابی مشخص را جهت مشاهده ریز گردش برگزینید.",
            style = TextStyle(fontFamily = Vazirmatn, fontSize = 11.25.sp, lineHeight = 18.75.sp, color = p.Muted, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(22.5.dp))
        WebText("انتخاب سریع گروه‌های اصلی:", 11.25f, p.Muted, FontWeight.Bold, lineHeight = 15f)
        Spacer(Modifier.height(11.25.dp))
        QUICK.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(bottom = 7.5.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                pair.forEach { (id, name, icon) ->
                    Column(
                        Modifier.weight(1f).height(75.dp).box(p.Box850, p.CardBorder, 15.dp).tap { onGroup(id) }.padding(11.25.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterVertically),
                    ) {
                        Box(Modifier.size(30.dp).box(p.VioletSoft, null, 11.25.dp), contentAlignment = Alignment.Center) { LucideIcon(icon, 16.dp, p.Purple) }
                        WebText(name, 10.5f, p.Title, FontWeight.Black, lineHeight = 15f)
                    }
                }
            }
        }
        Spacer(Modifier.height(7.5.dp))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).box(p.Violet, null, 15.dp).tap(onOpenPicker).padding(horizontal = 15.dp, vertical = 9.375.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Search, 15.dp, p.White)
            Text("مشاهده و انتخاب از ساختار کامل حساب‌ها و گروه‌ها", style = TextStyle(fontFamily = Vazirmatn, fontWeight = FontWeight.Black, fontSize = 11.25.sp, color = p.White, textAlign = TextAlign.Center))
        }
    }
}

@Composable
private fun Rows(state: StatementUiState, p: LedgerReportsPalette, onDocument: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 11.25.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
        Row(Modifier.fillMaxWidth().height(29.8.dp).box(p.ColumnsBg, p.ColumnsBorder, 11.25.dp).padding(horizontal = 10.375.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("تاریخ" to Alignment.CenterStart, "مبلغ گردش" to Alignment.Center, "مانده لحظه‌ای" to Alignment.CenterEnd).forEach { (t, a) ->
                Box(Modifier.weight(1f), contentAlignment = a) { WebText(t, 11f, p.ColumnsText, FontWeight.Bold, lineHeight = 16.5f) }
            }
        }
        Spacer(Modifier.height(1.875.dp))
        val opening = state.opening
        if (opening != null && opening.onTop) OpeningCard(opening, p)
        state.rows.forEach { RowCard(it, p) { onDocument(it.position) } }
        state.emptyText?.let {
            Column(Modifier.fillMaxWidth().box(p.Box850, p.Line, 15.dp).padding(22.5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                WebText(it, 11.25f, p.Muted, lineHeight = 15f)
                WebText("می‌توانید با دکمه‌های بازه زمانی بالا یا دکمه تنظیمات، بازه تاریخ را تغییر دهید.", 10f, p.Muted500, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
        }
        if (opening != null && !opening.onTop) OpeningCard(opening, p)
    }
}

@Composable
private fun RowCard(r: StatementRowUi, p: LedgerReportsPalette, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().box(Color.Transparent, if (r.reversal) p.AmberBorder else p.RowBorder, 11.25.dp)
            .background(Brush.linearGradient(listOf(p.RowStart, p.RowEnd))).tap(onClick).padding(8.5.dp).testTag("statement-row"),
    ) {
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { WebText(r.dateText, 11.25f, p.RowDate, lineHeight = 15f, mono = true) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (r.invalidAmount) WebText("⚠", 11.25f, p.Amber, FontWeight.Black, lineHeight = 15f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
                    WebText(r.amountText, 11.25f, when (r.amountTone) { "emerald" -> p.Emerald; "rose" -> p.Rose; else -> p.Muted }, FontWeight.Bold, lineHeight = 15f, mono = true)
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                    WebText(r.runningText, 11.25f, p.Text200, FontWeight.Bold, lineHeight = 15f, mono = true)
                    r.natureText?.let { NatureBadge(it, r.natureTone, p, 8.5f) }
                }
            }
        }
        Spacer(Modifier.height(5.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.RowBorder))
        Spacer(Modifier.height(3.75.dp))
        Row(Modifier.fillMaxWidth().height(35.3.dp).padding(start = 3.75.dp, end = 3.75.dp, top = 4.5.dp, bottom = 0.75.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).box(p.PartyBg, p.PartyBorder, 11.25.dp), contentAlignment = Alignment.Center) { Logo(r.partyLogo, 22.dp, r.partyIcon, 14.25f) }
            WebText(r.partyName, 10.5f, p.PartyName, FontWeight.ExtraBold, lineHeight = 15.75f, overflow = TextOverflow.Ellipsis)
        }
        r.notes?.let {
            Row(Modifier.padding(top = 3.75.dp).fillMaxWidth().box(p.Box850, p.Line, 7.5.dp).padding(horizontal = 7.5.dp, vertical = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                WebText("توضیحات:", 10f, p.Muted, lineHeight = 15f)
                WebText(it, 10f, p.Text200, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
        }
        if (r.chips.isNotEmpty()) {
            Row(Modifier.padding(top = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                r.chips.forEach { c ->
                    val (icon, color, bg) = when (c.kind) {
                        "project" -> Triple(Lucide.Layers, p.Purple, p.PurpleBg)
                        "family" -> Triple(Lucide.Users, p.Sky, p.SkyBg)
                        "reversal" -> Triple(Lucide.RotateCcw, p.Amber, p.AmberBg)
                        else -> Triple(Lucide.FileText, p.Amber, p.AmberBg)
                    }
                    Row(Modifier.box(bg, null, 5.625.dp).padding(horizontal = 5.625.dp, vertical = 0.75.dp), horizontalArrangement = Arrangement.spacedBy(1.875.dp), verticalAlignment = Alignment.CenterVertically) {
                        LucideIcon(icon, 9.dp, color)
                        WebText(c.text, 9f, color, FontWeight.Bold, lineHeight = 13.5f)
                    }
                }
            }
        }
    }
}

@Composable
private fun OpeningCard(o: StatementOpeningUi, p: LedgerReportsPalette) {
    Column(Modifier.fillMaxWidth().box(p.Opening, p.OpeningBorder, 11.25.dp).padding(8.5.dp).semantics { contentDescription = "مانده اولیه و افتتاحیه حساب" }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText("ابتدای دوره", 11f, p.Text300, FontWeight.Bold, lineHeight = 16.5f)
                WebText(o.amountText, 11.25f, when (o.amountTone) { "emerald" -> p.Emerald; "rose" -> p.Rose; else -> p.Muted }, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText(o.runningText, 11.25f, p.Text200, FontWeight.Bold, lineHeight = 15f, mono = true)
                o.natureText?.let { NatureBadge(it, o.natureTone, p, 8.5f) }
            }
        }
        WebText("انتقال از دوره قبل", 10f, p.Muted, lineHeight = 15f)
    }
}

@Composable
private fun SheetFrame(title: String, sub: String?, p: LedgerReportsPalette, tag: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).tap(onClose).testTag(tag), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().heightIn(max = 640.dp).box(p.Box900, p.CardBorder, 22.5.dp).tap {}) {
            Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    WebText(title, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                    if (sub != null) WebText(sub, 10f, p.Muted, lineHeight = 15f)
                }
                Box(Modifier.tap(onClose).semantics { contentDescription = "بستن" }) { LucideIcon(Lucide.X, 18.dp, p.Muted) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
            Column(Modifier.verticalScroll(rememberScrollState()).padding(15.dp)) { content() }
        }
    }
}

@Composable
private fun Picker(s: StatementPickerUi, p: LedgerReportsPalette, onClose: () -> Unit, onGroup: (String) -> Unit, onAccount: (String) -> Unit, onQuick: (String) -> Unit) {
    SheetFrame("انتخاب حساب یا سرفصل جهت صورتحساب", "سرفصل حساب‌ها، گروه‌ها و زیرمجموعه‌ها", p, "statement-picker", onClose) {
        s.chips.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 5.625.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                row.forEach { (id, label) ->
                    val on = s.group == id
                    Box(Modifier.weight(1f).height(26.dp).box(if (on) p.ChipActive else p.Box850, if (on) p.ChipActiveBorder else p.Line, 11.25.dp).tap { onGroup(id) }, contentAlignment = Alignment.Center) {
                        WebText(label, 10f, if (on) p.White else p.Muted, FontWeight.Bold, lineHeight = 15f)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(7.5.dp))
        s.options.forEach { o ->
            Row(
                Modifier.padding(start = if (o.child) 22.5.dp else 0.dp, bottom = 5.625.dp).fillMaxWidth()
                    .box(if (o.active) p.EmeraldBg else p.Card, if (o.active) p.EmeraldBorder else p.Line, 15.dp)
                    .tap { if (o.id.startsWith("group:")) onQuick(o.id) else onAccount(o.id) }.padding(9.375.dp),
                horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(33.dp).box(p.Button, p.CardBorder, 11.25.dp), contentAlignment = Alignment.Center) { Logo(o.logo, 24.dp, o.icon, 15f) }
                Column {
                    WebText(o.name, 11.25f, p.Title, FontWeight.Black, lineHeight = 15f)
                    WebText(o.sub, 9f, p.Muted, lineHeight = 13.5f, mono = true)
                }
            }
        }
    }
}

@Composable
private fun Settings(
    s: StatementSettingsUi,
    p: LedgerReportsPalette,
    onClose: () -> Unit,
    onFamily: (String) -> Unit,
    onProject: (String) -> Unit,
    onNotes: () -> Unit,
    onMeta: () -> Unit,
    onOpening: () -> Unit,
) {
    SheetFrame("تنظیمات پیشرفته صورتحساب", null, p, "statement-settings", onClose) {
        @Composable
        fun choices(label: String, all: String, values: List<String>, current: String, onPick: (String) -> Unit) {
            WebText(label, 11.25f, p.Text300, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.height(5.625.dp))
            (listOf("all" to all) + values.map { it to it }).chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 5.625.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    row.forEach { (id, text) ->
                        val on = current == id
                        Box(Modifier.weight(1f).height(28.dp).box(if (on) p.ChipActive else p.Box850, if (on) p.ChipActiveBorder else p.Line, 11.25.dp).tap { onPick(id) }, contentAlignment = Alignment.Center) {
                            WebText(text, 10f, if (on) p.White else p.Muted, FontWeight.Bold, lineHeight = 15f)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(9.375.dp))
        }
        choices("عضو خانواده:", "همه اعضای منزل", s.families, s.family, onFamily)
        choices("پروژه:", "همه پروژه‌ها", s.projects, s.project, onProject)
        listOf(Triple("نمایش سطر شرح / توضیحات", s.showNotes, onNotes), Triple("نمایش برچسب عضو، پروژه، چک", s.showMeta, onMeta), Triple("نمایش مانده از قبل", s.showOpening, onOpening))
            .forEach { (label, on, toggle) ->
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 7.5.dp).box(p.Card, p.Line, 15.dp).tap(toggle).padding(11.25.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText(label, 11.25f, p.Text200, FontWeight.Bold, lineHeight = 15f)
                    Box(Modifier.size(width = 34.dp, height = 18.dp).box(if (on) p.ChipActive else p.Box850, p.Line, 9.dp), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.padding(2.dp).size(14.dp).clip(CircleShape).background(p.White))
                    }
                }
            }
        Box(Modifier.fillMaxWidth().height(40.dp).box(p.ChipActive, null, 15.dp).tap(onClose), contentAlignment = Alignment.Center) {
            WebText("تایید و مشاهده", 11.25f, p.White, FontWeight.Black, lineHeight = 15f)
        }
    }
}
