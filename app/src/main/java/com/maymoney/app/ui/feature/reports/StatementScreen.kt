package com.maymoney.app.ui.feature.reports

import androidx.compose.foundation.shape.RoundedCornerShape
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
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
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.addtransaction.AccountPickerPalette
import com.maymoney.app.ui.feature.addtransaction.AccountPickerSheet
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeBottomNav
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * «گزارش صورتحساب» (`mS` + لایهٔ 156، بند 9-5) تیره/روشن: نوار بالا، کارت انتخاب و «مانده کل فعلی»، بازه و پنج گزینهٔ سریع،
 * جست‌وجو و چیدمان، حالت خالی با «انتخاب سریع گروه‌های اصلی»، راهنمای ستون‌ها، روزها با سربرگ چسبان و کارت ردیف‌های فشرده
 * (UI-M3، [statementDays]: طرف حساب، توضیحات، برچسب‌ها، مبلغ و مانده) و ماندهٔ ابتدای دوره، برگهٔ انتخاب حساب و «تنظیمات پیشرفته صورتحساب». ابعاد از مرجع `reports-statement{,-empty}-*`؛ فقط-خواندنی.
 */
@Composable
fun StatementScreen(
    state: StatementUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onExport: () -> Unit = {},
    onExportPdf: () -> Unit = onExport,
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
    onPickerSearch: (String) -> Unit = {},
    onPickerToggle: (Int) -> Unit = {},
    onPickerChoose: (Int) -> Unit = {},
    onPickerSelectGroup: () -> Unit = {},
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
            // چیدمان کسری (درس 9-4): سربرگ ۴۶ (مرز پایین درون آن)، کارت انتخاب ۵۸٫۳، بلوک بازه ۸۰٫۱۲۵، هر بخش mb-2 (۷٫۵)؛
            // حالت خالی my-4 (۱۵) هم دارد که در ستون flex روی هم جمع می‌شود (۲۲٫۵).
            // UI-M3: صفحه یک LazyColumn است تا سربرگ روزهای ردیف‌ها چسبان باشد (`stickyHeader`) و فقط ردیف‌های دیدنی ساخته شوند؛
            // بخش‌های بالا (نوار، کارت انتخاب، بازه) همان چیدمان کسری و فاصله‌های قبل را دارند.
            LazyColumn(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).testTag("statement-list"),
                contentPadding = PaddingValues(top = 15.dp, bottom = 105.dp + 90.dp),
            ) {
                if (state.loaded) {
                    val empty = state.head == null
                    item(key = "top", contentType = "top") {
                        EiStack(0.dp, Modifier.padding(horizontal = 15.dp), heights = listOf(46.dp, 7.5.dp, 58.3.dp, 7.5.dp, PERIOD_HEIGHT.dp, if (empty) 22.5.dp else 7.5.dp)) {
                            TopBar(p, onBack, onOpenSettings, onExport, onExportPdf)
                            Spacer(Modifier.height(7.5.dp))
                            SelectionCard(state, p, onOpenPicker)
                            Spacer(Modifier.height(7.5.dp))
                            PeriodBlock(state, p, onPeriod, onSearch, onSort)
                            Spacer(Modifier.height(if (empty) 22.5.dp else 7.5.dp))
                        }
                    }
                    if (empty) item(key = "empty", contentType = "empty") { Box(Modifier.padding(horizontal = 15.dp)) { EmptyState(p, onGroup, onOpenPicker) } }
                    else rows(state, p, onDocument)
                } else {
                    // N25 (B206): اسکلت تا رسیدن دادهٔ اول (به‌جای صفحهٔ خالی).
                    item(key = "skeleton", contentType = "skeleton") { com.maymoney.app.ui.feature.home.ScreenSkeleton(modifier = Modifier.padding(horizontal = 15.dp)) }
                }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 2, onHome = onHome)
            state.picker?.let { Picker(it, state.themeRaw, onClosePicker, onPickerGroup, onPickerSearch, onPickerToggle, onPickerChoose, onPickerSelectGroup) }
            state.settings?.let { Settings(it, p, onCloseSettings, onFamily, onProject, onToggleNotes, onToggleMeta, onToggleOpening) }
            state.toast?.let { ExportToast(it, p, state.themeRaw == "light") }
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
private fun TopBarRow(p: LedgerReportsPalette, onBack: () -> Unit, onSettings: () -> Unit, onExport: () -> Unit, onExportPdf: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(45.dp).background(p.Box900).padding(horizontal = 11.25.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(Lucide.ArrowRight, p.Text300, "بازگشت به گزارشات", p, onBack)
            WebText("گزارش صورتحساب", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            IconButton(Lucide.SlidersHorizontal, p.EmeraldIcon, "فیلترهای پیشرفته", p, onSettings)
            IconButton(Lucide.FileSpreadsheet, p.EmeraldIcon, "خروجی اکسل (Excel)", p, onExport)
            IconButton(Lucide.FileText, p.RoseIcon, "خروجی PDF و اشتراک‌گذاری", p, onExportPdf)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
}

@Composable
private fun TopBar(p: LedgerReportsPalette, onBack: () -> Unit, onSettings: () -> Unit, onExport: () -> Unit, onExportPdf: () -> Unit) {
    // `header`: py-2 + ردیف ۳۰ + border-b ۱ = ۴۶.
    Column(Modifier.fillMaxWidth().height(46.dp)) { TopBarRow(p, onBack, onSettings, onExport, onExportPdf) }
}

/**
 * پیام بالای صفحه پس از خروجی (`S` در `mS`: `fixed top-4 … bg-stone-900 border border-emerald-500/50 text-emerald-300 px-4 py-2
 * rounded-2xl text-xs font-bold`، «✓» + متن). مرجع `statement-export-{excel,pdf}-*`: جعبه [16, 16, 361] (بی جابه‌جایی translate)، متن
 * دوسطری ۱۱٫۲۵/۱۵ (عرض ۳۱۲٫۱)؛ در روشن متن‌ها وزن ۵۰۰ و رنگ #055D39 روی #EEF3F6. padding = CSS + ۱ (حاشیهٔ Compose درون جعبه).
 */
@Composable
private fun ExportToast(text: String, p: LedgerReportsPalette, light: Boolean) {
    val color = if (light) Color(0xFF055D39) else Color(0xFF5EE9B5)
    val weight = if (light) FontWeight.Medium else FontWeight.Bold
    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().box(p.Box900, Color(0x8000BC7D), 15.dp).padding(horizontal = 16.dp, vertical = 8.5.dp)
                .semantics { contentDescription = "پیام خروجی صورتحساب" },
            horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText("✓", 11.25f, color, weight, lineHeight = 15f)
            // متن می‌شکند (مرجع: دو سطر در ۳۱۲dp)؛ `WebText` تک‌سطری است و متن را از ابتدا می‌برید.
            val metrics = LocalWebTextMetrics.current
            Text(
                text = text,
                modifier = Modifier.weight(1f).webLineBox(11.25f, 15f, metrics),
                style = TextStyle(
                    fontFamily = Vazirmatn, fontWeight = weight, fontSize = 11.25.sp, lineHeight = 15.sp, color = color,
                    textDirection = TextDirection.Rtl,
                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                    textMotion = if (metrics) WebMetrics.Motion else null,
                    fontFeatureSettings = PROPORTIONAL_DIGITS,
                ),
            )
        }
    }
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
                if (head == null) WebText("🏦", 16.875f, Color.Unspecified, lineHeight = 26.25f) else Logo(head.logo, 30.dp, head.icon, 16.875f)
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
            WebText(if (head == null) "انتخاب حساب" else "تغییر انتخاب", 11f, p.Emerald, p.w(FontWeight.Bold), lineHeight = 16.5f)
            LucideIcon(Lucide.ChevronDown, 13.dp, p.Emerald)
        }
    }
}

