package com.maymoney.app.ui.feature.payambank

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.SmsField
import com.maymoney.app.domain.model.SmsPatternFields
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.motion.LocalSheetClosing
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.theme.Vazirmatn

/*
 * N31 (طراحی تأییدشدهٔ مالک ۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۲۵؛ نمونه‌ها `n31-*`): برگهٔ «افزودن پیامک دستی» زبانهٔ صندوق و فرم تازهٔ «ارسال الگوی
 * جدید» (چسباندن ⇒ تشخیص خودکار بخش‌ها با رنگ هر بخش در متن و نوار هم‌رنگ فیلدش ⇒ اصلاح ⇒ «ثبت و فعال‌سازی الگو»). فقط اجزای موجود
 * (کارت نرم، دکمه‌های `appButton*`، جعبه‌های پیامبانک، برگهٔ پایین هم‌سبک «کدوم حساب؟») با رنگ‌های پالت‌های پیامبانک؛ هر دو تم.
 */

/** برچسب آزمون برگهٔ «افزودن پیامک دستی». */
const val PAYAMBANK_MANUAL_SHEET_TAG = "payambank-manual-sheet"

private fun Modifier.n31Tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = MutableInteractionSource(), indication = null, onClick = onClick)

private fun Modifier.n31Box(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

private fun Modifier.n31TopRule(color: Color): Modifier =
    this.drawBehind { drawLine(color, Offset(0f, 0.5f * density), Offset(size.width, 0.5f * density), 1.dp.toPx()) }

private fun Modifier.n31BottomRule(color: Color): Modifier = this.drawBehind {
    val y = size.height - 0.5f * density
    drawLine(color, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
}

private fun n31Style(size: Float, color: Color, weight: FontWeight, lineHeight: Float = size * 1.5f, align: TextAlign = TextAlign.Start, ltr: Boolean = false) = TextStyle(
    fontFamily = Vazirmatn, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, fontWeight = weight, textAlign = align,
    textDirection = if (ltr) TextDirection.Ltr else TextDirection.ContentOrRtl, fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/** رنگ بخش‌های پیامک (پس‌زمینهٔ برجسته در متن، نوار/خط هم‌رنگ فیلد) از نمونهٔ تأییدشده. */
internal object SmsFieldColors {
    private val dark = mapOf(
        SmsField.SENDER to (Color(0x38AD46FF) to Color(0xFFC27AFF)),
        SmsField.ACCOUNT to (Color(0x3300A6F4) to Color(0xFF00BCFF)),
        SmsField.AMOUNT to (Color(0x3300BC7D) to Color(0xFF00D492)),
        SmsField.TYPE to (Color(0x33FE9A00) to Color(0xFFFFD230)),
        SmsField.DATE to (Color(0x3394A3B8) to Color(0xFF94A3B8)),
        SmsField.BALANCE to (Color(0x33FF2056) to Color(0xFFFF637E)),
    )
    private val light = mapOf(
        SmsField.SENDER to (Color(0xFFEEEAF4) to Color(0xFF695085)),
        SmsField.ACCOUNT to (Color(0xFFE8F1F6) to Color(0xFF2E6786)),
        SmsField.AMOUNT to (Color(0xFFE3F1EB) to Color(0xFF167257)),
        SmsField.TYPE to (Color(0xFFF5EFE0) to Color(0xFF8A6A1F)),
        SmsField.DATE to (Color(0xFFEEF3F6) to Color(0xFF475569)),
        SmsField.BALANCE to (Color(0xFFF7E8E9) to Color(0xFFB23A4B)),
    )

    fun of(field: SmsField, isLight: Boolean): Pair<Color, Color> = (if (isLight) light else dark).getValue(field)
}

/** «چسباندن از حافظه» (دکمهٔ آسمانی همان زبانهٔ پیشین). */
@Composable
private fun PasteButton(w: PayambankWritePalette, onClick: () -> Unit) {
    Row(
        Modifier.height(34.dp).n31Box(w.SkyBg, w.SkyBorder, 11.25.dp).semantics { role = Role.Button }.n31Tap(onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(Lucide.ClipboardPaste, 14.dp, w.SkyIcon)
        Spacer(Modifier.width(6.dp))
        Text("چسباندن از حافظه", style = n31Style(11.25f, w.SkyText, if (w.light) FontWeight.Medium else FontWeight.Bold), maxLines = 1)
    }
}

/** کادر متن پیامک (چندخطی)؛ [highlights] ⇒ هر بخش با رنگ خودش. */
@Composable
private fun SmsTextArea(
    text: String,
    placeholder: String,
    minHeight: Dp,
    w: PayambankWritePalette,
    onText: (String) -> Unit,
    lineHeight: Float = 20f,
    highlights: List<Triple<IntRange, Color, Color>> = emptyList(),
) {
    val style = n31Style(12.5f, w.TextAreaText, FontWeight.Normal, lineHeight).copy(textDirection = TextDirection.ContentOrRtl)
    val transform = remember(highlights) {
        VisualTransformation { input ->
            val annotated = buildAnnotatedString {
                append(input.text)
                highlights.forEach { (range, bg, line) ->
                    if (range.first >= 0 && range.last < input.text.length) addStyle(SpanStyle(background = bg, color = line, fontWeight = FontWeight.Medium), range.first, range.last + 1)
                }
            }
            TransformedText(annotated, OffsetMapping.Identity)
        }
    }
    Box(Modifier.fillMaxWidth().heightIn(min = minHeight).n31Box(w.TextArea, w.TextAreaBorder, 15.dp).padding(horizontal = 14.dp, vertical = 12.dp)) {
        BasicTextField(
            value = text,
            onValueChange = onText,
            textStyle = style,
            cursorBrush = SolidColor(w.TextAreaText),
            visualTransformation = transform,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (text.isEmpty()) Text(placeholder, style = style.copy(color = w.Placeholder))
                    inner()
                }
            },
        )
    }
}

// ── برگهٔ «افزودن پیامک دستی» ───────────────────────────────────────────────────────────────────────────────────────────

/**
 * N31: برگهٔ پایین «افزودن پیامک دستی» (به‌جای زبانهٔ «پردازش و تست پیامک»): چسباندن/تایپ متن ⇒ همان پردازشگر
 * (`EditBankSmsUseCase.analyze`) ⇒ کارت نتیجه (بانک، واریز/پرداخت، مبلغ، شرح، مانده، حساب) و «افزودن به صندوق»؛ پیامک ناشناخته ⇒ کادر
 * کهربایی با «ساخت الگو از این پیامک» و «افزودن به صندوق» غیرفعال.
 */
@Composable
internal fun ManualSmsSheet(state: PayambankUiState, actions: PayambankActions) {
    val p = PayambankPalette.forTheme(state.themeRaw)
    val w = PayambankWritePalette.forTheme(state.themeRaw)
    val a = state.analyzer
    val closing = LocalSheetClosing.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(closing) { appear.animateTo(if (closing) 0f else 1f, Motion.sheet()) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            Modifier.fillMaxSize()
                .drawBehind { drawRect(Color.Black.copy(alpha = 0.45f), alpha = appear.value.coerceIn(0f, 1f)) }
                .n31Tap { actions.onManual(false) },
            contentAlignment = Alignment.BottomCenter,
        ) {
            val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                Modifier.fillMaxWidth().testTag(PAYAMBANK_MANUAL_SHEET_TAG)
                    .graphicsLayer { translationY = (1f - appear.value).coerceAtLeast(0f) * size.height }
                    .clip(shape).background(p.HeaderBg).border(1.dp, p.Border, shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(width = 38.dp, height = 4.dp).clip(CircleShape).background(p.Border))
                Row(verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(p.RawBg), contentAlignment = Alignment.Center) {
                        LucideIcon(Lucide.MessageSquarePlus, 17.dp, p.Account)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("افزودن پیامک دستی", style = n31Style(15f, w.Title, FontWeight.Black, 22f))
                        Text("متن پیامک بانکی را بچسبانید؛ بقیه خودکار خوانده می‌شود.", style = n31Style(11.5f, w.Muted, FontWeight.Medium, 18f))
                    }
                    Box(
                        Modifier.size(32.dp).semantics { contentDescription = "بستن"; role = Role.Button }.n31Tap { actions.onManual(false) },
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon(Lucide.X, 18.dp, w.Muted) }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("متن پیامک", style = n31Style(11.25f, w.Label, FontWeight.Bold), modifier = Modifier.weight(1f))
                        PasteButton(w, actions.onPaste)
                    }
                    if (a.status.isNotEmpty()) Text(a.status, style = n31Style(11f, w.Muted, FontWeight.Medium, 17f))
                    SmsTextArea(a.text, "متن پیامک واریز یا برداشت بانک را اینجا بچسبانید…", 104.dp, w, actions.onAnalyzerText)
                }
                val r = a.result
                if (r != null) ManualResult(r, state.currencyLabel, w, actions) else if (a.unknown) ManualUnknown(w, actions)
                val enabled = r != null
                Row(
                    Modifier.fillMaxWidth().height(45.dp)
                        .then(if (enabled) Modifier.appButtonSurface(w.Primary, RoundedCornerShape(11.25.dp)) else Modifier.alpha(0.75f).n31Box(w.NeutralButtonBg, null, 11.25.dp))
                        .semantics { role = Role.Button }
                        .then(if (enabled) Modifier.n31Tap(actions.onAddAnalysis) else Modifier),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val fg = if (enabled) Color.White else w.Placeholder
                    LucideIcon(Lucide.Plus, 15.dp, fg)
                    Spacer(Modifier.width(6.dp))
                    Text("افزودن به صندوق", style = n31Style(12f, fg, if (w.light) FontWeight.Medium else FontWeight.Bold))
                }
            }
        }
    }
}

