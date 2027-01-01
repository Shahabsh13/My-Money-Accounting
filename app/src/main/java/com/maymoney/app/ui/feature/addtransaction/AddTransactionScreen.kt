package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.platform.testTag
import com.maymoney.app.ui.components.FitText
import androidx.compose.ui.AbsoluteAlignment
import com.maymoney.app.ui.components.KeypadImeGuard
import com.maymoney.app.ui.components.closeKeypadOnTextFocus
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.components.AppButton
import com.maymoney.app.ui.motion.MotionSheetHost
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.datepicker.JalaliDatePickerSheet
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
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
    onPickerTab: (String) -> Unit = {},
    onPickerSearch: (String) -> Unit = {},
    onPickerToggle: (Int) -> Unit = {},
    onDescription: (String) -> Unit = {},
    onToggleFee: () -> Unit = {},
    onFee: (String) -> Unit = {},
    onSubmit: () -> Unit = {},
    /** لمس فیلد مبلغ (۱) یا کارمزد (۲): صفحه‌کلید مبلغ (۵ه-۳). */
    onOpenKeypad: (Int) -> Unit = {},
    onKeypadDigits: (String) -> Unit = {},
    onKeypadBackspace: () -> Unit = {},
    onKeypadClear: () -> Unit = {},
    onKeypadConfirm: () -> Unit = {},
    onKeypadClose: () -> Unit = {},
    /** لمس ردیف تاریخ و نتیجهٔ انتخابگر تقویمی (۵ه-۳ب). */
    onOpenDatePicker: () -> Unit = {},
    onDateSelected: (JalaliDate) -> Unit = {},
    onCloseDatePicker: () -> Unit = {},
    /** فاز C (C-1): سطل زبالهٔ سربرگ فرم ویرایش و پنجرهٔ تأیید حذف، و بستن پنجرهٔ قفل اسناد مرتبط. */
    onOpenDelete: () -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onDismissDelete: () -> Unit = {},
    onDismissNotice: () -> Unit = {},
    /** فاز C (C-2): سند مرکب، پیوست، گزینه‌های بیشتر و سند اصلاحی/برگشت وجه. */
    actions: DocumentFormActions = DocumentFormActions(),
    /** فاز C (C-3): سنجاق و «افزودن …» انتخابگر حساب (`onTogglePin`/`onSaveAccount`)؛ null ⇒ فقط ظاهر. */
    onPickerPin: ((Int) -> Unit)? = null,
    onPickerAdd: ((Int?) -> Unit)? = null,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalAddTransactionPalette provides AddTransactionPalette.forTheme(state.themeRaw),
        // UI-M5: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل خانه.
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.HomePalette.forTheme(state.themeRaw),
        com.maymoney.app.ui.feature.home.LocalAmountStyling provides true,
    ) {
        // B198: صفحه‌کلید مبلغ باز ⇒ صفحه‌کلید سیستم بسته؛ فوکوس فیلد متنی ⇒ صفحه‌کلید مبلغ بسته (فقط یک صفحه‌کلید، مثل 214).
        KeypadImeGuard(state.keypad != null)
        Box(modifier = modifier.fillMaxSize().background(AddTransactionColors.Main)) {
          // گذر میانی: فرم ثبت و صفحه‌کلید مبلغ با مرجع موبایل سنجیده شده‌اند (انتخابگر حساب و تقویم جدا، صفحه‌به‌صفحه).
          CompositionLocalProvider(LocalWebTextMetrics provides true, LocalWebTabularDigits provides true) {
            Column(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).closeKeypadOnTextFocus(state.keypad != null, onKeypadClose)) {
                Header(state, onClose, onOpenDelete)
                val cssCompound = state.correction == null && state.compoundOn && state.compound != null
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        // C-2: فرم مرکب `#field-amount-input` ندارد، پس قواعد فشردهٔ `form:has(#field-amount-input)` (020-core-fixes.css:
                        // pt .75rem، زبانه‌ها p .2rem / py .5rem) بر آن اعمال نمی‌شود: pt-4، زبانه‌ها p-1 / py-2.5، تاریخ بی حاشیهٔ عمودی.
                        .padding(start = 15.dp, end = 15.dp, top = if (cssCompound) 15.dp else 11.25.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp),
                ) {
                    val correction = state.correction
                    // C-2: فرم «ثبت سند اصلاحی» با جعبهٔ «سند اصلاحی» و زبانه‌های «اصلاح سند / برگشت وجه» (133).
                    if (correction != null) {
                        CorrectionNotice(correction.noticeText, state.themeRaw)
                        if (correction.showTabs) CorrectionTabs(state.type, correction, actions.onCorrectionMode)
                    } else {
                        ModeTabs(state.type, state.compoundOn, state.modeLocked, state.compoundLabel, actions.onCompound, cssCompound)
                    }
                    DateRow(state, onPreviousDay, onNextDay, onOpenDatePicker, cssCompound)
                    if (correction?.refundMode == true) {
                        // فاصلهٔ مرجع از جعبهٔ تاریخ تا پنل ۱۸ است (حاشیهٔ ۹٫۷۵ + جعبهٔ تاریخ ۳۵۷ پهن)، نه ۱۵ + ۳٫۷۵.
                        Box(Modifier.offset(y = (-1.6).dp)) { RefundPanel(correction, state.themeRaw, actions) }
                    } else {
                        // حالت «اصلاح سند»: همهٔ کنترل‌ها جز زبانه‌ها، تاریخ و ثبت قفل‌اند (`opacity:.62`).
                        val locked = correction?.locked == true
                        Column(Modifier.alpha(if (locked) 0.62f else 1f), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                            val compound = state.compound
                            if (state.compoundOn && compound != null) {
                                CompoundForm(compound, state.description, onDescription, actions, locked, state.themeRaw)
                            } else {
                                // C-4b: زبانه‌های روش («عادی / چک صیادی»؛ `!fe && k !== "transfer"` قابل لمس).
                                MethodTabs(state.method, state.methodLocked, correction == null && state.type != "transfer", state.themeRaw, actions.onMethod)
                                // خطاها مثل WebView درون هر فیلد (067 `gt &&` + 054–056)؛ فهرست جدای خطا در WebView نیست.
                                val fieldErrors = if (state.showErrors) state.fieldErrors else emptyMap()
                                val check = state.check
                                AmountPanel(state, fieldErrors["amount"], check != null) { onOpenKeypad(1) }
                                AccountsPanel(state, fieldErrors, onOpenPicker, check)
                                if (check != null) CheckSection(state.type, check, fieldErrors, state.themeRaw, actions)
                                DescriptionField(state.description, onDescription)
                                // 136: بخش کارمزد در فرم چک پنهان است.
                                if (state.feeApplies && check == null) FeePanel(state, fieldErrors["fee"], onToggleFee) { onOpenKeypad(2) }
                            }
                            AttachmentSection(state.attachment, state.themeRaw, actions, locked, cheque = state.check != null && !state.compoundOn)
                            MoreOptionsSection(state.more, state.themeRaw, actions, locked)
                        }
                    }
                }
            }
            if (state.correction?.refundMode != true) SubmitBar(state, onSubmit, Modifier.align(Alignment.BottomCenter))
          }
            state.pickerState?.let { picker ->
                AccountPickerSheet(
                    state = picker,
                    onTab = onPickerTab,
                    onSearch = onPickerSearch,
                    onToggle = onPickerToggle,
                    onChoose = onChoose,
                    onDismiss = { onOpenPicker(0) },
                    palette = AccountPickerPalette.forTheme(state.themeRaw),
                    onPin = onPickerPin,
                    onAdd = onPickerAdd,
                )
            }
            state.keypad?.let { keypad ->
              CompositionLocalProvider(LocalWebTextMetrics provides true, LocalWebTabularDigits provides true) {
                AmountKeypadPanel(
                    state = keypad,
                    palette = AmountKeypadPalette.forTheme(state.themeRaw),
                    onDigits = onKeypadDigits,
                    onBackspace = onKeypadBackspace,
                    onClear = onKeypadClear,
                    onConfirm = onKeypadConfirm,
                    onClose = onKeypadClose,
                )
              }
            }
            // نمونهٔ حرکت (بند ۲): برگهٔ تاریخ با فنر می‌آید و با فنر می‌رود (MotionSheetHost آخرین وضعیت را تا پایان خروج نگه می‌دارد).
            MotionSheetHost(state.datePicker) { picker ->
                JalaliDatePickerSheet(
                    value = picker.value,
                    today = picker.today,
                    onDateSelected = onDateSelected,
                    onDismiss = onCloseDatePicker,
                    maxDate = picker.maxDate,
                    // C-4b: سررسید چک (`B0 allowFuture`).
                    allowFuture = picker.due,
                    themeRaw = state.themeRaw,
                )
            }
            OptionSheet(state.more, state.themeRaw, actions)
            if (state.attachment.viewerOpen) AttachmentViewer(state.attachment, state.themeRaw) { actions.onViewer(false) }
            MotionSheetHost(state.deleteConfirm) { TransactionDeleteConfirmDialog(it, state.themeRaw, onConfirmDelete, onDismissDelete) }
            state.notice?.let { LinkedDocumentNoticeDialog(it, state.themeRaw, onDismissNotice) }
        }
    }
}

