package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.FiscalCardTone
import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.CssGap
import com.maymoney.app.ui.components.WebFracColumn
import com.maymoney.app.ui.components.cssHeight
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.reports.ReportRangePickerSheet
import com.maymoney.app.ui.feature.reports.ReportsExtrasPalette

/**
 * صفحهٔ فقط-خواندنی «سال مالی و دوره‌ها» (بند ۶-۲، `Lq` روی مسیر `fiscal-years`) در تم تیره و روشن: سربرگ («‹»، «دوره‌های مالی»،
 * «N دوره ثبت‌شده»)، جعبهٔ راهنمای خالی (متن آن را 212 پنهان می‌کند و فقط آیکون می‌ماند)، کارت هر دوره (نوار رنگی، عنوان، وضعیت،
 * تاریخ‌ها با برچسب 105، سود/زیان جاری یا «سود قطعی»، «انتخاب و عملیات ›»)، دکمهٔ «+» و نوار پایین «باز کردن/بستن اتوماتیک سال
 * های مالی». لمس کارت پنجرهٔ جزئیات ([FiscalPeriodSheet]) و از آن تراز آزمایشی/تراز اختتامیه/آرشیو را باز می‌کند.
 * دکمه‌های نوشتنی نام خود را به [onUnwired] می‌دهند (آزمون‌های بند ۶). [listScroll] جای اسکرول فهرست (برای آزمون).
 * فاز C (C-9 بخش ۱): «+»، نوار پایین، «بستن اتوماتیک» و «بازگشایی» پنجره‌های نوشتنی را با [dialogs] باز می‌کنند ([FiscalNewPeriodDialog]
 * با انتخابگر بازهٔ `ul`، [FiscalAutoCloseDialog]، [FiscalReopenDialog])؛ پیام کوتاه سراسری را میزبان رسم می‌کند.
 */
