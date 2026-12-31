package com.maymoney.app.ui.feature.reports

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.theme.Vazirmatn
import com.maymoney.app.ui.feature.home.WebText

/**
 * «گزارش مانده ها» (`tU`، بند 9-5) تیره/روشن: کارت‌های نُه سرفصل، نوار پایین «بازه زمانی فعال» با برگهٔ بازه، صفحهٔ حساب‌های یک
 * سرفصل (جست‌وجو، «همه/بدون صفر»، زیرحساب‌ها) و ریز اسناد یک حساب. ابعاد از computed style مرجع `reports-balances-*`؛ فقط-خواندنی.
 */
@Composable
fun BalancesScreen(
    state: BalancesUiState,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onExport: () -> Unit = {},
    onExportPdf: () -> Unit = onExport,
    onOpenPeriodSheet: () -> Unit = {},
    onClosePeriodSheet: () -> Unit = {},
    onPeriod: (String) -> Unit = {},
    onGroup: (String) -> Unit = {},
    onBackToGroups: () -> Unit = {},
    onSearch: (String) -> Unit = {},
    onNoZero: () -> Unit = {},
    onRow: (String) -> Unit = {},
    onAccount: (String) -> Unit = {},
    onCloseOverlay: () -> Unit = {},
    onDocument: (Int) -> Unit = {},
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
                    .padding(start = 15.dp, end = 15.dp, top = 22.5.dp, bottom = 105.dp + 80.dp),
            ) {
                if (state.loaded) {
                    val drill = state.drill
                    if (drill == null) {
                        BalHeader(p, "گزارش مانده ها", null, "بازگشت به منوی گزارش‌ها", onBack, onExport, onExportPdf)
                        Spacer(Modifier.height(11.25.dp))
                        Column(Modifier.padding(horizontal = 15.dp), verticalArrangement = Arrangement.spacedBy(9.375.dp)) {
                            state.cards.forEach { GroupCard(it, p) { onGroup(it.key) } }
                        }
                    } else {
                        DrillPage(drill, p, onBackToGroups, onExport, onExportPdf, onSearch, onNoZero, onRow, onAccount)
                    }
                }
            }
            PeriodBar(state, p, Modifier.align(Alignment.BottomCenter), onOpenPeriodSheet)
            if (state.periodSheet) PeriodSheet(state.periodKind, p, onClosePeriodSheet, onPeriod)
            state.overlay?.let { OverlayPage(it, p, onCloseOverlay, onDocument) }
        }
    }
}

private val HEADER_SHAPE = RoundedCornerShape(bottomStart = 22.5.dp, bottomEnd = 22.5.dp)

@Composable
private fun BalHeader(p: LedgerReportsPalette, title: String, extra: (@Composable () -> Unit)?, backLabel: String, onBack: () -> Unit, onExport: () -> Unit, onExportPdf: () -> Unit, sub: String? = null, crumb: String? = null) {
    Column(
        Modifier.fillMaxWidth().clip(HEADER_SHAPE)
            .background(Brush.horizontalGradient(listOf(p.HeaderStart, p.HeaderMid, p.HeaderEnd)))
            .border(1.dp, p.HeaderBorder, HEADER_SHAPE).padding(15.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(33.8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(33.8.dp).box(p.HeaderButton, null, 15.dp).tap(onBack).semantics { contentDescription = backLabel }, contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.ChevronRight, 22.dp, p.White)
                }
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        WebText(title, 15f, p.White, FontWeight.Black, lineHeight = 22.5f)
                        if (crumb != null) {
                            WebText("›", 11.25f, p.SkyLight, lineHeight = 15f)
                            WebText(crumb, 15f, p.SkyLight, FontWeight.Bold, lineHeight = 22.5f)
                        }
                    }
                    if (sub != null) WebText(sub, 10f, p.SkyLight, lineHeight = 15f, mono = true)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                listOf(Triple(Lucide.FileSpreadsheet, "خروجی فایل اکسل کل مانده‌ها", onExport), Triple(Lucide.FileText, "خروجی PDF", onExportPdf)).forEach { (icon, label, action) ->
                    Box(Modifier.size(33.8.dp).box(p.HeaderButton, null, 15.dp).tap(action).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                        LucideIcon(icon, 18.dp, p.White)
                    }
                }
            }
        }
        extra?.invoke()
    }
}

