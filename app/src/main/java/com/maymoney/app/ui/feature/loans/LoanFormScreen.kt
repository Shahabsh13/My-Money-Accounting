package com.maymoney.app.ui.feature.loans

import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/** کنش‌های فرم وام (C-5b)؛ هر کدام به [LoansViewModel]. */
data class LoanFormActions(
    val close: () -> Unit = {},
    val name: (String) -> Unit = {},
    val count: (String) -> Unit = {},
    val description: (String) -> Unit = {},
    val note: (String) -> Unit = {},
    val toggleIcons: () -> Unit = {},
    val icon: (String) -> Unit = {},
    val toggleSpent: () -> Unit = {},
    val confirmSpent: () -> Unit = {},
    val dismissSpent: () -> Unit = {},
    val toggleDown: () -> Unit = {},
    val toggleFee: () -> Unit = {},
    val toggleLottery: () -> Unit = {},
    val togglePeriods: () -> Unit = {},
    val period: (Int) -> Unit = {},
    /** «down»، «lottery»، «destination»، «fee». */
    val picker: (String) -> Unit = {},
    /** «receive»، «lottery»، «firstDue». */
    val shiftDate: (String, Int) -> Unit = { _, _ -> },
    val openDate: (String) -> Unit = {},
    /** «principal»، «down»، «fee»، «installment». */
    val keypad: (String) -> Unit = {},
    val submit: () -> Unit = {},
) {
    companion object {
        fun of(vm: LoansViewModel) = LoanFormActions(
            close = vm::closeForm, name = vm::formName, count = vm::formCount, description = vm::formDescription, note = vm::formNote,
            toggleIcons = vm::formToggleIcons, icon = vm::formIcon, toggleSpent = vm::formToggleSpent, confirmSpent = vm::formConfirmSpent,
            dismissSpent = vm::formDismissSpent, toggleDown = vm::formToggleDown, toggleFee = vm::formToggleFee,
            toggleLottery = vm::formToggleLottery, togglePeriods = vm::formTogglePeriods, period = vm::formPeriod, picker = vm::formOpenPicker,
            shiftDate = vm::formShiftDate, openDate = vm::formOpenDate, keypad = vm::formOpenKeypad, submit = vm::formSubmit,
        )
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** جعبه با زمینه، حاشیهٔ ۱ (CSS بیرون padding، Compose درون جعبه) و حلقهٔ اختیاری ۱dp بیرون (`ring-1`). */
private fun Modifier.box(bg: Color, border: Color?, radius: Float, ring: Color? = null, borderWidth: Dp = 1.dp): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    var m = this
    if (ring != null) {
        m = m.drawBehind {
            val r = radius.dp.toPx() + 1.dp.toPx()
            drawRoundRect(ring, topLeft = Offset(-1.dp.toPx(), -1.dp.toPx()), size = Size(size.width + 2.dp.toPx(), size.height + 2.dp.toPx()), cornerRadius = CornerRadius(r, r))
        }
    }
    m = m.clip(shape).background(bg)
    return if (border != null) m.border(borderWidth, border, shape) else m
}

private fun style(size: Float, line: Float, color: Color, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start, ltr: Boolean = false, mono: Boolean = false) =
    TextStyle(
        fontFamily = Vazirmatn, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, color = color, textAlign = align,
        textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        textMotion = WebMetrics.Motion, fontFeatureSettings = PROPORTIONAL_DIGITS,
    )

/**
 * فرم تمام‌صفحهٔ «ثبت وام جدید» / «ثبت قسط جدید» / ویرایش (`_q`، `fixed inset-0 z-50 … hesabno-fullpage-layer`): سربرگ با آیکون و
 * عنوان نوع، بخش‌های مشخصات، پیش‌پرداخت، قرعه‌کشی، حساب بانکی و اقساط، دکمهٔ چسبان پایین و پنجرهٔ «توجه حسابداری». ابعاد از dump
 * مرجع `loan-form-*` (۳۹۳×۸۷۳).
 */
@Composable
fun LoanFormPage(form: LoanFormUi, themeRaw: String?, actions: LoanFormActions, overlaysOpen: Boolean) {
    val p = LoanFormPalette.forTheme(themeRaw)
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) {
        BackHandler(enabled = !overlaysOpen && !form.spentDialog) { actions.close() }
        // لایه لمس‌ها را از صفحهٔ زیرین می‌گیرد بی آنکه معناشناسی فرم را در یک گره ادغام کند (clickable ادغام می‌کرد).
        Box(Modifier.fillMaxSize().background(p.Layer).pointerInput(Unit) { detectTapGestures { } }) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).padding(top = 7.5.dp).background(p.Panel)) {
                Header(form, p, actions.close)
                Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(15.dp)) {
                    form.error?.let {
                        ErrorBanner(it, p)
                        Spacer(Modifier.height(18.75.dp))
                    }
                    Details(form, p, actions)
                    form.down?.let {
                        Spacer(Modifier.height(18.75.dp))
                        DownSection(it, form, p, actions)
                    }
                    form.lottery?.let {
                        Spacer(Modifier.height(18.75.dp))
                        LotterySection(it, p, actions)
                    }
                    form.bank?.let {
                        Spacer(Modifier.height(18.75.dp))
                        BankSection(it, form, p, actions)
                    }
                    Spacer(Modifier.height(18.75.dp))
                    Installments(form, p, actions)
                    Spacer(Modifier.height(18.75.dp + 45.dp))
                }
                Footer(form, p, actions.submit)
            }
            if (form.spentDialog) {
                BackHandler { actions.dismissSpent() }
                SpentDialog(p, actions.confirmSpent)
            }
        }
    }
}

