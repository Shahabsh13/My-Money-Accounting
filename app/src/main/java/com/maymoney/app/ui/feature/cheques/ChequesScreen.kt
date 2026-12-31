package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.ui.feature.home.softCard
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.maymoney.app.domain.model.ChequeCard
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeStatusKey
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ فقط-خواندنی «مدیریت چک‌ها» (۵i)، پورت `B9` در `067-inline.js` با لایه‌های 115/138/140/143/069 و CSS 235:
 * سربرگ با دکمهٔ برگشت (زیرنویس با 140/235 پنهان است)، جعبهٔ زبانه‌ها/فیلتر وضعیت/جست‌وجو، کارت‌های چک (رنگ وضعیت، آیکون،
 * عنوان، شناسهٔ صیاد، چهار جعبهٔ سررسید/مبلغ/شماره/حساب، یادداشت‌ها، بنر قفل و پایین کارت) و جعبهٔ «چکی با این مشخصات
 * یافت نشد». مثل WebView نوار پایین ندارد. هر دکمهٔ تغییر وضعیت [onUnwired] را با شناسهٔ دکمه ([ChequeUnwiredAction]) و موقعیت
 * سند صدا می‌زند؛ میزبان آن را به [ChequesViewModel.onCardAction] می‌دهد و پنجره‌ها با [dialogs] کشیده می‌شوند (فاز C، C-4).
 */
@Composable
fun ChequesScreen(
    state: ChequesUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onType: (ChequeTypeFilter) -> Unit = {},
    onStatus: (ChequeStatusFilter) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onUnwired: (action: String, position: Int) -> Unit = { _, _ -> },
    /** فاز C (C-4): پنجره‌های کنش چک ([ChequeOverlays])؛ null ⇒ بی لایه (آزمون‌های تصویری ۵i). */
    dialogs: ChequeDialogActions? = null,
) {
    val density = LocalDensity.current
    val p = ChequesPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // هم‌ترازی A-1 (تصمیم مالک ۲۰۲۶-۱۲-۱۳، تقسیم تأییدشدهٔ ۲۰۲۶-۱۲-۱۹): advanceهای خطی Blink و جعبهٔ سطر CSS.
        LocalWebTextMetrics provides true,
    ) {
        Box(modifier = modifier.fillMaxSize().background(p.Page)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                Header(p, onBack)
                Spacer(Modifier.height(15.dp))
                FilterBox(state, p, onType, onStatus, onQuery)
                Spacer(Modifier.height(15.dp))
                if (state.loaded && state.cards.isEmpty()) {
                    EmptyBox(p)
                } else {
                    // A-1: فاصلهٔ کارت‌ها (۱۱٫۲۵ = ۳۳٫۷۵px) کسری و فقط هنگام گذاشتن گرد می‌شود (پیش‌تر ۳۴px و رانش ~۰٫۰۸dp هر کارت).
                    CardStack(11.25.dp) { state.cards.forEach { card -> ChequeCardView(card, p, onUnwired) } }
                }
            }
            if (dialogs != null) ChequeOverlays(state, dialogs)
        }
    }
}

/** ستون با فاصلهٔ کسری [gap] میان فرزندان؛ جای هر فرزند فقط هنگام گذاشتن گرد می‌شود (مثل `EiStack` گزارش‌ها). */
@Composable
private fun CardStack(gap: Dp, content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxWidth()) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)) }
        val g = gap.toPx()
        var y = 0f
        val tops = placeables.map { pl -> val t = y.roundToInt(); y += pl.height + g; t }
        val height = if (placeables.isEmpty()) 0 else (y - g).roundToInt()
        layout(constraints.maxWidth, height) { placeables.forEachIndexed { i, pl -> pl.placeRelative(0, tops[i]) } }
    }
}

