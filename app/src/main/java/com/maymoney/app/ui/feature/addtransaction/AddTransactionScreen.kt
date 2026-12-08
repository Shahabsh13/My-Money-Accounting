package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * فرم ثبت سند ساده (مرحلهٔ ۵د، **آزمایشی و فقط پیش‌نمایش debug**؛ ذخیره فقط در پایگاه دادهٔ Native) با ابعاد computed
 * فرم WebView در ۳۹۳dp: سربرگ با نشان «سند #»، زبانهٔ نوع، تاریخ با روز قبل/بعد، روش (عادی)، مبلغ، دو ردیف
 * حساب، شرح، کارمزد، پیوست، گزینه‌های بیشتر و دکمهٔ ثبت. padding هرجا border یک‌پیکسلی هست یک dp بیشتر است.
 */
@Composable
fun AddTransactionScreen(
    state: AddTransactionUiState,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    onPreviousDay: () -> Unit = {},
    onNextDay: () -> Unit = {},
    onAmount: (String) -> Unit = {},
    onOpenPicker: (Int) -> Unit = {},
    onChoose: (Int) -> Unit = {},
    onDescription: (String) -> Unit = {},
    onToggleFee: () -> Unit = {},
    onFee: (String) -> Unit = {},
    onSubmit: () -> Unit = {},
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Box(modifier = modifier.fillMaxSize().background(AddTransactionColors.Main)) {
            Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
                Header(state, onClose)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 15.dp, end = 15.dp, top = 11.25.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp),
                ) {
                    ModeTabs(state.type)
                    DateRow(state, onPreviousDay, onNextDay)
                    MethodTabs()
                    AmountPanel(state, onAmount)
                    AccountsPanel(state, onOpenPicker)
                    DescriptionField(state.description, onDescription)
                    if (state.feeApplies) FeePanel(state, onToggleFee, onFee)
                    AttachmentPanel()
                    MoreOptions()
                    if (state.showErrors && state.errors.isNotEmpty()) ErrorList(state.errors)
                }
            }
            SubmitBar(state, onSubmit, Modifier.align(Alignment.BottomCenter))
            if (state.picker != 0) {
                AccountPicker(
                    title = if (state.picker == 1) state.partyLabel else state.walletLabel,
                    options = if (state.picker == 1) state.partyOptions else state.walletOptions,
                    onChoose = onChoose,
                    onDismiss = { onOpenPicker(0) },
                )
            }
        }
    }
}

private fun webStyle(size: Float, color: Color, weight: FontWeight = FontWeight.Normal, lineHeight: Float = size * 1.5f, align: TextAlign = TextAlign.Start) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textAlign = align,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

private fun Modifier.panel(background: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(background).border(1.dp, border, shape)
}

@Composable
private fun Header(state: AddTransactionUiState, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(AddTransactionColors.Header)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(70.6.dp).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(11.25.dp)).background(AddTransactionColors.ButtonBg).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ArrowRight, 21.dp, AddTransactionColors.Muted) }
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    WebText(state.title, 13.125f, AddTransactionColors.Title, FontWeight.Black, lineHeight = 18.75f)
                    if (state.documentBadge.isNotEmpty()) {
                        Box(
                            Modifier
                                .panel(AddTransactionColors.Amber500.copy(alpha = 0.15f), AddTransactionColors.Amber500.copy(alpha = 0.3f), 7.5.dp)
                                .padding(horizontal = 8.5.dp, vertical = 2.875.dp),
                        ) { WebText(state.documentBadge, 11f, AddTransactionColors.Amber300, FontWeight.Black, lineHeight = 16.5f) }
                    }
                }
                WebText(state.subtitle, 11f, AddTransactionColors.Muted, lineHeight = 16.5f, modifier = Modifier.padding(top = 1.875.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AddTransactionColors.HeaderBorder))
    }
}