@Composable
private fun Header(form: LoanFormUi, p: LoanFormPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.HeaderBg)) {
        Row(Modifier.fillMaxWidth().height(67.5.dp).padding(horizontal = 18.75.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(37.5.dp).box(p.HeaderIconBg, p.HeaderIconBorder, 15f), contentAlignment = Alignment.Center) {
                Text(form.icon, style = style(22.5f, 30f, p.Title, align = TextAlign.Center))
            }
            Spacer(Modifier.width(11.25.dp))
            WebText(form.title, 15f, p.Title, FontWeight.Bold, lineHeight = 22.5f, modifier = Modifier.weight(1f))
            Box(
                Modifier.size(33.dp).clip(RoundedCornerShape(11.25.dp)).background(p.CloseBg).clickable(onClick = onClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
    }
}

@Composable
private fun ErrorBanner(text: String, p: LoanFormPalette) {
    Row(
        Modifier.fillMaxWidth().height(46.3.dp).box(p.ErrorBg, p.ErrorBorder, 15f).padding(horizontal = 14.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(Lucide.CircleAlert, 18.dp, p.ErrorIcon)
        Spacer(Modifier.width(9.375.dp))
        WebText(text, 11.25f, p.ErrorText, lineHeight = 15f)
    }
}

/** سربرگ بخش (`border-b pb-2`، نقطهٔ ۷٫۵، ۲۳٫۵). */
@Composable
private fun SectionHeader(text: String, dot: Color, p: LoanFormPalette) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.5.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(7.5.dp))
            WebText(text, 11.25f, p.Section, p.SectionWeight, lineHeight = 15f)
        }
        Spacer(Modifier.height(7.5.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
    }
}

/** برچسب فیلد (`text-xs font-medium`، آیکون ۱۳ و فاصلهٔ ۵٫۶۲۵) و خلاصهٔ مبلغ `font-mono` ۱۱px در چپ (سطر ۱۶٫۵). */
@Composable
private fun FieldLabel(
    text: String,
    p: LoanFormPalette,
    icon: Lucide? = null,
    iconColor: Color = p.LabelIcon,
    dollar: Boolean = false,
    summary: String? = null,
    summaryColor: Color = p.Summary,
    color: Color = p.Label,
) {
    Row(Modifier.fillMaxWidth().height(if (summary != null) 16.5.dp else 15.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            LucideIcon(icon, 13.dp, iconColor)
            Spacer(Modifier.width(5.625.dp))
        }
        if (dollar) {
            WebText("$", 11.25f, p.Dollar, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.width(5.625.dp))
        }
        WebText(text, 11.25f, color, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.weight(1f))
        if (summary != null) WebText(summary, 11f, summaryColor, lineHeight = 16.5f, mono = true)
    }
}

/** ورودی متنی (`rounded-2xl px-4 py-2.5 text-sm`، ۴۰٫۸). */
@Composable
private fun TextInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    p: LoanFormPalette,
    invalid: Boolean = false,
    height: Dp = 40.8.dp,
    size: Float = 14f,
    line: Float = 20f,
    center: Boolean = false,
    numeric: Boolean = false,
) {
    val align = if (center) TextAlign.Center else TextAlign.Start
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = style(size, line, p.InputText, align = align, ltr = center, mono = center),
        cursorBrush = SolidColor(p.InputText),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth().height(height).box(p.InputBg, p.InputBorder, 15f, if (invalid) p.InvalidRing else null),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 15.dp), contentAlignment = if (center) Alignment.Center else Alignment.CenterStart) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, style = style(size, line, p.Placeholder, align = align, ltr = center), maxLines = 1, overflow = TextOverflow.Clip)
                }
                inner()
            }
        },
    )
}