@Composable
fun FiscalYearsScreen(
    state: FiscalYearsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    listScroll: ScrollState = rememberScrollState(),
    onSelect: (Int) -> Unit = {},
    onCloseDetail: () -> Unit = {},
    onOpenTrial: () -> Unit = {},
    onTrialTab: (FiscalTrialTab) -> Unit = {},
    onTrialQuery: (String) -> Unit = {},
    onOpenClosing: () -> Unit = {},
    onOpenArchive: () -> Unit = {},
    onArchiveQuery: (String) -> Unit = {},
    onCloseOverlay: () -> Unit = {},
    onUnwired: (FiscalYearsUnwiredAction) -> Unit = {},
    dialogs: FiscalDialogActions = FiscalDialogActions(),
) {
    val density = LocalDensity.current
    val p = FiscalYearsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Page).windowInsetsPadding(WindowInsets.statusBars)) {
            // سربرگ `sticky` در WebView عملاً با صفحه اسکرول می‌شود (مرجع `fiscal-list-bottom-*`: پس از ۲۸۱٫۳ اسکرول سربرگ دیده
            // نمی‌شود)؛ پس سربرگ هم داخل همان ستون اسکرول است. زمینهٔ ستون همان `main` (`flex-1`) است تا زیر محتوای کوتاه هم پر شود.
            // A-4: پشتهٔ کسری (`WebFracColumn`) با ارتفاع CSS هر بخش؛ پیش‌تر گرد کردن px فاصله‌ها هر کارت را ~۰٫۵dp بلندتر می‌کرد
            // (گام کارت ۱۸۶ به‌جای ۱۸۵٫۵ و نمای پایین ۲٫۷dp جابه‌جا).
            Column(Modifier.fillMaxSize().background(p.Main).verticalScroll(listScroll)) {
                WebFracColumn(Modifier.fillMaxWidth()) {
                    Header(state.view?.countText.orEmpty(), p, onBack, Modifier.cssHeight(62.5f))
                    CssGap(15f)
                    InfoPill(p, Modifier.padding(horizontal = 15.dp).cssHeight(42.375f))
                    CssGap(13.125f)
                    state.cards.forEachIndexed { index, card ->
                        if (index > 0) CssGap(11.25f)
                        PeriodCard(card, p, Modifier.padding(horizontal = 15.dp).cssHeight(CARD_HEIGHT)) { onSelect(index) }
                    }
                    CssGap(105f)
                }
            }
            // `fixed bottom-16 left-4 w-13 h-13`: ۱۵ از چپ و ۵۹٫۹ از پایین (بالای نوار ۴۶).
            Box(
                Modifier.align(AbsoluteAlignment.BottomLeft).absolutePadding(left = 15.dp, bottom = 59.9.dp).size(48.8.dp)
                    .fiscalBox(p.FabBg, null, CircleShape).fiscalTap { onUnwired(FiscalYearsUnwiredAction.NEW_PERIOD); dialogs.onNewPeriod() }
                    .semantics { contentDescription = "تعریف دوره مالی جدید" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.Plus, 26.dp, p.FabIcon, strokeWidth = 2.5f)
            }
            BottomBar(p) { onUnwired(FiscalYearsUnwiredAction.AUTO_BAR); dialogs.onAutoClose() }
            val detail = state.detail
            // پنجرهٔ تمام‌صفحهٔ «بستن دستی» جزئیات زیرش را کاملاً می‌پوشاند ⇒ جزئیات از درخت معنایی بیرون (متن‌های تکراری مبلغ؛ run 52470769880).
            if (detail != null) Box(if (state.manual != null) Modifier.clearAndSetSemantics {} else Modifier) {
                FiscalPeriodSheet(
                    detail = detail,
                    p = p,
                    onClose = onCloseDetail,
                    onOpenTrial = onOpenTrial,
                    onOpenClosing = onOpenClosing,
                    onOpenArchive = onOpenArchive,
                    onUnwired = { action ->
                        onUnwired(action)
                        when (action) {
                            FiscalYearsUnwiredAction.AUTO_CLOSE -> dialogs.onAutoClose()
                            FiscalYearsUnwiredAction.MANUAL_CLOSE -> dialogs.onManual()
                            FiscalYearsUnwiredAction.REOPEN -> dialogs.onReopen()
                            else -> Unit
                        }
                    },
                )
                when (state.overlay) {
                    FiscalOverlay.TRIAL -> FiscalTrialSheet(state, p, onTrialTab, onTrialQuery, onCloseOverlay)
                    FiscalOverlay.CLOSING -> state.closing?.let { FiscalClosingSheet(it, p, onCloseOverlay) }
                    FiscalOverlay.ARCHIVE -> FiscalArchiveSheet(state, p, onArchiveQuery, onCloseOverlay)
                    FiscalOverlay.NONE -> Unit
                }
            }
            val dp = FiscalDialogPalette.forTheme(state.themeRaw)
            state.newPeriod?.let { FiscalNewPeriodDialog(it, dp, dialogs) }
            if (state.manual == null) state.picker?.let { picker ->
                ReportRangePickerSheet(
                    picker, ReportsExtrasPalette.forTheme(state.themeRaw), onStep = dialogs.onRangeStep,
                    onPreviousMonth = dialogs.onRangePrevious, onNextMonth = dialogs.onRangeNext, onDay = dialogs.onRangeDay,
                    onToday = dialogs.onRangeToday, onMonthStart = dialogs.onRangeMonthStart, onYearStart = dialogs.onRangeYearStart,
                    onConfirm = dialogs.onRangeConfirm, onCancel = dialogs.onRangeCancel,
                )
            }
            state.manual?.let { FiscalManualCloseDialog(it, FiscalManualPalette.forTheme(state.themeRaw), p, dialogs) }
            // انتخابگر بازهٔ گام ۴ «بستن دستی» روی پنجرهٔ چهارمرحله‌ای (`fiscalPicker` پیش از `P` رسم می‌شود ولی `ul` لایهٔ z بالاتر دارد).
            if (state.manual != null) state.picker?.let { picker ->
                ReportRangePickerSheet(
                    picker, ReportsExtrasPalette.forTheme(state.themeRaw), onStep = dialogs.onRangeStep,
                    onPreviousMonth = dialogs.onRangePrevious, onNextMonth = dialogs.onRangeNext, onDay = dialogs.onRangeDay,
                    onToday = dialogs.onRangeToday, onMonthStart = dialogs.onRangeMonthStart, onYearStart = dialogs.onRangeYearStart,
                    onConfirm = dialogs.onRangeConfirm, onCancel = dialogs.onRangeCancel,
                )
            }
            state.autoClose?.let {
                FiscalAutoCloseDialog(it, dp, dialogs) { onUnwired(FiscalYearsUnwiredAction.AUTO_CLOSE_CONFIRM); dialogs.onAutoConfirm() }
            }
            state.reopen?.let { FiscalReopenDialog(it, dp, dialogs) { onUnwired(FiscalYearsUnwiredAction.REOPEN_CONFIRM); dialogs.onReopenConfirm() } }
        }
    }
}

