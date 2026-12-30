package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.motion.Motion
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionListIcon
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeBottomNav
import com.maymoney.app.ui.feature.home.HomePalette
import com.maymoney.app.ui.feature.home.LocalHomePalette
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.reports.ReportRangePickerSheet
import com.maymoney.app.ui.feature.reports.ReportsExtrasPalette
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ «دفتر تراکنش‌ها و اسناد» (مرحلهٔ ۵ج؛ فاز C برش C-1b: کارت بازشده، پنجرهٔ حذف، لغو سند وابسته و قفل 201؛ تم تیره/روشن با `hesabno:theme`) با ابعاد computed صفحهٔ WebView در ۳۹۳dp:
 * سرصفحه و دکمهٔ فیلتر، کادر جست‌وجو و زبانه‌ها، سرتیتر هر روز (اسکریپت 207) و کارت بستهٔ هر سند.
 * ردیف‌ها با Paging 3 ([LazyPagingItems]) می‌آیند. padding هرجا border یک‌پیکسلی هست یک dp بیشتر است.
 */
@Composable
fun TransactionsScreen(
    state: TransactionsUiState,
    rows: LazyPagingItems<TransactionListRowUi>,
    onFilter: (TransactionListFilter) -> Unit,
    onQuery: (String) -> Unit,
    modifier: Modifier = Modifier,
    onAction: (HomeAction) -> Unit = {},
    onHome: () -> Unit = {},
    /** لمس سرِ کارت (`xe`، فاز C برش C-1b: باز/بسته شدن کارت). */
    onOpenTransaction: (Int) -> Unit = {},
    /** دکمه‌های کارت بازشده (C-1b). */
    actions: TransactionCardActions = TransactionCardActions(onToggle = onOpenTransaction),
    onConfirmDelete: () -> Unit = {},
    onDismissDelete: () -> Unit = {},
    onConfirmCancel: () -> Unit = {},
    onDismissCancel: () -> Unit = {},
    onDismissNotice: () -> Unit = {},
    /** فاز C (C-1c): «فیلتر تراکنش» (دکمهٔ سرصفحه، برگه، نمای پیشرفته، انتخابگر بازه، نوار بنفش). */
    filterActions: TransactionFilterActions = TransactionFilterActions(),
    /** فاز C (C-2): پنجرهٔ «ویرایش مبلغ برگشت وجه» (132). */
    onReceiptAmount: (String) -> Unit = {},
    onSaveReceipt: () -> Unit = {},
    onDismissReceipt: () -> Unit = {},
) {
    val density = LocalDensity.current
    val cardPalette = TransactionCardPalette.forTheme(state.themeRaw)
    val filterPalette = TransactionFilterPalette.forTheme(state.themeRaw)
    val listState = rememberLazyListState()
    // `H(id)`: کارت هدف باز و نمایان می‌شود.
    LaunchedEffect(state.scrollRequest) { state.scrollIndex?.let { listState.animateScrollToItem(it) } }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalTransactionsPalette provides TransactionsPalette.forTheme(state.themeRaw),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        LocalTransactionCardPalette provides cardPalette,
        // گذر میانی: دفتر تراکنش‌ها با مرجع موبایل سنجیده شده است.
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(TransactionsColors.Main)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
                contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                item(key = "header") { PageHeader(state.countText, state.filterCount > 0, filterPalette, filterActions.onOpen) }
                item(key = "search") { SearchPanel(state, onFilter, onQuery, filterPalette, filterActions.onClear) }
                items(count = rows.itemCount, key = rows.itemKey { it.key }) { index ->
                  // نمونهٔ حرکت (بند ۴، مالک ۲۰۲۶-۱۲-۳۰): افزودن/حذف/جابه‌جایی ردیف با فنر به‌جای پرش.
                  Box(Modifier.animateItem(fadeInSpec = Motion.soft(), placementSpec = Motion.soft(), fadeOutSpec = Motion.soft())) {
                    when (val row = rows[index]) {
                        is TransactionListRowUi.Day -> DayHeader(row)
                        is TransactionListRowUi.Item -> {
                            val open = state.expanded == row.position
                            TransactionCard(row, open, if (open) state.card?.takeIf { it.position == row.position } else null, actions) {
                                onOpenTransaction(row.position)
                            }
                        }
                        null -> Unit
                    }
                  }
                }
                state.errorMessage?.let { message -> item(key = "error") { WebText(message, 11.25f, TransactionsColors.Expense) } }
            }
            HomeBottomNav(modifier = Modifier.align(Alignment.BottomCenter), onAction = onAction, activeIndex = 1, onHome = onHome)
            state.deleteDialog?.let { TransactionListDeleteDialog(it, cardPalette, onConfirmDelete, onDismissDelete) }
            state.cancelDialog?.let { LinkedCancelDialogView(it, state.cancelError, cardPalette, onConfirmCancel, onDismissCancel) }
            state.notice?.let { LinkedNoticeDialog(it, cardPalette, onDismissNotice) }
            state.receiptDialog?.let { RefundReceiptDialog(it, state.themeRaw, onReceiptAmount, onSaveReceipt, onDismissReceipt) }
            state.filterPanel?.let { panel ->
                if (panel.advanced) TransactionAdvancedFilterPage(panel, filterPalette, filterActions) else TransactionFilterSheet(panel, filterPalette, filterActions)
                panel.picker?.let { picker ->
                    ReportRangePickerSheet(
                        picker, ReportsExtrasPalette.forTheme(state.themeRaw), onStep = filterActions.onRangeStep,
                        onPreviousMonth = filterActions.onRangePrevious, onNextMonth = filterActions.onRangeNext, onDay = filterActions.onRangeDay,
                        onToday = filterActions.onRangeToday, onMonthStart = filterActions.onRangeMonthStart, onYearStart = filterActions.onRangeYearStart,
                        onConfirm = filterActions.onRangeConfirm, onCancel = filterActions.onRangeCancel,
                    )
                }
            }
        }
    }
}