private fun toneColor(p: LedgerReportsPalette, tone: String): Color = when (tone) {
    "rose" -> p.Rose; "emerald" -> p.Emerald; "sky" -> p.Sky; "plain" -> p.Title; "child" -> p.Text200; "purple" -> p.Purple
    "orange" -> p.Orange; "teal" -> p.Teal; "amber" -> p.Amber; "struck" -> p.Muted; else -> p.Muted
}

private class IconSpec(val icon: Lucide, val color: Color, val bg: Color, val border: Color)

private fun groupIcon(p: LedgerReportsPalette, key: String): IconSpec = when (key) {
    "expense" -> IconSpec(Lucide.TrendingDown, p.RoseIcon, p.RoseBg, p.RoseBorder)
    "income" -> IconSpec(Lucide.TrendingUp, p.EmeraldIcon, p.EmeraldBg, p.EmeraldBorder)
    "bank" -> IconSpec(Lucide.Landmark, p.SkyIcon, p.SkyBg, p.SkyBorder)
    "cash" -> IconSpec(Lucide.Wallet, p.Amber, p.AmberBg, p.AmberBorder)
    "debtors" -> IconSpec(Lucide.UserPlus, p.EmeraldIcon, p.EmeraldBg, p.EmeraldBorder)
    "creditors" -> IconSpec(Lucide.UserMinus, p.RoseIcon, p.RoseBg, p.RoseBorder)
    "asset" -> IconSpec(Lucide.Gem, p.Purple, p.PurpleBg, p.PurpleBorder)
    "liability" -> IconSpec(Lucide.HandCoins, p.OrangeIcon, p.OrangeBg, p.OrangeBorder)
    else -> IconSpec(Lucide.BadgeDollarSign, p.TealIcon, p.TealBg, p.TealBorder)
}

@Composable
private fun CodeBadge(text: String, p: LedgerReportsPalette) {
    // وقتی flex-shrink نشان را باریک می‌کند متن از لبهٔ راست (آغاز RTL) بیرون می‌زند، مثل span وب.
    Box(Modifier.height(15.5.dp).box(p.CodeBg, p.CodeBorder, 3.75.dp).padding(horizontal = 5.625.dp + 1.dp), contentAlignment = Alignment.CenterEnd) {
        WebText(text, 9f, p.Muted, lineHeight = 13.5f, mono = true, modifier = Modifier.wrapContentWidth(Alignment.End, unbounded = true))
    }
}