/** سربرگ `px-4 py-3.5 border-b`: دکمهٔ ۳۵٫۳ (`p-1.5 -mr-1 rounded-xl`، `ChevronRight` ۲۴)، فاصلهٔ ۱۱٫۲۵، عنوان ۱۵/۹۰۰؛ شمار ۱۱/۷۰۰ در چپ. */
@Composable
private fun Header(countText: String, p: FiscalYearsPalette, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(p.Page)) {
        Row(
            Modifier.fillMaxWidth().height(61.5.dp).absolutePadding(left = 15.dp, right = 11.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(35.3.dp).fiscalBox(p.BackBg, null, RoundedCornerShape(11.25.dp)).fiscalTap(onBack)
                    .semantics { contentDescription = "بازگشت از دوره‌های مالی" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.ChevronRight, 24.dp, p.BackIcon)
            }
            Spacer(Modifier.width(11.25.dp))
            FT("دوره‌های مالی", 15f, p.Title, FontWeight.Black, 22.5f)
            Spacer(Modifier.weight(1f))
            FT(countText, 11f, p.Count, FontWeight.Bold, 16.5f, mono = true)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
    }
}

/** جعبهٔ `p-3 rounded-2xl` راهنما که 212 متنش را پنهان می‌کند: فقط آیکون `Info` ۱۶ با `mt-0.5` (ارتفاع ۴۲٫۴). */
@Composable
private fun InfoPill(p: FiscalYearsPalette, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(42.375.dp).fiscalBox(p.InfoBg, p.InfoBorder, RoundedCornerShape(15.dp)).padding(start = 12.25.dp, top = 14.125.dp)) {
        LucideIcon(Lucide.Info, 16.dp, p.Emerald)
    }
}

/**
 * کارت دوره (`p-4 rounded-2xl border` با `pl-2` درون): نوار ۵٫۶ چپ (زمردی باز، بنفش بسته)، سطر عنوان/وضعیت (۴۳٫۱)، خط `my-3`،
 * سطر تاریخ‌ها (۳۷٫۵؛ مقدار ۱۹ زیر برچسب) و پایین کارت (`mt-3 pt-2.5 border-t`، ۱۶٫۵).
 */
@Composable
private fun PeriodCard(ui: FiscalCardUi, p: FiscalYearsPalette, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val card = ui.card
    val shape = RoundedCornerShape(15.dp)
    Box(modifier.fillMaxWidth().softCard(p.isLight, shape, p.CardBg).fiscalTap(onClick)) {
        Box(Modifier.matchParentSize().padding(1.dp)) {
            Box(
                Modifier.align(AbsoluteAlignment.TopLeft).width(5.625.dp).fillMaxHeight()
                    .background(if (card.open) p.StripeOpen else FiscalYearsPalette.StripeClosed),
            )
        }
        // ارتفاع CSS هر بخش (حاشیه ۱ + `p-4` ۱۵ = ۱۶ بالا و پایین؛ جمع ۱۷۴٫۲۵ = [CARD_HEIGHT]).
        WebFracColumn(Modifier.fillMaxWidth().absolutePadding(left = 23.5.dp, right = 16.dp)) {
            CssGap(16f)
            Row(Modifier.fillMaxWidth().cssHeight(43.125f), verticalAlignment = Alignment.Top) {
                WebFracColumn {
                    FT("عنوان", 11.25f, p.Label, FontWeight.Medium, 15f, modifier = Modifier.cssHeight(15f))
                    CssGap(1.875f)
                    Row(Modifier.cssHeight(26.25f)) {
                        FT(card.titleText, 16.875f, p.CardTitle, FontWeight.Black, 26.25f, mono = true, modifier = Modifier.alignByBaseline())
                        if (card.showsYearBadge) {
                            Spacer(Modifier.width(5.625.dp))
                            FT("سال مالی", 11f, p.Label, FontWeight.Normal, 16.5f, modifier = Modifier.alignByBaseline())
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                WebFracColumn(horizontalAlignment = Alignment.End) {
                    FT("وضعیت", 11.25f, p.Label, FontWeight.Medium, 15f, modifier = Modifier.cssHeight(15f))
                    CssGap(1.875f)
                    Row(Modifier.height(15.dp).cssHeight(15f), verticalAlignment = Alignment.CenterVertically) {
                        if (card.open) {
                            Box(Modifier.size(7.5.dp).fiscalBox(p.OpenDot, null, CircleShape))
                        } else {
                            Box(Modifier.size(5.625.dp).fiscalBox(FiscalYearsPalette.ClosedDot, null, CircleShape))
                        }
                        Spacer(Modifier.width(5.625.dp))
                        FT(card.statusText, 11.25f, if (card.open) p.OpenStatus else p.ClosedStatus, FontWeight.Bold, 15f)
                    }
                }
            }
            CssGap(11.25f)
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.CardDivider).cssHeight(1f))
            CssGap(11.25f)
            Row(Modifier.fillMaxWidth().height(37.5.dp).cssHeight(37.5f), verticalAlignment = Alignment.Top) {
                DateColumn("تاریخ شروع", card.startText, Alignment.Start, p)
                Spacer(Modifier.weight(1f))
                DateColumn("تاریخ پایان", card.endText, Alignment.End, p)
            }
            CssGap(11.25f)
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line).cssHeight(1f))
            CssGap(9.375f)
            Row(Modifier.fillMaxWidth().height(16.5.dp).cssHeight(16.5f), verticalAlignment = Alignment.CenterVertically) {
                Footer(ui, p)
                Spacer(Modifier.weight(1f))
                FT("انتخاب و عملیات", 10f, p.Label, FontWeight.Normal, 15f)
                Spacer(Modifier.width(1.875.dp))
                LucideIcon(Lucide.ChevronLeft, 13.dp, p.Label)
            }
            CssGap(16f)
        }
    }
}