@Composable
private fun PageHeader(countText: String, active: Boolean, filter: TransactionFilterPalette, onOpen: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            WebText("دفتر تراکنش‌ها و اسناد", 18.75f, TransactionsColors.Title, TransactionsColors.TitleWeight, lineHeight = 26.25f)
            StyledText(
                digitStyled(countText, SpanStyle(color = TransactionsColors.CountDigits)),
                11.25f,
                TransactionsColors.Muted,
                TransactionsColors.CountWeight,
                lineHeight = 15f,
                modifier = Modifier.padding(top = 1.875.dp),
            )
        }
        // فاز C (C-1c): «فیلتر تراکنش‌ها»؛ با فیلتر فعال (`he > 0`) کهربایی با حلقهٔ `ring-1` بیرون حاشیه.
        val shape = RoundedCornerShape(11.25.dp)
        val ring = filter.ActiveButtonRing
        Box(
            modifier = Modifier
                .size(35.dp)
                .then(
                    if (active) {
                        Modifier.drawBehind {
                            val w = 1.dp.toPx()
                            drawRoundRect(
                                ring,
                                topLeft = Offset(-w / 2, -w / 2),
                                size = Size(size.width + w, size.height + w),
                                cornerRadius = CornerRadius(11.25.dp.toPx() + w / 2),
                                style = Stroke(w),
                            )
                        }
                    } else {
                        Modifier
                    },
                )
                .clip(shape)
                .background(if (active) filter.ActiveButtonBg else TransactionsColors.ButtonBg)
                .border(1.dp, if (active) filter.ActiveButtonBorder else TransactionsColors.ButtonBorder, shape)
                .semantics { contentDescription = if (active) "فیلترهای فعال (برای ویرایش کلیک کنید)" else "فیلتر تراکنش‌ها" }
                .clickable(onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.SlidersHorizontal, 18.dp, if (active) filter.ActiveButtonIcon else TransactionsColors.Muted) }
    }
}