/* حاشیهٔ Compose داخل جعبه رسم می‌شود ولی در WebView بیرون padding است؛ پس padding جعبه‌های حاشیه‌دار ۱dp بیشتر از CSS است. */
@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** متن چندخطی با قلم و ارتفاع خط WebView. */
@Composable
private fun WrapText(
    text: String,
    sizePx: Float,
    color: Color,
    weight: FontWeight,
    lineHeight: Float,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, sizePx, color)
    val metrics = LocalWebTextMetrics.current
    Text(
        text = amountText,
        modifier = modifier.webLineBox(sizePx, lineHeight, metrics),
        style = TextStyle(
            fontFamily = Vazirmatn,
            fontWeight = weight,
            fontSize = sizePx.sp,
            lineHeight = lineHeight.sp,
            color = amountColor,
            textAlign = align,
            textDirection = TextDirection.Rtl,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            textMotion = if (metrics) WebMetrics.Motion else null,
        ),
    )
}

@Composable
private fun Header(p: ChequesPalette, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.25.dp)).background(p.BackBg).tap(onBack),
            contentAlignment = Alignment.Center,
        ) {
            LucideIcon(Lucide.ArrowRight, 21.dp, p.BackIcon)
        }
        Spacer(Modifier.width(11.25.dp))
        WebText("مدیریت چک‌ها", 18.75f, p.Title, FontWeight.Black, lineHeight = 26.25f)
    }
}

@Composable
private fun FilterBox(
    state: ChequesUiState,
    p: ChequesPalette,
    onType: (ChequeTypeFilter) -> Unit,
    onStatus: (ChequeStatusFilter) -> Unit,
    onQuery: (String) -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.StickyBg)
            .border(1.dp, p.StickyBorder, shape)
            .padding(start = 13.dp, end = 13.dp, top = 4.75.dp, bottom = 12.25.dp),
    ) {
        TypeTabs(state.type, p, onType)
        Spacer(Modifier.height(9.375.dp))
        StatusChips(state, p, onStatus)
        Spacer(Modifier.height(9.375.dp))
        SearchField(state.query, p, onQuery)
    }
}