internal fun webStyle(size: Float, color: Color, weight: FontWeight = FontWeight.Normal, lineHeight: Float = size * 1.5f, align: TextAlign = TextAlign.Start) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textAlign = align,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
    // فرم ثبت فقط با مرجع موبایل سنجیده می‌شود؛ هر متن رقم‌دار آن در WebView `tabular-nums` دارد.
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

internal fun Modifier.panel(background: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(background).border(1.dp, border, shape)
}

/** `ring-1` تیل‌ویند: سایهٔ ۱px بیرون قاب (پیش از [panel] بگذارید تا بریده نشود). شفاف ⇒ بی‌اثر. */
private fun Modifier.ring(color: Color, radius: Dp): Modifier = if (color.alpha == 0f) this else this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(-w / 2f, -w / 2f),
        size = Size(size.width + w, size.height + w),
        cornerRadius = CornerRadius(radius.toPx() + w / 2f),
        style = Stroke(w),
    )
}

@Composable
private fun Header(state: AddTransactionUiState, onClose: () -> Unit, onOpenDelete: () -> Unit) {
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
            Column(if (state.editing) Modifier.weight(1f) else Modifier) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    WebText(state.title, 13.125f, AddTransactionColors.Title, FontWeight.Black, lineHeight = 18.75f)
                    if (state.documentBadge.isNotEmpty()) {
                        Box(
                            Modifier
                                .panel(AddTransactionColors.BadgeBg, AddTransactionColors.BadgeBorder, 7.5.dp)
                                .padding(horizontal = 8.5.dp, vertical = 2.875.dp),
                        ) { WebText(state.documentBadge, 11f, AddTransactionColors.BadgeText, FontWeight.Black, lineHeight = 16.5f) }
                    }
                    // C-2: «عطف به سند #N» سند اصلاحی (`bg-rose-500/15 border-rose-500/30 text-rose-300`).
                    state.correction?.reversalBadge?.takeIf { it.isNotEmpty() }?.let { badge ->
                        val p = DocumentFormPalette.forTheme(state.themeRaw)
                        Box(Modifier.panel(p.RoseBadgeBg, p.RoseBadgeBorder, 7.5.dp).padding(horizontal = 8.5.dp, vertical = 3.25.dp)) {
                            WebText(badge, 10f, p.Rose, FontWeight.Bold, lineHeight = 15f)
                        }
                    }
                }
                WebText(
                    state.subtitle, 11f, AddTransactionColors.Muted, AddTransactionColors.PlainWeight, lineHeight = 16.5f,
                    modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis,
                )
            }
            // فاز C (C-1): فقط فرم ویرایش سند موجود سطل «حذف کامل سند» دارد (`w-9 h-9 rounded-2xl`، قاب و زمینهٔ rose).
            if (state.editing) {
                Box(
                    modifier = Modifier
                        .size(33.75.dp)
                        .panel(AddTransactionColors.solid("expense").copy(alpha = 0.15f), AddTransactionColors.solid("expense").copy(alpha = 0.3f), 15.dp)
                        .clickable(onClick = onOpenDelete)
                        .semantics { contentDescription = "حذف کامل سند" },
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.Trash2, 18.dp, AddTransactionColors.accent("expense")) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(AddTransactionColors.HeaderBorder))
    }
}