/**
 * ورودی مبلغ (`dir=ltr font-mono`، واحد «ریال» در راست) که صفحه‌کلید مبلغ 214 را باز می‌کند. [sub] ورودی جعبهٔ فرعی
 * (`rounded-xl py-2`، ۳۷).
 */
@Composable
private fun AmountInput(text: String, placeholder: String, currency: String, p: LoanFormPalette, invalid: Boolean, sub: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(if (sub) 37.dp else 40.8.dp)
            .box(p.InputBg, if (sub) p.SubInputBorder else p.InputBorder, if (sub) 11.25f else 15f, if (invalid) p.InvalidRing else null)
            .clickable(onClick = onClick).semantics { contentDescription = placeholder },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize().padding(start = 15.dp, end = 45.dp), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) WebText(placeholder, 14f, p.Placeholder, lineHeight = 20f, ltr = true, mono = true)
                else WebText(text, 14f, p.InputText, lineHeight = 20f, ltr = true, mono = true)
            }
            Box(Modifier.fillMaxSize().padding(end = 15.dp), contentAlignment = Alignment.CenterEnd) {
                WebText(currency, 11.25f, p.Currency, p.PlainWeight, lineHeight = 15f)
            }
        }
    }
}

/** جعبهٔ تاریخ `B0` (۵۳٫۸، `rounded-2xl p-3`): تقویم و برچسب، روز قبل (›) و روز بعد (‹، خاموش در سقف امروز). */
@Composable
private fun DateBox(date: LoanFormDateUi, p: LoanFormPalette, onOpen: () -> Unit, onShift: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(53.8.dp).box(p.DateBg, p.DateBorder, 15f).clickable(onClick = onOpen).padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).padding(start = 3.75.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            LucideIcon(Lucide.Calendar, 18.dp, p.DateIcon)
            WebText(date.label, 11.25f, p.DateText, FontWeight.Bold, lineHeight = 15f, mono = true)
        }
        Row(Modifier.padding(end = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            Box(
                Modifier.size(29.3.dp).box(p.StepBg, null, 7.5f).clickable { onShift(-1) }.semantics { contentDescription = "روز قبل" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronRight, 18.dp, p.StepIcon) }
            Box(
                Modifier.size(29.3.dp).clip(RoundedCornerShape(7.5.dp))
                    .then(if (date.canNext) Modifier.background(p.StepBg).clickable { onShift(1) } else Modifier)
                    .semantics { contentDescription = "روز بعد" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronLeft, 18.dp, if (date.canNext) p.StepIcon else p.StepOff) }
        }
    }
}