@Composable
private fun ModeTabs(type: String) {
    Row(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        val icon = when (type) {
            "income" -> Lucide.ArrowDownRight
            "transfer" -> Lucide.ArrowLeftRight
            else -> Lucide.ArrowUpLeft
        }
        Row(
            modifier = Modifier.weight(1f).height(31.dp).clip(RoundedCornerShape(11.25.dp)).background(AddTransactionColors.solid(type)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
        ) {
            LucideIcon(icon, 16.dp, Color.White)
            WebText(AddTransactionFormatter.modeLabel(type), 11.25f, Color.White, FontWeight.Black, lineHeight = 15f)
        }
        // سند مرکب هنوز بومی نیست (فقط ظاهر زبانه).
        AddTransactionFormatter.compoundLabel(type)?.let { label ->
            Row(
                modifier = Modifier.weight(1f).height(31.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
            ) {
                LucideIcon(Lucide.Layers, 16.dp, AddTransactionColors.Muted)
                WebText(label, 11.25f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun DateRow(state: AddTransactionUiState, onPreviousDay: () -> Unit, onNextDay: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(vertical = 3.75.dp)
            .fillMaxWidth()
            .height(53.8.dp)
            .panel(AddTransactionColors.DateBg, AddTransactionColors.DateBorder, 15.dp)
            .padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).padding(start = 3.75.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            LucideIcon(Lucide.Calendar, 18.dp, AddTransactionColors.Muted)
            WebText(state.dateLabel, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f)
        }
        Row(Modifier.padding(end = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            Box(
                Modifier.size(29.3.dp).clip(RoundedCornerShape(7.5.dp)).background(AddTransactionColors.ButtonBg).clickable(onClick = onPreviousDay),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronRight, 15.dp, AddTransactionColors.Soft) }
            Box(
                Modifier
                    .size(29.3.dp)
                    .clip(RoundedCornerShape(7.5.dp))
                    .alpha(if (state.canGoNext) 1f else 0.4f)
                    .then(if (state.canGoNext) Modifier.background(AddTransactionColors.ButtonBg).clickable(onClick = onNextDay) else Modifier),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronLeft, 15.dp, if (state.canGoNext) AddTransactionColors.Soft else AddTransactionColors.Disabled) }
        }
    }
}

@Composable
private fun MethodTabs() {
    Row(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.MethodBorder, 11.25.dp).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(7.5.dp)).background(AddTransactionColors.MethodActive), contentAlignment = Alignment.Center) {
            WebText("عادی (نقد / واریز بانکی)", 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f)
        }
        // چک صیادی هنوز بومی نیست (فقط ظاهر زبانه).
        Row(Modifier.weight(1f).height(30.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally)) {
            LucideIcon(Lucide.ReceiptText, 15.dp, AddTransactionColors.Muted)
            WebText("چک صیادی", 11.25f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun AmountInput(value: String, onChange: (String) -> Unit, size: Float, weight: FontWeight, modifier: Modifier) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = webStyle(size, AddTransactionColors.Title, weight, lineHeight = size * 1.2f, align = TextAlign.Center).copy(textDirection = TextDirection.Ltr),
        cursorBrush = SolidColor(AddTransactionColors.Title),
        modifier = modifier,
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().background(AddTransactionColors.InputBg), contentAlignment = Alignment.Center) {
                if (value.isEmpty()) Text("۰", style = webStyle(size, AddTransactionColors.Title, weight, lineHeight = size * 1.2f, align = TextAlign.Center))
                inner()
            }
        },
    )
}

@Composable
private fun AmountPanel(state: AddTransactionUiState, onAmount: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(12.25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            LucideIcon(Lucide.CircleDollarSign, 16.dp, AddTransactionColors.accent(state.type))
            WebText("مبلغ تراکنش", 11.25f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
        }
        Row(Modifier.padding(top = 3.75.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            AmountInput(state.amountText, onAmount, 14f, FontWeight.Black, Modifier.weight(1f).height(20.5.dp))
            WebText(state.currency, 11.25f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun AccountsPanel(state: AddTransactionUiState, onOpenPicker: (Int) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(horizontal = 12.25.dp, vertical = 20.5.dp),
        verticalArrangement = Arrangement.spacedBy(13.1.dp),
    ) {
        AccountRow(state.partyLabel, state.partyName, state.partyPlaceholder) { onOpenPicker(1) }
        AccountRow(state.walletLabel, state.walletName, state.walletPlaceholder) { onOpenPicker(2) }
    }
}

@Composable
private fun AccountRow(label: String, value: String?, placeholder: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        WebText(label, 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.width(63.8.dp))
        Row(
            modifier = Modifier
                .weight(1f)
                .height(37.5.dp)
                .panel(AddTransactionColors.InputBg, AddTransactionColors.InputBorder, 11.25.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (value != null) {
                    WebText(value, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f)
                } else {
                    WebText(placeholder, 11.25f, AddTransactionColors.Placeholder, lineHeight = 15f)
                }
            }
            LucideIcon(Lucide.ChevronLeft, 15.dp, AddTransactionColors.Muted)
        }
    }
}

@Composable
private fun DescriptionField(text: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            WebText("شرح / توضیحات", 11.25f, AddTransactionColors.Soft, FontWeight.Bold, lineHeight = 15f)
            WebText("(اختیاری)", 10f, AddTransactionColors.Placeholder, lineHeight = 13.33f)
        }
        val style = webStyle(12f, AddTransactionColors.Title, lineHeight = 16f)
        BasicTextField(
            value = text,
            onValueChange = onChange,
            textStyle = style,
            cursorBrush = SolidColor(AddTransactionColors.Title),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(37.5.dp)
                        .panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 11.25.dp)
                        .padding(horizontal = 12.25.dp, vertical = 7.75.dp),
                ) {
                    if (text.isEmpty()) Text("توضیحاتی درباره این پرداخت یا دریافت بنویسید...", style = style.copy(color = AddTransactionColors.Placeholder))
                    inner()
                }
            },
        )
    }
}

