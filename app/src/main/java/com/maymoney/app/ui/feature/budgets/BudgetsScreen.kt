package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.ui.components.KeypadImeGuard
import com.maymoney.app.ui.components.closeKeypadOnTextFocus
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ «بودجه‌بندی هوشمند» (۵k، `Mq` + 212) در تم تیره و روشن. فاز C (C-6): «افزودن»، «مدل ۵۰-۳۰-۲۰»، «ثبت هزینه در این
 * سرفصل»، ویرایش، حذف و «تعریف سرفصل بودجه» [actions] را صدا می‌زنند (و برای آزمون‌های ۵k نام دکمه را به [onUnwired]).
 * زیرعنوان «تعیین سقف هزینه، …» مثل 212 پنهان است و دکمهٔ «افزودن بودجه» «افزودن» نوشته می‌شود.
 */
@Composable
fun BudgetsScreen(
    state: BudgetsUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onUnwired: (BudgetUnwiredAction) -> Unit = {},
    /** فاز C (C-6): دکمه‌های نوشتن وصل‌اند ([BudgetActions])؛ [onUnwired] هنوز نام دکمهٔ لمس‌شده را می‌گیرد (آزمون‌های ۵k). */
    actions: BudgetActions = BudgetActions(),
) {
    val density = LocalDensity.current
    val p = BudgetsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        // A-3: Motion + `webLineBox` (مرجع موبایل). همهٔ ارقام این صفحه در WebView داخل `font-mono` هستند (دوره، «۵۰-۳۰-۲۰»،
        // سقف/مانده/مصرف، درصدها، «۱۱ روز»، سقف روزانه، «N مورد»؛ کاوش dump مرجع) ⇒ tnum صفحه‌ای.
        LocalWebTextMetrics provides true,
        LocalWebTabularDigits provides true,
    ) {
        // B198: فقط یک صفحه‌کلید (مبلغ برنامه یا سیستم)، مثل 214.
        KeypadImeGuard(state.keypad != null)
        Box(modifier = modifier.fillMaxSize().background(p.Page).closeKeypadOnTextFocus(state.keypad != null, actions.onKeypadClose)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
            ) {
                Header(p, onBack, onUnwired, actions)
                Spacer(Modifier.height(15.dp))
                PeriodBar(state, p, onUnwired, actions)
                if (state.view != null) {
                    Spacer(Modifier.height(15.dp))
                    Hero(state, p)
                    Spacer(Modifier.height(15.dp))
                    ListHeader(state, p)
                    Spacer(Modifier.height(11.25.dp))
                    if (state.cards.isEmpty()) EmptyBox(p, onUnwired, actions)
                    state.cards.forEachIndexed { index, card ->
                        if (index > 0) Spacer(Modifier.height(11.25.dp))
                        CardView(card, p, onUnwired, actions)
                    }
                }
            }
            // فاز C (C-6): لایه‌های فرم، انتخابگر سرفصل، صفحه‌کلید مبلغ و پنجرهٔ مدل روی صفحه (ترتیب z مثل WebView، جز B51).
            BudgetOverlays(state, actions)
        }
    }
}

/**
 * عدد درصد در WebView داخل span جدای `font-mono` (جدا از «٪») است، پس «٪» در متن راست‌به‌چپ سمت چپ عدد می‌افتد
 * («٪۷۲»)؛ همین با جداسازی LTR عدد بازتولید می‌شود.
 */
private fun ltrNumber(text: String): String = text.replace(Regex("[۰-۹]+(?=٪)")) { "\u2066" + it.value + "\u2069" }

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