@Composable
private fun SearchPanel(
    state: TransactionsUiState,
    onFilter: (TransactionListFilter) -> Unit,
    onQuery: (String) -> Unit,
    filter: TransactionFilterPalette,
    onClear: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .padding(top = 15.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(TransactionsColors.Panel)
            .border(1.dp, TransactionsColors.PanelBorder, shape)
            .padding(start = 13.dp, end = 13.dp, top = 4.75.dp, bottom = 12.25.dp),
        verticalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        SearchField(state.query, onQuery)
        state.filterBanner?.let { FilterBanner(it, filter, onClear) }
        FilterChips(state.filter, state.reversalCount, onFilter)
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    val colors = TransactionsColors
    val shape = RoundedCornerShape(11.25.dp)
    val style = TextStyle(
        fontFamily = Vazirmatn,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = colors.InputText,
        textDirection = TextDirection.Rtl,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        textMotion = WebMetrics.Motion,
    )
    BasicTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(colors.InputText),
        modifier = Modifier.fillMaxWidth().height(33.dp),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(colors.InputBg)
                    .border(1.dp, colors.InputBorder, shape)
                    .padding(start = 13.125.dp, end = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.375.dp),
            ) {
                LucideIcon(Lucide.Search, 17.dp, colors.Muted)
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("جستجو", Modifier.webLineBox(12f, 18f), style = style.copy(color = colors.Placeholder))
                    inner()
                }
                if (query.isNotEmpty()) {
                    Box(Modifier.clickable { onQuery("") }) { LucideIcon(Lucide.X, 15.dp, colors.Muted) }
                }
            }
        },
    )
}

/** نوار `he > 0` (`px-3 py-1.5 rounded-xl bg-purple-950/50`) با «پاک کردن فیلترها» (`ce(yb)`). */
@Composable
private fun FilterBanner(text: String, filter: TransactionFilterPalette, onClear: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.25.dp)
            .clip(shape)
            .background(filter.BannerBg)
            .border(1.dp, filter.BannerBorder, shape)
            .padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            LucideIcon(Lucide.SlidersHorizontal, 13.dp, filter.BannerIcon)
            WebText(text, 11.25f, filter.BannerText, filter.BannerWeight, lineHeight = 15f)
        }
        Row(
            modifier = Modifier.clickable(onClick = onClear),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
        ) {
            LucideIcon(Lucide.RotateCcw, 11.dp, filter.ClearText)
            WebText("پاک کردن فیلترها", 11f, filter.ClearText, filter.ClearWeight, lineHeight = 14.67f)
        }
    }
}

private fun chipColors(palette: TransactionsPalette, filter: TransactionListFilter): ChipColors = when (filter) {
    TransactionListFilter.All -> palette.ChipAll
    TransactionListFilter.Income -> palette.ChipIncome
    TransactionListFilter.Expense -> palette.ChipExpense
    TransactionListFilter.Transfer -> palette.ChipTransfer
    TransactionListFilter.Check -> palette.ChipCheck
    TransactionListFilter.Reversal -> palette.ChipReversal
}

private val chipLabels = listOf(
    TransactionListFilter.All to "همه",
    TransactionListFilter.Income to "دریافت",
    TransactionListFilter.Expense to "پرداخت",
    TransactionListFilter.Transfer to "انتقال",
    TransactionListFilter.Check to "چک‌ها",
    TransactionListFilter.Reversal to "اصلاحی",
)

