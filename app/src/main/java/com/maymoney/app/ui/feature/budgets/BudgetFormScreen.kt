package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.addtransaction.AccountPickerPalette
import com.maymoney.app.ui.feature.addtransaction.AccountPickerSheet
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPalette
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPanel
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * لایه‌های نوشتن صفحهٔ «بودجه‌بندی هوشمند» (فاز C، C-6) به ترتیب z: فرم `Dq`، انتخابگر سرفصل (`Mr` با «کل هزینه‌ها»؛ B51: در
 * WebView لایهٔ فرم با `z-index` ۷۰ روی انتخابگر `z-60` می‌افتد و انتخابگر دیده نمی‌شود، Native آن را روی فرم می‌کشد)، صفحه‌کلید
 * مبلغ 214 و پنجرهٔ مدل ۵۰-۳۰-۲۰.
 */
@Composable
internal fun BudgetOverlays(state: BudgetsUiState, actions: BudgetActions) {
    val p = BudgetFormPalette.forTheme(state.themeRaw)
    state.form?.let { BudgetForm(it, p, actions) }
    state.picker?.let { picker ->
        AccountPickerSheet(
            state = picker,
            onTab = actions.onPickerTab,
            onSearch = actions.onPickerSearch,
            onToggle = actions.onPickerToggle,
            onChoose = actions.onPickerChoose,
            onDismiss = actions.onClosePicker,
            palette = AccountPickerPalette.forTheme(state.themeRaw),
            subtitle = BudgetFormUiState.PICKER_SUBTITLE,
            special = { SpecialOption(state.specialSelected, p, actions.onPickerSpecial) },
            specialHeight = 63.9f,
            showAddButtons = false,
        )
    }
    state.keypad?.let { keypad ->
        CompositionLocalProvider(LocalWebTextMetrics provides true, LocalWebTabularDigits provides true) {
            AmountKeypadPanel(
                state = keypad,
                palette = AmountKeypadPalette.forTheme(state.themeRaw),
                onDigits = actions.onKeypadDigits,
                onBackspace = actions.onKeypadBackspace,
                onClear = actions.onKeypadClear,
                onConfirm = actions.onKeypadConfirm,
                onClose = actions.onKeypadClose,
            )
        }
    }
    if (state.modelOpen) BudgetModelDialog(p, actions)
}

@Composable
private fun Modifier.tapOnly(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** جعبه با زمینه، حاشیهٔ ۱ و گوشهٔ [radius]؛ [ring] حلقهٔ ۱dp بیرون حاشیه (`ring-1 ring-rose-500/30`). */
private fun Modifier.field(bg: Color, border: Color, radius: Dp, ring: Color? = null): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this
    if (ring != null) {
        m = m.drawBehind {
            val r = radius.toPx() + 1.dp.toPx()
            drawRoundRect(
                ring, topLeft = Offset(-1.dp.toPx(), -1.dp.toPx()),
                size = Size(size.width + 2.dp.toPx(), size.height + 2.dp.toPx()), cornerRadius = CornerRadius(r, r),
            )
        }
    }
    return m.clip(shape).background(bg).border(1.dp, border, shape)
}

private fun textStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start, ltr: Boolean = false, mono: Boolean = false) =
    TextStyle(
        fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, textAlign = align,
        textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        textMotion = WebMetrics.Motion,
        fontFeatureSettings = PROPORTIONAL_DIGITS,
    )