@Composable
private fun ManualResult(r: SmsAnalysisUi, currency: String, w: PayambankWritePalette, actions: PayambankActions) {
    Column(Modifier.fillMaxWidth().n31Box(w.ResultBg, w.ResultBorder, 15.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (r.logo != null) {
                Box(Modifier.size(30.dp).n31Box(Color.White, null, 9.dp).padding(3.dp), contentAlignment = Alignment.Center) { Logo(r.logo, Modifier.fillMaxSize()) }
                Spacer(Modifier.width(8.dp))
            }
            Text(
                r.bankName, style = n31Style(13f, w.Title, if (w.light) FontWeight.Medium else FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Row(Modifier.height(30.3.dp).softCard(w.isLight, RoundedCornerShape(11.25.dp), w.ToggleBg).padding(2.875.dp), verticalAlignment = Alignment.CenterVertically) {
                TypeButton("واریز", r.incomeSelected, w.IncomeBg, w.IncomeBorder, w.IncomeText, w) { actions.onAnalysisType("income") }
                TypeButton("پرداخت", r.expenseSelected, w.ExpenseBg, w.ExpenseBorder, w.ExpenseText, w) { actions.onAnalysisType("expense") }
            }
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text("مبلغ:", style = n31Style(11f, w.Muted, w.normal()), modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(9.dp))
            Text(
                r.amountText, modifier = Modifier.alignByBaseline(), maxLines = 1,
                style = n31Style(19f, if (r.incomeSelected) w.IncomeText else w.ExpenseText, FontWeight.Black, 26f),
            )
            Spacer(Modifier.width(5.dp))
            Text(currency, modifier = Modifier.alignByBaseline(), style = n31Style(11.25f, w.Muted, FontWeight.Normal))
        }
        Row(Modifier.fillMaxWidth().n31TopRule(w.CardBorder).padding(top = 8.5.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("شرح / بابت:", style = n31Style(11f, w.Muted, w.normal(), 15f))
                Text(
                    if (r.descriptionFound) r.description else "در پیامک نیامده",
                    style = n31Style(11.25f, if (r.descriptionFound) w.Value else w.Placeholder, FontWeight.Medium, 18f),
                )
            }
            Spacer(Modifier.width(7.5.dp))
            Column(Modifier.weight(1f)) {
                if (r.balanceText != null) {
                    Text("مانده پس از تراکنش:", style = n31Style(11f, w.Muted, w.normal(), 15f))
                    Text(r.balanceText + " " + currency, style = n31Style(11.25f, w.Value, FontWeight.Medium, 18f))
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().n31Box(w.MatchBg, w.MatchBorder, 11.25.dp).padding(horizontal = 10.4.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Landmark, 15.dp, w.MatchIcon)
            Spacer(Modifier.width(7.5.dp))
            Text(
                buildAnnotatedString {
                    if (r.accountName != null) {
                        append("حساب: ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = w.MatchStrong)) { append(r.accountName) }
                        if (r.accountSuffix != null) append(" (${r.accountSuffix})")
                    } else {
                        append("حساب مرتبط و یکتا پیدا نشد؛ هنگام ثبت انتخاب کنید.")
                    }
                },
                style = n31Style(11.25f, w.MatchText, w.normal(), 16f),
            )
        }
    }
}

@Composable
private fun ManualUnknown(w: PayambankWritePalette, actions: PayambankActions) {
    Column(Modifier.fillMaxWidth().n31Box(w.AmberBg, w.AmberBorder, 15.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.CircleAlert, 16.dp, w.AmberTitle)
            Spacer(Modifier.width(7.5.dp))
            Text("این پیامک با الگوهای فعلی شناسایی نشد", style = n31Style(11.5f, w.AmberTitle, if (w.light) FontWeight.Medium else FontWeight.Bold))
        }
        Text(
            "بانک یا قالب این پیامک هنوز آموخته نشده است. از روی همین متن یک الگو بسازید تا پیامک‌های بعدی خودکار خوانده شوند.",
            style = n31Style(11f, w.AmberBody, w.normal(), 18f),
        )
        Row(
            Modifier.padding(top = 3.dp).height(34.dp).n31Box(w.AmberButton, null, 11.25.dp).semantics { role = Role.Button }
                .n31Tap(actions.onPatternFromAnalyzer).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(Lucide.Sparkles, 14.dp, Color.White)
            Spacer(Modifier.width(6.dp))
            Text("ساخت الگو از این پیامک", style = n31Style(11.5f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold))
        }
    }
}

// ── فرم «ارسال الگوی جدید» ──────────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun StepTitle(n: String, title: String, w: PayambankWritePalette) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(w.PurpleIconBg), contentAlignment = Alignment.Center) {
            Text(n, style = n31Style(11f, w.PurpleIcon, FontWeight.Bold, 14f))
        }
        Spacer(Modifier.width(7.dp))
        Text(title, style = n31Style(12f, w.Title, if (w.light) FontWeight.Medium else FontWeight.Bold))
    }
}

@Composable
private fun FoundHint(found: Boolean, w: PayambankWritePalette, text: String? = null) {
    Row(Modifier.height(15.dp).padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        LucideIcon(Lucide.Sparkles, 10.dp, if (found) w.PurpleIcon else w.Muted)
        Spacer(Modifier.width(3.dp))
        Text(text ?: if (found) "تشخیص خودکار" else "در پیامک پیدا نشد", style = n31Style(9.75f, w.Muted, if (w.light) FontWeight.Medium else FontWeight.Bold, 13f), maxLines = 1)
    }
}

@Composable
private fun FieldHeader(label: String, bar: Color?, w: PayambankWritePalette) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 3.dp, height = 13.dp).clip(RoundedCornerShape(2.dp)).background(bar ?: w.FieldBorder))
        Spacer(Modifier.width(5.dp))
        Text(label, style = n31Style(11.25f, w.Label, FontWeight.Bold), maxLines = 1)
    }
}

