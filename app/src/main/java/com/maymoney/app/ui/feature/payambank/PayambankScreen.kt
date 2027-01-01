package com.maymoney.app.ui.feature.payambank

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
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
import com.maymoney.app.domain.model.BankSmsCard
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.feature.permissions.SmsGuideText
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.motion.pressScale
import com.maymoney.app.ui.motion.rememberHaptics
import com.maymoney.app.ui.motion.rememberPressSource
import com.maymoney.app.ui.theme.Vazirmatn

/** برچسب آزمون فهرست پیمایشی زبانهٔ صندوق (B223: زبانه‌ها، ابزار و کارت‌ها؛ فقط سربرگ بیرون آن ثابت است). */
const val PAYAMBANK_LIST_TAG = "payambank-sms-list"

/** B223/B227: کارت سربرگ ثابت صفحه (تنها بخش غیرپیمایشی هر دو زبانه). */
const val PAYAMBANK_HEADER_TAG = "payambank-header"

/** B227: ستون پیمایشی زبانهٔ «الگوهای پیامک» (زبانه‌ها + محتوا). */
const val PAYAMBANK_PATTERNS_SCROLL_TAG = "payambank-patterns-scroll"

/**
 * صفحهٔ «پیامبانک هوشمند» (۵l، `zq`) در تم تیره و روشن. فیلتر و جست‌وجو فقط نمایش را عوض می‌کنند. فاز C (C-4b): زبانه‌ها،
 * نوع، وضعیت ثبت، حذف، «ثبت تراکنش»/«ثبت مجدد سند»، «خالی کردن صندوق»، «بارگذاری پیامک‌های تستی شتاب»، زبانهٔ «پردازش و تست
 * پیامک» و زبانهٔ «الگوهای پیامک» با [actions] وصل‌اند؛ «دریافت از گوشی» [onUnwired] را صدا می‌زند.
 *
 * **نمونهٔ طراحی ۸ (UI-M8، تأیید مالک ۲۰۲۶-۱۲-۳۱)، با B223/B227 (۲۰۲۷-۰۱-۰۱):** فقط کارت سربرگ ثابت است و زبانه‌ها، جست‌وجو،
 * فیلترها، ردیف ابزار و پیوند فرستنده همراه کارت‌ها پیمایش می‌شوند (B208 پیشین همه را ثابت نگه می‌داشت؛ زمینهٔ خود صفحه، بی نوار دوم زیر نوار وضعیت)؛ کارت پاک‌تر با لوگوی بانک (N27)،
 * مبلغ بزرگ رنگی، تراشهٔ نوع، حساب منطبق در سطر خودش با «…» در انتها (B207/N26)، متن خام جمع‌شده زیر «متن پیامک» و ردیف پایین
 * وضعیت/سطل/«ثبت تراکنش» با کمینهٔ پهنا. «شمارهٔ فرستندهٔ بانک» ([onSenderSetup]) از کارت دسترسی به این صفحه آمد (A6).
 */