/** کادر کلید (`p-3 rounded-2xl border`، کادر تیک ۱۸٫۸ با حاشیهٔ ۲). */
@Composable
private fun ToggleBox(
    on: Boolean,
    p: LoanFormPalette,
    onBg: Color,
    onBorder: Color,
    onText: Color,
    checkBg: Color,
    checkColor: Color,
    icon: @Composable (Boolean) -> Unit,
    title: String,
    sub: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(if (sub != null) 56.4.dp else 43.3.dp)
            .box(if (on) onBg else p.ToggleBg, if (on) onBorder else p.ToggleBorder, 15f).tap(onClick).padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon(on)
        Spacer(Modifier.width(9.375.dp))
        Column(Modifier.weight(1f)) {
            WebText(title, 11.25f, if (on) onText else p.ToggleText, FontWeight.Bold, lineHeight = 15f)
            if (sub != null) {
                Spacer(Modifier.height(1.875.dp))
                WebText(sub, 10f, p.ToggleSub, p.PlainWeight, lineHeight = 15f)
            }
        }
        Spacer(Modifier.width(9.375.dp))
        Box(
            Modifier.size(18.8.dp).then(if (on) Modifier.box(checkBg, null, 7.5f) else Modifier.box(Color.Transparent, p.CheckBorder, 7.5f, borderWidth = 2.dp)),
            contentAlignment = Alignment.Center,
        ) { if (on) LucideIcon(Lucide.Check, 14.dp, checkColor, strokeWidth = 3f) }
    }
}

/** جعبهٔ انتخاب حساب `Oo` (برچسب ۱۵ + ۳٫۷۵، دکمهٔ ۵۰٫۸). */
@Composable
private fun AccountField(label: String, account: LoanAccountUi, p: LoanFormPalette, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(15.dp), contentAlignment = Alignment.CenterStart) {
        WebText(label, 11.25f, p.OoLabel, FontWeight.Medium, lineHeight = 15f)
    }
    Spacer(Modifier.height(3.75.dp))
    Row(
        Modifier.fillMaxWidth().height(50.8.dp).box(p.OoBg, p.OoBorder, 15f).tap(onClick).padding(horizontal = 14.125.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).box(p.OoTagBg, p.OoTagBorder, 11.25f), contentAlignment = Alignment.Center) {
            val picture = account.picture
            if (picture != null) Text(picture, style = style(15f, 22.5f, p.OoName, align = TextAlign.Center))
            else Text("🏷️", style = style(11.25f, 15f, p.OoTagText, p.PlainWeight, TextAlign.Center))
        }
        Spacer(Modifier.width(9.375.dp))
        val name = account.name
        if (name != null) WebText(name, 11.25f, p.OoName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        else WebText(account.placeholder, 11.25f, p.OoPlaceholder, lineHeight = 15f, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(9.375.dp))
        LucideIcon(Lucide.ChevronDown, 17.dp, p.OoChevron)
    }
}

/** جعبهٔ فرعی (`space-y-3 p-3.5 rounded-2xl`؛ padding CSS + ۱ برای حاشیهٔ درون جعبه). */
@Composable
private fun SubBox(p: LoanFormPalette, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().box(p.SubBg, p.SubBorder, 15f).padding(14.125.dp), content = content)
}