@Composable
private fun ModeTabs(type: String, compoundOn: Boolean, modeLocked: Boolean, compoundLabel: String?, onCompound: (Boolean) -> Unit, cssCompound: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().softCard(AddTransactionColors.isLight, RoundedCornerShape(15.dp), AddTransactionColors.Panel).padding(if (cssCompound) 4.75.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        val icon = when (type) {
            "income" -> Lucide.ArrowDownRight
            "transfer" -> Lucide.ArrowLeftRight
            else -> Lucide.ArrowUpLeft
        }
        val tabHeight = if (cssCompound) 34.8.dp else 31.dp
        ModeTab(AddTransactionFormatter.modeLabel(type), icon, type, active = !compoundOn, locked = modeLocked && compoundOn, height = tabHeight) { onCompound(false) }
        // C-2: زبانهٔ «پرداخت مرکب/دریافت مرکب»؛ فرم ویرایش زبانهٔ مقابل نوع سند را قفل می‌کند (`data-hesabno-tx-edit-mode-locked`، `opacity: 0.38`).
        compoundLabel?.let { label ->
            ModeTab(label, Lucide.Layers, type, active = compoundOn, locked = modeLocked && !compoundOn, height = tabHeight) { onCompound(true) }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ModeTab(
    label: String, icon: Lucide, type: String, active: Boolean, locked: Boolean, height: androidx.compose.ui.unit.Dp = 31.dp, onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .weight(1f)
            .height(height)
            .alpha(if (locked) 0.38f else 1f)
            .clip(RoundedCornerShape(11.25.dp))
            .then(if (active) Modifier.background(AddTransactionColors.solid(type)) else Modifier.clickable(enabled = !locked, onClick = onClick)),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        if (active) {
            LucideIcon(icon, 16.dp, AddTransactionColors.onSolid(type))
            WebText(label, 11.25f, AddTransactionColors.onSolid(type), AddTransactionColors.StrongWeight, lineHeight = 15f)
        } else {
            LucideIcon(icon, 16.dp, AddTransactionColors.Muted)
            WebText(label, 11.25f, AddTransactionColors.MutedLabel, AddTransactionColors.LabelWeight, lineHeight = 15f)
        }
    }
}

@Composable
private fun DateRow(state: AddTransactionUiState, onPreviousDay: () -> Unit, onNextDay: () -> Unit, onOpen: () -> Unit, cssCompound: Boolean = false) {
    Row(
        modifier = Modifier
            .padding(vertical = if (cssCompound) 0.dp else 3.75.dp)
            .fillMaxWidth()
            .height(53.8.dp)
            .panel(AddTransactionColors.DateBg, AddTransactionColors.DateBorder, 15.dp)
            .clickable(onClick = onOpen)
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

/**
 * فیلد مبلغ فقط-خواندنی (`readonly`، `inputmode=none` در 214): لمس آن صفحه‌کلید مبلغ را باز می‌کند و صفحه‌کلید سیستم
 * هرگز باز نمی‌شود.
 */
@Composable
private fun AmountInput(value: String, onTap: () -> Unit, size: Float, weight: FontWeight, modifier: Modifier) {
    // B238 (۲۰۲۷-۰۱-۰۲): بی نوار تیرهٔ درونی ([AddTransactionColors.InputBg])؛ «۰» و مبلغ **چپ‌چین** (پیش‌تر وسط) و مبلغ همیشه کامل
    // (قلم تا جا شدن کوچک می‌شود، هرگز «…»).
    Box(
        modifier.clickable(onClick = onTap).testTag(FORM_AMOUNT_TAG),
        contentAlignment = AbsoluteAlignment.CenterLeft,
    ) {
        if (value.isEmpty()) {
            // placeholder «۰» (`::placeholder` مرجع موبایل: ۱۲px/۹۰۰، تیره #64748B، روشن #8796A3) در همان جعبهٔ سطر input.
            Text(
                "۰",
                modifier = Modifier.webLineBox(12f, size * 1.2f),
                style = webStyle(12f, AddTransactionColors.Faint, weight, lineHeight = size * 1.2f),
                maxLines = 1,
            )
        } else {
            FitText(
                value,
                webStyle(size, AddTransactionColors.AmountText, weight, lineHeight = size * 1.2f).copy(textDirection = TextDirection.Ltr),
                maxSizeSp = size,
                minSizeSp = 8f,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** B238: برچسب آزمون فیلد «مبلغ تراکنش» فرم ثبت. */
const val FORM_AMOUNT_TAG = "add-transaction-amount"

@Composable
private fun AmountPanel(state: AddTransactionUiState, error: String?, check: Boolean, onTap: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .ring(if (error != null) AddTransactionColors.AmountErrorRing else Color.Transparent, 15.dp)
            .softCard(AddTransactionColors.isLight, RoundedCornerShape(15.dp), AddTransactionColors.Panel)
            .then(if (error != null) Modifier.border(1.dp, AddTransactionColors.AmountErrorBorder, RoundedCornerShape(15.dp)) else Modifier)
            .padding(12.25.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            LucideIcon(Lucide.CircleDollarSign, 16.dp, AddTransactionColors.accent(state.type))
            WebText(if (check) "مبلغ چک" else "مبلغ تراکنش", 11.25f, AddTransactionColors.MutedLabel, AddTransactionColors.LabelWeight, lineHeight = 15f)
        }
        Row(Modifier.padding(top = 3.75.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            AmountInput(state.amountText, onTap, 14f, FontWeight.Black, Modifier.weight(1f).height(20.5.dp))
            WebText(state.currency, 11.25f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
        }
        if (error != null) {
            // `space-y-1` (فاصلهٔ ۳٫۷۵ زیر ردیف مبلغ) + `pt-1`؛ ۱۱px/۵۰۰، سطر ۱۶٫۵، وسط‌چین.
            Text(
                error,
                Modifier.fillMaxWidth().padding(top = 7.5.dp).webLineBox(11f, 16.5f),
                style = webStyle(11f, AddTransactionColors.InlineError, FontWeight.Medium, lineHeight = 16.5f, align = TextAlign.Center),
            )
        }
    }
}

@Composable
private fun AccountsPanel(state: AddTransactionUiState, fieldErrors: Map<String, String>, onOpenPicker: (Int) -> Unit, check: CheckFormUi? = null) {
    // بالا: padding ۱۱٫۲۵ + margin ۸٫۲۵ ردیف اول + قاب؛ پایین فقط padding ۱۱٫۲۵ + قاب (مرجع موبایل: بخش ۱۲۰٫۹، نه ۱۲۹).
    Column(
        modifier = Modifier.fillMaxWidth().softCard(AddTransactionColors.isLight, RoundedCornerShape(15.dp), AddTransactionColors.Panel)
            .padding(start = 12.25.dp, end = 12.25.dp, top = 20.5.dp, bottom = 12.25.dp),
        verticalArrangement = Arrangement.spacedBy(13.1.dp),
    ) {
        AccountRow(state.partyLabel, state.partyName, state.partyPicture, state.partyPlaceholder, fieldErrors["party"]) { onOpenPicker(1) }
        // C-4b: چک «در جریان» ⇒ جعبهٔ غیرفعال حساب واسط «اسناد دریافتنی/پرداختنی» به‌جای انتخاب بانک/صندوق.
        if (check != null) CheckSystemRow(state.walletLabel, check, state.themeRaw)
        else AccountRow(state.walletLabel, state.walletName, state.walletPicture, state.walletPlaceholder, fieldErrors["wallet"]) { onOpenPicker(2) }
    }
}

/**
 * ردیف انتخاب حساب. با [error] مثل 054–056 (`div:has(> label + button + p)`): متن خطا در همان خانهٔ grid روی دکمه می‌نشیند
 * (padding افقی ۰٫۷۵rem، ۱۱px، سطر ۱٫۴۵، راست‌چین، وسط عمودی) و محتوای دکمه `visibility: hidden` است؛ دکمه حلقهٔ صورتی دارد.
 */
@Composable
private fun AccountRow(label: String, value: String?, picture: String?, placeholder: String, error: String?, onClick: () -> Unit) {
    // C-2 (067 `I ? [picture, name, code] : [placeholder, Zt]`): دکمهٔ پر نماد `text-lg` (۲۶٫۲۵) و نام دارد و فلش ندارد؛ ارتفاع با محتوا
    // (p-3 + قاب): با نماد ۴۷٫۷۵، بی نماد ۳۶٫۵، خالی با فلش ۳۷٫۵. کد حساب را 099 پنهان می‌کند.
    val icon = picture?.takeIf { value != null && it.isNotEmpty() }
    val height = when {
        value == null || error != null -> 37.5.dp
        icon != null -> 47.75.dp
        else -> 36.5.dp
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        WebText(label, 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.width(63.8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .ring(if (error != null) AddTransactionColors.FieldErrorRing else Color.Transparent, 11.25.dp)
                .panel(AddTransactionColors.FieldBg, if (error != null) AddTransactionColors.FieldErrorBorder else AddTransactionColors.InputBorder, 11.25.dp)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.25.dp).alpha(if (error != null) 0f else 1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    WebText(icon, 16.875f, AddTransactionColors.Title, lineHeight = 26.25f)
                    Box(Modifier.width(11.25.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value != null) {
                        WebText(value, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                    } else {
                        WebText(placeholder, 11.25f, AddTransactionColors.Placeholder, AddTransactionColors.PlainWeight, lineHeight = 15f)
                    }
                }
                if (value == null) LucideIcon(Lucide.ChevronLeft, 15.dp, AddTransactionColors.Faint)
            }
            if (error != null) {
                Text(
                    error,
                    Modifier.fillMaxWidth().padding(horizontal = 11.25.dp).webLineBox(11f, 15.95f),
                    style = webStyle(11f, AddTransactionColors.InlineError, FontWeight.Medium, lineHeight = 15.95f),
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

@Composable
private fun DescriptionField(text: String, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            WebText("شرح / توضیحات", 11.25f, AddTransactionColors.Soft, FontWeight.Bold, lineHeight = 15f)
            WebText("(اختیاری)", 10f, AddTransactionColors.Optional, lineHeight = 13.33f)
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
                        .softCard(AddTransactionColors.isLight, RoundedCornerShape(11.25.dp), AddTransactionColors.Panel)
                        .padding(horizontal = 12.25.dp, vertical = 7.75.dp),
                ) {
                    if (text.isEmpty()) Text("توضیحاتی درباره این پرداخت یا دریافت بنویسید...", Modifier.webLineBox(12f, 16f), style = style.copy(color = AddTransactionColors.Faint))
                    inner()
                }
            },
        )
        // textarea در WebView inline-block است: زیر آن خط‌کادر ۲۲٫۵px (۱۵px) تا خط پایه ۸٫۵dp جا می‌گیرد (بلوک شرح ۶۶٫۶dp؛ گذر میانی، کارمزد ۷٫۱dp بالا بود).
        Spacer(Modifier.height(8.5.dp - 5.625.dp))
    }
}

@Composable
internal fun Toggle(on: Boolean, onToggle: () -> Unit) {
    Box(
        modifier = Modifier
            .width(37.5.dp)
            .height(22.5.dp)
            .clip(CircleShape)
            .background(if (on) AddTransactionColors.ToggleOn else AddTransactionColors.ToggleOff)
            .border(1.dp, if (on) AddTransactionColors.ToggleOnBorder else AddTransactionColors.ToggleOffBorder, CircleShape)
            .clickable(onClick = onToggle)
            .padding(3.75.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(15.dp)
                .clip(CircleShape)
                .background(if (on) AddTransactionColors.KnobOn else AddTransactionColors.Knob)
                .then(if (on) Modifier else Modifier.border(1.dp, AddTransactionColors.KnobBorder, CircleShape)),
        )
    }
}

@Composable
private fun FeePanel(state: AddTransactionUiState, error: String?, onToggleFee: () -> Unit, onTapFee: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().softCard(AddTransactionColors.isLight, RoundedCornerShape(15.dp), AddTransactionColors.Panel).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                LucideIcon(Lucide.BadgeDollarSign, 18.dp, AddTransactionColors.FeeIcon)
                WebText("این عملیات کارمزد دارد", 11.25f, AddTransactionColors.Label, FontWeight.Bold, lineHeight = 15f)
            }
            // کلید در WebView سمت چپ ردیف است؛ خاموش دایره را سمت راست (`justify-start` در RTL) دارد.
            Toggle(state.feeEnabled, onToggleFee)
        }
        if (state.feeEnabled) {
            // مثل WebView: خط جداکنندهٔ بالا، برچسب «مبلغ کارمزد (واحد)» و فیلد تمام‌عرض راست‌چین (نه ردیف ۵د).
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(AddTransactionColors.FeeDivider))
                WebText(
                    "مبلغ کارمزد (" + state.currency + ")", 11f, AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 16.5f,
                    modifier = Modifier.padding(top = 7.5.dp, bottom = 3.75.dp),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(33.dp)
                        .ring(if (error != null) AddTransactionColors.FieldErrorRing else Color.Transparent, 11.25.dp)
                        .panel(AddTransactionColors.InputBg, if (error != null) AddTransactionColors.FieldErrorBorder else AddTransactionColors.FeeInputBorder, 11.25.dp)
                        .clickable(onClick = onTapFee)
                        .padding(horizontal = 12.25.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.feeText.isNotEmpty()) {
                        WebText(state.feeText, 12f, AddTransactionColors.AmountText, FontWeight.Bold, lineHeight = 16f, ltr = true)
                    }
                }
                if (error != null) {
                    // `text-[10px] text-rose-400 font-medium mt-1` زیر فیلد کارمزد (input، نه دکمه؛ پس روی فیلد نمی‌نشیند).
                    Text(error, Modifier.padding(top = 3.75.dp).webLineBox(10f, 15f), style = webStyle(10f, AddTransactionColors.InlineError, FontWeight.Medium, lineHeight = 15f))
                }
            }
        }
    }
}

@Composable
private fun SubmitBar(state: AddTransactionUiState, onSubmit: () -> Unit, modifier: Modifier) {
    // C-2: ثبت سند اصلاحی کهربایی (`bg-amber-500 text-stone-950`).
    val amber = if (state.correction != null) amberSubmitColors(state.themeRaw) else null
    val submitBg = amber?.first ?: AddTransactionColors.solid(state.type)
    val submitText = amber?.second ?: AddTransactionColors.onSolid(state.type)
    // نمونهٔ دکمه‌ها (مالک ۲۰۲۶-۱۲-۳۰): دکمهٔ اصلی مشترک ۵۲dp با گوشهٔ ۱۴، گرادیان بسیار ملایم و سایهٔ نرم به رنگ نوع سند، فشردن ۰٫۹۷.
    // B182: فاصله از نوار اشاره‌ای را ریشهٔ Activity نگه می‌دارد (inset این‌جا دوباره گرفته نمی‌شد و نوار خالی دوم می‌ساخت).
    Box(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
        AppButton(
            state.submitLabel, onSubmit, Modifier.fillMaxWidth(), enabled = !state.busy, primary = submitBg, onPrimary = submitText, textSize = 13.5f,
            leading = { c -> LucideIcon(Lucide.Check, 18.dp, c, strokeWidth = 3f) },
        )
    }
}