@Composable
fun PayambankScreen(
    state: PayambankUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onFilter: (BankSmsFilter) -> Unit = {},
    onQuery: (String) -> Unit = {},
    onUnwired: (PayambankUnwiredAction) -> Unit = {},
    actions: PayambankActions = PayambankActions(),
    onSenderSetup: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = PayambankPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // هم‌ترازی A-1 (تصمیم مالک ۲۰۲۶-۱۲-۱۳، تقسیم تأییدشدهٔ ۲۰۲۶-۱۲-۱۹): advanceهای خطی Blink و جعبهٔ سطر CSS.
        LocalWebTextMetrics provides true,
    ) {
        // B208: insetهای نوار سیستم را ریشهٔ میزبان می‌دهد (B160/B182)؛ این صفحه دیگر `statusBars` را دوباره پد نمی‌کند.
        Box(modifier = modifier.fillMaxSize().background(p.Page)) {
            // B223/B227 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱؛ بخشی از B208 برگشت): در هر دو زبانه فقط کارت سربرگ (بازگشت، عنوان، «N پیامک
            // آماده ثبت») ثابت می‌ماند؛ زبانه‌ها، جست‌وجو، فیلترها، ردیف ابزار و پیوند «شمارهٔ فرستندهٔ بانک» همراه کارت‌ها پیمایش می‌شوند.
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 15.dp).testTag(PAYAMBANK_HEADER_TAG)) {
                    Header(state, p, onBack)
                }
                if (state.tab == PayambankTab.INBOX) {
                    InboxList(state, p, actions, Modifier.weight(1f)) {
                        Tabs(state, p, actions)
                        Spacer(Modifier.height(12.dp))
                        Tools(state, p, onFilter, onQuery, onUnwired, actions, onSenderSetup)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag(PAYAMBANK_PATTERNS_SCROLL_TAG)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
                    ) {
                        Tabs(state, p, actions)
                        Spacer(Modifier.height(15.dp))
                        if (state.tab == PayambankTab.PATTERNS) PatternsTab(state, actions)
                    }
                }
            }
            if (state.tab == PayambankTab.PATTERNS && state.patternForm.pickerOpen) BankPickerPage(state, actions)
            if (state.clearConfirm) ClearConfirm(state, actions)
            // N31: برگهٔ «افزودن پیامک دستی» (همان پردازشگر زبانهٔ پیشین «پردازش و تست پیامک»).
            if (state.tab == PayambankTab.INBOX && state.manualOpen) ManualSmsSheet(state, actions)
        }
    }
}

/**
 * فهرست پیمایشی زبانهٔ صندوق؛ B223: نخستین ردیف [top] (زبانه‌ها، جست‌وجو، فیلترها، ردیف ابزار و پیوند فرستنده) همراه کارت‌ها
 * پیمایش می‌شود. باز بودن «متن پیامک» هر کارت با کلید پیامک نگه داشته می‌شود.
 */