// ── بخش‌ها ────────────────────────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun Details(form: LoanFormUi, p: LoanFormPalette, actions: LoanFormActions) {
    SectionHeader(form.detailsTitle, p.DotEmerald, p)
    Spacer(Modifier.height(11.25.dp))
    FieldLabel(form.nameLabel, p, icon = Lucide.Pencil)
    Spacer(Modifier.height(5.625.dp))
    TextInput(form.name, actions.name, form.namePlaceholder, p, invalid = form.nameInvalid)
    Spacer(Modifier.height(11.25.dp))
    // «آیکون نمایش:»
    Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
        WebText("آیکون نمایش:", 11.25f, p.Label, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.weight(1f))
        WebText(if (form.iconsOpen) "بستن آیکون‌ها" else "تغییر آیکون", 11.25f, p.IconChange, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.tap(actions.toggleIcons))
    }
    Spacer(Modifier.height(5.625.dp))
    Row(Modifier.fillMaxWidth().height(41.3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(41.3.dp).box(p.IconBoxBg, p.IconBoxBorder, 15f), contentAlignment = Alignment.Center) {
            Text(form.icon, style = style(22.5f, 30f, p.InputText, align = TextAlign.Center))
        }
        Spacer(Modifier.width(7.5.dp))
        WebText("آیکون انتخابی برای نمایش در لیست و گزارش‌ها", 11.25f, p.IconHint, p.PlainWeight, lineHeight = 15f)
    }
    if (form.iconsOpen) {
        Spacer(Modifier.height(5.625.dp))
        IconGrid(form.icons, p, actions.icon)
    }
    Spacer(Modifier.height(11.25.dp))
    FieldLabel(form.principalLabel, p, dollar = true, summary = form.principalSummary)
    Spacer(Modifier.height(5.625.dp))
    AmountInput(form.principalText, "مثلاً ۵۰,۰۰۰,۰۰۰", form.currency, p, form.principalInvalid) { actions.keypad("principal") }
    Spacer(Modifier.height(11.25.dp))
    FieldLabel(form.receiveLabel, p, icon = Lucide.CalendarDays)
    Spacer(Modifier.height(5.625.dp))
    DateBox(form.receiveDate, p, { actions.openDate("receive") }) { actions.shiftDate("receive", it) }
}