/** فیلد قابل اصلاح یک بخش (نوار رنگی، مقدار، مداد و اشارهٔ «تشخیص خودکار»). */
@Composable
private fun EditableField(
    label: String,
    field: SmsField?,
    value: String,
    found: Boolean,
    w: PayambankWritePalette,
    modifier: Modifier,
    onValue: (String) -> Unit,
    ltr: Boolean = false,
    suffix: String? = null,
    placeholder: String = "",
    hint: String? = null,
) {
    val bar = field?.let { SmsFieldColors.of(it, w.isLight).second }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        FieldHeader(label, bar, w)
        val style = n31Style(12.5f, w.FieldText, FontWeight.Medium, 17f, ltr = ltr)
        Row(
            Modifier.fillMaxWidth().height(38.dp).n31Box(w.Field, w.FieldBorder, 11.25.dp).padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(w.FieldText),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) Text(placeholder, style = style.copy(color = w.Placeholder), maxLines = 1)
                        inner()
                    }
                },
            )
            if (suffix != null && value.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                Text(suffix, style = n31Style(10.5f, w.Muted, FontWeight.Normal))
            }
            Spacer(Modifier.width(6.dp))
            LucideIcon(Lucide.Pencil, 13.dp, w.Muted)
        }
        FoundHint(found, w, hint)
    }
}