/** فرم تمام‌صفحه (`fixed inset-0 z-50 … hesabno-fullpage-layer`)؛ ابعاد از dump مرجع `budget-form-*`. */
@Composable
private fun BudgetForm(form: BudgetFormUiState, p: BudgetFormPalette, actions: BudgetActions) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) {
        Box(Modifier.fillMaxSize().background(p.Layer).tapOnly {}) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 7.5.dp).background(p.FormBg)) {
                FormHeader(form, p, actions.onCloseForm)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 18.75.dp, end = 18.75.dp, top = 18.75.dp),
                ) {
                    if (form.suggestions.isNotEmpty()) {
                        Suggestions(form.suggestions, p, actions.onSuggestion)
                        Spacer(Modifier.height(15.dp))
                    }
                    LineLabel("عنوان بودجه *", p)
                    TextInput(
                        value = form.title, onChange = actions.onTitle, placeholder = "مثلاً: بودجه سوپرمارکت شهریور، سقف بنزین...",
                        p = p, height = 36.8.dp, invalid = form.titleInvalid,
                    )
                    Spacer(Modifier.height(15.dp))
                    CategoryField(form, p, actions.onOpenPicker)
                    Spacer(Modifier.height(15.dp))
                    LineLabel("سقف مجاز بودجه (ریال) *", p)
                    LimitField(form, p, actions.onOpenKeypad)
                    Spacer(Modifier.height(15.dp))
                    PeriodBox(form, p, actions)
                    Spacer(Modifier.height(15.dp))
                    ThresholdBox(form, p, actions.onThreshold)
                    Spacer(Modifier.height(15.dp))
                    RolloverBox(form, p, actions.onRollover)
                    Spacer(Modifier.height(15.dp))
                    LineLabel("توضیحات (اختیاری)", p)
                    TextInput(
                        value = form.notes, onChange = actions.onNotes, placeholder = "مثلاً: رعایت اولویت خرید میوه و لبنیات...",
                        p = p, height = 36.8.dp, invalid = false,
                    )
                    Spacer(Modifier.height(15.dp))
                }
                Footer(form, p, actions.onSubmit)
            }
        }
    }
}

@Composable
private fun FormHeader(form: BudgetFormUiState, p: BudgetFormPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.HeaderBg)) {
        Row(Modifier.fillMaxWidth().height(67.dp).padding(horizontal = 18.75.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(37.dp).field(p.IconBoxBg, p.IconBoxBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.ChartPie, 20.dp, p.IconBoxIcon)
            }
            Spacer(Modifier.width(9.375.dp))
            Column {
                WebText(form.headerTitle, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                Spacer(Modifier.height(1.875.dp))
                WebText(BudgetFormUiState.SUBTITLE, 10f, p.Subtitle, p.PlainWeight, lineHeight = 15f)
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(33.dp).clip(CircleShape).background(p.CloseBg).tapOnly(onClose), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.X, 18.dp, p.CloseIcon)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
    }
}

/** «سرفصل‌های پیشنهادی بودجه:» و تراشه‌های `Tq` (اسکرول افقی، بریده در لبهٔ فرم). */
@Composable
private fun Suggestions(titles: List<String>, p: BudgetFormPalette, onSuggestion: (Int) -> Unit) {
    Row(Modifier.height(16.5.dp), verticalAlignment = Alignment.CenterVertically) {
        LucideIcon(Lucide.Sparkles, 13.dp, p.SuggestIcon)
        Spacer(Modifier.width(5.625.dp))
        WebText("سرفصل‌های پیشنهادی بودجه:", 11f, p.SuggestLabel, FontWeight.Bold, lineHeight = 16.5f)
    }
    Spacer(Modifier.height(5.625.dp))
    Row(
        Modifier.fillMaxWidth().height(37.3.dp).horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        titles.forEachIndexed { i, title ->
            Box(
                Modifier.height(29.8.dp).field(p.ChipBg, p.ChipBorder, 11.25.dp).tapOnly { onSuggestion(i) }.padding(horizontal = 10.375.dp),
                contentAlignment = Alignment.Center,
            ) { WebText(title, 11f, p.ChipText, FontWeight.Medium, lineHeight = 16.5f) }
        }
    }
}

/**
 * برچسب درون‌خطی (`label text-[11px] font-bold`) در جعبهٔ سطر ۲۲٫۵ والد (`line-height` ریشه): مرکز متن ۱۱٫۵ زیر بالای جعبه
 * (dump: برچسب ۳ زیر بالای بخش، ارتفاع ۱۷).
 */
@Composable
private fun LineLabel(text: String, p: BudgetFormPalette) {
    Box(Modifier.fillMaxWidth().height(22.5.dp)) {
        WebText(text, 11f, p.Label, FontWeight.Bold, lineHeight = 16.5f, modifier = Modifier.padding(top = 3.25.dp))
    }
}

@Composable
private fun TextInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    p: BudgetFormPalette,
    height: Dp,
    invalid: Boolean,
    center: Boolean = false,
    mono: Boolean = false,
    horizontalPadding: Dp = 13.125.dp,
    numeric: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val align = if (center) TextAlign.Center else TextAlign.Start
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = textStyle(12f, 16f, p.InputText, align = align, ltr = center, mono = mono),
        cursorBrush = SolidColor(FormSky),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = modifier.fillMaxWidth().height(height).field(p.InputBg, p.InputBorder, 11.25.dp, if (invalid) p.InvalidRing else null),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = horizontalPadding), contentAlignment = if (center) Alignment.Center else Alignment.CenterStart) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, style = textStyle(12f, 16f, p.Placeholder, p.PlainWeight, align = align), maxLines = 1, overflow = TextOverflow.Clip)
                }
                inner()
            }
        },
    )
}