/** شبکهٔ آیکون‌ها (`grid grid-cols-5 gap-2 p-2`). */
@Composable
private fun IconGrid(icons: List<LoanFormIconUi>, p: LoanFormPalette, onIcon: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().box(p.IconGridBg, p.IconGridBorder, 15f).padding(8.5.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
        icons.chunked(5).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                row.forEach { item ->
                    Column(
                        Modifier.weight(1f).box(if (item.selected) p.IconCellOnBg else p.IconCellBg, if (item.selected) p.IconCellOnBorder else null, 11.25f)
                            .tap { onIcon(item.icon) }.padding(7.5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.75.dp),
                    ) {
                        Text(item.icon, style = style(18.75f, 26.25f, p.InputText, align = TextAlign.Center))
                        WebText(item.label, 9f, p.IconCellText, lineHeight = 13.5f, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DownSection(down: LoanFormDownUi, form: LoanFormUi, p: LoanFormPalette, actions: LoanFormActions) {
    Spacer(Modifier.height(7.5.dp))
    SectionHeader("پیش‌پرداخت نقدی اولیه", p.DotPurple, p)
    Spacer(Modifier.height(11.25.dp))
    ToggleBox(
        down.on, p, p.PurpleBg, p.PurpleBorder, p.PurpleText, p.PurpleCheckBg, Color.White,
        icon = { on -> LucideIcon(Lucide.ShoppingBag, 16.dp, if (on) p.PurpleIcon else p.ToggleIcon) },
        title = "این خرید دارای پیش‌پرداخت نقدی اولیه است", onClick = actions.toggleDown,
    )
    if (down.on) {
        Spacer(Modifier.height(11.25.dp))
        SubBox(p) {
            FieldLabel("مبلغ پیش‌پرداخت نقدی:", p, summary = down.summary, summaryColor = p.DownSummary, color = p.SubLabel)
            Spacer(Modifier.height(5.625.dp))
            AmountInput(down.text, "مثلاً ۳,۰۰۰,۰۰۰", form.currency, p, down.invalid, sub = true) { actions.keypad("down") }
            Spacer(Modifier.height(11.25.dp))
            AccountField("حساب کسر پیش‌پرداخت نقدی:", down.account, p) { actions.picker("down") }
            down.financed?.let {
                Spacer(Modifier.height(11.25.dp))
                Row(
                    Modifier.fillMaxWidth().height(35.8.dp).box(p.FinancedBg, p.FinancedBorder, 11.25f).padding(horizontal = 10.375.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText("مانده قابل تقسیط:", 11.25f, p.FinancedText, lineHeight = 15f, modifier = Modifier.weight(1f))
                    WebText(it, 11.25f, p.FinancedValue, FontWeight.Bold, lineHeight = 15f, mono = true)
                }
            }
        }
    }
}

@Composable
private fun LotterySection(lottery: LoanFormLotteryUi, p: LoanFormPalette, actions: LoanFormActions) {
    Spacer(Modifier.height(7.5.dp))
    SectionHeader("وضعیت و نوبت قرعه‌کشی", p.DotAmber, p)
    Spacer(Modifier.height(11.25.dp))
    FieldLabel("توضیح نوبت دریافت (اختیاری):", p, icon = Lucide.Ticket, iconColor = p.AmberIcon)
    Spacer(Modifier.height(5.625.dp))
    TextInput(lottery.note, actions.note, "مثلاً نوبت سوم، مهرماه ۱۴۰۵، نوبت اول به اسم من...", p, height = 36.8.dp, size = 12f, line = 16f)
    Spacer(Modifier.height(11.25.dp))
    ToggleBox(
        lottery.on, p, p.AmberBg, p.AmberBorder, p.AmberText, p.AmberCheckBg, p.AmberCheck,
        icon = { on -> LucideIcon(Lucide.Gift, 16.dp, if (on) p.AmberIcon else p.ToggleIcon) },
        title = "کل مبلغ قرعه‌کشی تا کنون دریافت شده است", onClick = actions.toggleLottery,
    )
    if (lottery.on) {
        Spacer(Modifier.height(11.25.dp))
        SubBox(p) {
            AccountField("حساب واریز مبلغ قرعه‌کشی:", lottery.account, p) { actions.picker("lottery") }
            Spacer(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(22.5.dp)) {
                Box(Modifier.padding(top = 2.dp).height(18.dp), contentAlignment = Alignment.CenterStart) {
                    WebText("تاریخ دریافت وجه قرعه‌کشی:", 11.25f, p.SubLabel, FontWeight.Medium, lineHeight = 15f)
                }
            }
            DateBox(lottery.date, p, { actions.openDate("lottery") }) { actions.shiftDate("lottery", it) }
        }
    }
}

@Composable
private fun BankSection(bank: LoanFormBankUi, form: LoanFormUi, p: LoanFormPalette, actions: LoanFormActions) {
    Spacer(Modifier.height(7.5.dp))
    SectionHeader("حساب بانکی و وضعیت واریز", p.DotSky, p)
    Spacer(Modifier.height(11.25.dp))
    ToggleBox(
        bank.spent, p, p.RoseBg, p.RoseBorder, p.RoseText, p.RoseCheckBg, Color.White,
        icon = { on -> LucideIcon(Lucide.Building2, 16.dp, if (on) p.RoseIcon else p.ToggleIcon) },
        title = "مبلغ وام قبلاً خرج شده است (مانده اول دوره تسهیلات)",
        sub = "در این حالت واریزی جدیدی به حساب‌های بانکی شما منظور نخواهد شد.",
        onClick = actions.toggleSpent,
    )
    bank.destination?.let {
        Spacer(Modifier.height(11.25.dp))
        AccountField("حساب واریز مبلغ وام (بانک دریافت‌کننده):", it, p) { actions.picker("destination") }
    }
    if (bank.feeToggle) {
        Spacer(Modifier.height(11.25.dp))
        ToggleBox(
            bank.feeOn, p, p.AmberBg, p.AmberBorder, p.AmberText, p.AmberCheckBg, p.AmberCheck,
            icon = { WebText("%", 11.25f, p.Percent, FontWeight.Bold, lineHeight = 15f) },
            title = "بانک در ابتدا کارمزد یا حق‌العمل کسر کرده است", onClick = actions.toggleFee,
        )
        if (bank.feeOn) {
            Spacer(Modifier.height(7.5.dp))
            SubBox(p) {
                FieldLabel("مبلغ کارمزد کسر شده:", p, summary = bank.feeSummary, summaryColor = p.FeeSummary, color = p.SubLabel)
                Spacer(Modifier.height(5.625.dp))
                AmountInput(bank.feeText, "مثلاً ۲,۰۰۰,۰۰۰", form.currency, p, bank.feeInvalid, sub = true) { actions.keypad("fee") }
                Spacer(Modifier.height(11.25.dp))
                AccountField("حساب کسر کارمزد اولیه:", bank.feeAccount, p) { actions.picker("fee") }
            }
        }
    }
}

@Composable
private fun Installments(form: LoanFormUi, p: LoanFormPalette, actions: LoanFormActions) {
    Spacer(Modifier.height(7.5.dp))
    SectionHeader(form.installmentsTitle, p.DotEmerald, p)
    Spacer(Modifier.height(11.25.dp))
    FieldLabel(form.countLabel, p, icon = Lucide.Clock)
    Spacer(Modifier.height(5.625.dp))
    TextInput(form.countText, actions.count, "مثلاً ۱۲", p, invalid = form.countInvalid, center = true, numeric = true)
    Spacer(Modifier.height(11.25.dp))
    FieldLabel(form.installmentLabel, p, dollar = true, summary = form.installmentSummary)
    Spacer(Modifier.height(5.625.dp))
    AmountInput(form.installmentText, form.installmentPlaceholder, form.currency, p, form.installmentInvalid) { actions.keypad("installment") }
    Spacer(Modifier.height(11.25.dp))
    Preview(form.preview, p)
    Spacer(Modifier.height(11.25.dp))
    FieldLabel(form.firstDueLabel, p, icon = Lucide.CalendarDays)
    Spacer(Modifier.height(5.625.dp))
    DateBox(form.firstDue, p, { actions.openDate("firstDue") }) { actions.shiftDate("firstDue", it) }
    Spacer(Modifier.height(11.25.dp))
    FieldLabel("فاصله زمانی اقساط / سهم", p, icon = Lucide.Clock)
    Spacer(Modifier.height(5.625.dp))
    PeriodSelect(form, p, actions)
    Spacer(Modifier.height(11.25.dp))
    FieldLabel("توضیحات یا یادداشت (اختیاری)", p, icon = Lucide.Pencil, iconColor = p.DescIcon)
    Spacer(Modifier.height(5.625.dp))
    TextInput(form.description, actions.description, "مثلاً ضامن، شماره پیگیری، نحوه تسویه...", p)
}

/** کارت خلاصه (`p-3.5 rounded-2xl space-y-2 text-xs`). */
@Composable
private fun Preview(rows: List<LoanFormPreviewUi>, p: LoanFormPalette) {
    Column(Modifier.fillMaxWidth().box(p.PreviewBg, p.PreviewBorder, 15f).padding(14.125.dp)) {
        rows.forEachIndexed { i, row ->
            if (i > 0) {
                Spacer(Modifier.height(7.5.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
                Spacer(Modifier.height(7.5.dp))
            }
            val small = row.tone == LoanFormPreviewUi.Tone.DOWN || row.tone == LoanFormPreviewUi.Tone.PROFIT ||
                row.tone == LoanFormPreviewUi.Tone.ZERO || row.tone == LoanFormPreviewUi.Tone.LESS
            if (small) {
                val labelColor = when (row.tone) {
                    LoanFormPreviewUi.Tone.DOWN -> p.PreviewDown
                    LoanFormPreviewUi.Tone.ZERO -> p.Zero
                    LoanFormPreviewUi.Tone.LESS -> p.Profit
                    else -> p.PreviewLabel
                }
                val valueColor = when (row.tone) {
                    LoanFormPreviewUi.Tone.DOWN -> p.PreviewDown
                    LoanFormPreviewUi.Tone.ZERO -> p.Zero
                    else -> p.Profit
                }
                val bold = row.tone != LoanFormPreviewUi.Tone.LESS
                Row(Modifier.fillMaxWidth().height(14.67.dp), verticalAlignment = Alignment.CenterVertically) {
                    WebText(row.label, 11f, labelColor, lineHeight = 14.67f, modifier = Modifier.weight(1f))
                    WebText(row.value, 11f, valueColor, if (bold) FontWeight.Bold else FontWeight.Normal, lineHeight = 14.67f, mono = true)
                }
            } else {
                Row(Modifier.fillMaxWidth().height(18.75.dp), verticalAlignment = Alignment.CenterVertically) {
                    WebText(row.label, 11.25f, p.PreviewLabel, p.PlainWeight, lineHeight = 15f, modifier = Modifier.weight(1f))
                    WebText(
                        row.value, 13.125f, if (row.tone == LoanFormPreviewUi.Tone.INSTALLMENT) p.PreviewInstallment else p.PreviewTotal,
                        FontWeight.Bold, lineHeight = 18.75f, mono = true,
                    )
                }
            }
        }
    }
}

/** «فاصله زمانی اقساط / سهم» (`select`، ۴۴٫۸)؛ فهرست Compose به‌جای انتخابگر سیستم (مثل C-1c). */
@Composable
private fun PeriodSelect(form: LoanFormUi, p: LoanFormPalette, actions: LoanFormActions) {
    Box {
        Row(
            Modifier.fillMaxWidth().height(44.8.dp).box(p.SelectBg, p.SelectBorder, 15f).clickable(onClick = actions.togglePeriods).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText(form.periodText, 14f, p.SelectText, lineHeight = 20f, modifier = Modifier.weight(1f))
            LucideIcon(Lucide.ChevronDown, 14.dp, p.SelectText)
        }
        DropdownMenu(expanded = form.periodOpen, onDismissRequest = actions.togglePeriods, modifier = Modifier.background(p.SelectBg)) {
            form.periods.forEachIndexed { i, label ->
                DropdownMenuItem(text = { WebText(label, 14f, p.SelectText, lineHeight = 20f) }, onClick = { actions.period(i) })
            }
        }
    }
}

@Composable
private fun Footer(form: LoanFormUi, p: LoanFormPalette, onSubmit: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(p.FooterBg)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.FooterBorder))
        Box(Modifier.fillMaxWidth().padding(15.dp)) {
            Row(
                Modifier.fillMaxWidth().height(45.dp).appButtonSurface(p.Submit, RoundedCornerShape(15.dp)).clickable(onClick = onSubmit),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Save, 18.dp, Color.White)
                Spacer(Modifier.width(7.5.dp))
                WebText(form.submitLabel, 13.125f, Color.White, p.SubmitWeight, lineHeight = 18.75f)
            }
        }
    }
}

/** «توجه حسابداری» (`fixed inset-0 z-60 bg-black/75`، کارت ۳۰۰). */
@Composable
private fun SpentDialog(p: LoanFormPalette, onConfirm: () -> Unit) {
    Box(Modifier.fillMaxSize().background(p.Scrim).tap {}.padding(15.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 300.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).tap {}.padding(23.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(60.dp).box(p.CircleBg, p.CircleBorder, 30f), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.X, 32.dp, p.CircleIcon, strokeWidth = 2.5f)
            }
            Spacer(Modifier.height(15.dp))
            Text("توجه حسابداری", Modifier.fillMaxWidth(), style = style(13.125f, 18.75f, p.CardTitle, FontWeight.Bold, TextAlign.Center))
            Spacer(Modifier.height(7.5.dp))
            Text(
                "در این حالت برای مبلغ وام تراکنش ورودی نقدی ثبت نمی‌گردد و به عنوان مانده‌ی اول دوره تسهیلات ثبت خواهد شد.",
                Modifier.fillMaxWidth(), style = style(11.25f, 18.28f, p.CardText, FontWeight.Medium, TextAlign.Center),
            )
            Spacer(Modifier.height(15.dp + 3.75.dp))
            Box(Modifier.fillMaxWidth().height(33.8.dp).box(p.CardButton, null, 11.25f).clickable(onClick = onConfirm), contentAlignment = Alignment.Center) {
                WebText("متوجه شدم، تایید", 11.25f, p.CardButtonText, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}