@Composable
private fun RowScope.TypeSegment(label: String, active: Boolean, bg: Color, border: Color, text: Color, w: PayambankWritePalette, onClick: () -> Unit) {
    Row(
        Modifier.weight(1f).height(30.dp).n31Box(if (active) bg else null, if (active) border else Color.Transparent, 8.5.dp)
            .semantics { role = Role.RadioButton }.n31Tap(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (active) {
            LucideIcon(Lucide.Check, 12.dp, text)
            Spacer(Modifier.width(4.dp))
        }
        Text(label, style = n31Style(11.5f, if (active) text else w.ToggleIdle, if (w.light) FontWeight.Medium else FontWeight.Bold))
    }
}

/** فرم تازهٔ «ارسال الگوی جدید» (N31): گام ۱ چسباندن و گام ۲ بخش‌های تشخیص‌داده‌شده. */
@Composable
internal fun PatternFormN31(state: PayambankUiState, form: SmsPatternFormUi, w: PayambankWritePalette, actions: PayambankActions) {
    val f: SmsPatternFields? = form.fields
    val text = form.draft.sampleSms
    Column(
        Modifier.fillMaxWidth().n31Box(w.Card, w.PurpleBorder, 22.5.dp).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Row(Modifier.fillMaxWidth().n31BottomRule(w.CardBorder).padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Sparkles, 16.dp, w.PurpleIcon)
            Spacer(Modifier.width(5.6.dp))
            Text("ارسال الگوی جدید", style = n31Style(13.125f, w.Title, if (w.light) FontWeight.Medium else FontWeight.Bold), modifier = Modifier.weight(1f))
            Box(
                Modifier.size(28.dp).semantics { contentDescription = "بستن فرم"; role = Role.Button }.n31Tap { actions.onPatternForm(false) },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 17.dp, w.Muted) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { StepTitle("۱", "متن پیامک را بچسبانید", w) }
                PasteButton(w, actions.onPatternPaste)
            }
            if (f != null && f.sender.isNotEmpty()) {
                val (bg, line) = SmsFieldColors.of(SmsField.SENDER, w.isLight)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.MessageSquareText, 13.dp, w.Muted)
                    Spacer(Modifier.width(6.dp))
                    Text("فرستنده:", style = n31Style(11f, w.Muted, w.normal()))
                    Spacer(Modifier.width(6.dp))
                    Text(f.sender, style = n31Style(11f, line, FontWeight.Bold, ltr = true), modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(bg).padding(horizontal = 2.dp))
                    if (f.senderFromInbox) {
                        Spacer(Modifier.width(6.dp))
                        Text("· همین متن در صندوق پیدا شد", style = n31Style(11f, w.Muted, w.normal()), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            val highlights = if (f == null) emptyList() else f.spans.map { (field, span) ->
                val (bg, line) = SmsFieldColors.of(field, w.isLight)
                Triple(span.start until span.end, bg, line)
            }
            SmsTextArea(text, "متن کامل پیامک بانک را اینجا بچسبانید…\nمثلاً شمارهٔ حساب، مبلغ، تاریخ و مانده", 124.dp, w, actions.onPatternText, 25f, highlights)
            if (f == null) {
                Text(
                    "بعد از چسباندن، بانک، نوع، مبلغ، مانده، حساب و تاریخ خودکار تشخیص داده می‌شوند و می‌توانید هر کدام را اصلاح کنید.",
                    style = n31Style(11f, w.Muted, w.normal(), 17f),
                )
            }
        }
        if (f != null) {
            Column(Modifier.fillMaxWidth().n31TopRule(w.CardBorder).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StepTitle("۲", "بخش‌های تشخیص‌داده‌شده", w)
                Text("رنگ هر فیلد، بخش متناظرش در پیامک است. برای اصلاح روی مقدار بزنید.", style = n31Style(10.5f, w.Muted, w.normal(), 16f))
                // بانک (تمام‌عرض): همان دکمهٔ انتخاب بانک ⇒ برگهٔ «انتخاب بانک».
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    FieldHeader("بانک", SmsFieldColors.of(SmsField.SENDER, w.isLight).second, w)
                    Row(
                        Modifier.fillMaxWidth().height(40.5.dp).n31Box(w.BankButton, w.BankButtonBorder, 13.dp).semantics { role = Role.Button }
                            .n31Tap { actions.onBankPicker(true) }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (form.draft.bankName.isNotEmpty() && form.bankLogo != null) {
                            Box(Modifier.size(26.dp).n31Box(Color.White, null, 8.dp).padding(2.dp)) { Logo(form.bankLogo, Modifier.fillMaxSize()) }
                            Spacer(Modifier.width(9.dp))
                        }
                        Text(
                            form.draft.bankName.ifEmpty { "بانک را انتخاب کنید" },
                            style = n31Style(12f, if (form.draft.bankName.isEmpty()) w.Placeholder else w.BankButtonText, FontWeight.Medium),
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        LucideIcon(Lucide.ChevronDown, 16.dp, w.BankButtonText)
                    }
                    FoundHint(
                        f.bankName.isNotEmpty(), w,
                        when {
                            f.bankName.isEmpty() -> "در پیامک پیدا نشد"
                            f.bankFromSender -> "تشخیص خودکار از فرستنده"
                            else -> null
                        },
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditableField("فرستنده", SmsField.SENDER, f.sender, SmsField.SENDER in f.found, w, Modifier.weight(1f), { actions.onPatternField(SmsField.SENDER, it) }, ltr = true, placeholder = "مثلاً B.BANK")
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        FieldHeader("نوع", SmsFieldColors.of(SmsField.TYPE, w.isLight).second, w)
                        Row(
                            Modifier.fillMaxWidth().height(38.dp).n31Box(w.Field, w.FieldBorder, 11.25.dp).padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TypeSegment("واریز", f.type == "income", w.IncomeBg, w.IncomeBorder, w.IncomeText, w) { actions.onPatternType("income") }
                            TypeSegment("برداشت", f.type == "expense", w.ExpenseBg, w.ExpenseBorder, w.ExpenseText, w) { actions.onPatternType("expense") }
                        }
                        FoundHint(SmsField.TYPE in f.found, w)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditableField("مبلغ", SmsField.AMOUNT, f.amount, SmsField.AMOUNT in f.found, w, Modifier.weight(1f), { actions.onPatternField(SmsField.AMOUNT, it) }, suffix = state.currencyLabel)
                    EditableField("مانده", SmsField.BALANCE, f.balance, SmsField.BALANCE in f.found, w, Modifier.weight(1f), { actions.onPatternField(SmsField.BALANCE, it) }, suffix = state.currencyLabel)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditableField("شماره/پسوند حساب", SmsField.ACCOUNT, f.account, SmsField.ACCOUNT in f.found, w, Modifier.weight(1f), { actions.onPatternField(SmsField.ACCOUNT, it) })
                    EditableField("تاریخ و ساعت", SmsField.DATE, f.date, SmsField.DATE in f.found, w, Modifier.weight(1f), { actions.onPatternField(SmsField.DATE, it) })
                }
                EditableField(
                    "شرح", null, f.description, false, w, Modifier.fillMaxWidth(), actions.onPatternDescription,
                    placeholder = "اختیاری — مثلاً قسط وام", hint = if (f.description.isEmpty()) "در پیامک پیدا نشد" else "اختیاری",
                )
            }
        }
        Row(Modifier.fillMaxWidth().n31TopRule(w.CardBorder).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            val enabled = f != null
            Row(
                Modifier.height(34.dp)
                    .then(if (enabled) Modifier.appButtonSurface(w.PurpleButton, RoundedCornerShape(11.25.dp)) else Modifier.alpha(0.45f).n31Box(w.PurpleButton, null, 11.25.dp))
                    .semantics { role = Role.Button }
                    .n31Tap(actions.onSubmitPattern).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Check, 15.dp, Color.White)
                Spacer(Modifier.width(5.6.dp))
                Text("ثبت و فعال‌سازی الگو", style = n31Style(11.5f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold))
            }
            Box(
                Modifier.height(34.dp).appButtonTonal(w.Label, RoundedCornerShape(11.25.dp)).semantics { role = Role.Button }
                    .n31Tap { actions.onPatternForm(false) }.padding(horizontal = 15.dp),
                contentAlignment = Alignment.Center,
            ) { Text("انصراف", style = n31Style(11.5f, w.Label, if (w.light) FontWeight.Medium else FontWeight.Bold)) }
        }
    }
}