private val FormSky = Color(0xFF00A6F4)

/** حاشیهٔ CSS بیرون padding است ولی `border` Compose درون جعبه کشیده می‌شود ⇒ padding جعبه‌های دوره/آستانه/Rollover + ۱ (هر جعبه مثل مرجع ۲dp بلندتر). */
private val CssBorder = 1.dp

/** «سرفصل تحت پوشش بودجه» (`Oo` با `accentColor: "sky"`). */
@Composable
private fun CategoryField(form: BudgetFormUiState, p: BudgetFormPalette, onClick: () -> Unit) {
    WebText("سرفصل تحت پوشش بودجه", 11.25f, p.Label, FontWeight.Medium, lineHeight = 15f)
    Spacer(Modifier.height(3.75.dp))
    Row(
        Modifier.fillMaxWidth().height(50.8.dp).field(p.SelectorBg, p.SelectorBorder, 15.dp).tapOnly(onClick).padding(horizontal = 13.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val picture = form.categoryPicture
        Box(
            Modifier.size(30.dp).field(p.SelectorIconBg, if (picture != null) p.SelectorPictureBorder else p.SelectorTagBorder, 11.25.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (picture != null) Text(picture, style = textStyle(15f, 22.5f, p.SelectorName, align = TextAlign.Center))
            else Text("🏷️", style = textStyle(11.25f, 15f, p.SelectorTag, align = TextAlign.Center))
        }
        Spacer(Modifier.width(9.375.dp))
        val label = form.categoryLabel
        if (label != null) {
            WebText(label, 11.25f, p.SelectorName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        } else {
            WebText(BudgetFormUiState.CATEGORY_PLACEHOLDER, 11.25f, p.SelectorPlaceholder, p.PlainWeight, lineHeight = 15f, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.width(9.375.dp))
        LucideIcon(Lucide.ChevronDown, 17.dp, p.Chevron)
    }
}

/** «سقف مجاز بودجه» (`text-sm font-mono font-bold text-right`)؛ لمس صفحه‌کلید مبلغ 214 را باز می‌کند. B50: حلقهٔ خطا. */
@Composable
private fun LimitField(form: BudgetFormUiState, p: BudgetFormPalette, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(40.8.dp)
            .field(p.InputBg, p.InputBorder, 11.25.dp, if (form.limitInvalid) p.InvalidRing else null)
            .tapOnly(onClick)
            .padding(horizontal = 13.125.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (form.limitText.isEmpty()) {
            Text("۰", style = textStyle(14f, 20f, p.Placeholder, FontWeight.Bold, mono = true), maxLines = 1)
        } else {
            Text(form.limitText, style = textStyle(14f, 20f, p.InputText, FontWeight.Bold, mono = true), maxLines = 1)
        }
    }
}

@Composable
private fun PeriodBox(form: BudgetFormUiState, p: BudgetFormPalette, actions: BudgetActions) {
    Column(Modifier.fillMaxWidth().field(p.BoxBg, p.BoxBorder, 15.dp).padding(CssBorder + 13.125.dp)) {
        Row(Modifier.height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Calendar, 14.dp, p.PeriodHeader)
            Spacer(Modifier.width(5.625.dp))
            WebText("دوره زمانی بودجه", 11.25f, p.PeriodHeader, FontWeight.Bold, lineHeight = 15f)
        }
        Spacer(Modifier.height(11.25.dp))
        Row(Modifier.fillMaxWidth().height(59.5.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            Column(Modifier.weight(1f)) {
                LineLabel("نوع دوره", p)
                Select(form.periodLabel, BudgetFormUiState.PERIOD_LABELS.entries.map { it.key to it.value }, p, bold = false, onSelect = actions.onPeriod)
            }
            if (form.period == "monthly") {
                Column(Modifier.weight(1f)) {
                    LineLabel("ماه شمسی", p)
                    Select(
                        form.monthLabel,
                        BudgetFormUiState.MONTHS.mapIndexed { i, name -> (i + 1).toString().padStart(2, '0') to name },
                        p, bold = true, onSelect = actions.onMonth,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                LineLabel("سال", p)
                TextInput(
                    value = form.year, onChange = actions.onYear, placeholder = "", p = p, height = 33.dp, invalid = false,
                    center = true, mono = true, horizontalPadding = 9.375.dp, numeric = true,
                )
            }
            if (form.period != "monthly") Spacer(Modifier.weight(1f))
        }
    }
}

/** `<select>` با فلش پیش‌فرض Chromium در چپ؛ لمس فهرست گزینه‌ها را باز می‌کند. */
@Composable
private fun Select(label: String, options: List<Pair<String, String>>, p: BudgetFormPalette, bold: Boolean, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.fillMaxWidth().height(37.dp).field(p.SelectBg, p.SelectBorder, 11.25.dp).tapOnly { open = true }.padding(horizontal = 9.375.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(label, style = textStyle(12f, 16f, p.SelectText, if (bold) FontWeight.Bold else FontWeight.Normal), maxLines = 1)
            Canvas(Modifier.align(Alignment.CenterEnd).offset(x = 6.4.dp).size(9.dp, 5.5.dp)) {
                val path = Path().apply {
                    moveTo(1.dp.toPx(), 1.dp.toPx())
                    lineTo(size.width / 2f, size.height - 1.dp.toPx())
                    lineTo(size.width - 1.dp.toPx(), 1.dp.toPx())
                }
                drawPath(path, p.SelectText, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text, style = textStyle(12f, 16f, Color(0xFF0F172A))) },
                    onClick = {
                        open = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@Composable
private fun ThresholdBox(form: BudgetFormUiState, p: BudgetFormPalette, onThreshold: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().field(p.BoxBg, p.BoxBorder, 15.dp).padding(CssBorder + 13.125.dp)) {
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.TriangleAlert, 14.dp, p.AmberIcon)
            Spacer(Modifier.width(5.625.dp))
            WebText("آستانه هشدار مصرف:", 11.25f, p.ThresholdLabel, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.weight(1f))
            WebText(form.thresholdText, 11.25f, p.AmberValue, FontWeight.Bold, lineHeight = 15f, mono = true)
        }
        Spacer(Modifier.height(7.5.dp))
        RangeSlider(form.threshold, onThreshold)
        Spacer(Modifier.height(8.5.dp))
        Text(
            text = buildAnnotatedString {
                append("هنگامی که مخارج به ")
                withStyle(SpanStyle(color = p.DescriptionNumber, fontFeatureSettings = PROPORTIONAL_DIGITS)) { append(form.thresholdNumber) }
                append(" درصد سقف تعیین‌شده برسد، رنگ کارت به هشدار زرد تغییر می‌یابد.")
            },
            modifier = Modifier.fillMaxWidth().webLineBox(10f, 15f),
            style = textStyle(10f, 15f, p.Description, p.PlainWeight),
        )
    }
}

/**
 * `<input type=range min=50 max=95 step=5>` با `accent-sky-500` در صفحهٔ راست‌به‌چپ: کمینه سمت راست؛ شیار ۸ (حاشیهٔ ۱ خاکستری)،
 * بخش پرشده از دستگیره تا راست آبی، بقیه خاکستری تیره؛ دستگیرهٔ دایرهٔ ۱۶ آبی. لمس یا کشیدن مقدار را عوض می‌کند.
 */
@Composable
private fun RangeSlider(value: Long, onChange: (Long) -> Unit) {
    val min = 50f
    val max = 95f
    BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp)) {
        val widthPx = constraints.maxWidth.toFloat()
        fun valueAt(x: Float, thumb: Float): Long {
            val usable = (widthPx - thumb).coerceAtLeast(1f)
            val fromRight = ((widthPx - thumb / 2f) - x) / usable
            return (min + fromRight.coerceIn(0f, 1f) * (max - min)).toLong()
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { onChange(valueAt(it.x, 16.dp.toPx())) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> onChange(valueAt(change.position.x, 16.dp.toPx())) } },
        ) {
            val thumb = 16.dp.toPx()
            val f = ((value.toFloat() - min) / (max - min)).coerceIn(0f, 1f)
            val cx = size.width - thumb / 2f - f * (size.width - thumb)
            val track = 8.dp.toPx()
            val top = (size.height - track) / 2f
            val r = CornerRadius(track / 2f, track / 2f)
            drawRoundRect(BudgetFormPalette.TrackBorder, Offset(0f, top), Size(size.width, track), r)
            val inset = 1.dp.toPx()
            val inner = CornerRadius(track / 2f - inset, track / 2f - inset)
            drawRoundRect(BudgetFormPalette.TrackOff, Offset(inset, top + inset), Size(size.width - 2 * inset, track - 2 * inset), inner)
            drawRoundRect(BudgetFormPalette.Accent, Offset(cx, top + inset), Size(size.width - inset - cx, track - 2 * inset), inner)
            drawCircle(BudgetFormPalette.Accent, thumb / 2f, Offset(cx, size.height / 2f))
        }
    }
}

@Composable
private fun RolloverBox(form: BudgetFormUiState, p: BudgetFormPalette, onRollover: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().field(p.BoxBg, p.BoxBorder, 15.dp).padding(CssBorder + 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            WebText("انتقال مانده/مازاد به ماه بعد (Rollover)", 11.25f, p.RollTitle, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.height(1.875.dp))
            WebText("در صورت صرفه‌جویی، مانده ذخیره به بودجه ماه بعد اضافه شود", 10f, p.RollDescription, p.PlainWeight, lineHeight = 15f)
        }
        Box(Modifier.size(15.dp).tapOnly { onRollover(!form.rollover) }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(13.dp)) {
                val r = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                if (form.rollover) {
                    drawRoundRect(BudgetFormPalette.Accent, cornerRadius = r)
                    val path = Path().apply {
                        moveTo(size.width * 0.22f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.72f)
                        lineTo(size.width * 0.80f, size.height * 0.30f)
                    }
                    drawPath(path, BudgetFormPalette.CheckMark, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter))
                } else {
                    drawRoundRect(p.CheckboxBorder, cornerRadius = r)
                    val inset = 1.dp.toPx()
                    drawRoundRect(p.CheckboxFill, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset), CornerRadius(1.dp.toPx(), 1.dp.toPx()))
                }
            }
        }
    }
}