@Composable
private fun Header(p: BudgetsPalette, onBack: () -> Unit, onUnwired: (BudgetUnwiredAction) -> Unit, actions: BudgetActions) {
    Row(modifier = Modifier.fillMaxWidth().height(35.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(35.dp).box(p.BackBg, p.BackBorder, 11.25.dp).tap(onBack),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.ChevronRight, 18.dp, p.BackIcon) }
        Spacer(Modifier.width(7.5.dp))
        WebText("بودجه‌بندی هوشمند", 16.875f, p.Title, FontWeight.Black, lineHeight = 26.25f)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .height(31.dp)
                .clip(RoundedCornerShape(11.25.dp))
                // `bg-gradient-to-r from-sky-500 to-sky-600`: «to right» فیزیکی است (چپ ← راست).
                .drawBehind { drawRect(Brush.horizontalGradient(listOf(Color(0xFF00A6F4), Color(0xFF0084D1)))) }
                .tap { onUnwired(BudgetUnwiredAction.ADD); actions.onAdd() }
                .padding(horizontal = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 16.dp, p.AddText)
            Spacer(Modifier.width(5.625.dp))
            WebText("افزودن", 11.25f, p.AddText, FontWeight.Black, lineHeight = 15f)
        }
    }
}

@Composable
private fun PeriodBar(state: BudgetsUiState, p: BudgetsPalette, onUnwired: (BudgetUnwiredAction) -> Unit, actions: BudgetActions) {
    Row(
        modifier = Modifier.fillMaxWidth().height(39.8.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.BoxBg).padding(horizontal = 8.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(Lucide.Calendar, 15.dp, p.Sky)
        Spacer(Modifier.width(7.5.dp))
        WebText("دوره فعال:", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
        Spacer(Modifier.width(7.5.dp))
        WebText(state.periodText, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .height(22.8.dp)
                .box(p.ModelBg, p.ModelBorder, 11.25.dp)
                .tap { onUnwired(BudgetUnwiredAction.MODEL_50_30_20); actions.onOpenModel() }
                .padding(horizontal = 10.375.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Sparkles, 12.dp, p.ModelIcon)
            Spacer(Modifier.width(3.75.dp))
            WebText("مدل \u2066۵۰-۳۰-۲۰\u2069", 10f, p.ModelText, FontWeight.Bold, lineHeight = 40f / 3f)
        }
    }
}

@Composable
private fun Chip(text: String, colors: BudgetsPalette.LevelColors, height: Dp, sizePx: Float, lineHeight: Float, hPad: Dp) {
    Box(
        modifier = Modifier.height(height).box(colors.chipBg, colors.chipBorder, 999.dp).padding(horizontal = hPad + 1.dp),
        contentAlignment = Alignment.Center,
    ) { WebText(text, sizePx, colors.chipText, FontWeight.Bold, lineHeight = lineHeight) }
}

@Composable
private fun Bar(percent: Long, track: Color, fill: Color, height: Dp, inset: Dp) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(height).clip(CircleShape).background(track).padding(inset)) {
        val fraction = (minOf(100L, maxOf(0L, percent)).toFloat() / 100f)
        if (fraction > 0f) {
            Box(Modifier.width(maxWidth * fraction).fillMaxHeight().clip(CircleShape).background(fill))
        }
    }
}

