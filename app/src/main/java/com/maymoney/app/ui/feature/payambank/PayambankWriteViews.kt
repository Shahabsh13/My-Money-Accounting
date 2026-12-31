package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/*
 * نماهای نوشتنی «پیامبانک هوشمند» (فاز C، C-4b؛ `zq` در `067-inline.js`): زبانهٔ «پردازش و تست پیامک»، زبانهٔ «الگوهای پیامک» با
 * فرم الگو، برگهٔ تمام‌صفحهٔ «انتخاب بانک» و پنجرهٔ `confirm` 004 «پاک‌سازی». اندازه‌ها CSS موبایل (rem = ۱۵px) و padding حاشیه‌دار
 * = CSS + ۱ (حاشیهٔ Compose درون جعبه رسم می‌شود)؛ مرجع‌ها `docs/references/phaseC/payambank-*`.
 */

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.boxed(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

private fun Modifier.topRule(color: Color): Modifier =
    this.drawBehind { drawLine(color, Offset(0f, 0.5f * density), Offset(size.width, 0.5f * density), 1.dp.toPx()) }

private fun Modifier.bottomRule(color: Color): Modifier = this.drawBehind {
    val y = size.height - 0.5f * density
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

/** وزن متن معمولی: تم روشن WebView متن‌ها را ۵۰۰ می‌کند. */
private fun PayambankWritePalette.normal(): FontWeight = if (light) FontWeight.Medium else FontWeight.Normal

private fun paraStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight, align: TextAlign = TextAlign.Start, mono: Boolean = false) = TextStyle(
    fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, textAlign = align,
    textDirection = TextDirection.Rtl, textMotion = WebMetrics.Motion,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/** بند چندخطی (`<p>`). */
@Composable
private fun Para(text: String, size: Float, color: Color, weight: FontWeight, lineHeight: Float, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(amountText, modifier.webLineBox(size, lineHeight), style = paraStyle(size, lineHeight, amountColor, weight), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun Logo(bytes: ByteArray?, modifier: Modifier) {
    val bitmap = remember(bytes) { bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    if (bitmap != null) Image(bitmap, null, modifier, contentScale = ContentScale.Fit)
}

// ── زبانهٔ «پردازش و تست پیامک» ───────────────────────────────────────────────────────────────────────────────────────

private val SAMPLES = listOf(
    "خرید ملت" to "بانک ملت\nبرداشت از حساب: ۲۹۴۱\nمبلغ: ۲,۸۰۰,۰۰۰ ریال\nمانده: ۱۸,۵۰۰,۰۰۰ ریال\nبابت: خرید هایپراستار",
    "واریز ملی" to "بانک ملی ایران\nواریز به حساب: ۶۰۳۷\nمبلغ: ۹۵,۰۰۰,۰۰۰ ریال\nمانده: ۱۱۰,۰۰۰,۰۰۰ ریال\nبابت: تسویه فاکتور فروش",
    "بلوبانک سامان" to "بلوبانک\nانتقال کارت به کارت\nمبلغ: ۶,۵۰۰,۰۰۰ ریال\nمانده: ۱۴,۰۰۰,۰۰۰ ریال",
    "پوز صادرات" to "بانک صادرات ایران\nخرید پایانه فروشگاهی\nمبلغ: ۴۵۰,۰۰۰ ریال\nمانده: ۵,۲۰۰,۰۰۰ ریال",
)

/** زبانهٔ «پردازش و تست پیامک» (`l === "analyzer"`). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AnalyzerTab(state: PayambankUiState, actions: PayambankActions) {
    val w = PayambankWritePalette.forTheme(state.themeRaw)
    val a = state.analyzer
    Column(
        Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(22.5.dp), w.Card).padding(19.75.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(50.6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.Sparkles, 18.dp, w.SkyIcon)
                    Spacer(Modifier.width(7.5.dp))
                    WebText("تحلیل و استخراج هوشمند پیامک بانکی", 13.125f, w.Title, if (w.light) FontWeight.Medium else FontWeight.Black, lineHeight = 18.75f)
                }
                Spacer(Modifier.height(1.875.dp))
                Para("متن پیامک بانکی را اینجا بنویسید یا از کلیپ‌بورد بچسبانید تا خودکار پردازش شود.", 11.25f, w.Muted, w.normal(), 15f)
            }
            Spacer(Modifier.width(3.75.dp))
            Row(
                Modifier.width(92.3.dp).height(43.3.dp).boxed(w.SkyBg, w.SkyBorder, 11.25.dp).tap(actions.onPaste).padding(horizontal = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.ClipboardPaste, 14.dp, w.SkyIcon)
                Spacer(Modifier.width(5.625.dp))
                Para("چسباندن از حافظه", 11.25f, w.SkyText, if (w.light) FontWeight.Medium else FontWeight.Bold, 15f, Modifier.weight(1f))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
            if (a.text.isNotEmpty()) {
                Box(
                    Modifier.height(32.dp).boxed(null, w.Outline, 11.25.dp).tap(actions.onClearAnalyzer).padding(horizontal = 12.25.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText("پاک کردن متن و نتیجه", 11.25f, w.OutlineText, w.normal(), lineHeight = 15f) }
            }
            if (a.status.isNotEmpty()) Para(a.status, 11.25f, w.Value, w.normal(), 18.28f)
            AnalyzerInput(a.text, w, actions.onAnalyzerText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalArrangement = Arrangement.spacedBy(5.6.dp)) {
                Box(Modifier.height(26.dp).padding(end = 3.75.dp), contentAlignment = Alignment.Center) {
                    WebText("نمونه‌های آماده:", 11f, w.Muted, FontWeight.Bold, lineHeight = 16.5f)
                }
                SAMPLES.forEach { (name, text) ->
                    Box(
                        Modifier.height(26.dp).boxed(w.ChipBg, w.ChipBorder, 11.25.dp).tap { actions.onAnalyzerText(text) }.padding(horizontal = 10.375.dp),
                        contentAlignment = Alignment.Center,
                    ) { WebText(name, 11f, w.ChipText, FontWeight.Medium, lineHeight = 16.5f) }
                }
            }
        }
        val r = a.result
        if (r != null) AnalysisCard(r, state.currencyLabel, w, actions)
        else if (a.unknown) UnknownBox(w, actions)
    }
}

@Composable
private fun AnalyzerInput(text: String, w: PayambankWritePalette, onText: (String) -> Unit) {
    val style = paraStyle(12f, 19.5f, w.TextAreaText, FontWeight.Normal, mono = true)
    // `mb-2` + جعبهٔ سطر inline خود textarea: ۸٫۵px بیش از فاصلهٔ `space-y-2` تا نمونه‌ها (مرجع ۳۶۱٫۹ ⇒ ۳۷۷٫۹).
    Box(Modifier.padding(bottom = 8.5.dp).fillMaxWidth().height(106.3.dp).boxed(w.TextArea, w.TextAreaBorder, 15.dp).padding(14.125.dp)) {
        BasicTextField(
            value = text,
            onValueChange = onText,
            textStyle = style,
            cursorBrush = SolidColor(w.TextAreaText),
            modifier = Modifier.fillMaxSize(),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) Text("متن پیامک واریز یا برداشت بانک شتاب را اینجا قرار دهید...", style = style.copy(color = w.Placeholder))
                    inner()
                }
            },
        )
    }
}

@Composable
private fun TypeButton(label: String, active: Boolean, bg: Color, border: Color, text: Color, w: PayambankWritePalette, onClick: () -> Unit) {
    Row(
        Modifier.height(if (active) 24.5.dp else 22.5.dp).boxed(if (active) bg else null, if (active) border else null, 7.5.dp)
            .tap(onClick).padding(horizontal = if (active) 10.375.dp else 9.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(Lucide.Check, 12.dp, if (active) text else Color.Transparent)
        Spacer(Modifier.width(3.75.dp))
        WebText(label, 11.25f, if (active) text else w.ToggleIdle, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalysisCard(r: SmsAnalysisUi, currency: String, w: PayambankWritePalette, actions: PayambankActions) {
    Column(
        Modifier.fillMaxWidth().boxed(w.ResultBg, w.ResultBorder, 15.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        // `flex flex-wrap items-center justify-between gap-2`: مبلغ وقتی جا نیست به سطر دوم (ابتدای سطر) می‌رود.
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
          Row(Modifier.height(30.3.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText(r.bankName, 13.125f, w.Title, if (w.light) FontWeight.Medium else FontWeight.Black, lineHeight = 18.75f)
            Spacer(Modifier.width(7.5.dp))
            Row(Modifier.height(30.3.dp).softCard(w.isLight, RoundedCornerShape(11.25.dp), w.ToggleBg).padding(2.875.dp), verticalAlignment = Alignment.CenterVertically) {
                TypeButton("واریز", r.incomeSelected, w.IncomeBg, w.IncomeBorder, w.IncomeText, w) { actions.onAnalysisType("income") }
                TypeButton("پرداخت", r.expenseSelected, w.ExpenseBg, w.ExpenseBorder, w.ExpenseText, w) { actions.onAnalysisType("expense") }
            }
          }
            // 240 مبلغ را در WebView تا ۷–۸px کوچک می‌کند؛ Native آن را خوانا (۱۵px) می‌کشد، در همان جعبهٔ سطر ۱۵px (ممیزی C-4b).
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Black, fontFeatureSettings = PROPORTIONAL_DIGITS)) { append(r.amountText) }
                    append(" ")
                    withStyle(SpanStyle(fontSize = 11.25.sp, color = w.Muted, fontWeight = FontWeight.Normal)) { append(currency) }
                },
                modifier = Modifier.align(Alignment.CenterVertically).webLineBox(15f, 15f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = paraStyle(15f, 15f, w.Value, FontWeight.Black),
            )
        }
        Row(Modifier.fillMaxWidth().topRule(w.CardBorder).padding(top = 8.5.dp)) {
            Column(Modifier.weight(1f)) {
                Para("شرح / بابت:", 11f, w.Muted, w.normal(), 14.67f)
                Para(r.description, 11.25f, w.Value, FontWeight.Medium, 15f)
            }
            Spacer(Modifier.width(7.5.dp))
            Column(Modifier.weight(1f)) {
                if (r.balanceText != null) {
                    Para("مانده پس از تراکنش:", 11f, w.Muted, w.normal(), 14.67f)
                    WebText(r.balanceText, 11.25f, w.Value, FontWeight.Normal, lineHeight = 15f, mono = true)
                }
            }
        }
        if (r.accountName != null) {
            Row(
                Modifier.fillMaxWidth().boxed(w.MatchBg, w.MatchBorder, 11.25.dp).padding(10.375.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Landmark, 15.dp, w.MatchIcon)
                Spacer(Modifier.width(7.5.dp))
                Text(
                    buildAnnotatedString {
                        append("حساب بانکی منطبق در سیستم: ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = w.MatchStrong)) { append(r.accountName) }
                    },
                    modifier = Modifier.webLineBox(11.25f, 15f),
                    style = paraStyle(11.25f, 15f, w.MatchText, w.normal()),
                )
            }
        } else {
            Para(
                "حساب مرتبط و یکتا پیدا نشد؛ برای ثبت، ابتدا حساب صحیح این بانک را در بخش حساب‌ها تعریف کنید. تشخیص نام بانک به معنی وجود حساب نیست.",
                11.25f, w.Value, w.normal(), 18.28f,
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 7.5.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            Box(
                Modifier.weight(1f).height(45.dp).boxed(w.NeutralButtonBg, null, 11.25.dp).tap(actions.onAddAnalysis).padding(horizontal = 13.125.dp),
                contentAlignment = Alignment.Center,
            ) { Text("افزودن به صندوق پیامبانک", style = paraStyle(11.25f, 15f, w.NeutralButtonText, if (w.light) FontWeight.Medium else FontWeight.Bold, TextAlign.Center)) }
            Row(
                Modifier.weight(1f).height(45.dp).appButtonSurface(w.Primary, RoundedCornerShape(11.25.dp)).tap(actions.onRegisterAnalysis).padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                LucideIcon(Lucide.Plus, 14.dp, Color.White)
                Spacer(Modifier.width(5.625.dp))
                Text("ثبت مستقیم تراکنش", style = paraStyle(11.25f, 15f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold, TextAlign.Center))
            }
        }
    }
}

@Composable
private fun UnknownBox(w: PayambankWritePalette, actions: PayambankActions) {
    Column(Modifier.fillMaxWidth().boxed(w.AmberBg, w.AmberBorder, 15.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
        Row(Modifier.height(16.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.CircleAlert, 16.dp, w.AmberTitle)
            Spacer(Modifier.width(7.5.dp))
            WebText("این پیامک با الگوهای فعلی به طور دقیق شناسایی نشد", 11.25f, w.AmberTitle, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
        }
        Para(
            "ممکن است فرمت پیامک این بانک خاص باشد یا کلمات کلیدی متفاوتی به کار رفته باشد. با یک کلیک می‌توانید این پیامک را به بخش الگوها بفرستید تا نرم‌افزار آن را یاد بگیرد!",
            11f, w.AmberBody, w.normal(), 17.875f,
        )
        Row(
            Modifier.padding(top = 3.75.dp).height(30.dp).boxed(w.AmberButton, null, 11.25.dp).tap(actions.onPatternFromAnalyzer).padding(horizontal = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Send, 13.dp, Color.White)
            Spacer(Modifier.width(5.625.dp))
            WebText("ارسال پیامک و ساخت الگوی هوشمند جدید", 11.25f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
        }
    }
}

// ── زبانهٔ «الگوهای پیامک» ─────────────────────────────────────────────────────────────────────────────────────────────

/** زبانهٔ «الگوهای پیامک» (`l === "patterns"`). توضیح زیر عنوان را لایهٔ 213 پنهان می‌کند. */
@Composable
internal fun PatternsTab(state: PayambankUiState, actions: PayambankActions) {
    val w = PayambankWritePalette.forTheme(state.themeRaw)
    val form = state.patternForm
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Row(
            Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(22.5.dp), w.Card).padding(19.75.dp).height(33.8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(33.8.dp).boxed(w.PurpleIconBg, null, 15.dp), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.CircleQuestionMark, 20.dp, w.PurpleIcon)
            }
            Spacer(Modifier.width(7.5.dp))
            WebText("یادگیری الگوهای پیامک بانکی", 13.125f, w.Title, FontWeight.Black, lineHeight = 18.75f)
            Spacer(Modifier.weight(1f))
            if (!form.open) {
                Row(
                    Modifier.height(30.dp).appButtonSurface(w.PurpleButton, RoundedCornerShape(11.25.dp)).tap { actions.onPatternForm(true) }.padding(horizontal = 13.125.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Plus, 14.dp, Color.White)
                    Spacer(Modifier.width(5.625.dp))
                    WebText("ارسال الگوی جدید", 11.25f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
        if (form.open) PatternForm(form, w, actions)
        Column(verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
            WebText("الگوهای تعریف‌شده توسط شما:", 11.25f, w.Label, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.padding(horizontal = 3.75.dp))
            if (state.patterns.isEmpty()) {
                Box(Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(15.dp), w.Card).padding(16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "هنوز الگوی سفارشی تعریف نکرده‌اید. با دکمه «ارسال الگوی جدید» می‌توانید فرمت هر بانکی را به برنامه یاد دهید.",
                        modifier = Modifier.webLineBox(11.25f, 15f),
                        style = paraStyle(11.25f, 15f, w.Muted, w.normal(), TextAlign.Center),
                    )
                }
            }
            state.patterns.forEachIndexed { i, c -> PatternCard(c, w) { actions.onDeletePattern(i) } }
        }
        // N29: بانک‌های شناخته‌شده، شماره‌های فرستنده، پسوندهای آموخته و نادیده (بی صفحهٔ تازه).
        SmsBankSettingsSection(state.bankSettings, w, actions)
        Column(
            Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(15.dp), w.Card).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
            WebText("بانک‌های دارای نمونهٔ داخلی:", 11.25f, w.Label, FontWeight.Bold, lineHeight = 15f)
            Para(state.libraryNames, 11f, w.Muted, w.normal(), 17.875f)
            Para(
                "راهنما: برای شناسایی پیامک، الگوی ذخیره‌شدهٔ شما بر الگوی داخلی همان بانک اولویت دارد. برای افزودن یا تغییر الگو، فرم «ارسال الگوی جدید» را تکمیل و ذخیره کنید؛ چسباندن پیامک در بخش «پردازش و تست» به‌تنهایی الگو نمی‌سازد. نمونه‌های داخلی وارد صندوق پیامک یا تراکنش‌های شما نمی‌شوند و ممکن است همهٔ قالب‌های پیامک هر بانک را پوشش ندهند.",
                11f, w.Muted, w.normal(), 17.875f,
            )
        }
    }
}

@Composable
private fun PatternCard(c: SmsPatternCardUi, w: PayambankWritePalette, onDelete: () -> Unit) {
    Column(Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(15.dp), w.Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
        Row(Modifier.fillMaxWidth().height(21.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.5.dp).clip(CircleShape).background(w.PurpleDot))
            Spacer(Modifier.width(5.625.dp))
            if (c.logo != null) {
                Box(Modifier.size(18.dp).boxed(w.MarkBg, w.MarkBorder, 6.dp).padding(3.dp)) { Logo(c.logo, Modifier.fillMaxSize()) }
                Spacer(Modifier.width(2.dp))
            }
            WebText(c.bankName, 13.125f, w.Title, FontWeight.Bold, lineHeight = 19.2f)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(21.5.dp).tap(onDelete), contentAlignment = Alignment.Center) { LucideIcon(Lucide.Trash2, 14.dp, w.Trash) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
            Text(
                buildAnnotatedString {
                    append("کلمه کلیدی بانک: ")
                    withStyle(SpanStyle(color = w.Keyword, fontFeatureSettings = PROPORTIONAL_DIGITS)) { append(c.keyword) }
                },
                modifier = Modifier.webLineBox(11f, 16.5f),
                style = paraStyle(11f, 16.5f, w.Muted, w.normal()),
            )
            Text(
                buildAnnotatedString {
                    append("واریز: ")
                    withStyle(SpanStyle(color = w.IncomeWord)) { append(c.income) }
                    append(" | برداشت: ")
                    withStyle(SpanStyle(color = w.ExpenseWord)) { append(c.expense) }
                },
                modifier = Modifier.webLineBox(11f, 16.5f),
                style = paraStyle(11f, 16.5f, w.Muted, w.normal()),
            )
        }
        if (c.sample != null) {
            Box(Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(11.25.dp), w.SampleBg).padding(8.5.dp)) {
                // `<p class="line-clamp-2">`: CSS فاصله‌ها و سطرهای تازه را یکی می‌کند.
                Text(c.sample.replace(Regex("\\s+"), " ").trim(), Modifier.webLineBox(10f, 15f), maxLines = 2, overflow = TextOverflow.Ellipsis, style = paraStyle(10f, 15f, w.SampleText, FontWeight.Normal, mono = true))
            }
            // مرجع: کارت دارای پیامک نمونه ۷٫۵px بلندتر از جمع فرزندانش است (۱۶۰٫۸ = ۱۵۳٫۳ + ۷٫۵)؛ فاصلهٔ `space-y-2` پس از جعبهٔ نمونه.
            Spacer(Modifier.height(0.dp))
        }
    }
}

@Composable
private fun FieldLabel(text: String, required: Boolean, w: PayambankWritePalette) {
    Text(
        buildAnnotatedString {
            append(text)
            if (required) {
                append(" ")
                withStyle(SpanStyle(color = w.Star)) { append("*") }
            }
        },
        modifier = Modifier.padding(bottom = 3.75.dp).webLineBox(11.25f, 15f),
        style = paraStyle(11.25f, 15f, w.Label, FontWeight.Bold),
    )
}

@Composable
private fun FormField(value: String, placeholder: String, invalid: Boolean, w: PayambankWritePalette, onValue: (String) -> Unit) {
    val style = paraStyle(14f, 18.67f, w.FieldText, FontWeight.Normal)
    Box(
        Modifier.fillMaxWidth().height(35.7.dp).boxed(if (invalid) w.InvalidBg else w.Field, if (invalid) w.Invalid else w.FieldBorder, 11.25.dp)
            .padding(horizontal = 12.25.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValue,
            singleLine = true,
            textStyle = style,
            cursorBrush = SolidColor(w.FieldText),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = style.copy(color = w.Placeholder))
                    inner()
                }
            },
        )
    }
}