@Composable
private fun Footer(form: BudgetFormUiState, p: BudgetFormPalette, onSubmit: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.FooterBg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.FooterBorder))
        Box(Modifier.fillMaxWidth().padding(start = 18.75.dp, end = 18.75.dp, top = 11.25.dp, bottom = 15.dp)) {
            var button = Modifier.fillMaxWidth().height(37.5.dp)
            p.ButtonShadow?.let { button = button.shadow(10.dp, RoundedCornerShape(15.dp), ambientColor = it, spotColor = it) }
            Box(
                button
                    .clip(RoundedCornerShape(15.dp))
                    // `bg-gradient-to-r from-sky-500 to-sky-600`: «to right» فیزیکی است.
                    .drawBehind { drawRect(Brush.horizontalGradient(listOf(BudgetFormPalette.ButtonFrom, BudgetFormPalette.ButtonTo))) }
                    .tapOnly(onSubmit),
                contentAlignment = Alignment.Center,
            ) { WebText(form.submitLabel, 11.25f, Color.White, FontWeight.Black, lineHeight = 15f) }
        }
    }
}

/** ردیف «🌐 کل هزینه‌ها (سقف کلی ماهانه)» انتخابگر (`specialOption`، `px-4 pt-2.5`، دکمهٔ ۵۴٫۵). */
@Composable
private fun SpecialOption(selected: Boolean, p: BudgetFormPalette, onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().background(LocalPickerPanel(p)).padding(start = 15.dp, end = 15.dp, top = 9.375.dp)) {
        Row(
            Modifier.fillMaxWidth().height(54.5.dp)
                .field(if (selected) p.SpecialBg else p.SpecialIdleBg, if (selected) p.SpecialBorder else p.SpecialIdleBorder, 15.dp)
                .tapOnly(onClick)
                .padding(horizontal = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(33.75.dp).clip(RoundedCornerShape(11.25.dp)).background(p.SpecialIconBg), contentAlignment = Alignment.Center) {
                Text("🌐", style = textStyle(16.875f, 26.25f, p.SpecialLabel, align = TextAlign.Center))
            }
            Spacer(Modifier.width(11.25.dp))
            Column(Modifier.weight(1f)) {
                WebText(BudgetFormUiState.ALL_EXPENSES_LABEL, 11.25f, if (selected) p.SpecialLabel else p.SpecialIdleLabel, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(1.875.dp))
                WebText(BudgetFormUiState.SPECIAL_DESCRIPTION, 10f, p.SpecialDescription, p.PlainWeight, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
            if (selected) {
                Spacer(Modifier.width(11.25.dp))
                Box(Modifier.size(22.5.dp).clip(CircleShape).background(p.SpecialCheckBg), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Check, 14.dp, p.SpecialCheck, strokeWidth = 3f)
                }
            }
        }
    }
}

