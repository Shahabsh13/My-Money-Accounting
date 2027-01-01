package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.stateDescription
import com.maymoney.app.ui.feature.home.LocalAmountStyling
import com.maymoney.app.ui.feature.home.RowTag
import com.maymoney.app.ui.feature.home.RowTagKind
import com.maymoney.app.ui.feature.home.RowTagsLine
import com.maymoney.app.ui.feature.home.homeCard
import com.maymoney.app.ui.motion.Motion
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
@OptIn(ExperimentalFoundationApi::class)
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
    /** B232: ترک صفحه با ژرفای پیمایش (ردیف). */
    onLeave: (Int) -> Unit = {},
) {
    val density = LocalDensity.current
    val cardPalette = TransactionCardPalette.forTheme(state.themeRaw)
    val filterPalette = TransactionFilterPalette.forTheme(state.themeRaw)
    val listState = rememberLazyListState()
    // `H(id)`: کارت هدف باز و نمایان می‌شود. B232: فقط درخواست تازه — برگشت به صفحه (حافظهٔ پیمایش) درخواست کهنه را دوباره اجرا نمی‌کند.
    var handledScroll by rememberSaveable { mutableIntStateOf(state.scrollRequest) }
    LaunchedEffect(state.scrollRequest) {
        if (state.scrollRequest != handledScroll) {
            handledScroll = state.scrollRequest
            state.scrollIndex?.let { listState.animateScrollToItem(it) }
        }
    }
    // B232: ژرفای پیمایش هنگام ترک صفحه (فرم ویرایش، چک‌ها…) تا بارگذاری دوباره تا همان‌جا برسد.
    DisposableEffect(listState) {
        onDispose { onLeave(listState.firstVisibleItemIndex + listState.layoutInfo.visibleItemsInfo.size) }
    }
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalTransactionsPalette provides TransactionsPalette.forTheme(state.themeRaw),
        LocalHomePalette provides HomePalette.forTheme(state.themeRaw),
        LocalTransactionCardPalette provides cardPalette,
        // گذر میانی: دفتر تراکنش‌ها با مرجع موبایل سنجیده شده است.
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
        // UI-M4: «ریال» کوچک‌تر/کم‌رنگ‌تر از عدد و صفر کم‌رنگ، مثل خانه و صورتحساب.
        LocalAmountStyling provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(TransactionsColors.Main)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).testTag(TRANSACTIONS_LIST_TAG),
                // UI-M4: فاصلهٔ ۱۵dp بالا درون سرصفحه است تا سربرگ چسبان روز درست لبهٔ بالای فهرست بچسبد.
                contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 0.dp, bottom = 105.dp),
            ) {
                item(key = "header") { PageHeader(state.countText, state.filterCount > 0, filterPalette, filterActions.onOpen, Modifier.padding(top = 15.dp)) }
                item(key = "search") { SearchPanel(state, onFilter, onQuery, filterPalette, filterActions.onClear) }
                // UI-M4 (نمونهٔ طراحی ۴): سربرگ هر روز **چسبان** است (`stickyHeader`، مثل صورتحساب‌ها): هنگام پیمایش کارت‌های همان روز بالای
                // فهرست می‌ماند و سربرگ روز بعد آن را نرم بالا می‌راند. نوع هر ردیف با `peek` (بی بارگذاری) خوانده می‌شود؛ محتوا با `rows[i]`.
                for (index in 0 until rows.itemCount) {
                    when (val peeked = rows.peek(index)) {
                        is TransactionListRowUi.Day -> stickyHeader(key = peeked.key, contentType = "tx-day") {
                            DayHeader((rows[index] as? TransactionListRowUi.Day) ?: peeked, TransactionsColors.Main)
                        }
                        else -> item(key = peeked?.key ?: "tx-pending-$index", contentType = "tx-card") {
                            when (val row = rows[index]) {
                                is TransactionListRowUi.Item -> {
                                    val open = state.expanded == row.position
                                    TransactionCard(row, open, if (open) state.card?.takeIf { it.position == row.position } else null, actions) {
                                        onOpenTransaction(row.position)
                                    }
                                }
                                else -> Unit
                            }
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
private fun PageHeader(countText: String, active: Boolean, filter: TransactionFilterPalette, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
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

/** برچسب آزمون فهرست تراکنش‌ها و سربرگ چسبان روز. */
internal const val TRANSACTIONS_LIST_TAG = "transactions-list"
internal const val TX_DAY_HEADER_TAG = "tx-day-header"
internal const val TX_CARD_TAG = "tx-card"
internal const val TX_DETAILS_TAG = "tx-card-details"

/**
 * UI-M4 (نمونهٔ طراحی ۴، تأیید مالک ۲۰۲۶-۱۲-۳۱ ۰۵:۵۶؛ بیرون از هم‌ارزی WebView، فقط ظاهر): سربرگ روز به زبان طراحی خانه/صورتحساب —
 * قرص سطح با سایهٔ نرم ([homeCard]) و آیکون تقویم + برچسب نسبی روز، و گردش خالص روز کم‌رنگ در انتها («ریال» کوچک‌تر). زمینهٔ کل
 * سربرگ همان زمینهٔ صفحه ([page]) است تا وقتی چسبیده، کارت‌های زیر آن دیده نشوند.
 */
@Composable
private fun DayHeader(row: TransactionListRowUi.Day, page: Color) {
    val home = LocalHomePalette.current
    val palette = TransactionsColors
    Row(
        modifier = Modifier.fillMaxWidth().background(page).padding(top = 10.dp, bottom = 5.dp).testTag(TX_DAY_HEADER_TAG)
            .semantics(mergeDescendants = true) { contentDescription = "روز ${row.label}" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.homeCard(RoundedCornerShape(50), elevationScale = 0.6f).padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Calendar, 12.dp, home.TextMuted)
            Box(Modifier.size(5.dp))
            StyledText(digitStyled(row.label, SpanStyle(color = palette.DayDateDigits, fontFeatureSettings = PROPORTIONAL_DIGITS)), 11.25f, home.TextPrimary, FontWeight.Bold, lineHeight = 15f)
        }
        Box(Modifier.weight(1f).widthIn(min = 12.dp))
        WebText(row.balanceText, 10.5f, home.TextMuted, FontWeight.Bold, lineHeight = 15f, mono = true)
    }
}

private fun kindColor(palette: TransactionsPalette, kind: RecentKind): Color = when (kind) {
    RecentKind.Income -> palette.Income
    RecentKind.Transfer -> palette.Transfer
    RecentKind.Reversal -> palette.Reversal
    RecentKind.Expense -> palette.Expense
    RecentKind.Other -> palette.Muted
}

/** برچسب‌های خط زیر عنوان به ترتیب WebView (سند مرکب، کارمزد، عطف به، اصلاح در، وضعیت چک، پروژه، عضو). */
internal fun transactionTags(row: TransactionListRowUi.Item, actions: TransactionCardActions): List<RowTag> = buildList {
    if (row.compound) add(RowTag(RowTagKind.Compound, "سند مرکب"))
    if (row.fee) add(RowTag(RowTagKind.Fee, "+کارمزد"))
    // فاز C (C-1c): «عطف به #N» سند اصلی و «اصلاح در # N ↗» سند اصلاحی را باز و نمایان می‌کنند (`H`).
    row.reversalText?.let { add(RowTag(RowTagKind.Reversal, it, onClick = { actions.onChip(row.position, true) })) }
    row.correctedNumber?.let { add(RowTag(RowTagKind.Corrected, "اصلاح در # $it ↗", onClick = { actions.onChip(row.position, false) })) }
    row.checkText?.let { add(RowTag(RowTagKind.Check, it)) }
    // B192 (N17): چیپ پروژه و عضو خانواده مثل `hesabno-tx-project-chip`/`-family-chip` WebView؛ آیکون به‌جای پیشوند متنی.
    row.project?.let { add(RowTag(RowTagKind.Project, it, "پروژه: $it")) }
    row.family?.let { add(RowTag(RowTagKind.Family, it, "عضو خانواده: $it")) }
}

/**
 * UI-M4: کارت سند به زبان طراحی خانه — سطح [homeCard] (روشن: سفید با سایهٔ نرم؛ تیره: یک پله روشن‌تر از صفحه با خط نازک) بی حاشیهٔ
 * سنگین؛ ردیف بسته: چیپ آیکون ۳۰dp + عنوان (همان عنوان WebView: توضیحات یا سرفصل) و زیر آن **خط برچسب‌ها** (فقط اگر برچسبی هست؛
 * تک‌سطری با پیمایش افقی)، مبلغ رنگی با «ریال» کوچک‌تر و فلش. باز/بسته شدن: فقط بخش جزئیات با فنر نرم باز/جمع و محو می‌شود
 * ([Motion.cardExpand]/[Motion.cardCollapse])؛ بخش بسته هیچ جابه‌جایی ندارد (برچسب‌ها در هر دو حالت همان‌جا می‌مانند) و ردیف‌های
 * زیرین با رشد ارتفاع کارت نرم جابه‌جا می‌شوند.
 */
@Composable
private fun TransactionCard(
    row: TransactionListRowUi.Item,
    expanded: Boolean,
    card: TransactionCardUi?,
    actions: TransactionCardActions,
    onClick: () -> Unit,
) {
    val palette = TransactionsColors
    val home = LocalHomePalette.current
    val cardPalette = LocalTransactionCardPalette.current
    val shape = RoundedCornerShape(14.dp)
    // آخرین جزئیات دیده‌شده تا هنگام بسته شدن (card = null) بخش جزئیات با همان محتوا جمع شود، نه یک‌باره خالی.
    var shownCard by remember(row.position) { mutableStateOf(card) }
    if (card != null) shownCard = card
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, Motion.soft(), label = "tx-chevron")
    Column(
        modifier = Modifier
            .padding(top = 6.dp)
            .fillMaxWidth()
            .homeCard(shape)
            .then(if (expanded) Modifier.border(1.dp, cardPalette.ExpandedBorder, shape) else Modifier)
            .testTag(TX_CARD_TAG)
            .semantics { stateDescription = if (expanded) "باز" else "بسته" },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 10.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBox(row, kindColor(palette, row.kind))
            Box(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    row.title,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.webLineBox(12f, 18f),
                    style = TextStyle(
                        textMotion = WebMetrics.Motion,
                        fontFamily = Vazirmatn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = if (row.struck) palette.CardTitleStruck else home.TextPrimary,
                        textDecoration = if (row.struck) TextDecoration.LineThrough else null,
                        textDirection = TextDirection.Rtl,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        fontFeatureSettings = PROPORTIONAL_DIGITS,
                    ),
                )
                if (row.hasTags) {
                    Box(Modifier.size(4.dp))
                    RowTagsLine(transactionTags(row, actions))
                }
            }
            Box(Modifier.size(8.dp))
            WebText(row.amountText, 12f, kindColor(palette, row.kind), FontWeight.Bold, lineHeight = 16.5f, mono = true)
            Box(Modifier.size(22.dp).graphicsLayer { rotationZ = chevron }.alpha(0.7f), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.ChevronDown, 13.dp, palette.Chevron)
            }
        }
        AnimatedVisibility(visible = expanded && shownCard != null, enter = Motion.cardExpand(), exit = Motion.cardCollapse()) {
            shownCard?.let { c ->
                Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp).testTag(TX_DETAILS_TAG)) {
                    TransactionExpandedDetails(c, actions)
                }
            }
        }
    }
}