/** عنوان h3 کارت (`text-sm font-black`، سطر ۱۸٫۷۵) که مثل وب در جای تنگ دو سطری می‌شود (WebText یک‌سطری است). */
@Composable
private fun WrapTitle(text: String, color: Color) {
    androidx.compose.material3.Text(
        text,
        Modifier.webLineBox(13.125f, 18.75f, LocalWebTextMetrics.current),
        style = TextStyle(
            fontFamily = Vazirmatn, fontWeight = FontWeight.Black, fontSize = 13.125.sp, lineHeight = 18.75.sp, color = color,
            textDirection = androidx.compose.ui.text.style.TextDirection.Rtl,
            lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
                androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None,
            ),
            textMotion = if (LocalWebTextMetrics.current) com.maymoney.app.ui.components.WebText.Motion else null,
            fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

/**
 * ردیف flex با `flex-shrink: 1` برای هر دو فرزند (عنوان h3 و نشان کد): اگر جمع عرض ذاتی بیشتر از جا باشد،
 * کمبود به نسبت عرض پایهٔ هر فرزند از آن کم می‌شود (الگوریتم flexbox)؛ ارتفاع ردیف = بلندترین فرزند، وسط‌چین عمودی.
 */
@Composable
private fun FlexShrinkRow(gap: Dp, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val bases = measurables.map { it.maxIntrinsicWidth(Int.MAX_VALUE) }
        val avail = (constraints.maxWidth - gapPx * (measurables.size - 1)).coerceAtLeast(0)
        val total = bases.sum()
        val widths = if (constraints.hasBoundedWidth && total > avail && total > 0) {
            val deficit = total - avail
            bases.map { b -> (b - deficit.toFloat() * b / total).toInt().coerceAtLeast(0) }
        } else bases
        val placeables = measurables.mapIndexed { i, m -> m.measure(androidx.compose.ui.unit.Constraints(minWidth = widths[i], maxWidth = widths[i])) }
        val h = placeables.maxOf { it.height }
        val w = placeables.sumOf { it.width } + gapPx * (placeables.size - 1)
        layout(w, h) {
            var x = 0
            placeables.forEach { pl -> pl.placeRelative(x, (h - pl.height) / 2); x += pl.width + gapPx }
        }
    }
}

@Composable
private fun GroupCard(card: BalanceCardUi, p: LedgerReportsPalette, onClick: () -> Unit) {
    val spec = groupIcon(p, card.key)
    Row(
        Modifier.fillMaxWidth().height(73.3.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.Card).tap(onClick).padding(16.dp).testTag("balance-card-${card.key}"),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        // `min-w-0` + `shrink-0` در وب: ستون مبلغ کوچک نمی‌شود و عنوان/نشان کد با flex-shrink جا باز می‌کنند
        // («بدهی‌ها و تعهدات» دو خطی می‌شود و مبلغ کامل می‌ماند).
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(13.125.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(41.3.dp).box(spec.bg, spec.border, 15.dp), contentAlignment = Alignment.Center) { LucideIcon(spec.icon, 22.dp, spec.color) }
            FlexShrinkRow(gap = 7.5.dp) {
                WrapTitle(card.title, p.Title)
                CodeBadge(card.codeText, p)
            }
        }
        // ستون `space-y-0.5` مرجع ۳۹٫۴ بلند است: «مبلغ» در ۰، سطر مبلغ در ۱۸٫۹ (نه ۱۶٫۸۷۵)؛ وسط کارت ۴۱٫۳.
        Column(Modifier.height(39.4.dp).padding(start = 3.75.dp), horizontalAlignment = Alignment.End) {
            WebText("مبلغ", 10f, p.Muted, lineHeight = 15f)
            Spacer(Modifier.height(3.9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (card.invalidAmount) WebText("⚠", 11.25f, p.Amber, FontWeight.Black, lineHeight = 15f, modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL })
                WebText(card.amountText, 13.125f, toneColor(p, card.tone), FontWeight.Black, lineHeight = 18.75f, mono = true)
            }
        }
    }
}

@Composable
private fun PeriodBar(state: BalancesUiState, p: LedgerReportsPalette, modifier: Modifier, onOpen: () -> Unit) {
    if (!state.loaded) return
    Box(Modifier.then(modifier).fillMaxWidth().height(76.5.dp).background(p.BottomBar).border(1.dp, p.Line).padding(start = 15.dp, end = 15.dp, top = 12.25.dp, bottom = 11.25.dp)) {
        Row(
            Modifier.align(Alignment.CenterStart).height(53.dp).box(p.Card, p.Line, 15.dp).tap(onOpen).padding(horizontal = 14.125.dp)
                .semantics { contentDescription = "بازه زمانی فعال" },
            horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Calendar, 15.dp, p.SkyIcon)
            // `border-t` + py-3 (۱۲٫۲۵ بالا)؛ برچسب block ۱۳٫۵ و مبلغ inline در سطر ۲۲٫۵ والد (جمع ۳۶، مثل مرجع).
            Column {
                WebText("بازه زمانی فعال:", 9f, p.Muted, p.w(FontWeight.Normal), lineHeight = 13.5f)
                Box(Modifier.height(22.5.dp), contentAlignment = Alignment.Center) {
                    WebText(state.periodLabel, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f, mono = true)
                }
            }
        }
    }
}

private val PERIODS = listOf("all" to "تمام تراکنش ها", "today" to "امروز", "week" to "این هفته", "month" to "این ماه", "year" to "امسال", "custom" to "انتخاب تاریخ")

@Composable
private fun PeriodSheet(kind: String, p: LedgerReportsPalette, onClose: () -> Unit, onPeriod: (String) -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).tap(onClose).padding(15.dp).testTag("balances-period-sheet"), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 320.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.Box900).tap {}) {
            Row(Modifier.fillMaxWidth().padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.Calendar, 18.dp, p.SkyIcon)
                    WebText("انتخاب بازه گزارش", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                }
                Box(Modifier.tap(onClose).semantics { contentDescription = "بستن" }) { LucideIcon(Lucide.X, 18.dp, p.Muted) }
            }
            Column(Modifier.padding(7.5.dp)) {
                PERIODS.forEach { (id, label) ->
                    val on = id == kind
                    Row(
                        Modifier.fillMaxWidth().then(if (on) Modifier.box(p.SkyBg, null, 15.dp) else Modifier).tap { onPeriod(id) }.padding(vertical = 13.125.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (on) LucideIcon(Lucide.Check, 16.dp, p.SkyIcon)
                        WebText(label, 11.25f, if (on) p.Sky else p.Text200, if (on) FontWeight.Black else FontWeight.Bold, lineHeight = 15f)
                    }
                }
            }
        }
    }
}