@Composable
private fun FilterChips(selected: TransactionListFilter, reversalCount: String?, onFilter: (TransactionListFilter) -> Unit) {
    val palette = TransactionsColors
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.ChipsBg)
            .border(1.dp, palette.ChipsBorder, shape)
            .horizontalScroll(rememberScrollState())
            .padding(4.75.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        chipLabels.forEach { (filter, label) ->
            val active = filter == selected
            val style = chipColors(palette, filter)
            val chipShape = RoundedCornerShape(11.25.dp)
            Row(
                modifier = Modifier
                    .height(26.25.dp)
                    .clip(chipShape)
                    .then(if (active) Modifier.background(style.background) else Modifier)
                    .then(if (active && style.border != null) Modifier.border(1.dp, style.border, chipShape) else Modifier)
                    .clickable { onFilter(filter) }
                    .padding(horizontal = 11.25.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            ) {
                val reversal = filter == TransactionListFilter.Reversal
                val color = when {
                    active -> style.text
                    reversal -> palette.ReversalChipLabel
                    else -> palette.ChipText
                }
                val weight = when {
                    active -> style.weight
                    reversal -> palette.ReversalChipWeight
                    else -> FontWeight.Bold
                }
                if (reversal) LucideIcon(Lucide.RotateCcw, 12.dp, palette.ReversalIcon)
                WebText(label, 11.25f, color, weight, lineHeight = 15f)
                if (filter == TransactionListFilter.Reversal && reversalCount != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.ReversalBadgeBg)
                            .padding(horizontal = 5.625.dp),
                    ) { WebText(reversalCount, 10f, palette.ReversalBadgeText, FontWeight.Bold, lineHeight = 13.33f) }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(row: TransactionListRowUi.Day) {
    val palette = TransactionsColors
    val shape = RoundedCornerShape(palette.DayRadius.dp)
    Row(
        modifier = Modifier
            .padding(top = 15.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(palette.DayBg)
            .border(1.dp, palette.DayBorder, shape)
            .padding(horizontal = (palette.DayPaddingH + 1f).dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            LucideIcon(Lucide.Calendar, 13.dp, palette.DayIcon)
            // رقم‌های تاریخ `font-mono` (`tabular-nums`) دارند.
            StyledText(digitStyled(row.label, SpanStyle(color = palette.DayDateDigits, fontFeatureSettings = "tnum")), 13f, palette.DayDate, FontWeight.Bold, lineHeight = 17.3f)
        }
        Box(Modifier.weight(1f).widthIn(min = 20.dp).height(1.dp).background(palette.DayRule))
        WebText(row.balanceText, 12f, palette.DayBalance, palette.DayBalanceWeight, lineHeight = 18f, mono = true)
    }
}

private fun kindColor(palette: TransactionsPalette, kind: RecentKind): Color = when (kind) {
    RecentKind.Income -> palette.Income
    RecentKind.Transfer -> palette.Transfer
    RecentKind.Reversal -> palette.Reversal
    RecentKind.Expense -> palette.Expense
    RecentKind.Other -> palette.Muted
}

@Composable
private fun TransactionCard(
    row: TransactionListRowUi.Item,
    expanded: Boolean,
    card: TransactionCardUi?,
    actions: TransactionCardActions,
    onClick: () -> Unit,
) {
    val palette = TransactionsColors
    val cardPalette = LocalTransactionCardPalette.current
    val shape = RoundedCornerShape(11.25.dp)
    Column(
        modifier = Modifier
            .padding(top = 7.5.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(palette.CardBg)
            .border(1.dp, if (expanded) cardPalette.ExpandedBorder else palette.CardBorder, shape)
            // کارت باز `p-3` (۱۱٫۲۵ + ۱ حاشیه)، کارت بسته `p-2.5 py-2`.
            .then(if (expanded) Modifier.padding(12.25.dp) else Modifier.padding(horizontal = 10.375.dp, vertical = 8.5.dp)),
    ) {
        Row(
            modifier = Modifier.clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            Box(Modifier.size(20.5.dp).alpha(0.7f), contentAlignment = Alignment.Center) {
                LucideIcon(if (expanded) Lucide.ChevronUp else Lucide.ChevronDown, 13.dp, palette.Chevron)
            }
            IconBox(row, expanded)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.625.dp),
            ) {
                Text(
                    row.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).webLineBox(12f, 18.6f),
                    style = TextStyle(
                        textMotion = WebMetrics.Motion,
                        fontFamily = Vazirmatn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 18.6.sp,
                        color = if (row.struck) palette.CardTitleStruck else palette.CardTitle,
                        textDecoration = if (row.struck) TextDecoration.LineThrough else null,
                        textDirection = TextDirection.Rtl,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                    ),
                )
                if (row.compound) InlineChip(Lucide.Layers, "سند مرکب", palette.CompoundBg, palette.CompoundBorder, palette.CompoundText)
            }
            Column(modifier = Modifier.padding(end = 1.875.dp), horizontalAlignment = Alignment.End) {
                StyledText(
                    digitStyled(row.amountText, SpanStyle(fontWeight = palette.AmountDigitsWeight)),
                    12f,
                    kindColor(palette, row.kind),
                    FontWeight.Black,
                    lineHeight = 12f,
                    // علامت، مبلغ و «ریال» هر سه `font-mono` (`tabular-nums`؛ مرجع موبایل: «۷۰،۰۰۰،۰۰۰» ۷۲٫۳px، بی tnum ۵۱٫۶px).
                    mono = true,
                )
                if (row.fee) {
                    Box(
                        modifier = Modifier
                            .padding(top = 1.875.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.FeeBg)
                            .border(1.dp, palette.FeeBorder, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) { WebText("+کارمزد", 8f, palette.FeeText, FontWeight.Medium, lineHeight = 10.8f) }
                }
            }
        }
        // کارت باز (مرجع `tx-expanded-check`/`-reversal`): پانویس فقط نشان وضعیت چک را نگه می‌دارد؛ «عطف به»/«اصلاح در» جایشان را به
        // سطرهای جزئیات می‌دهند.
        val reversalChip = row.reversalText.takeUnless { expanded }
        val correctedChip = row.correctedNumber.takeUnless { expanded }
        if (reversalChip != null || correctedChip != null || row.checkText != null) {
            // mt-1.5 و border-t یک‌پیکسلی.
            Box(Modifier.padding(top = 5.625.dp).fillMaxWidth().height(1.dp).background(palette.FooterLine))
            Row(
                modifier = Modifier.padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // فاز C (C-1c): «عطف به #N» سند اصلی و «اصلاح در # N ↗» سند اصلاحی را باز و نمایان می‌کنند (`H`).
                reversalChip?.let {
                    FooterChip(Lucide.RotateCcw, it, palette.FooterChipBg, null, palette.FooterChipText, palette.ReversalFooterWeight) {
                        actions.onChip(row.position, true)
                    }
                }
                correctedChip?.let {
                    FooterChip(Lucide.CircleAlert, "اصلاح در # $it ↗", palette.CorrectedChipBg, palette.CorrectedChipBorder, palette.CorrectedChipText) {
                        actions.onChip(row.position, false)
                    }
                }
                row.checkText?.let { FooterChip(Lucide.FileCheck2, it, palette.FooterChipBg, palette.StatusBadgeBorder, palette.FooterChipText) }
            }
        }
        if (expanded) card?.let { TransactionExpandedDetails(it, actions) }
    }
}

@Composable
private fun IconBox(row: TransactionListRowUi.Item, expanded: Boolean = false) {
    val palette = TransactionsColors
    val cardPalette = LocalTransactionCardPalette.current
    val shape = RoundedCornerShape(7.5.dp)
    Box(
        modifier = Modifier
            .size(26.25.dp)
            .clip(shape)
            .background(if (expanded) cardPalette.ExpandedIconBg else palette.IconBoxBg)
            .border(1.dp, if (expanded) cardPalette.ExpandedIconBorder else palette.IconBoxBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        when (val icon = row.icon) {
            is TransactionListIcon.Bank -> {
                val bitmap = remember(icon.logo) { icon.logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                Box(
                    modifier = Modifier.fillMaxSize().padding(1.dp).clip(shape).background(Color(icon.background)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap != null) Image(bitmap, icon.shortName, Modifier.fillMaxSize().padding(1.875.dp), contentScale = ContentScale.Fit)
                }
            }
            // `.hesabno-counterparty-icon::after`: `font-size: var(--hesabno-counterparty-icon-size)` = 1rem (۱۵px)، `line-height: 1`.
            is TransactionListIcon.Emoji -> Text(icon.text, style = TextStyle(fontSize = 15.sp, lineHeight = 15.sp, textAlign = TextAlign.Center))
            is TransactionListIcon.Kind -> LucideIcon(
                when {
                    icon.compound -> Lucide.Layers
                    icon.kind == RecentKind.Reversal -> Lucide.RotateCcw
                    icon.kind == RecentKind.Transfer -> Lucide.ArrowLeftRight
                    icon.kind == RecentKind.Income -> Lucide.ArrowDownRight
                    else -> Lucide.ArrowUpLeft
                },
                14.dp,
                kindColor(palette, icon.kind),
            )
        }
    }
}

@Composable
private fun InlineChip(icon: Lucide, label: String, background: Color, border: Color, color: Color) {
    val shape = RoundedCornerShape(3.75.dp)
    Row(
        modifier = Modifier.clip(shape).background(background).border(1.dp, border, shape).padding(horizontal = 4.75.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.875.dp),
    ) {
        LucideIcon(icon, 9.dp, color)
        WebText(label, 8.5f, color, FontWeight.Bold, lineHeight = 12.75f)
    }
}

@Composable
private fun FooterChip(
    icon: Lucide,
    label: String,
    background: Color,
    border: Color?,
    color: Color,
    weight: FontWeight = FontWeight.ExtraBold,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier = Modifier
            .height(20.dp)
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        LucideIcon(icon, 9.dp, color)
        WebText(label, 9f, color, weight, lineHeight = 13.5f)
    }
}

/**
 * ارقام (با جداکنندهٔ میان ارقام) با [digitStyle]؛ مثل `span.font-mono` که اسکریپت 240 دور ارقام می‌گذارد. فاز C (C-8b2): هر چهار
 * جداکنندهٔ «جداسازی ارقام» (« ،»، «,»، « »، «/») و «٬» میان ارقام، و نقطه‌های مبلغ پنهان («••••» در `span.font-mono` `R9`).
 */
internal fun digitStyled(text: String, digitStyle: SpanStyle): AnnotatedString = buildAnnotatedString {
    var last = 0
    for (match in DIGIT_RUN.findAll(text)) {
        append(text.substring(last, match.range.first))
        withStyle(digitStyle) { append(match.value) }
        last = match.range.last + 1
    }
    append(text.substring(last))
}

private val DIGIT_RUN = Regex("[0-9۰-۹]+(?:[،٬,/ ][0-9۰-۹]+)*|•+")

/** مثل [WebText] برای متن چندسبکی. */
@Composable
private fun StyledText(
    text: AnnotatedString,
    sizePx: Float,
    color: Color,
    weight: FontWeight,
    lineHeight: Float,
    modifier: Modifier = Modifier,
    mono: Boolean = false,
) {
    Text(
        text = text,
        modifier = modifier.webLineBox(sizePx, lineHeight),
        maxLines = 1,
        softWrap = false,
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = sizePx.sp,
            lineHeight = lineHeight.sp,
            color = color,
            textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = WebMetrics.Motion,
            fontFeatureSettings = if (mono || LocalWebTabularDigits.current) "tnum" else null,
        ),
    )
}