@Composable
private fun TypeTabs(selected: ChequeTypeFilter, p: ChequesPalette, onType: (ChequeTypeFilter) -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        modifier = Modifier.fillMaxWidth().clip(shape).background(p.TabsBg).border(1.dp, p.TabsBorder, shape).padding(4.75.dp),
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        listOf(
            Triple(ChequeTypeFilter.ALL, "همه چک‌ها", Triple(p.TabAllBg, p.TabAllText, null as Color?)),
            Triple(ChequeTypeFilter.INCOME, "دریافتی", Triple(p.TabIncomeBg, p.TabIncomeText, p.TabIncomeBorder)),
            Triple(ChequeTypeFilter.EXPENSE, "پرداختی", Triple(p.TabExpenseBg, p.TabExpenseText, p.TabExpenseBorder)),
        ).forEach { (type, label, colors) ->
            val on = type == selected
            val tabShape = RoundedCornerShape(11.25.dp)
            var m = Modifier.weight(1f).height(30.dp).clip(tabShape)
            if (on) {
                m = m.background(colors.first)
                colors.third?.let { m = m.border(1.dp, it, tabShape) }
            }
            Box(m.tap { onType(type) }, contentAlignment = Alignment.Center) {
                WebText(label, 11.25f, if (on) colors.second else p.TabText, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun StatusChips(state: ChequesUiState, p: ChequesPalette, onStatus: (ChequeStatusFilter) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 1.875.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        listOf(
            Triple(ChequeStatusFilter.ALL, "همه وضعیت‌ها", Triple(p.ChipAmberBg, p.ChipAmberText, p.ChipAmberBorder)),
            Triple(ChequeStatusFilter.PENDING, "در جریان وصول (${state.pendingCountText})", Triple(p.ChipAmberBg, p.ChipPendingText, p.ChipAmberBorder)),
            Triple(ChequeStatusFilter.CLEARED, "وصول / پاس‌شده", Triple(p.ChipEmeraldBg, p.ChipEmeraldText, p.ChipEmeraldBorder)),
            Triple(ChequeStatusFilter.BOUNCED, "برگشتی", Triple(p.ChipRoseBg, p.ChipRoseText, p.ChipRoseBorder)),
        ).forEach { (status, label, colors) ->
            val on = status == state.status
            val shape = RoundedCornerShape(11.25.dp)
            Box(
                modifier = Modifier
                    .height(26.dp)
                    .clip(shape)
                    .background(if (on) colors.first else p.ChipBg)
                    .border(1.dp, if (on) colors.third else p.ChipBorder, shape)
                    .tap { onStatus(status) }
                    .padding(horizontal = 12.25.dp),
                contentAlignment = Alignment.Center,
            ) {
                WebText(label, 11f, if (on) colors.second else p.ChipText, FontWeight.Bold, lineHeight = 16.5f)
            }
        }
    }
}

@Composable
private fun SearchField(query: String, p: ChequesPalette, onQuery: (String) -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    val style = TextStyle(
        fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 16.sp, color = p.InputText, textDirection = TextDirection.Rtl,
        textMotion = if (LocalWebTextMetrics.current) WebMetrics.Motion else null,
    )
    Box(
        modifier = Modifier.fillMaxWidth().height(33.dp).clip(shape).background(p.InputBg).border(1.dp, p.InputBorder, shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(p.InputText),
            modifier = Modifier.fillMaxWidth().padding(start = 37.5.dp, end = 11.25.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text("جستجو", style = style.copy(color = p.Placeholder))
                    inner()
                }
            },
        )
        LucideIcon(Lucide.Search, 17.dp, p.SearchIcon, modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.1.dp))
    }
}

@Composable
private fun EmptyBox(p: ChequesPalette) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.5.dp))
            .background(p.EmptyBg)
            .drawBehind {
                val w = 1.dp.toPx()
                drawRoundRect(
                    color = p.EmptyBorder,
                    topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                    cornerRadius = CornerRadius(22.5.dp.toPx()),
                    style = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx()))),
                )
            }
            .padding(46.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LucideIcon(Lucide.CircleAlert, 32.dp, p.EmptyIcon)
        Spacer(Modifier.height(7.5.dp))
        WrapText("چکی با این مشخصات یافت نشد", 11.25f, p.EmptyTitle, FontWeight.Bold, 15f, align = TextAlign.Center)
        Spacer(Modifier.height(7.5.dp))
        WrapText(
            "در فرم ثبت دریافت یا پرداخت، با فعال کردن گزینه چک صیادی می‌توانید چک‌های جدید ثبت کنید.",
            11f, p.EmptyText, p.EmptyTextWeight, 16.5f, align = TextAlign.Center,
        )
    }
}

@Composable
private fun ChequeCardView(ui: ChequeCardUi, p: ChequesPalette, onUnwired: (String, Int) -> Unit) {
    val card = ui.card
    val shape = RoundedCornerShape(15.dp)
    val bg = card.cardKey?.let { p.CardBg[it] } ?: p.CardDefaultBg
    val border = card.cardKey?.let { p.CardBorder[it] } ?: p.CardDefaultBorder
    Column(
        // UI-M5: کارت نرم با سایه؛ ته‌رنگ وضعیت می‌ماند و حاشیهٔ وضعیت نیم‌رنگ.
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, shape, bg, lightSurface = bg).border(1.dp, border.copy(alpha = border.alpha * 0.5f), shape).padding(16.dp),
    ) {
        card.bannerText?.let { message ->
            Banner(message, card.displayKey, p) { onUnwired(ChequeUnwiredAction.CANCEL_RESOLUTION, card.position) }
            Spacer(Modifier.height(7.5.dp))
        }
        TopRow(card, p)
        Spacer(Modifier.height(11.25.dp))
        InfoGrid(ui, p)
        card.resolutionText?.let { text ->
            Spacer(Modifier.height(11.25.dp))
            ResolutionNote(text, card.resolutionButton, p) { onUnwired(ChequeUnwiredAction.SETTLE_REMAINDER, card.position) }
        }
        card.correctionText?.let { text ->
            Spacer(Modifier.height(11.25.dp))
            Note(text, p.CorrectionBg, p.CorrectionBorder, p.CorrectionText)
        }
        // `mb-3` + `border-t` + `pt-2` (۱۱٫۲۵ + ۱ + ۷٫۵ = ۱۹٫۷۵) یک جعبه با یک گردکردن px (A-1؛ پیش‌تر ۲۰dp).
        Box(
            Modifier.fillMaxWidth().height(19.75.dp).drawBehind {
                val top = 11.25.dp.toPx()
                drawRect(p.Divider, androidx.compose.ui.geometry.Offset(0f, top), androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx()))
            },
        )
        Footer(card, p, onUnwired)
    }
}