/** ارتفاع CSS کارت دوره: ۱۶ + ۴۳٫۱۲۵ + ۱۱٫۲۵ + ۱ + ۱۱٫۲۵ + ۳۷٫۵ + ۱۱٫۲۵ + ۱ + ۹٫۳۷۵ + ۱۶٫۵ + ۱۶ (مرجع: گام ۱۸۵٫۵ با `space-y-3`). */
private const val CARD_HEIGHT = 174.25f

@Composable
private fun DateColumn(label: String, value: String, align: Alignment.Horizontal, p: FiscalYearsPalette) {
    Column(horizontalAlignment = align) {
        FT(label, 11.25f, p.Label, FontWeight.Medium, 15f)
        Spacer(Modifier.height(4.dp))
        FT(value, 11.25f, p.DateValue, FontWeight.Bold, 15f, mono = true)
    }
}

/** پایین کارت: باز ⇒ `TrendingUp`/`TrendingDown` + «سود جاری:»/«زیان جاری:» (۵۰۰) و مبلغ مطلق؛ بسته ⇒ `Lock` + «سود قطعی:» و مبلغ علامت‌دار. */
@Composable
private fun Footer(ui: FiscalCardUi, p: FiscalYearsPalette) {
    val card = ui.card
    val open = card.footerTone != FiscalCardTone.CLOSED
    val profit = card.footerTone == FiscalCardTone.PROFIT
    val color = when (card.footerTone) {
        FiscalCardTone.PROFIT -> p.ProfitText
        FiscalCardTone.LOSS -> p.LossText
        FiscalCardTone.CLOSED -> p.Label
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        when {
            !open -> LucideIcon(Lucide.Lock, 12.dp, p.Lock)
            profit -> LucideIcon(Lucide.TrendingUp, 12.dp, p.ProfitIcon)
            else -> LucideIcon(Lucide.TrendingDown, 12.dp, p.LossText)
        }
        Spacer(Modifier.width(3.75.dp))
        val text = buildAnnotatedString {
            append(card.footerLabel)
            append(" ")
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontFeatureSettings = PROPORTIONAL_DIGITS, color = if (open) color else p.ClosedAmount)) {
                append(ui.footerAmountText)
            }
        }
        Text(text, Modifier.webLineBox(11f, 16.5f), maxLines = 1, softWrap = false, style = fiscalStyle(11f, color, if (open) FontWeight.Medium else FontWeight.Normal, 16.5f))
    }
}

/** نوار ثابت پایین (`bg-[#251b3e] border-t`، دکمهٔ `py-3.5` با `Sparkles` ۱۸ و متن ۱۳٫۱۲۵/۹۰۰ سفید). */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.BottomBar(p: FiscalYearsPalette, onClick: () -> Unit) {
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(FiscalYearsPalette.BarBorder))
        Row(
            Modifier.fillMaxWidth().height(45.dp).background(FiscalYearsPalette.BarBg).fiscalTap(onClick),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Sparkles, 18.dp, p.BarSparkles)
            Spacer(Modifier.width(7.5.dp))
            FT("باز کردن/بستن اتوماتیک سال های مالی", 13.125f, FiscalYearsPalette.White, FontWeight.Black, 18.75f)
        }
    }
}