@Composable
private fun InboxList(
    state: PayambankUiState,
    p: PayambankPalette,
    actions: PayambankActions,
    modifier: Modifier,
    top: @Composable () -> Unit,
) {
    val view = state.view
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    LazyColumn(
        modifier = modifier.fillMaxWidth().testTag(PAYAMBANK_LIST_TAG),
        contentPadding = PaddingValues(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        item(key = "top", contentType = "top") { Column(Modifier.fillMaxWidth()) { top() } }
        if (view != null && view.cards.isEmpty()) {
            item(key = "empty") { EmptyBox(p, actions) }
        }
        if (view != null) {
            items(view.cards, key = { it.key + "#" + it.position }) { card ->
                SmsCard(
                    card, state.cardLogos[card.bankName], state.currencyLabel, p, actions,
                    rawOpen = expanded[card.key] == true,
                    onRawToggle = { expanded[card.key] = expanded[card.key] != true },
                )
            }
        }
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.box(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

private fun Modifier.topLine(color: Color): Modifier =
    this.drawBehind { drawLine(color, Offset(0f, 0.5f * density), Offset(size.width, 0.5f * density), 1.dp.toPx()) }

private val OvalShape = GenericShape { size, _ -> addOval(Rect(0f, 0f, size.width, size.height)) }

@Composable
private fun Header(state: PayambankUiState, p: PayambankPalette, onBack: () -> Unit) {
    Row(
        // A-1: حاشیهٔ Compose داخل جعبه رسم می‌شود و حاشیهٔ CSS بیرون padding؛ padding = CSS + ۱dp (سربرگ ۶۷ مثل WebView).
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.HeaderBg).padding(16.dp).height(35.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(35.dp).box(p.BackBg, null, 15.dp).tap(onBack), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.ArrowRight, 20.dp, p.BackIcon)
        }
        Spacer(Modifier.width(11.25.dp))
        LucideIcon(Lucide.MessageSquareText, 22.dp, p.TitleIcon)
        Spacer(Modifier.width(5.625.dp))
        WebText("پیامبانک هوشمند", 15f, p.Title, FontWeight.Black, lineHeight = 22.5f)
        Spacer(Modifier.weight(1f))
        if (state.pendingText.isNotEmpty()) {
            Row(
                modifier = Modifier.height(24.5.dp).box(p.BadgeBg, p.BadgeBorder, 15.dp).padding(horizontal = 9.375.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // نقطهٔ `animate-ping` در WebView مدام محو و بزرگ می‌شود؛ جای آن (۷٫۵dp) نگه داشته و رسم نمی‌شود.
                Spacer(Modifier.width(7.5.dp))
                Spacer(Modifier.width(5.625.dp))
                WebText(state.pendingText + " پیامک آماده ثبت", 11.25f, p.BadgeText, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun Tabs(state: PayambankUiState, p: PayambankPalette, actions: PayambankActions) {
    Row(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.HeaderBg).padding(6.625.dp), // A-1: CSS ۵٫۶۲۵ + حاشیه
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        val pending = state.pendingText.isNotEmpty()
        // در WebView آیکون‌ها در flex فشرده می‌شوند (عرض ۱۰٫۹/۱۳٫۶/۱۰٫۷/۱۵px)؛ همان اندازه‌ها.
        // عرض متن‌ها هم همان عرض WebView است (۵۴٫۴/۶۸٫۲، ۷۱٫۱، ۶۶٫۸px). هر سه برچسب در Chromium دوخطی می‌شوند؛
        // «الگوهای پیامک» (۶۷٫۱px) فقط ۰٫۳px از جا بیشتر است و با متریک Robolectric/دستگاه یک‌خطی می‌ماند، پس شکستن خط
        // صریح و همان نقطهٔ شکست WebView است (۵l-2). متن معنایی همان برچسب یک‌خطی می‌ماند.
        // N31: دو زبانه («پردازش و تست پیامک» برداشته شد)؛ برچسب‌ها یک‌سطری (نمونهٔ تأییدشده `n31-inbox-*`).
        Tab(Lucide.FileText, 15.dp, 200.dp, "صندوق پیامک‌ها", "صندوق پیامک‌ها", state.tab == PayambankTab.INBOX, p, if (pending) state.pendingText else null) {
            actions.onTab(PayambankTab.INBOX)
        }
        Tab(Lucide.CircleQuestionMark, 15.dp, 200.dp, "الگوهای پیامک", "الگوهای پیامک", state.tab == PayambankTab.PATTERNS, p, null) {
            actions.onTab(PayambankTab.PATTERNS)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Tab(
    icon: Lucide,
    iconSize: Dp,
    textWidth: Dp,
    label: String,
    lines: String,
    active: Boolean,
    p: PayambankPalette,
    badge: String?,
    onClick: () -> Unit,
) {
    val fg = if (active) Color.White else p.TabIdleText
    Row(
        modifier = Modifier.weight(1f).height(45.dp).box(if (active) p.TabActiveBg else p.TabIdleBg, null, 11.25.dp)
            .tap(onClick).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        LucideIcon(icon, iconSize, if (active) Color.White else p.TabIdleText)
        Spacer(Modifier.width(5.625.dp))
        Text(
            text = lines,
            modifier = Modifier.widthIn(max = textWidth).webLineBox(11.25f, 15f).clearAndSetSemantics { text = AnnotatedString(label) },
            maxLines = 2,
            style = TextStyle(
                fontFamily = Vazirmatn, fontWeight = FontWeight.Bold, fontSize = 11.25.sp, lineHeight = 15.sp, color = fg,
                textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                textMotion = WebMetrics.Motion,
            ),
        )
        if (badge != null) {
            Spacer(Modifier.width(5.625.dp))
            // زبانهٔ غیرفعال (C-4b): نشان `bg-sky-500 text-white`.
            Box(Modifier.width(10.9.dp).height(15.dp).clip(OvalShape).background(if (active) Color.White else Color(0xFF00A6F4)), contentAlignment = Alignment.Center) {
                WebText(badge, 10f, if (active) p.TabBadgeText else Color.White, FontWeight.Bold, lineHeight = 13.33f)
            }
        }
    }
}

/**
 * بالای فهرست زبانهٔ صندوق (B223: همراه کارت‌ها پیمایش می‌شود): جست‌وجو، فیلترها (همه / آماده ثبت / برداشت / واریز)، و یک ردیف «دریافت از گوشی» (پهن) + سطل (دکمهٔ آیکونی
 * فشرده؛ اول پنجرهٔ تأیید قرمز، B209)؛ زیر آن پیوند کوچک «شمارهٔ فرستندهٔ بانک» (A6).
 */
@Composable
private fun Tools(
    state: PayambankUiState,
    p: PayambankPalette,
    onFilter: (BankSmsFilter) -> Unit,
    onQuery: (String) -> Unit,
    onUnwired: (PayambankUnwiredAction) -> Unit,
    actions: PayambankActions,
    onSenderSetup: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.375.dp)) {
        SearchField(state.query, p, onQuery)
        Row(
            modifier = Modifier.fillMaxWidth().height(36.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.HeaderBg).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BankSmsFilter.values().forEach { f ->
                val active = state.filter == f
                Box(
                    modifier = Modifier.weight(1f).height(28.dp).box(if (active) p.FilterActiveBg else null, null, 11.25.dp)
                        .tap { onFilter(f) },
                    contentAlignment = Alignment.Center,
                ) { WebText(f.label, 11f, if (active) p.FilterActiveText else p.FilterIdleText, FontWeight.Bold, lineHeight = 16.5f) }
            }
        }
        Row(Modifier.fillMaxWidth().height(38.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
            val fetchSource = rememberPressSource()
            Row(
                modifier = Modifier.weight(1f).fillMaxHeight().pressScale(fetchSource).box(p.FetchBg, p.FetchBorder, 13.dp)
                    .clickable(interactionSource = fetchSource, indication = null) { onUnwired(PayambankUnwiredAction.FETCH_FROM_PHONE) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.RefreshCw, 14.dp, p.FetchIcon)
                Spacer(Modifier.width(6.dp))
                WebText("دریافت از گوشی", 12f, p.FetchText, FontWeight.Bold, lineHeight = 18f)
            }
            // N31: «افزودن پیامک دستی» ⇒ برگهٔ پایین (چسباندن، نتیجهٔ پردازش، «افزودن به صندوق»).
            val manualSource = rememberPressSource()
            Row(
                modifier = Modifier.weight(1f).fillMaxHeight().pressScale(manualSource).box(p.ReActionBg, p.Border, 13.dp)
                    .semantics { role = Role.Button }
                    .clickable(interactionSource = manualSource, indication = null) { actions.onManual(true) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.MessageSquarePlus, 14.dp, p.ReActionText)
                Spacer(Modifier.width(6.dp))
                WebText("افزودن پیامک دستی", 12f, p.ReActionText, FontWeight.Bold, lineHeight = 18f)
            }
            if ((state.view?.totalCount ?: 0) > 0) {
                val clearSource = rememberPressSource()
                Box(
                    modifier = Modifier.size(width = 44.dp, height = 38.dp).pressScale(clearSource, 0.92f)
                        .box(p.ClearBg, p.ClearBorder, 13.dp)
                        .semantics { contentDescription = "پاک‌سازی همهٔ پیامک‌ها"; role = Role.Button }
                        .clickable(interactionSource = clearSource, indication = null, onClick = actions.onClear),
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.Trash2, 16.dp, Color(0xFFF43F5E)) }
            }
        }
        Row(
            Modifier.height(26.dp).clip(RoundedCornerShape(9.dp)).tap(onSenderSetup).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.MessageSquareText, 13.dp, p.Account)
            Spacer(Modifier.width(5.dp))
            WebText(SmsGuideText.SENDER, 11f, p.Account, FontWeight.Medium, lineHeight = 16.5f)
            Spacer(Modifier.width(2.dp))
            LucideIcon(Lucide.ChevronLeft, 12.dp, p.Account)
        }
    }
}

@Composable
private fun SearchField(query: String, p: PayambankPalette, onQuery: (String) -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    val style = TextStyle(
        fontFamily = Vazirmatn, fontSize = 12.sp, lineHeight = 16.sp, color = p.InputText, textDirection = TextDirection.Rtl,
        textMotion = WebMetrics.Motion,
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
            modifier = Modifier.fillMaxWidth().padding(start = 33.75.dp, end = 11.25.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text("جستجو", style = style.copy(color = p.Placeholder))
                    inner()
                }
            },
        )
        LucideIcon(Lucide.Search, 16.dp, p.SearchIcon, modifier = Modifier.align(Alignment.CenterStart).padding(start = 11.25.dp))
    }
}

/**
 * کارت پیامک (UI-M8): سربرگ = لوگوی بانک (N27؛ بی لوگو ⇒ آیکون عمومی هم‌رنگ نوع) + نام بانک یک‌سطری با «…» + زمان نسبی، و تراشهٔ
 * فشردهٔ نوع (واریز/برداشت؛ لمس ⇒ نوع دیگر)؛ مبلغ بزرگ رنگی و ماندهٔ کوچک؛ حساب منطبق در سطر خودش (یک‌سطری، «…» در انتهای RTL —
 * B207/N26)؛ متن خام زیر «متن پیامک» با چِورون و باز شدن نرم؛ پایین: تراشهٔ وضعیت، سطل، «ثبت تراکنش» با کمینهٔ پهنا.
 */
@Composable
private fun SmsCard(
    card: BankSmsCard,
    logo: ByteArray?,
    currency: String,
    p: PayambankPalette,
    actions: PayambankActions,
    rawOpen: Boolean,
    onRawToggle: () -> Unit,
) {
    val tone = if (card.neutral) p.Neutral else if (card.isIncome) p.Income else p.Expense
    Column(
        Modifier.fillMaxWidth().alpha(if (card.registered) 0.82f else 1f)
            .softCard(p.isLight, RoundedCornerShape(20.dp), p.HeaderBg).padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BankBadge(logo, tone, p)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                WebText(card.bankName, 13.125f, p.Bank, FontWeight.Black, lineHeight = 18.75f, modifier = Modifier.fillMaxWidth(), overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(1.dp))
                WebText(card.receivedLabel, 10.5f, p.Received, lineHeight = 15f, mono = true, modifier = Modifier.fillMaxWidth(), overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            TypeChip(card, tone, p) { actions.onType(card.position, if (card.incomeSelected) "expense" else "income") }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = card.amountText,
                modifier = Modifier.alignByBaseline(),
                maxLines = 1,
                style = cardStyle(21f, 28f, tone.amount, FontWeight.Black).copy(fontFeatureSettings = PROPORTIONAL_DIGITS),
            )
            Spacer(Modifier.width(5.dp))
            Text(currency, Modifier.alignByBaseline(), maxLines = 1, style = cardStyle(11f, 16f, p.Muted, FontWeight.Medium))
        }
        val balance = card.balanceText
        if (balance != null) {
            Text(balance, maxLines = 1, overflow = TextOverflow.Ellipsis, style = cardStyle(10.5f, 16f, p.Muted, FontWeight.Normal).copy(fontFeatureSettings = PROPORTIONAL_DIGITS))
        }
        val account = card.accountName
        val chip = card.accountChip
        if (chip != null) {
            // N29: بانک چندحسابی بی آموخته ⇒ تراشهٔ «کدوم حساب؟ (…پسوند)»؛ لمس ⇒ برگهٔ انتخاب حساب.
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(10.dp)).background(p.PendingBg)
                    .border(1.dp, p.PendingBorder, RoundedCornerShape(10.dp))
                    .semantics { role = Role.Button }.clickable { actions.onPickAccount(card.position) }.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.CircleQuestionMark, 13.dp, p.PendingIcon)
                Spacer(Modifier.width(6.dp))
                WebText(chip, 11.25f, p.PendingText, FontWeight.Bold, lineHeight = 16.5f, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
                LucideIcon(Lucide.ChevronLeft, 13.dp, p.PendingIcon)
            }
        } else if (account != null) {
            Spacer(Modifier.height(9.dp))
            Row(
                Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(10.dp)).background(p.RawBg).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Landmark, 13.dp, p.Account)
                Spacer(Modifier.width(6.dp))
                // B207 (N26): سطر جدا و یک‌سطری؛ نام بلند در انتها (چپ در RTL) با «…» کوتاه می‌شود و هیچ دکمه‌ای را نمی‌فشارد.
                WebText(account, 11.25f, p.Account, FontWeight.Medium, lineHeight = 16.5f, modifier = Modifier.weight(1f), overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        RawToggle(card.rawText, rawOpen, p, onRawToggle)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().topLine(p.Border).padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip(card, p) { actions.onStatus(card.position) }
            Spacer(Modifier.weight(1f))
            val trashSource = rememberPressSource()
            val haptics = rememberHaptics()
            Box(
                Modifier.size(34.dp).pressScale(trashSource, 0.92f).box(p.TrashBg, null, 11.25.dp)
                    .semantics { contentDescription = "حذف پیامک"; role = Role.Button }
                    .clickable(interactionSource = trashSource, indication = null) { haptics.delete(); actions.onDelete(card.position) },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Trash2, 15.dp, p.TrashIcon) }
            Spacer(Modifier.width(8.dp))
            val fg = if (card.registered) p.ReActionText else Color.White
            val shape = RoundedCornerShape(11.25.dp)
            val registerSource = rememberPressSource()
            Row(
                modifier = Modifier.widthIn(min = 118.dp).height(34.dp).pressScale(registerSource)
                    .then(if (card.registered) Modifier.box(p.ReActionBg, null, 11.25.dp) else Modifier.appButtonSurface(tone.action, shape))
                    .clickable(interactionSource = registerSource, indication = null) { actions.onRegister(card.position) }
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Plus, 14.dp, if (card.registered) p.ReActionIcon else Color.White)
                Spacer(Modifier.width(5.dp))
                WebText(card.actionLabel, 11.5f, fg, FontWeight.Bold, lineHeight = 16f)
            }
        }
    }
}