/** زمینهٔ برگهٔ انتخابگر پشت ردیف ویژه (همان `bg-stone-900` انتخابگر). */
private fun LocalPickerPanel(p: BudgetFormPalette): Color = if (p.dark) Color(0xFF181B20) else Color(0xFFEEF3F6)

/** پنجرهٔ وسط‌صفحهٔ «مدل استاندارد بودجه ۵۰-۳۰-۲۰» (`z`)؛ ۳۶۰×۲۸۷ در وسط. */
@Composable
private fun BudgetModelDialog(p: BudgetFormPalette, actions: BudgetActions) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) {
        Box(Modifier.fillMaxSize().background(p.Scrim).tapOnly {}.padding(15.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier.width(360.dp).field(p.DialogBg, p.DialogBorder, 22.5.dp).tapOnly {}.padding(18.75.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.Sparkles, 20.dp, p.DialogIcon)
                    Spacer(Modifier.width(7.5.dp))
                    WebText("مدل استاندارد بودجه \u2066۵۰-۳۰-۲۰\u2069", 13.125f, p.DialogTitle, FontWeight.Black, lineHeight = 18.75f, mono = true)
                }
                Spacer(Modifier.height(15.dp))
                Text(
                    "این مدل یکی از معتبرترین روش‌های بودجه‌بندی مالی در دنیاست:",
                    modifier = Modifier.fillMaxWidth().webLineBox(11.25f, 18.28125f),
                    style = textStyle(11.25f, 18.28125f, p.DialogText, p.PlainWeight),
                )
                Spacer(Modifier.height(15.dp))
                ModelRow("۵۰", "نیازها:", "خوراک، مسکن، قبوض، حمل‌ونقل و خریدهای اساسی", p.Needs, p)
                Spacer(Modifier.height(7.5.dp))
                ModelRow("۳۰", "خواسته‌ها:", "رستوران، کافه، پوشاک، تفریح، مسافرت و سرگرمی", p.Wants, p)
                Spacer(Modifier.height(7.5.dp))
                ModelRow("۲۰", "پس‌انداز:", "صندوق طلا، سرمایه‌گذاری و تسویه زودتر تسهیلات", p.Savings, p)
                Spacer(Modifier.height(15.dp + 7.5.dp))
                Row(Modifier.fillMaxWidth().height(30.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.End)) {
                    Box(
                        Modifier.fillMaxHeight().appButtonTonal(p.CancelText, RoundedCornerShape(11.25.dp)).tapOnly(actions.onCloseModel).padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) { WebText("انصراف", 11.25f, p.CancelText, FontWeight.Bold, lineHeight = 15f) }
                    Box(
                        Modifier.fillMaxHeight().appButtonSurface(p.ApplyBg, RoundedCornerShape(11.25.dp)).tapOnly(actions.onApplyModel).padding(horizontal = 15.dp),
                        contentAlignment = Alignment.Center,
                    ) { WebText("تولید و اعمال خودکار", 11.25f, Color.White, FontWeight.Black, lineHeight = 15f) }
                }
            }
        }
    }
}

/** ردیف مدل: «۵۰٪ نیازها:» (رقم در span جدای `font-mono` با dir=ltr ⇒ «٪» سمت چپ رقم) و شرح. */
@Composable
private fun ModelRow(percent: String, label: String, text: String, color: Color, p: BudgetFormPalette) {
    Row(
        Modifier.fillMaxWidth().height(37.3.dp).field(p.RowBg, p.RowBorder, 11.25.dp).padding(horizontal = 9.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText("\u2066$percent\u2069٪ $label", 11f, color, FontWeight.Bold, lineHeight = 16.5f, mono = true)
        Spacer(Modifier.width(7.5.dp))
        WebText(text, 11f, p.RowText, p.PlainWeight, lineHeight = 16.5f, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}