@Composable
private fun TopRow(card: ChequeCard, p: ChequesPalette) {
    val iconShape = RoundedCornerShape(15.dp)
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(41.25.dp)
                .clip(iconShape)
                .background(if (card.income) p.IncomeIconBg else p.ExpenseIconBg)
                .border(1.dp, if (card.income) p.IncomeIconBorder else p.ExpenseIconBorder, iconShape),
            contentAlignment = Alignment.Center,
        ) {
            LucideIcon(Lucide.FileCheck2, 20.dp, if (card.income) p.IncomeIcon else p.ExpenseIcon)
        }
        Spacer(Modifier.width(9.75.dp))
        val chip = card.metaChip
        // ردیف متادیتای 115 کنار ستون عنوان جا می‌گیرد و آن را کوچک می‌کند (نسبت عرض‌ها از WebView: ۴۶٫۳ به ۲۱۸٫۹).
        // A-1 (مرجع موبایل): ردیف `flex items-start` است ولی ستون عنوان در WebView وسط ردیف ۴۱٫۲۵ می‌نشیند، جز کارت با بنر قفل
        // («چک با حساب جایگزین») که بالای ردیف می‌ماند (اثر بازتولیدشدهٔ WebView). شناسهٔ صیاد را اسکریپت جا دادن (`data-hesabno-auto-fit`)
        // `inline-block` می‌کند (`font-mono` = وزیرمتن + tnum)؛ پس روی یک سطر ۲۲٫۵ (۱۵px/۱.۵ والد) با خط پایه می‌نشیند: بالای آن +۴ (۱۰px/۱۵) یا +۳٫۵ (۷px/۱۰٫۵)
        // از پایان عنوان و ستون ۳۷٫۵ می‌شود (پیش‌تر ۳۱٫۹ و متن‌ها ~۲٫۸dp پایین‌تر بودند).
        val titleColumn = if (chip != null) Modifier.weight(46.3f) else Modifier.weight(1f)
        Column(modifier = if (card.bannerText != null) titleColumn.align(Alignment.Top) else titleColumn) {
            WebText(card.title, 11.25f, p.CardTitle, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            card.sayadiText?.let {
                Box(Modifier.height(22.5.dp)) {
                    if (chip != null) WebText(it, 7f, p.Sayadi, lineHeight = 10.5f, overflow = TextOverflow.Clip, mono = true, modifier = Modifier.padding(top = 3.5.dp))
                    else WebText(it, 10f, p.Sayadi, lineHeight = 15f, overflow = TextOverflow.Clip, mono = true, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (chip != null) {
            Spacer(Modifier.width(9.75.dp))
            // ردیف متادیتا `mt-1.5 pt-1 border-t`: حاشیهٔ بالای ۵٫۶۲۵ هم در وسط‌چینی ردیف حساب می‌شود (A-1).
            Column(Modifier.weight(218.9f).padding(top = 5.625.dp)) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
                Spacer(Modifier.height(3.75.dp))
                val chipShape = RoundedCornerShape(3.75.dp)
                Box(
                    modifier = Modifier
                        .clip(chipShape)
                        .background(p.MetaChipBg)
                        .border(1.dp, p.MetaChipBorder, chipShape)
                        .padding(horizontal = 6.625.dp, vertical = 2.875.dp),
                ) {
                    WebText(chip, 9f, p.MetaChipText, FontWeight.Bold, lineHeight = 13.5f)
                }
                Spacer(Modifier.height(1.875.dp))
            }
        }
    }
}

@Composable
private fun InfoGrid(ui: ChequeCardUi, p: ChequesPalette) {
    val card = ui.card
    // A-1: ارتفاع کل جدول (۵۵٫۵ + ۶٫۷۵ + ۵۵٫۵ = ۱۱۷٫۷۵) یک‌بار به px گرد می‌شود؛ گردکردن جداگانهٔ اجزا (۳x) هر کارت را ~۰٫۳dp بلندتر می‌کرد.
    Column(Modifier.fillMaxWidth().height(117.75.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.75.dp)) {
            InfoBox(Lucide.CalendarDays, "تاریخ سررسید", card.dueText, null, p, Modifier.weight(1f))
            PseudoBox("مبلغ چک", ui.amountText, p, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.75.dp)) {
            PseudoBox("شماره چک", card.numberText, p, Modifier.weight(1f))
            InfoBox(Lucide.Landmark, card.accountLabel, card.accountValue, ui.bankLogo, p, Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoBox(icon: Lucide, label: String, value: String, logo: ByteArray?, p: ChequesPalette, modifier: Modifier) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = modifier.height(55.5.dp).clip(shape).background(p.InfoBg).border(1.dp, p.InfoBorder, shape).padding(10.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 15.dp, p.InfoIcon)
        Spacer(Modifier.width(7.5.dp))
        Column(Modifier.weight(1f, fill = false)) {
            WebText(label, 10f, p.InfoLabel, p.InfoLabelWeight, lineHeight = 13.33f)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (logo != null) BankMark(logo, value, p)
                WebText(value, 11.25f, p.InfoValue, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** نشان لوگوی بانک 069 (۱۸dp، حاشیهٔ ۱dp، تصویر ۱۶dp با padding ۲). */
@Composable
private fun BankMark(logo: ByteArray, label: String, p: ChequesPalette) {
    val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() }
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = Modifier.size(18.dp).clip(shape).background(p.BankMarkBg).border(1.dp, p.BankMarkBorder, shape).padding(3.dp),
    ) {
        if (bitmap != null) Image(bitmap, label, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

/** جعبه‌های `::before`/`::after` جدول اطلاعات (CSS 235): برچسب و مقدار در دو خط، ۱۲/۹۰۰. */
@Composable
private fun PseudoBox(label: String, value: String, p: ChequesPalette, modifier: Modifier) {
    val shape = RoundedCornerShape(11.25.dp)
    Box(
        modifier = modifier.height(55.5.dp).clip(shape).background(p.PseudoBg).border(1.dp, p.PseudoBorder, shape).padding(10.375.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            WebText(label, 12f, p.PseudoText, FontWeight.Black, lineHeight = 17.4f, overflow = TextOverflow.Clip)
            WebText(value, 12f, p.PseudoText, FontWeight.Black, lineHeight = 17.4f, overflow = TextOverflow.Clip)
        }
    }
}

@Composable
private fun Note(text: String, bg: Color, border: Color, color: Color) {
    val shape = RoundedCornerShape(7.5.dp)
    Box(
        modifier = Modifier.fillMaxWidth().clip(shape).background(bg).border(1.dp, border, shape)
            .padding(horizontal = 10.375.dp, vertical = 6.625.dp),
    ) {
        WrapText(text, 10f, color, FontWeight.Bold, 15f)
    }
}

@Composable
private fun ResolutionNote(text: String, button: Boolean, p: ChequesPalette, onButton: () -> Unit) {
    val shape = RoundedCornerShape(7.5.dp)
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(p.ResolutionBg).border(1.dp, p.ResolutionBorder, shape)
            .padding(horizontal = 10.375.dp, vertical = 6.625.dp),
    ) {
        WrapText(text, 10f, p.ResolutionText, FontWeight.Bold, 15f)
        if (button) {
            Spacer(Modifier.height(3.75.dp))
            val buttonShape = RoundedCornerShape(5.625.dp)
            Box(
                modifier = Modifier.clip(buttonShape).border(1.dp, p.ResolutionButton, buttonShape).tap(onButton)
                    .padding(horizontal = 8.5.dp, vertical = 4.75.dp),
            ) {
                WebText("تسویه یا لغو مانده", 10f, p.ResolutionButton, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun Banner(message: String, key: ChequeStatusKey, p: ChequesPalette, onButton: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Column(
        modifier = Modifier.fillMaxWidth().clip(shape).background(p.BannerBg).border(1.dp, p.BannerBorder, shape)
            .padding(horizontal = 12.25.dp, vertical = 8.5.dp),
    ) {
        // 140 این پیام را «پایین کارت» می‌گیرد و «وضعیت چک:» و مقدار را دو طرف آن می‌گذارد (اثر بازتولیدشدهٔ WebView).
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WrapText("وضعیت چک:", 11f, p.StatusLabel, FontWeight.ExtraBold, 16.5f, Modifier.width(30.dp))
            Spacer(Modifier.width(5.25.dp))
            WrapText(message, 11f, p.BannerText, FontWeight.ExtraBold, 16.5f, Modifier.weight(1f))
            Spacer(Modifier.width(5.25.dp))
            WrapText(key.label, 11f, p.StatusValue[key] ?: p.StatusLabel, FontWeight.Black, 16.5f, Modifier.width(34.dp))
        }
        Spacer(Modifier.height(3.75.dp))
        val buttonShape = RoundedCornerShape(7.5.dp)
        Box(
            modifier = Modifier.clip(buttonShape).background(p.BannerButtonBg).border(1.dp, p.BannerButtonBorder, buttonShape)
                .tap(onButton).padding(horizontal = 10.375.dp, vertical = 4.75.dp),
        ) {
            WebText("لغو ثبت پرداخت با حساب دیگر", 10f, p.BannerButtonText, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun Footer(card: ChequeCard, p: ChequesPalette, onUnwired: (String, Int) -> Unit) {
    val confirm = card.pendingConfirmLabel
    if (confirm != null) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val shape = RoundedCornerShape(11.25.dp)
            Row(
                modifier = Modifier.weight(1f).height(31.dp).clip(shape).background(p.ConfirmBg)
                    .tap { onUnwired(ChequeUnwiredAction.CONFIRM, card.position) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.CircleCheck, 16.dp, p.ConfirmText)
                Spacer(Modifier.width(5.625.dp))
                WebText(confirm, 11.25f, p.ConfirmText, FontWeight.Bold, lineHeight = 15f)
            }
            Spacer(Modifier.width(7.5.dp))
            Row(
                modifier = Modifier.height(32.dp).clip(shape).background(p.BounceBg).border(1.dp, p.BounceBorder, shape)
                    .tap { onUnwired(ChequeUnwiredAction.BOUNCE, card.position) }
                    .padding(horizontal = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Undo2, 15.dp, p.BounceText)
                Spacer(Modifier.width(3.75.dp))
                WebText("برگشت چک", 11.25f, p.BounceText, FontWeight.Bold, lineHeight = 15f)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebText("وضعیت چک:", 11f, p.StatusLabel, FontWeight.ExtraBold, lineHeight = 14.67f)
                Spacer(Modifier.width(5.25.dp))
                WebText(card.displayKey.label, 11f, p.StatusValue[card.displayKey] ?: p.StatusLabel, FontWeight.Black, lineHeight = 14.67f)
            }
            Row(
                modifier = Modifier.tap { onUnwired(ChequeUnwiredAction.CHANGE_STATUS, card.position) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WebText("تغییر وضعیت", 11f, p.ChangeStatus, FontWeight.Bold, lineHeight = 14.67f)
                Spacer(Modifier.width(3.75.dp))
                LucideIcon(Lucide.ChevronLeft, 13.dp, p.ChangeStatus)
            }
        }
    }
}