/** N27: لوگوی رسمی بانک روی کاشی سفید/سطح (۳۸dp)؛ بی لوگو ⇒ آیکون عمومی بانک با رنگ نوع. */
@Composable
private fun BankBadge(logo: ByteArray?, tone: PayambankPalette.Tone, p: PayambankPalette) {
    val bitmap = remember(logo) { logo?.let { runCatching { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }.getOrNull() } }
    if (bitmap != null) {
        Box(
            Modifier.size(38.dp).box(Color.White, if (p.isLight) p.Border else null, 12.dp).padding(5.dp),
            contentAlignment = Alignment.Center,
        ) { Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
    } else {
        Box(Modifier.size(38.dp).box(tone.iconBg, tone.iconBorder, 12.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.Building2, 19.dp, tone.icon)
        }
    }
}

/** تراشهٔ فشردهٔ نوع: «واریز» سبز با پیکان ورودی، «برداشت» قرمز با پیکان خروجی، نوع ناشناخته خاکستری «نوع؟»؛ لمس ⇒ نوع دیگر. */
@Composable
private fun TypeChip(card: BankSmsCard, tone: PayambankPalette.Tone, p: PayambankPalette, onToggle: () -> Unit) {
    val label = when {
        card.incomeSelected -> "واریز"
        card.expenseSelected -> "برداشت"
        else -> "نوع؟"
    }
    val icon = when {
        card.incomeSelected -> Lucide.ArrowDownLeft
        card.expenseSelected -> Lucide.ArrowUpRight
        else -> Lucide.ArrowUpDown
    }
    val source = rememberPressSource()
    val haptics = rememberHaptics()
    Row(
        Modifier.height(28.dp).pressScale(source, 0.94f).box(tone.activeBg, tone.activeBorder, 10.dp)
            .semantics(mergeDescendants = true) { role = Role.Button; stateDescription = "نوع پیامک: $label" }
            .clickable(interactionSource = source, indication = null) { haptics.tick(); onToggle() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 13.dp, tone.activeText)
        Spacer(Modifier.width(4.dp))
        WebText(label, 11.25f, tone.activeText, FontWeight.Bold, lineHeight = 15f)
    }
}

/** تراشهٔ وضعیت «در انتظار ثبت» / «ثبت شده ✓» (لمس ⇒ وضعیت دیگر، مثل پیش). */
@Composable
private fun StatusChip(card: BankSmsCard, p: PayambankPalette, onClick: () -> Unit) {
    val done = p.done
    Row(
        modifier = Modifier.height(28.dp)
            .box(if (card.registered) done.bg else p.PendingBg, if (card.registered) done.border else p.PendingBorder, 10.dp)
            .tap(onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(if (card.registered) Lucide.CircleCheck else Lucide.Clock, 13.dp, if (card.registered) done.icon else p.PendingIcon)
        Spacer(Modifier.width(5.dp))
        WebText(card.statusLabel, 11f, if (card.registered) done.text else p.PendingText, FontWeight.Bold, lineHeight = 15f)
    }
}

/** «متن پیامک» با چِورون چرخان؛ متن خام کامل (`pre-wrap`) با باز/بسته شدن نرم ([Motion.cardExpand]/[Motion.cardCollapse]). */
@Composable
private fun RawToggle(text: String, open: Boolean, p: PayambankPalette, onToggle: () -> Unit) {
    val rotation by animateFloatAsState(if (open) 180f else 0f, Motion.chevron(), label = "raw-chevron")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.height(26.dp).clip(RoundedCornerShape(8.dp)).tap(onToggle)
                .semantics(mergeDescendants = true) { role = Role.Button; stateDescription = if (open) "باز" else "بسته" }
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.MessageSquareText, 13.dp, p.Muted)
            Spacer(Modifier.width(5.dp))
            WebText("متن پیامک", 11f, p.Muted, FontWeight.Bold, lineHeight = 16.5f)
            Spacer(Modifier.width(3.dp))
            LucideIcon(Lucide.ChevronDown, 13.dp, p.Muted, modifier = Modifier.graphicsLayer { rotationZ = rotation })
        }
        AnimatedVisibility(open, enter = Motion.cardExpand(), exit = Motion.cardCollapse()) {
            Box(
                Modifier.padding(top = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.RawBg).padding(11.dp),
            ) {
                Text(text, style = cardStyle(11.25f, 18.3f, p.RawText, FontWeight.Normal).copy(fontFeatureSettings = PROPORTIONAL_DIGITS))
            }
        }
    }
}