@Composable
private fun Logo(bytes: ByteArray?, size: Dp, fallback: String, fallbackSize: Float) {
    val bitmap = remember(bytes) { bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    if (bitmap != null) Image(bitmap, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Fit)
    else WebText(fallback, fallbackSize, Color.Unspecified, lineHeight = fallbackSize * 1.4f)
}

@Composable
private fun DrillPage(
    d: BalanceDrillUi,
    p: LedgerReportsPalette,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onExportPdf: () -> Unit,
    onSearch: (String) -> Unit,
    onNoZero: () -> Unit,
    onRow: (String) -> Unit,
    onAccount: (String) -> Unit,
) {
    BalHeader(p, "گزارش مانده ها", {
        Spacer(Modifier.height(11.25.dp))
        Row(
            Modifier.fillMaxWidth().box(Color(0x4D000000), Color(0x1AFFFFFF), 15.dp).padding(11.25.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                WebText("مانده کل سرفصل:", 10f, p.SkyLight, lineHeight = 15f)
                WebText(d.totalText, 15f, p.White, FontWeight.Black, lineHeight = 22.5f, mono = true)
            }
            Box(Modifier.box(Color(0x1AFFFFFF), null, 11.25.dp).padding(horizontal = 9.375.dp, vertical = 3.75.dp)) {
                WebText(d.countText, 10f, p.SkyLight, lineHeight = 15f, mono = true)
            }
        }
    }, "بازگشت به سرفصل‌های اصلی", onBack, onExport, onExportPdf, sub = d.codeText, crumb = d.title)
    Spacer(Modifier.height(11.25.dp))
    Row(Modifier.padding(horizontal = 15.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).height(33.dp).box(p.Box850, p.Line, 15.dp).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Search, 15.dp, p.Muted)
            Spacer(Modifier.width(7.5.dp))
            Box(Modifier.weight(1f)) {
                if (d.search.isEmpty()) WebText("جستجو", 11.25f, p.Muted500, lineHeight = 15f)
                BasicTextField(
                    d.search, onSearch, singleLine = true, cursorBrush = SolidColor(p.SkyIcon), modifier = Modifier.fillMaxWidth().testTag("balances-search"),
                    textStyle = TextStyle(fontFamily = Vazirmatn, fontSize = 11.25.sp, color = p.Title),
                )
            }
        }
        Row(
            Modifier.height(33.dp).box(if (d.noZero) p.SkyBg else p.Box850, if (d.noZero) p.SkyBorder else p.Line, 15.dp).tap(onNoZero).padding(horizontal = 11.25.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(if (d.noZero) Lucide.Check else Lucide.Layers, 13.dp, if (d.noZero) p.Sky else p.Muted)
            WebText(if (d.noZero) "بدون صفر" else "همه", 10f, if (d.noZero) p.Sky else p.Muted, FontWeight.Bold, lineHeight = 15f)
        }
    }
    Spacer(Modifier.height(11.25.dp))
    Column(Modifier.padding(horizontal = 15.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.Card)) {
        d.rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth().then(if (row.expanded) Modifier.background(p.Button) else Modifier).tap { onRow(row.id) }.padding(13.125.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                    if (row.subText != null) Box(Modifier.size(22.5.dp).box(p.Button, null, 7.5.dp), contentAlignment = Alignment.Center) {
                        LucideIcon(if (row.expanded) Lucide.ChevronDown else Lucide.ChevronLeft, 14.dp, if (row.expanded) p.SkyIcon else p.Muted)
                    }
                    Box(Modifier.size(30.dp).softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Button), contentAlignment = Alignment.Center) { Logo(row.logo, 22.dp, row.picture, 15f) }
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (row.code.isNotEmpty()) CodeBadge(row.code, p)
                            WebText(row.name, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                        }
                        if (row.subText != null) WebText(row.subText, 9f, p.Muted500, lineHeight = 13.5f)
                    }
                }
                WebText(row.amountText, 11.25f, toneColor(p, row.tone), FontWeight.Black, lineHeight = 15f, mono = true)
            }
            if (row.expanded) {
                Column(Modifier.padding(start = 15.dp, top = 3.75.dp, bottom = 3.75.dp).fillMaxWidth().box(p.Box900, null, 15.dp)) {
                    row.children.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().tap { onAccount(c.id) }.padding(horizontal = 13.125.dp, vertical = 9.375.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (c.logo != null) Logo(c.logo, 15.dp, "", 10f) else Box(Modifier.size(5.625.dp).clip(CircleShape).background(p.Muted500))
                                if (c.code.isNotEmpty()) CodeBadge(c.code, p)
                                WebText(c.name, 11.25f, p.Text300, FontWeight.Medium, lineHeight = 15f)
                            }
                            WebText(c.amountText, 10.3f, toneColor(p, c.tone), FontWeight.Bold, lineHeight = 15f, mono = true)
                        }
                    }
                    row.childrenEmptyText?.let { Box(Modifier.fillMaxWidth().padding(9.375.dp), contentAlignment = Alignment.Center) { WebText(it, 10f, p.Muted500, lineHeight = 15f) } }
                }
            }
        }
        d.emptyText?.let {
            Column(Modifier.fillMaxWidth().padding(vertical = 60.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                LucideIcon(Lucide.FileText, 32.dp, p.Muted500)
                WebText(it, 11.25f, p.Muted, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun OverlayPage(o: BalanceOverlayUi, p: LedgerReportsPalette, onClose: () -> Unit, onDocument: (Int) -> Unit) {
    Column(Modifier.fillMaxSize().background(p.Box900).tap {}.testTag("balances-overlay")) {
        Row(Modifier.fillMaxWidth().background(p.Box850).padding(15.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(37.5.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.Button), contentAlignment = Alignment.Center) { WebText(o.picture, 18f, Color.Unspecified, lineHeight = 24f) }
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (o.code.isNotEmpty()) CodeBadge(o.code, p)
                        WebText(o.name, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                    }
                    WebText(o.subText, 10f, p.Muted, lineHeight = 15f)
                }
            }
            Box(Modifier.tap(onClose).semantics { contentDescription = "بستن" }) { LucideIcon(Lucide.X, 18.dp, p.Muted) }
        }
        Row(Modifier.fillMaxWidth().background(p.Page).padding(13.125.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WebText("مانده نهایی این حساب:", 11.25f, p.Muted, FontWeight.Bold, lineHeight = 15f)
            WebText(o.balanceText, 13.125f, if (o.balancePositive) p.Emerald else p.Rose, FontWeight.Black, lineHeight = 18.75f, mono = true)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(11.25.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            o.rows.forEach { r ->
                val (bg, border) = when (r.kind) { "reversal" -> p.AmberBg to p.AmberBorder; "reversed" -> p.RoseBg to p.RoseBorder; else -> p.Card to p.CardBorder }
                Row(
                    Modifier.fillMaxWidth().box(bg, border, 15.dp).tap { onDocument(r.position) }.padding(11.25.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(26.dp).softCard(p.isLight, RoundedCornerShape(11.25.dp), p.Button), contentAlignment = Alignment.Center) { Logo(r.partyLogo, 18.dp, r.partyIcon, 13f) }
                            r.badge?.let { WebText(it, 9f, if (r.kind == "reversal") p.Amber else p.Rose, FontWeight.Bold, lineHeight = 13.5f) }
                            androidx.compose.material3.Text(
                                r.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 11.25.sp, color = if (r.kind == "reversed") p.Muted else p.Text200,
                                    textDecoration = if (r.kind == "reversed") TextDecoration.LineThrough else null,
                                ),
                            )
                        }
                        WebText(r.line, 10f, p.Muted, lineHeight = 15f, mono = true, overflow = TextOverflow.Ellipsis)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        WebText(r.amountText, 11.25f, toneColor(p, r.tone), FontWeight.Black, lineHeight = 15f, mono = true)
                        if (r.kind == "reversal") WebText("(تعدیل)", 9f, p.Amber, lineHeight = 13.5f)
                    }
                }
            }
            o.emptyText?.let {
                Column(Modifier.fillMaxWidth().padding(vertical = 45.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    LucideIcon(Lucide.FileText, 28.dp, p.Muted500)
                    WebText(it, 11.25f, p.Muted, lineHeight = 15f)
                }
            }
        }
    }
}
