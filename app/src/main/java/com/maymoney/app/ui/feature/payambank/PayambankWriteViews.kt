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
 * نماهای نوشتنی «پیامبانک هوشمند» (فاز C، C-4b؛ `zq` در `067-inline.js`): زبانهٔ «الگوهای پیامک» (فرم تازهٔ N31 در
 * `PayambankN31Views.kt`؛ زبانهٔ «پردازش و تست پیامک» در N31 برداشته شد)، برگهٔ تمام‌صفحهٔ «انتخاب بانک» و پنجرهٔ `confirm` 004 «پاک‌سازی». اندازه‌ها CSS موبایل (rem = ۱۵px) و padding حاشیه‌دار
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
internal fun PayambankWritePalette.normal(): FontWeight = if (light) FontWeight.Medium else FontWeight.Normal

internal fun paraStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight, align: TextAlign = TextAlign.Start, mono: Boolean = false) = TextStyle(
    fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, textAlign = align,
    textDirection = TextDirection.Rtl, textMotion = WebMetrics.Motion,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/** بند چندخطی (`<p>`). */
@Composable
internal fun Para(text: String, size: Float, color: Color, weight: FontWeight, lineHeight: Float, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(amountText, modifier.webLineBox(size, lineHeight), style = paraStyle(size, lineHeight, amountColor, weight), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun Logo(bytes: ByteArray?, modifier: Modifier) {
    val bitmap = remember(bytes) { bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    if (bitmap != null) Image(bitmap, null, modifier, contentScale = ContentScale.Fit)
}

@Composable
internal fun TypeButton(label: String, active: Boolean, bg: Color, border: Color, text: Color, w: PayambankWritePalette, onClick: () -> Unit) {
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
        if (form.open) PatternFormN31(state, form, w, actions)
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
                "راهنما: برای شناسایی پیامک، الگوی ذخیره‌شدهٔ شما بر الگوی داخلی همان بانک اولویت دارد. برای افزودن یا تغییر الگو، فرم «ارسال الگوی جدید» را تکمیل و ذخیره کنید؛ افزودن پیامک دستی در «صندوق پیامک‌ها» به‌تنهایی الگو نمی‌سازد. نمونه‌های داخلی وارد صندوق پیامک یا تراکنش‌های شما نمی‌شوند و ممکن است همهٔ قالب‌های پیامک هر بانک را پوشش ندهند.",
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