private val TYPE_RULES = listOf("auto" to "خودکار (بر اساس کلمات کلیدی)", "expense" to "همواره برداشت / هزینه", "income" to "همواره واریز / درآمد")

@Composable
private fun PatternForm(form: SmsPatternFormUi, w: PayambankWritePalette, actions: PayambankActions) {
    val d = form.draft
    Column(
        Modifier.fillMaxWidth().boxed(w.Card, w.PurpleBorder, 22.5.dp).padding(19.75.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Row(Modifier.fillMaxWidth().bottomRule(w.CardBorder).padding(bottom = 12.25.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Sparkles, 16.dp, w.PurpleIcon)
            Spacer(Modifier.width(5.625.dp))
            WebText("ثبت و آموزش الگوی جدید پیامک به پیامبانک", 13.125f, w.Title, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 18.75f)
            Spacer(Modifier.weight(1f))
            Box(Modifier.tap { actions.onPatternForm(false) }) { WebText("انصراف", 11.25f, w.Muted, FontWeight.Normal, lineHeight = 15f) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
            Column {
                FieldLabel("نام بانک / موسسه", true, w)
                Row(
                    Modifier.fillMaxWidth().height(40.5.dp).boxed(w.BankButton, w.BankButtonBorder, 15.dp).tap { actions.onBankPicker(true) }
                        .padding(horizontal = 12.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (d.bankName.isNotEmpty() && form.bankLogo != null) {
                        Logo(form.bankLogo, Modifier.size(36.dp).clip(RoundedCornerShape(15.dp)))
                        Spacer(Modifier.width(11.25.dp))
                    }
                    WebText(d.bankName.ifEmpty { "برای انتخاب بانک اینجا کلیک کنید..." }, 11.25f, w.BankButtonText, w.normal(), lineHeight = 15f)
                    Spacer(Modifier.width(11.25.dp))
                    LucideIcon(Lucide.ChevronDown, 16.dp, w.BankButtonText)
                }
            }
            Column {
                FieldLabel("کلمه کلیدی شناسایی بانک در متن پیامک", true, w)
                FormField(d.bankKeyword, "مثلاً: گردشگری، سینا، آینده", form.keywordError, w) { v -> actions.onDraft { it.copy(bankKeyword = v) } }
            }
            Column {
                FieldLabel("روش تشخیص نوع تراکنش", false, w)
                TypeRuleSelect(d, w, actions)
            }
            Column {
                FieldLabel("پیشوند مبلغ در متن", false, w)
                FormField(d.amountPrefix, "پیش‌فرض: مبلغ", false, w) { v -> actions.onDraft { it.copy(amountPrefix = v) } }
            }
            Column {
                FieldLabel("کلمات کلیدی واریز", false, w)
                FormField(d.incomeKeywords, "واریز, بستانکار, سود", false, w) { v -> actions.onDraft { it.copy(incomeKeywords = v) } }
            }
            Column {
                FieldLabel("کلمات کلیدی برداشت", false, w)
                FormField(d.expenseKeywords, "برداشت, خرید, کسر", false, w) { v -> actions.onDraft { it.copy(expenseKeywords = v) } }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
            WebText("متن پیامک نمونه دریافتی (جهت آزمایش و اعتبارسنجی)", 11.25f, w.Label, FontWeight.Bold, lineHeight = 15f)
            val style = paraStyle(11f, 14.67f, w.TextAreaText, FontWeight.Normal, mono = true)
            // textarea inline است: جعبهٔ سطر پدرش (۱۱٫۲۵/۱۵) ۴٫۹px زیر آن می‌افزاید (مرجع ۸۱۷٫۴ ⇒ ۸۲۲٫۳).
            Box(Modifier.padding(bottom = 4.9.dp).fillMaxWidth().height(68.5.dp).boxed(w.TextArea, w.TextAreaBorder, 11.25.dp).padding(12.25.dp)) {
                BasicTextField(
                    value = d.sampleSms,
                    onValueChange = { v -> actions.onDraft { it.copy(sampleSms = v) } },
                    textStyle = style,
                    cursorBrush = SolidColor(w.TextAreaText),
                    modifier = Modifier.fillMaxSize(),
                    decorationBox = { inner ->
                        Box {
                            if (d.sampleSms.isEmpty()) Text("متن پیامکی که تشخیص داده نشده را اینجا الصاق کنید...", style = style.copy(color = w.Placeholder))
                            inner()
                        }
                    },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().topRule(w.CardBorder).padding(top = 8.5.dp),
            horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.End),
        ) {
            Box(Modifier.height(30.dp).appButtonTonal(w.Label, RoundedCornerShape(11.25.dp)).tap { actions.onPatternForm(false) }.padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                WebText("انصراف", 11.25f, w.Label, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
            }
            Row(
                Modifier.height(30.dp).appButtonSurface(w.PurpleButton, RoundedCornerShape(11.25.dp)).tap(actions.onSubmitPattern).padding(horizontal = 18.75.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Check, 15.dp, Color.White)
                Spacer(Modifier.width(5.625.dp))
                WebText("ثبت و فعال‌سازی الگو", 11.25f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
            }
        }
        // `pb` فرم در WebView ۹۶px است (فضای خالی زیر دکمه‌ها).
        Spacer(Modifier.height(62.25.dp))
    }
}

@Composable
private fun TypeRuleSelect(d: SmsPatternDraft, w: PayambankWritePalette, actions: PayambankActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().height(39.dp).boxed(w.Select, w.SelectBorder, 11.25.dp).tap { open = true }.padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText(TYPE_RULES.firstOrNull { it.first == d.typeRule }?.second ?: TYPE_RULES[0].second, 13f, w.FieldText, FontWeight.Normal, lineHeight = 19.5f)
            Spacer(Modifier.weight(1f))
            LucideIcon(Lucide.ChevronDown, 14.dp, w.FieldText)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            TYPE_RULES.forEach { (id, label) ->
                DropdownMenuItem(text = { Text(label, style = paraStyle(13f, 19.5f, Color.Unspecified, FontWeight.Normal)) }, onClick = {
                    open = false
                    actions.onDraft { it.copy(typeRule = id) }
                })
            }
        }
    }
}

/** برگهٔ تمام‌صفحهٔ «انتخاب بانک» (`bankPickerOpen`): «بازگشت — انتخاب بانک»، جست‌وجو و فهرست `fs`. */
@Composable
internal fun BankPickerPage(state: PayambankUiState, actions: PayambankActions) {
    val w = PayambankWritePalette.forTheme(state.themeRaw)
    val form = state.patternForm
    Column(
        Modifier.fillMaxSize().background(w.Page).windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        Box(Modifier.height(30.dp).tap { actions.onBankPicker(false) }.padding(horizontal = 11.25.dp), contentAlignment = Alignment.Center) {
            WebText("بازگشت — انتخاب بانک", 11.25f, w.PickerText, FontWeight.Normal, lineHeight = 15f)
        }
        val style = paraStyle(14f, 18.67f, w.FieldText, FontWeight.Normal)
        Box(
            Modifier.fillMaxWidth().height(43.2.dp).boxed(w.PickerInput, w.PickerInputBorder, 11.25.dp).padding(horizontal = 12.25.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = form.pickerSearch,
                onValueChange = actions.onBankSearch,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(w.FieldText),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (form.pickerSearch.isEmpty()) Text("جستجوی نام بانک...", style = style.copy(color = w.Placeholder))
                        inner()
                    }
                },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
            form.banks.forEach { b ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 50.5.dp).boxed(w.PickerRow, null, 11.25.dp).tap { actions.onChooseBank(b.name, b.shortName) }
                        .padding(11.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(28.dp).boxed(Color(b.background), w.PickerLogoBorder, 15.dp).padding(2.875.dp), contentAlignment = Alignment.Center) {
                        Logo(b.logo, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(11.25.dp))
                    WebText(b.name, 11.25f, w.PickerText, w.normal(), lineHeight = 15f)
                }
            }
            if (form.banks.isEmpty()) Para("بانکی پیدا نشد؛ عبارت جستجو را تغییر دهید.", 11.25f, w.PickerText, w.normal(), 15f, Modifier.padding(7.5.dp))
        }
    }
}

/** پنجرهٔ `confirm` اسکریپت 004 (`data-hn-dialog`) برای «خالی کردن صندوق»: متن ۱۵px، «بله»/«انصراف». */
@Composable
internal fun ClearConfirm(state: PayambankUiState, actions: PayambankActions) {
    val w = PayambankWritePalette.forTheme(state.themeRaw)
    Box(Modifier.fillMaxSize().background(w.HnScrim).tap {}.padding(20.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().boxed(w.HnCard, null, 16.dp).padding(20.dp)) {
            Text(
                "آیا از پاک‌سازی تمام پیامک‌های صندوق پیامبانک اطمینان دارید؟",
                style = paraStyle(15f, 28.5f, w.HnText, FontWeight.Normal),
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // B209 (UI-M8): تأیید یک کار پاک‌کننده = دکمهٔ قرمز پُر «حذف همه» + «انصراف» تُنال (پیش‌تر «بله» آبی).
                com.maymoney.app.ui.components.AppButton(
                    "حذف همه", actions.onConfirmClear, Modifier.weight(1f),
                    kind = com.maymoney.app.ui.components.AppButtonKind.DestructiveConfirm, height = 44.dp, textSize = 16f,
                )
                HnButton("انصراف", false, Modifier.weight(1f), actions.onDismissClear)
            }
        }
    }
}

/** UI-M5: دکمه‌های پنجرهٔ تأیید هم‌سبک دکمهٔ ثبت UI-M1 (اصلی پُر با سایهٔ نرم، انصراف «تُنال»)؛ اندازه همان ۴۴dp. */
@Composable
private fun HnButton(label: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    com.maymoney.app.ui.components.AppButton(
        label,
        onClick,
        modifier,
        kind = if (primary) com.maymoney.app.ui.components.AppButtonKind.Primary else com.maymoney.app.ui.components.AppButtonKind.Secondary,
        primary = Color(0xFF2563EB),
        height = 44.dp,
        textSize = 16f,
    )
}