@Composable
private fun Hero(state: BudgetsUiState, p: BudgetsPalette) {
    val view = state.view ?: return
    val o = view.overview
    val level = p.level(o.level)
    val shape = RoundedCornerShape(22.5.dp)
    val glow = p.Glow
    var m = Modifier.fillMaxWidth().clip(shape)
    m = if (p.HeroBg != null) m.background(p.HeroBg) else m.background(
        // `bg-gradient-to-br from-stone-800 via-stone-800/95 to-stone-850` (stone-850 تعریف نشده ⇒ شفاف).
        Brush.linearGradient(0f to Color(0xFF292524), 0.5f to Color(0xF2292524), 1f to Color.Transparent),
    )
    m = m.drawBehind {
        // دایرهٔ `absolute -left-10 -top-10 w-28 h-28 bg-sky-500/10 blur-2xl`: مرکز ۱۶dp از گوشهٔ چپ‌بالا.
        val c = Offset(16.dp.toPx(), 16.dp.toPx())
        drawCircle(Brush.radialGradient(listOf(glow, glow.copy(alpha = glow.alpha * 0.5f), Color.Transparent), c, 85.dp.toPx()), 85.dp.toPx(), c)
    }
    Column(m.border(1.dp, p.HeroBorder, shape).padding(16.dp)) {
        Row(Modifier.fillMaxWidth().height(35.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(35.dp).box(p.SkyBoxBg, p.SkyBoxBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Wallet, 18.dp, p.Sky)
            }
            Spacer(Modifier.width(7.5.dp))
            Column {
                WebText("وضعیت کل بودجه ماه", 11.25f, p.Title, FontWeight.Black, lineHeight = 15f)
                WebText("سقف ماهانه: " + state.limitText, 10f, p.Muted, lineHeight = 15f)
            }
            Spacer(Modifier.weight(1f))
            Chip(ltrNumber(o.level.label + " (" + state.percentText + ")"), level, 24.5.dp, 10f, 15f, 9.375.dp)
        }
        Spacer(Modifier.height(13.125.dp + 3.75.dp))
        Row(Modifier.fillMaxWidth().height(41.3.dp), horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            Column(Modifier.weight(1f)) {
                WebText("مخارج واقعی انجام‌شده:", 10f, p.Muted, lineHeight = 15f, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(3.5.dp))
                WebText(state.spentText, 13.125f, p.Spent, FontWeight.Black, lineHeight = 18.75f)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                WebText("مانده مجاز تا پایان ماه:", 10f, p.Muted, lineHeight = 15f, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(3.5.dp))
                WebText(state.remainingText, 13.125f, p.Remaining, FontWeight.Black, lineHeight = 18.75f)
            }
        }
        Spacer(Modifier.height(13.125.dp))
        Bar(o.percent, p.HeroTrack, level.bar, 11.3.dp, 1.875.dp)
        Spacer(Modifier.height(5.625.dp))
        Box(Modifier.fillMaxWidth().height(15.dp)) {
            WebText(state.zeroText, 10f, p.Muted, lineHeight = 15f, modifier = Modifier.align(Alignment.CenterStart))
            WebText(ltrNumber(state.percentText) + " خرج شده", 10f, p.Muted, lineHeight = 15f, modifier = Modifier.align(Alignment.Center))
            WebText(state.limitText, 10f, p.Muted, lineHeight = 15f, modifier = Modifier.align(Alignment.CenterEnd))
        }
        Spacer(Modifier.height(13.125.dp))
        // `flex items-center justify-between`: در تم روشن (وزن ۵۰۰) با مبلغ روزانهٔ بلند، متن و مبلغ هر دو کوچک می‌شوند و دو سطری
        // (۳۷٫۳ ⇒ ۵۳٫۸ مثل مرجع `budget-after-model-light`، C-6) ([CssShrinkRow] بی فاصله).
        CssShrinkRow(
            Modifier.fillMaxWidth().heightIn(min = 37.3.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.DailyBg).padding(horizontal = 10.375.dp, vertical = 10.4.dp),
            alignment = Alignment.CenterVertically,
            justifyBetween = true,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.ShieldCheck, 16.dp, p.DailyIcon)
                Spacer(Modifier.width(7.5.dp))
                val text = buildAnnotatedString {
                    append("سقف هزینه روزانه برای ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(state.daysText) }
                    append(" باقیمانده:")
                }
                Text(
                    text = text,
                    modifier = Modifier.webLineBox(11f, 16.5f),
                    style = TextStyle(
                        fontFamily = Vazirmatn, fontSize = 11.sp, lineHeight = 16.5.sp, color = p.DailyText, fontWeight = p.DailyWeight,
                        textDirection = TextDirection.Rtl,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        textMotion = WebMetrics.Motion,
                        fontFeatureSettings = PROPORTIONAL_DIGITS,
                    ),
                )
            }
            CardText(state.dailyText, 11f, 16.5f, p.DailyValue, FontWeight.Bold)
        }
    }
}