@Composable
private fun Toggle(on: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .width(37.5.dp)
            .height(22.5.dp)
            .clip(CircleShape)
            .background(if (on) AddTransactionColors.ToggleOn else AddTransactionColors.ToggleOff)
            .border(1.dp, if (on) AddTransactionColors.ToggleOn else AddTransactionColors.ToggleOffBorder, CircleShape)
            .clickable(onClick = onToggle)
            .padding(3.75.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.size(15.dp).clip(CircleShape).background(AddTransactionColors.Knob).border(1.dp, AddTransactionColors.Muted, CircleShape))
    }
}

@Composable
private fun FeePanel(state: AddTransactionUiState, onToggleFee: () -> Unit, onFee: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 15.dp).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(9.375.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                LucideIcon(Lucide.CircleDollarSign, 18.dp, AddTransactionColors.Amber400)
                WebText("این عملیات کارمزد دارد", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
            }
            // کلید در WebView سمت چپ ردیف است؛ خاموش دایره را سمت راست (`justify-start` در RTL) دارد.
            Toggle(state.feeEnabled, onToggleFee)
        }
        if (state.feeEnabled) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                WebText("مبلغ کارمزد", 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f)
                AmountInput(
                    state.feeText, onFee, 12f, FontWeight.Bold,
                    Modifier.weight(1f).height(33.dp).panel(AddTransactionColors.InputBg, AddTransactionColors.InputBorder, 11.25.dp),
                )
                WebText(state.currency, 11.25f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun AttachmentPanel() {
    // پیوست تصویر هنوز بومی نیست (فقط ظاهر).
    Row(
        modifier = Modifier.fillMaxWidth().height(56.5.dp).panel(AddTransactionColors.DateBg, AddTransactionColors.DateBorder, 15.dp).padding(horizontal = 14.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText("تصویر فیش / سند پیوست", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f))
        Box(Modifier.height(28.3.dp).panel(AddTransactionColors.ButtonBg, AddTransactionColors.DateBorder, 11.25.dp).padding(horizontal = 12.25.dp), contentAlignment = Alignment.Center) {
            WebText("انتخاب تصویر", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun MoreOptions() {
    // گزینه‌های بیشتر (پروژه، عضو خانواده، میانبر) هنوز بومی نیستند (فقط ظاهر).
    Row(
        modifier = Modifier.fillMaxWidth().height(41.5.dp).panel(AddTransactionColors.MoreBg, AddTransactionColors.PanelBorder, 15.dp).padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WebText("گزینه‌ها و امکانات بیشتر (پیوست، پروژه، تنظیمات)", 11.25f, AddTransactionColors.Soft, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f))
        LucideIcon(Lucide.ChevronDown, 16.dp, AddTransactionColors.Soft)
    }
}

@Composable
private fun ErrorList(errors: List<String>) {
    Column(
        modifier = Modifier.fillMaxWidth().panel(AddTransactionColors.ErrorBg, AddTransactionColors.ErrorBorder, 15.dp).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        errors.forEach { message ->
            Text(message, style = webStyle(11.25f, AddTransactionColors.ErrorText, FontWeight.Bold, lineHeight = 16.875f))
        }
    }
}

@Composable
private fun SubmitBar(state: AddTransactionUiState, onSubmit: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(39.8.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(AddTransactionColors.solid(state.type))
                .clickable(enabled = !state.busy, onClick = onSubmit),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
        ) {
            LucideIcon(Lucide.Check, 18.dp, Color.White, strokeWidth = 3f)
            WebText(state.submitLabel, 13.125f, Color.White, FontWeight.Black, lineHeight = 18.75f)
        }
    }
}

@Composable
private fun AccountPicker(title: String, options: List<AccountOptionUi>, onChoose: (Int) -> Unit, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xCC000000)).clickable(onClick = onDismiss), contentAlignment = Alignment.BottomCenter) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.5.dp, topEnd = 22.5.dp))
                .background(AddTransactionColors.Header)
                .clickable(onClick = {})
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
            WebText(title.removeSuffix(":"), 13.125f, AddTransactionColors.Title, FontWeight.Black, lineHeight = 18.75f)
            Column(Modifier.fillMaxWidth().height(420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                if (options.isEmpty()) WebText("حسابی برای انتخاب نیست.", 11.25f, AddTransactionColors.Muted, lineHeight = 15f)
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(41.dp)
                            .panel(AddTransactionColors.Panel, AddTransactionColors.PanelBorder, 11.25.dp)
                            .clickable { onChoose(option.index) }
                            .padding(horizontal = 12.25.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.375.dp),
                    ) {
                        option.picture?.takeIf { it.isNotEmpty() }?.let { Text(it, style = TextStyle(fontSize = 15.sp)) }
                        WebText(option.name, 12f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 18f)
                    }
                }
            }
        }
    }
}