/** UI-M4: چیپ آیکون یک‌دست (D6): مربع گرد ۳۰dp با زمینهٔ کم‌رنگ هم‌خانوادهٔ نوع سند. */
@Composable
private fun IconBox(row: TransactionListRowUi.Item, tint: Color) {
    val home = LocalHomePalette.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier.size(30.dp).clip(shape).background(tint.copy(alpha = home.IconChipAlpha)),
        contentAlignment = Alignment.Center,
    ) {
        when (val icon = row.icon) {
            is TransactionListIcon.Bank -> {
                val bitmap = remember(icon.logo) { icon.logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                Box(
                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(Color(icon.background)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap != null) Image(bitmap, icon.shortName, Modifier.fillMaxSize().padding(2.dp), contentScale = ContentScale.Fit)
                }
            }
            is TransactionListIcon.Emoji -> Text(icon.text, style = TextStyle(fontSize = 15.sp, lineHeight = 15.sp, textAlign = TextAlign.Center))
            is TransactionListIcon.Kind -> LucideIcon(
                when {
                    icon.compound -> Lucide.Layers
                    icon.kind == RecentKind.Reversal -> Lucide.RotateCcw
                    icon.kind == RecentKind.Transfer -> Lucide.ArrowLeftRight
                    icon.kind == RecentKind.Income -> Lucide.ArrowDownRight
                    else -> Lucide.ArrowUpLeft
                },
                15.dp,
                tint,
            )
        }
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
            fontFeatureSettings = PROPORTIONAL_DIGITS,
        ),
    )
}