@Composable
private fun ListHeader(state: BudgetsUiState, p: BudgetsPalette) {
    Row(Modifier.fillMaxWidth().height(15.dp).padding(horizontal = 3.75.dp), verticalAlignment = Alignment.CenterVertically) {
        WebText("سرفصل‌های بودجه‌بندی‌شده", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
        Spacer(Modifier.weight(1f))
        WebText(state.countText, 10f, p.Muted, lineHeight = 15f)
    }
}

@Composable
private fun CardView(ui: BudgetCardUi, p: BudgetsPalette, onUnwired: (BudgetUnwiredAction) -> Unit, actions: BudgetActions) {
    val c = ui.card
    val level = p.level(c.level)
    Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.BoxBg).padding(16.dp)) {
        // فاز C (C-6): سربرگ کارت مثل `flex items-start justify-between gap-2` WebView: با عنوان بلند (مثلاً «خوراک و سوپرمارکت
        // (نیازهای ضروری)» مدل ۵۰-۳۰-۲۰) ستون عنوان و ستون سقف/مانده به نسبت پهنای max-content خود کوچک می‌شوند و عنوان، نشان‌ها
        // و مبلغ‌ها می‌شکنند ([CssShrinkRow])؛ عنوان کوتاه همان یک سطر ۱۹٫۳ / ۳۶٫۱ فاز A است.
        CssShrinkRow(Modifier.fillMaxWidth().heightIn(min = 36.1.dp), gap = 7.5.dp, alignment = Alignment.Top, justifyBetween = true) {
            Column(Modifier.fillMaxWidth()) {
                CssShrinkRow(Modifier.heightIn(min = 19.3.dp), gap = 7.5.dp, alignment = Alignment.CenterVertically) {
                    CardText(c.title, 11.25f, 15f, p.Title, FontWeight.Black)
                    WrapChip(ltrNumber(ui.percentText), level.chipBg, level.chipBorder, level.chipText, FontWeight.Bold, 7.5.dp)
                    if (c.rollover) WrapChip("چرخشی 🔄", p.RollBg, p.RollBorder, p.RollText, FontWeight.Normal, 5.625.dp)
                }
                Spacer(Modifier.height(1.875.dp))
                CardText("سرفصل: " + c.categoryLabel, 10f, 15f, p.Muted, FontWeight.Normal)
            }
            // `text-left`: در RTL سطرها به چپ می‌چسبند.
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                CardText("سقف: " + ui.limitText, 11.25f, 15f, p.LimitText, FontWeight.Bold, align = TextAlign.Left)
                Spacer(Modifier.height(1.875.dp))
                Text(
                    text = buildAnnotatedString {
                        append("مانده: ")
                        withStyle(SpanStyle(color = level.text, fontWeight = FontWeight.Bold)) { append(ui.remainingText) }
                    },
                    modifier = Modifier.webLineBox(10f, 15f),
                    style = cardTextStyle(10f, 15f, p.Muted, FontWeight.Normal, TextAlign.Left),
                )
            }
        }
        Spacer(Modifier.height(11.25.dp))
        Bar(c.percent, p.CardTrack, level.bar, 7.5.dp, 0.dp)
        Spacer(Modifier.height(3.75.dp))
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText("مصرف شده: " + ui.spentText, 10f, p.Usage, lineHeight = 15f)
            Spacer(Modifier.weight(1f))
            WebText("سقف: " + ui.limitText, 10f, p.Usage, lineHeight = 15f)
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.FooterBorder))
        Spacer(Modifier.height(3.75.dp))
        Row(Modifier.fillMaxWidth().height(29.8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.fillMaxHeight().box(p.ExpenseBg, p.ExpenseBorder, 11.25.dp)
                    .tap { onUnwired(BudgetUnwiredAction.ADD_EXPENSE); actions.onAddExpense(c.position) }
                    .padding(horizontal = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Plus, 13.dp, p.ExpenseIcon)
                Spacer(Modifier.width(5.625.dp))
                WebText("ثبت هزینه در این سرفصل", 11f, p.ExpenseText, FontWeight.Bold, lineHeight = 16.5f)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(25.3.dp).box(null, null, 7.5.dp).tap { onUnwired(BudgetUnwiredAction.EDIT); actions.onEdit(c.position) }, contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Pencil, 14.dp, p.IconButton)
            }
            Spacer(Modifier.width(3.75.dp))
            Box(Modifier.size(25.3.dp).box(p.TrashBg, null, 7.5.dp).tap { onUnwired(BudgetUnwiredAction.DELETE); actions.onDelete(c.position) }, contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Trash2, 14.dp, p.TrashIcon)
            }
        }
    }
}