private fun cardStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight) = TextStyle(
    fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, color = color,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
)

@Composable
private fun EmptyBox(p: PayambankPalette, actions: PayambankActions) {
    Column(
        modifier = Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.HeaderBg).padding(31.dp), // A-1: CSS ۳۰ + حاشیه
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        Box(Modifier.size(45.dp).box(p.EmptyIconBg, null, 15.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.MessageSquareText, 24.dp, p.EmptyIcon)
        }
        WebText("هیچ پیامکی در این دسته‌بندی یافت نشد", 13.125f, p.EmptyTitle, FontWeight.Bold, lineHeight = 18.75f)
        Text(
            // N31: زبانهٔ «پردازش و تست پیامک» برداشته شد؛ ورود دستی با «افزودن پیامک دستی» همین صفحه.
            text = "می‌توانید پیامک بانکی خود را با «افزودن پیامک دستی» وارد کنید یا از دکمه زیر برای درج پیامک‌های تستی استفاده نمایید.",
            style = TextStyle(
                fontFamily = Vazirmatn, fontSize = 11.25.sp, lineHeight = 18.28.sp, color = p.EmptyBody, textAlign = TextAlign.Center,
                textDirection = TextDirection.Rtl, textMotion = WebMetrics.Motion,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
            ),
        )
        Row(
            modifier = Modifier.height(30.dp).box(p.EmptyButtonBg, null, 11.25.dp)
                .tap(actions.onLoadSamples).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.RefreshCw, 14.dp, p.EmptyButtonText)
            Spacer(Modifier.width(5.625.dp))
            WebText("بارگذاری پیامک‌های تستی شتاب", 11.25f, p.EmptyButtonText, FontWeight.Bold, lineHeight = 15f)
        }
    }
}