/** بلوک بازه: ردیف تاریخ ۱۶٫۵ + ۵٫۶۲۵ + گزینه‌ها ۲۴٫۵ + ۵٫۶۲۵ + جست‌وجو (pt ۱٫۸۷۵ + ۲۶) — حاشیه‌ها در `space-y-1.5` روی هم می‌افتند. */
private const val PERIOD_HEIGHT = 80.125f

private val CHIPS = listOf("today" to "امروز", "month" to "ماه جاری", "quarter" to "۳ ماهه", "year" to "سال جاری", "all" to "همه")

@Composable
private fun PeriodBlock(state: StatementUiState, p: LedgerReportsPalette, onPeriod: (String) -> Unit, onSearch: (String) -> Unit, onSort: () -> Unit) {
    EiStack(0.dp, Modifier.padding(horizontal = 11.25.dp), heights = listOf(16.5.dp, 5.625.dp, 24.5.dp, 5.625.dp, 27.875.dp)) {
        Row(Modifier.fillMaxWidth().height(16.5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.Calendar, 13.dp, p.EmeraldIcon)
                WebText("بازه زمانی:", 11f, p.Muted, p.w(FontWeight.Bold), lineHeight = 16.5f)
                WebText(state.periodLabel, 10f, p.Emerald, FontWeight.Bold, lineHeight = 15f, mono = true)
            }
            Row(Modifier.tap { onPeriod("custom") }, horizontalArrangement = Arrangement.spacedBy(1.875.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText("تنظیم دستی تاریخ", 10f, p.Muted, p.w(FontWeight.Bold), lineHeight = 15f)
                LucideIcon(Lucide.ChevronLeft, 12.dp, p.Muted)
            }
        }
        Spacer(Modifier.height(5.625.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            CHIPS.forEach { (id, label) ->
                val on = state.periodKind == id
                Box(
                    Modifier.weight(1f).height(24.5.dp).box(if (on) p.ChipActive else p.Box850, if (on) p.ChipActiveBorder else p.Line, 7.5.dp).tap { onPeriod(id) },
                    contentAlignment = Alignment.Center,
                ) { WebText(label, 10f, if (on) p.White else p.Muted, if (on) FontWeight.Black else FontWeight.Bold, lineHeight = 15f) }
            }
        }
        Spacer(Modifier.height(5.625.dp))
        Row(Modifier.fillMaxWidth().height(27.875.dp).padding(top = 1.875.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(26.dp).box(p.Box900, p.Line, 11.25.dp).padding(horizontal = 9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.Search, 12.dp, p.Muted500)
                Spacer(Modifier.width(5.875.dp)) // متن از pr-7 (۲۶٫۲۵) + مرز: ۹٫۳۷۵ + ۱۲ + ۵٫۸۷۵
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
                LucideIcon(Lucide.ArrowUpDown, 11.dp, p.Muted)
                WebText(if (state.desc) "جدید به قدیم" else "قدیم به جدید", 10f, p.Text300, p.w(FontWeight.Bold), lineHeight = 15f)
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
    // `mx-3 my-4 p-6 border space-y-4`: محتوا از ۲۳٫۵ (مرز + p-6)؛ نماد ۵۲٫۵ + ۱۵، عنوان ۱۸٫۷۵ + ۳٫۷۵، متن ۳ سطر × ۱۸٫۲۸،
    // + ۱۵ + pt-2، برچسب ۱۶٫۵ + mb-2، شبکهٔ ۲ × ۷۶ با فاصلهٔ ۷٫۵، + ۱۵ + pt-1، دکمه (تیره دو سطر ۴۸٫۷۵، روشن یک سطر ۳۳٫۷۵).
    val dark = !p.isLight
    EiStack(
        0.dp,
        Modifier.padding(horizontal = 11.25.dp).fillMaxWidth().box(p.Box850, p.Line, 22.5.dp).padding(horizontal = 23.5.dp),
        top = 23.5.dp, bottom = 23.5.dp,
        heights = listOf(52.5.dp, 15.dp, 18.75.dp, 3.75.dp, 54.84.dp, 22.5.dp, 16.5.dp, 7.5.dp, 76.dp, 7.5.dp, 76.dp, 18.75.dp, if (dark) 48.75.dp else 33.75.dp),
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.size(52.5.dp).box(p.PurpleBg, p.PurpleBorder, 15.dp), contentAlignment = Alignment.Center) { LucideIcon(Lucide.Layers, 26.dp, p.Purple) }
        }
        Spacer(Modifier.height(15.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { WebText("حساب یا گروهی انتخاب نشده است", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f) }
        Spacer(Modifier.height(3.75.dp))
        Text(
            "صورت‌حساب به‌صورت پیش‌فرض خالی است. می‌توانید کل یک گروه را انتخاب کنید یا حسابی مشخص را جهت مشاهده ریز گردش برگزینید.",
            Modifier.fillMaxWidth(),
            style = TextStyle(fontFamily = Vazirmatn, fontWeight = p.w(FontWeight.Normal), fontSize = 11.25.sp, lineHeight = 18.28.sp, color = p.Muted, textAlign = TextAlign.Center),
        )
        Spacer(Modifier.height(22.5.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { WebText("انتخاب سریع گروه‌های اصلی:", 11f, p.Muted, FontWeight.Bold, lineHeight = 16.5f) }
        Spacer(Modifier.height(7.5.dp))
        QuickRow(QUICK.subList(0, 2), p, onGroup)
        Spacer(Modifier.height(7.5.dp))
        QuickRow(QUICK.subList(2, 4), p, onGroup)
        Spacer(Modifier.height(18.75.dp))
        Row(
            Modifier.fillMaxWidth().height(if (dark) 48.75.dp else 33.75.dp).box(p.Violet, null, 11.25.dp).tap(onOpenPicker).padding(horizontal = 18.75.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Search, 14.dp, p.White)
            // تیره (وزن ۹۰۰) در مرورگر دو سطر می‌شود و روشن (وزن ۵۰۰) یک سطر؛ همان شکست مرجع.
            Text(
                if (dark) "مشاهده و انتخاب از ساختار کامل حساب‌ها و\nگروه‌ها" else "مشاهده و انتخاب از ساختار کامل حساب‌ها و گروه‌ها",
                if (dark) Modifier.width(234.5.dp) else Modifier,
                style = TextStyle(fontFamily = Vazirmatn, fontWeight = p.w(FontWeight.Black), fontSize = 11.25.sp, lineHeight = 15.sp, color = p.White, textAlign = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun QuickRow(items: List<Triple<String, String, Lucide>>, p: LedgerReportsPalette, onGroup: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        items.forEach { (id, name, icon) ->
            Column(
                Modifier.weight(1f).fillMaxSize().box(p.Button, p.CardBorder, 11.25.dp).tap { onGroup(id) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterVertically),
            ) {
                Box(Modifier.size(30.dp).box(p.PurpleBg, null, 7.5.dp), contentAlignment = Alignment.Center) { LucideIcon(icon, 16.dp, p.Purple300) }
                WebText(name, 11f, p.RunText, FontWeight.Bold, lineHeight = 15.125f)
            }
        }
    }
}

/** فاصلهٔ افقی کارت‌های ردیف از لبهٔ صفحه: px-4 صفحه + mx-3 بخش‌ها. */
private val ROWS_INSET = 15.dp + 11.25.dp

/**
 * UI-M3: سرستون (به شکل راهنمای کوتاه)، ابتدای دوره، روزها با سربرگ چسبان و کارت ردیف‌های فشرده ([statementDays])، پیام «سندی نیست».
 * ترتیب همان ترتیب قبلی است (ابتدای دوره بالا/پایین بر پایهٔ [StatementOpeningUi.onTop]).
 */
private fun androidx.compose.foundation.lazy.LazyListScope.rows(state: StatementUiState, p: LedgerReportsPalette, onDocument: (Int) -> Unit) {
    val opening = state.opening
    item(key = "columns", contentType = "columns") {
        Box(
            Modifier.padding(horizontal = ROWS_INSET).padding(top = 3.75.dp, bottom = 2.dp).fillMaxWidth().height(29.8.dp)
                .box(p.ColumnsBg, p.ColumnsBorder, 11.25.dp).padding(horizontal = 10.375.dp),
            contentAlignment = Alignment.Center,
        ) { StatementColumnsLegend(state.themeRaw) }
    }
    if (opening != null && opening.onTop) item(key = "opening", contentType = "opening") { OpeningRowCard(opening, state.themeRaw, ROWS_INSET) }
    statementDays(StatementDays.group(state.rows), state.themeRaw, p.Page, ROWS_INSET, onDocument)
    state.emptyText?.let { t ->
        item(key = "empty-text", contentType = "empty-text") {
            Column(Modifier.padding(horizontal = ROWS_INSET).padding(top = 5.625.dp).fillMaxWidth().box(p.Box850, p.Line, 15.dp).padding(22.5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                WebText(t, 11.25f, p.Muted, lineHeight = 15f)
                WebText("می‌توانید با دکمه‌های بازه زمانی بالا یا دکمه تنظیمات، بازه تاریخ را تغییر دهید.", 10f, p.Muted500, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (opening != null && !opening.onTop) item(key = "opening", contentType = "opening") { OpeningRowCard(opening, state.themeRaw, ROWS_INSET) }
}

@Composable
private fun SheetFrame(title: String, sub: String?, p: LedgerReportsPalette, tag: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).tap(onClose).testTag(tag), contentAlignment = Alignment.BottomCenter) {
        // UI-M7: سبک برگهٔ تأییدشده — سطح نرم با سایه (بی حاشیهٔ سنگین)، خط نرم، تراشه‌ها و دکمه‌ها مثل برگه‌های دیگر.
        Column(Modifier.fillMaxWidth().heightIn(max = 640.dp).softCard(p.isLight, RoundedCornerShape(22.5.dp), p.Box900).tap {}) {
            Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    WebText(title, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                    if (sub != null) WebText(sub, 10f, p.Muted, lineHeight = 15f)
                }
                Box(Modifier.tap(onClose).semantics { contentDescription = "بستن" }) { LucideIcon(Lucide.X, 18.dp, p.Muted) }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(com.maymoney.app.ui.feature.home.softOutline(p.isLight)))
            Column(Modifier.verticalScroll(rememberScrollState()).padding(15.dp)) { content() }
        }
    }
}

/**
 * B158: برگهٔ انتخاب = انتخابگر مشترک `Mr` (تمام‌صفحه، زبانه‌ها، جست‌وجو، درخت، بی سنجاق و بی «افزودن» مثل مرجع
 * `reports-statement-picker-*`) با ردیف «کل <گروه>» بالای فهرست (`allowGroupSelection`، متن کوتاه 175).
 */
@Composable
private fun Picker(
    s: StatementPickerUi,
    themeRaw: String?,
    onClose: () -> Unit,
    onTab: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggle: (Int) -> Unit,
    onChoose: (Int) -> Unit,
    onSelectGroup: () -> Unit,
) {
    Box(Modifier.fillMaxSize().testTag("statement-picker")) {
        AccountPickerSheet(
            state = s.sheet,
            onTab = onTab,
            onSearch = onSearch,
            onToggle = onToggle,
            onChoose = onChoose,
            onDismiss = onClose,
            palette = AccountPickerPalette.forTheme(themeRaw),
            showAddButtons = false,
            listHeader = if (s.showGroupRow) ({ GroupSelectRow(s.groupTitle, s.groupSelected, themeRaw == "light", onSelectGroup) }) else null,
        )
    }
}

/** ردیف «کل <گروه>» `Mr` (p-3 rounded-2xl mb-2.5؛ رنگ‌ها از computed style مرجع تیره/روشن، انتخاب‌شده بنفش). */
@Composable
private fun GroupSelectRow(title: String, selected: Boolean, light: Boolean, onClick: () -> Unit) {
    val bg = if (selected) Color(0x663C0366) else if (light) Color(0xFFE6EDF1) else Color(0xFF252A32)
    val border = if (selected) Color(0xFFAD46FF) else if (light) Color(0xFFC8D5DE) else Color(0xFF39414D)
    val titleColor = if (light) (if (selected) Color(0xFF5C4777) else Color(0xFF574573)) else Color(0xFFDAB2FF)
    val badgeText = if (light) Color(0xFF574573) else Color(0xFFC27AFF)
    val badgeBg = if (light) Color(0xFFEEEAF4) else Color(0x1AAD46FF)
    val badgeBorder = if (light) Color(0xFFC9BADB) else Color(0x33AD46FF)
    val iconBg = if (light) Color(0xFFEEEAF4) else Color(0x26AD46FF)
    val iconBorder = if (light) Color(0xFFC9BADB) else Color(0x4DAD46FF)
    Column(Modifier.fillMaxWidth().height(62.dp + 9.375.dp)) {
        Row(
            Modifier.fillMaxWidth().height(62.dp)
                .then(if (selected && !light) Modifier.ring(Color(0x4DAD46FF), 1.dp, 15.dp) else Modifier)
                .box(bg, border, 15.dp).tap(onClick).semantics { contentDescription = title }.testTag("statement-picker-group").padding(11.25.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(37.5.dp).box(iconBg, iconBorder, 11.25.dp), contentAlignment = Alignment.Center) { WebText("📊", 16.875f, titleColor, lineHeight = 26.25f) }
                WebText(title, 11.25f, titleColor, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.height(20.8.dp).box(badgeBg, badgeBorder, 7.5.dp).padding(horizontal = 7.5.dp), contentAlignment = Alignment.Center) {
                    WebText("کل گروه", 10f, badgeText, FontWeight.Bold, lineHeight = 15f)
                }
                LucideIcon(Lucide.ChevronLeft, 16.dp, if (light) Color(0xFF8796A3) else Color(0xFF64748B))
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
                        Box(Modifier.weight(1f).height(28.dp).box(if (on) p.ChipActive else p.Box850, if (on) null else com.maymoney.app.ui.feature.home.softOutline(p.isLight), 11.25.dp).tap { onPick(id) }, contentAlignment = Alignment.Center) {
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
                    Modifier.fillMaxWidth().padding(bottom = 7.5.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.Card, elevationScale = 0.5f).tap(toggle).padding(11.25.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText(label, 11.25f, p.Text200, FontWeight.Bold, lineHeight = 15f)
                    Box(Modifier.size(width = 34.dp, height = 18.dp).box(if (on) p.ChipActive else p.Box850, com.maymoney.app.ui.feature.home.softOutline(p.isLight), 9.dp), contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart) {
                        Box(Modifier.padding(2.dp).size(14.dp).clip(CircleShape).background(p.White))
                    }
                }
            }
        Box(Modifier.fillMaxWidth().height(40.dp).appButtonSurface(p.ChipActive, RoundedCornerShape(15.dp)).tap(onClose), contentAlignment = Alignment.Center) {
            WebText("تایید و مشاهده", 11.25f, p.White, FontWeight.Black, lineHeight = 15f)
        }
    }
}