private fun cardTextStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight, align: TextAlign) = TextStyle(
    fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, textAlign = align,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/** متن سربرگ کارت که مثل WebView در پهنای کم می‌شکند (هر سطر جعبهٔ [lineHeight] با `webLineBox`). */
@Composable
private fun CardText(text: String, size: Float, lineHeight: Float, color: Color, weight: FontWeight, align: TextAlign = TextAlign.Start) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(text = amountText, modifier = Modifier.webLineBox(size, lineHeight), style = cardTextStyle(size, lineHeight, amountColor, weight, align))
}

/** نشان گرد `px-* py-0.5 rounded-full text-[9px] border` که در پهنای کم دو سطر می‌شود (۱۹٫۳ ⇒ ۳۲٫۸ مثل مرجع). */
@Composable
private fun WrapChip(text: String, bg: Color, border: Color, color: Color, weight: FontWeight, hPad: Dp) {
    Box(
        Modifier.heightIn(min = 19.3.dp).box(bg, border, 999.dp).padding(horizontal = hPad + 1.dp, vertical = 2.875.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = text, modifier = Modifier.webLineBox(9f, 13.5f), style = cardTextStyle(9f, 13.5f, color, weight, TextAlign.Center))
    }
}

@Composable
private fun EmptyBox(p: BudgetsPalette, onUnwired: (BudgetUnwiredAction) -> Unit, actions: BudgetActions) {
    Column(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.BoxBg).padding(31.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(45.dp).box(p.EmptyIconBg, null, 15.dp), contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.ChartPie, 24.dp, p.Muted)
        }
        Spacer(Modifier.height(11.25.dp))
        // ارتفاع سطرها همان `line-height` WebView (۱۵ و ۲×۱۶٫۵)؛ متن با ارتفاع طبیعی وسط آن رسم می‌شود.
        Box(Modifier.height(15.dp), contentAlignment = Alignment.Center) {
            WebText("هیچ بودجه‌ای برای این ماه تعریف نشده است", 11.25f, p.EmptyTitle, FontWeight.Bold, lineHeight = 15f)
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(33.dp), contentAlignment = Alignment.Center) { Text(
            text = "با ایجاد بودجه برای سوپرمارکت، رستوران، بنزین و پوشاک هزینه‌های خود را کنترل کنید.",
            modifier = Modifier.fillMaxWidth().webLineBox(11f, 16.5f),
            style = TextStyle(
                fontFamily = Vazirmatn, fontSize = 11.sp, lineHeight = 16.5.sp, color = p.EmptyBody,
                textAlign = TextAlign.Center, textDirection = TextDirection.Rtl,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                textMotion = WebMetrics.Motion,
            ),
        ) }
        Spacer(Modifier.height(11.25.dp + 3.75.dp))
        Row(
            Modifier.height(30.dp).box(p.EmptyButtonBg, p.EmptyButtonBorder, 11.25.dp)
                .tap { onUnwired(BudgetUnwiredAction.DEFINE_FIRST); actions.onAdd() }
                .padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Plus, 14.dp, Color.White)
            Spacer(Modifier.width(5.625.dp))
            WebText("تعریف سرفصل بودجه", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
        }
    }
}
