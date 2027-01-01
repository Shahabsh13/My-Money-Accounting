package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.ui.components.appButtonTonal
import androidx.compose.ui.draw.shadow
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.RecurringTemplate
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMotion
import com.maymoney.app.ui.datepicker.JalaliDatePickerSheet
import com.maymoney.app.ui.feature.addtransaction.AccountPickerPalette
import com.maymoney.app.ui.feature.addtransaction.AccountPickerSheet
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPalette
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPanel
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.transactions.TransactionToast
import com.maymoney.app.ui.theme.Vazirmatn

/** کنش‌های لایه‌های نوشتن صفحهٔ دوره‌ای (فاز C، C-7). */
data class RecurringDialogActions(
    val closeForm: () -> Unit = {},
    val template: (RecurringTemplate) -> Unit = {},
    val type: (String) -> Unit = {},
    val title: (String) -> Unit = {},
    val description: (String) -> Unit = {},
    val day: (String) -> Unit = {},
    val interval: (String) -> Unit = {},
    val max: (String) -> Unit = {},
    val autoCreate: (Boolean) -> Unit = {},
    val shiftDate: (Int) -> Unit = {},
    val openDate: () -> Unit = {},
    val openSelect: (RecurringSelectUi.Kind) -> Unit = {},
    val chooseSelect: (Int) -> Unit = {},
    val closeSelect: () -> Unit = {},
    val submit: () -> Unit = {},
    val openKeypad: (Boolean) -> Unit = {},
    val keypadDigits: (String) -> Unit = {},
    val keypadBackspace: () -> Unit = {},
    val keypadClear: () -> Unit = {},
    val keypadConfirm: () -> Unit = {},
    val keypadClose: () -> Unit = {},
    val openPicker: (RecurringPickerTarget) -> Unit = {},
    val pickerTab: (String) -> Unit = {},
    val pickerSearch: (String) -> Unit = {},
    val pickerToggle: (Int) -> Unit = {},
    val pickerChoose: (Int) -> Unit = {},
    val closePicker: () -> Unit = {},
    val datePicked: (JalaliDate) -> Unit = {},
    val closeDatePicker: () -> Unit = {},
    val closeShortcut: () -> Unit = {},
    val shortcutType: (String) -> Unit = {},
    val shortcutName: (String) -> Unit = {},
    val shortcutDescription: (String) -> Unit = {},
    val clearShortcutTo: () -> Unit = {},
    val clearShortcutFrom: () -> Unit = {},
    val saveShortcut: () -> Unit = {},
    val cancelDelete: () -> Unit = {},
    val confirmDelete: () -> Unit = {},
    val closeAlert: () -> Unit = {},
    val consumeToast: () -> Unit = {},
) {
    companion object {
        fun of(vm: RecurringViewModel) = RecurringDialogActions(
            closeForm = vm::closeForm, template = vm::applyTemplate, type = vm::setType, title = vm::setTitle,
            description = vm::setDescription, day = vm::setDayOfMonth, interval = vm::setInterval, max = vm::setMaxExecutions,
            autoCreate = vm::setAutoCreate, shiftDate = vm::shiftStartDate, openDate = vm::openStartDatePicker, openSelect = vm::openSelect,
            chooseSelect = vm::chooseSelect, closeSelect = vm::closeSelect, submit = vm::submitForm, openKeypad = vm::openKeypad,
            keypadDigits = vm::keypadDigits, keypadBackspace = vm::keypadBackspace, keypadClear = vm::keypadClear,
            keypadConfirm = vm::keypadConfirm, keypadClose = vm::keypadClose, openPicker = vm::openPicker, pickerTab = vm::pickerTab,
            pickerSearch = vm::pickerSearch, pickerToggle = vm::pickerToggle, pickerChoose = vm::pickerChoose, closePicker = vm::closePicker,
            datePicked = vm::datePicked, closeDatePicker = vm::closeDatePicker, closeShortcut = vm::closeShortcutForm,
            shortcutType = vm::setShortcutType, shortcutName = vm::setShortcutName, shortcutDescription = vm::setShortcutDescription,
            clearShortcutTo = vm::clearShortcutTo, clearShortcutFrom = vm::clearShortcutFrom, saveShortcut = vm::saveShortcut,
            cancelDelete = vm::cancelDeleteShortcut, confirmDelete = vm::confirmDeleteShortcut, closeAlert = vm::closeAlert,
            consumeToast = vm::consumeToast,
        )
    }
}

/** رنگ‌های لایه‌های نوشتن، سنجیده با مرجع‌های `docs/references/phaseC/recurring-*`/`shortcut-*` (تیره/روشن). */
data class RecurringFormPalette(
    val isLight: Boolean,
    val Page: Color, val HeaderBg: Color, val Divider: Color, val IconBg: Color, val IconBorder: Color, val Amber: Color,
    val Title: Color, val Sub: Color, val CloseBg: Color, val CloseIcon: Color,
    val ChipBg: Color, val ChipBorder: Color, val ChipText: Color, val SectionLabel: Color, val Label: Color,
    val SegBg: Color, val SegBorder: Color, val SegIdle: Color,
    val ExpenseBg: Color, val ExpenseBorder: Color, val ExpenseText: Color,
    val IncomeBg: Color, val IncomeBorder: Color, val IncomeText: Color,
    val TransferBg: Color, val TransferBorder: Color, val TransferText: Color,
    val InputBg: Color, val InputBorder: Color, val InputText: Color, val Placeholder: Color, val Ring: Color,
    val SelectBg: Color, val SelectBorder: Color, val TagBg: Color, val TagBorder: Color, val TagText: Color, val Code: Color,
    val MarkBorder: Color,
    val BoxBg: Color, val BoxBorder: Color, val Emerald: Color, val ScheduleTitle: Color, val RowBorder: Color, val RowTitle: Color,
    val SmallSelectBg: Color, val SmallSelectText: Color, val StepBg: Color, val StepIcon: Color,
    val FooterBg: Color, val FooterBorder: Color, val SubmitFrom: Color, val SubmitTo: Color, val SubmitText: Color,
    // پایین‌برگهٔ میانبر
    val ScPage: Color, val ScSegBg: Color, val ScExpense: Color, val ScIncome: Color, val ScActiveText: Color,
    val ScFieldBg: Color, val ScIconBg: Color, val ScIconBorder: Color, val Rose: Color, val ScPlaceholder: Color, val ScChevron: Color,
    val ScOptionalBg: Color, val ScOptionalText: Color, val ScCancelBg: Color,
    val Scrim: Color, val CardBg: Color, val CardBorder: Color, val DeleteBg: Color,
    val labelWeight: FontWeight,
) {
    companion object {
        val Dark = RecurringFormPalette(
            isLight = false,
            Page = Color(0xFF181B20), HeaderBg = Color(0xFF101214), Divider = Color(0xFF39414D), IconBg = Color(0x33FE9A00),
            IconBorder = Color(0x4DFE9A00), Amber = Color(0xFFFFB900), Title = Color(0xFFF8FAFC), Sub = Color(0xFF94A3B8),
            CloseBg = Color(0xFF252A32), CloseIcon = Color(0xFF94A3B8),
            ChipBg = Color(0xFF2C323B), ChipBorder = Color(0xFF46515F), ChipText = Color(0xFFCBD5E1), SectionLabel = Color(0xFF94A3B8),
            Label = Color(0xFFCBD5E1), SegBg = Color(0xFF252A32), SegBorder = Color(0xFF46515F), SegIdle = Color(0xFF94A3B8),
            ExpenseBg = Color(0x33FF2056), ExpenseBorder = Color(0x66FF2056), ExpenseText = Color(0xFFFFA1AD),
            IncomeBg = Color(0x3300BC7D), IncomeBorder = Color(0x6600BC7D), IncomeText = Color(0xFF5EE9B5),
            TransferBg = Color(0x3300A6F4), TransferBorder = Color(0x6600A6F4), TransferText = Color(0xFF74D4FF),
            InputBg = Color(0xFF181B20), InputBorder = Color(0xFF39414D), InputText = Color(0xFFF8FAFC), Placeholder = Color(0xFF64748B),
            Ring = Color(0x59F43F5E),
            SelectBg = Color(0xFF20242B), SelectBorder = Color(0xFF39414D), TagBg = Color(0xFF252A32), TagBorder = Color(0xFF46515F),
            TagText = Color(0xFF94A3B8), Code = Color(0xFF94A3B8), MarkBorder = Color(0x7394A3B8),
            BoxBg = Color(0xFF252A32), BoxBorder = Color(0xFF46515F), Emerald = Color(0xFF00D492), ScheduleTitle = Color(0xFFFFB900),
            RowBorder = Color(0xFF596575), RowTitle = Color(0xFFE5E7EB), SmallSelectBg = Color(0xFF2C323B), SmallSelectText = Color(0xFFE5E7EB),
            StepBg = Color(0xFF252A32), StepIcon = Color(0xFFCBD5E1),
            FooterBg = Color(0xFF1C1917), FooterBorder = Color(0xFF39414D), SubmitFrom = Color(0xFFFE9A00), SubmitTo = Color(0xFFE17100),
            SubmitText = Color(0xFF0C0A09),
            ScPage = Color(0xFF181B20), ScSegBg = Color(0xFF101214), ScExpense = Color(0xFFFF2056), ScIncome = Color(0xFF00BC7D),
            ScActiveText = Color(0xFFFFFFFF), ScFieldBg = Color(0xFF101214), ScIconBg = Color(0xFF181B20), ScIconBorder = Color(0xFF39414D),
            Rose = Color(0xFFFF637E), ScPlaceholder = Color(0xFF64748B), ScChevron = Color(0xFF64748B), ScOptionalBg = Color(0xFF181B20),
            ScOptionalText = Color(0xFF64748B), ScCancelBg = Color(0xFF252A32),
            Scrim = Color(0x73020817), CardBg = Color(0xFF252A32), CardBorder = Color(0xFF39414D), DeleteBg = Color(0xFFFF2056),
            labelWeight = FontWeight.Bold,
        )
        val Light = RecurringFormPalette(
            isLight = true,
            Page = Color(0xFFEEF3F6), HeaderBg = Color(0xFFF1F5F9), Divider = Color(0xFFC8D5DE), IconBg = Color(0xFFF5EFE0),
            IconBorder = Color(0xFFD9C28C), Amber = Color(0xFF986F14), Title = Color(0xFF26343E), Sub = Color(0xFF475569),
            CloseBg = Color(0xFFF1F5F9), CloseIcon = Color(0xFF475569),
            ChipBg = Color(0xFFE1E8ED), ChipBorder = Color(0xFFC8D5DE), ChipText = Color(0xFF475569), SectionLabel = Color(0xFF475569),
            Label = Color(0xFF475569), SegBg = Color(0xFFE1E8ED), SegBorder = Color(0xFFC8D5DE), SegIdle = Color(0xFF475569),
            ExpenseBg = Color(0xFFF7E8E9), ExpenseBorder = Color(0xFFE2B4BA), ExpenseText = Color(0xFFB23A4B),
            IncomeBg = Color(0xFFE3F1EB), IncomeBorder = Color(0xFFB4D6C6), IncomeText = Color(0xFF167257),
            TransferBg = Color(0xFFE8F1F6), TransferBorder = Color(0xFFB6CCD9), TransferText = Color(0xFF2E6786),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0xFFC3D1DB), InputText = Color(0xFF17212B), Placeholder = Color(0xFF455060),
            Ring = Color(0x59F43F5E),
            SelectBg = Color(0xFFEEF3F6), SelectBorder = Color(0xFFC8D5DE), TagBg = Color(0xFFE1E8ED), TagBorder = Color(0xFFC8D5DE),
            TagText = Color(0xFF475569), Code = Color(0xFF475569), MarkBorder = Color(0x5994A3B8),
            BoxBg = Color(0xFFE1E8ED), BoxBorder = Color(0xFFC8D5DE), Emerald = Color(0xFF065337), ScheduleTitle = Color(0xFF5A471E),
            RowBorder = Color(0xFFC8D5DE), RowTitle = Color(0xFF475569), SmallSelectBg = Color(0xFFD5E0E6), SmallSelectText = Color(0xFF475569),
            StepBg = Color(0xFFF1F5F9), StepIcon = Color(0xFF475569),
            FooterBg = Color(0xFFEEF3F6), FooterBorder = Color(0xFFCBD5E1), SubmitFrom = Color(0xFFFE9A00), SubmitTo = Color(0xFFE17100),
            SubmitText = Color(0xFF0C0A09),
            ScPage = Color(0xFFEEF3F6), ScSegBg = Color(0xFFD9E3E9), ScExpense = Color(0xFFC75C6C), ScIncome = Color(0xFF2B8A73),
            ScActiveText = Color(0xFFFFFFFF), ScFieldBg = Color(0xFFD9E3E9), ScIconBg = Color(0xFFF1F5F9), ScIconBorder = Color(0xFFE2E8F0),
            Rose = Color(0xFF9B1B33), ScPlaceholder = Color(0xFF394354), ScChevron = Color(0xFF8796A3), ScOptionalBg = Color(0xFFEEF3F6),
            ScOptionalText = Color(0xFF455060), ScCancelBg = Color(0xFFF1F5F9),
            Scrim = Color(0x990F172A), CardBg = Color(0xFFE1E8ED), CardBorder = Color(0xFFC8D5DE), DeleteBg = Color(0xFFC75C6C),
            labelWeight = FontWeight.Medium,
        )

        fun forTheme(raw: String?): RecurringFormPalette = if (raw == "light") Light else Dark
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** لمس‌ها را از لایهٔ زیرین می‌گیرد بی آنکه معناشناسی لایه را در یک گره ادغام کند (clickable ادغام می‌کرد؛ مثل C-5b `1e0f433`). */
private fun Modifier.blockLayer(): Modifier = this.pointerInput(Unit) { detectTapGestures { } }

private fun Modifier.boxed(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

/** `ring-1 ring-rose-500/30` (سایهٔ ۱px بیرون جعبه، WebView: `0 0 0 1px`). */
private fun Modifier.ring(on: Boolean, color: Color, radius: Dp): Modifier = if (!on) this else this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(
        color = color, topLeft = Offset(-w / 2, -w / 2), size = Size(size.width + w, size.height + w),
        cornerRadius = CornerRadius(radius.toPx() + w / 2), style = Stroke(w),
    )
}

private fun style(size: Float, color: Color, weight: FontWeight, lineHeight: Float, align: TextAlign = TextAlign.Start, mono: Boolean = false) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    color = color,
    textAlign = align,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMotion.Motion,
)

@Composable
fun BoxScope.RecurringOverlays(state: RecurringUiState, actions: RecurringDialogActions) {
    val p = RecurringFormPalette.forTheme(state.themeRaw)
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) {
        val sub = state.picker != null || state.datePicker != null || state.keypad != null || state.select != null
        state.form?.let { form ->
            BackHandler(enabled = !sub) { actions.closeForm() }
            // هر فرم تازه (تعریف جدید / ویرایش قاعدهٔ دیگر) از بالا شروع می‌شود؛ بی key، rememberScrollState فرم قبلی می‌ماند
            // وقتی بستن و باز کردن در یک قاب رخ دهد.
            key(form.editingPosition ?: -1) { RecurringFormPage(form, p, actions) }
        }
        state.shortcutForm?.let { form ->
            BackHandler(enabled = !sub) { actions.closeShortcut() }
            key(form.editingPosition ?: -1) { ShortcutFormPage(form, p, actions) }
        }
        state.shortcutDelete?.let {
            BackHandler { actions.cancelDelete() }
            DeleteDialog(p, actions)
        }
        state.select?.let { select ->
            BackHandler { actions.closeSelect() }
            SelectSheet(select, p, actions)
        }
        state.keypad?.let { keypad ->
            BackHandler { actions.keypadClose() }
            AmountKeypadPanel(
                state = keypad,
                palette = AmountKeypadPalette.forTheme(state.themeRaw),
                onDigits = actions.keypadDigits,
                onBackspace = actions.keypadBackspace,
                onClear = actions.keypadClear,
                onConfirm = actions.keypadConfirm,
                onClose = actions.keypadClose,
            )
        }
        state.picker?.let { picker ->
            BackHandler { actions.closePicker() }
            AccountPickerSheet(
                state = picker,
                onTab = actions.pickerTab,
                onSearch = actions.pickerSearch,
                onToggle = actions.pickerToggle,
                onChoose = actions.pickerChoose,
                onDismiss = actions.closePicker,
                palette = AccountPickerPalette.forTheme(state.themeRaw),
                subtitle = state.pickerSubtitle,
                showAddButtons = false,
            )
        }
        state.datePicker?.let { d ->
            JalaliDatePickerSheet(
                value = d.value,
                today = d.today,
                onDateSelected = actions.datePicked,
                onDismiss = actions.closeDatePicker,
                allowFuture = true,
                themeRaw = state.themeRaw,
            )
        }
        state.alert?.let { message ->
            BackHandler { actions.closeAlert() }
            AlertDialog(message, p, actions.closeAlert)
        }
        state.toast?.let { t ->
            TransactionToast(t, onUndo = {}, onDone = actions.consumeToast, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
        }
    }
}

// ── فرم `Eq` ─────────────────────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun RecurringFormPage(form: RecurringFormUi, p: RecurringFormPalette, actions: RecurringDialogActions) {
    val draft = form.draft
    val show = form.submitted
    Column(Modifier.fillMaxSize().background(p.Page).blockLayer().windowInsetsPadding(WindowInsets.statusBars).padding(top = 7.5.dp)) {
        // سربرگ (۶۸، `px-5 py-4 border-b`).
        Row(
            Modifier.fillMaxWidth().height(68.dp).background(p.HeaderBg).drawBehind {
                drawLine(p.Divider, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
            }.padding(horizontal = 18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(37.dp).boxed(p.IconBg, p.IconBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                LucideIcon(Lucide.Repeat2, 20.dp, p.Amber)
            }
            Spacer(Modifier.width(9.375.dp))
            Column(Modifier.weight(1f)) {
                WebText(if (form.editing) "ویرایش تراکنش دوره‌ای" else "تعریف تراکنش دوره‌ای جدید", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                Spacer(Modifier.height(1.875.dp))
                WebText("زمان‌بندی خودکار یا یادآوری سررسید دوره‌ها", 10f, p.Sub, if (p.isLight) FontWeight.Medium else FontWeight.Normal, lineHeight = 15f)
            }
            Box(
                Modifier.size(33.dp).clip(RoundedCornerShape(50)).background(p.CloseBg).clickable(onClick = actions.closeForm)
                    .semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
        }
        // پایین: `space-y-4` (۱۵) تا پانویس چسبان داخل فرم WebView (فرم `pb-0`)، نه ۱۸٫۷۵.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 18.75.dp, end = 18.75.dp, top = 18.75.dp, bottom = 15.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            if (!form.editing) Templates(form.templates, p, actions)
            // «نوع تراکنش».
            Column {
                Label("نوع تراکنش", p)
                Row(
                    Modifier.fillMaxWidth().height(41.5.dp).boxed(p.SegBg, p.SegBorder, 15.dp).padding(3.75.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                ) {
                    TypeButton("هزینه", Lucide.ArrowUpLeft, draft.type == "expense", p.ExpenseBg, p.ExpenseBorder, p.ExpenseText, p) { actions.type("expense") }
                    TypeButton("درآمد", Lucide.ArrowDownRight, draft.type == "income", p.IncomeBg, p.IncomeBorder, p.IncomeText, p) { actions.type("income") }
                    TypeButton("انتقال", Lucide.ArrowLeftRight, draft.type == "transfer", p.TransferBg, p.TransferBorder, p.TransferText, p) { actions.type("transfer") }
                }
            }
            Column {
                Label("عنوان تراکنش دوره‌ای *", p)
                TextInput(draft.title, actions.title, "مثلاً: اجاره‌بها، شارژ ساختمان، حقوق ماهانه...", 36.8f, p, invalid = show && form.errors.title)
            }
            Column {
                Label("مبلغ هر دوره (${form.currency}) *", p)
                Box(
                    Modifier.fillMaxWidth().height(40.8.dp).ring(show && form.errors.amount, p.Ring, 11.25.dp)
                        .boxed(p.InputBg, p.InputBorder, 11.25.dp).tap { actions.openKeypad(false) }.padding(horizontal = 13.125.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val empty = form.amountText.isEmpty()
                    Text(
                        if (empty) "۰" else form.amountText,
                        style = style(14f, if (empty) p.Placeholder else p.InputText, FontWeight.Bold, 20f, TextAlign.Start, mono = true),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(9.375.dp)) {
                if (draft.type != "transfer") {
                    AccountBox("سرفصل دسته‌بندی", form.category, p) { actions.openPicker(RecurringPickerTarget.CATEGORY) }
                } else {
                    AccountBox("به حساب مقصد", form.to, p, invalid = show && form.errors.toAccount) { actions.openPicker(RecurringPickerTarget.TO) }
                }
                AccountBox(if (draft.type == "transfer") "از حساب مبدأ" else "حساب بانکی / صندوق", form.from, p) {
                    actions.openPicker(RecurringPickerTarget.FROM)
                }
            }
            ScheduleBox(form, p, actions)
            RegistrationBox(form, p, actions)
            Column {
                Label("توضیحات و یادداشت (اختیاری)", p)
                TextInput(draft.description, actions.description, "مثلاً: شماره کارت صاحبخانه یا کد اشتراک...", 36.8f, p)
            }
        }
        // `hesabno-sticky-form-footer`: ۶۴٫۸ با `pt-3 border-t`.
        Box(
            Modifier.fillMaxWidth().height(64.8.dp).background(p.FooterBg).drawBehind {
                drawLine(p.FooterBorder, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx())
            }.padding(start = 18.75.dp, end = 18.75.dp, top = 12.25.dp, bottom = 15.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().height(37.5.dp)
                    .shadow(6.dp, RoundedCornerShape(15.dp), clip = false, ambientColor = p.SubmitTo.copy(alpha = 0.35f), spotColor = p.SubmitTo.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.horizontalGradient(listOf(p.SubmitFrom, p.SubmitTo))).clickable(onClick = actions.submit),
                contentAlignment = Alignment.Center,
            ) {
                WebText(if (form.editing) "ذخیره تغییرات تراکنش دوره‌ای" else "ثبت و فعال‌سازی تراکنش دوره‌ای", 11.25f, p.SubmitText, FontWeight.Black, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun Label(text: String, p: RecurringFormPalette) {
    // label درون‌خطی `text-[11px] font-bold` در سطر ۱۷ (۳ از بالا)، `mb-1`.
    Box(Modifier.fillMaxWidth().height(19.5.dp)) {
        Box(Modifier.padding(top = 3.dp).height(16.5.dp), contentAlignment = Alignment.CenterStart) {
            WebText(text, 11f, p.Label, FontWeight.Bold, lineHeight = 16.5f)
        }
    }
    Spacer(Modifier.height(3.75.dp))
}

@Composable
private fun Templates(templates: List<RecurringTemplate>, p: RecurringFormPalette, actions: RecurringDialogActions) {
    Column {
        Row(Modifier.height(16.5.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Sparkles, 13.dp, p.Amber)
            Spacer(Modifier.width(5.625.dp))
            WebText("الگوهای آماده و پرتکرار:", 11f, p.SectionLabel, FontWeight.Bold, lineHeight = 16.5f)
        }
        Spacer(Modifier.height(5.625.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 3.75.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
        ) {
            templates.forEach { t ->
                Row(
                    Modifier.height(29.8.dp).boxed(p.ChipBg, p.ChipBorder, 11.25.dp).tap { actions.template(t) }.padding(horizontal = 9.375.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(t.icon, style = style(11f, p.ChipText, FontWeight.Medium, 16.5f))
                    Spacer(Modifier.width(3.75.dp))
                    WebText(t.name, 11f, p.ChipText, FontWeight.Medium, lineHeight = 16.5f)
                }
            }
        }
    }
}

@Composable
private fun RowScope.TypeButton(label: String, icon: Lucide, active: Boolean, bg: Color, border: Color, fg: Color, p: RecurringFormPalette, onClick: () -> Unit) {
    Row(
        Modifier.weight(1f).height(32.dp).boxed(if (active) bg else null, if (active) border else null, 11.25.dp).tap(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (active) fg else p.SegIdle
        LucideIcon(icon, 15.dp, color)
        Spacer(Modifier.width(5.625.dp))
        WebText(label, 11.25f, color, if (p.isLight && !active) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
    }
}

@Composable
private fun TextInput(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    height: Float,
    p: RecurringFormPalette,
    invalid: Boolean = false,
    align: TextAlign = TextAlign.Start,
    numeric: Boolean = false,
    radius: Dp = 11.25.dp,
    bg: Color = p.InputBg,
    horizontal: Dp = 13.125.dp,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val s = style(12f, p.InputText, FontWeight.Normal, 16f, align, mono = numeric)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = s,
        cursorBrush = SolidColor(p.InputText),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = modifier.height(height.dp).ring(invalid, p.Ring, radius).boxed(bg, p.InputBorder, radius).padding(horizontal = horizontal),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = s.copy(color = p.Placeholder), maxLines = 1, modifier = Modifier.fillMaxWidth())
                inner()
            }
        },
    )
}

/** جعبهٔ `Oo`: برچسب، شکلک ۳۰، نام (با لوگوی بانک) و فلش؛ «کد N» برداشته شد (B197). */
@Composable
private fun AccountBox(label: String, account: FormAccountUi, p: RecurringFormPalette, invalid: Boolean = false, onClick: () -> Unit) {
    Column {
        Box(Modifier.fillMaxWidth().height(15.dp), contentAlignment = Alignment.CenterStart) {
            WebText(label, 11.25f, p.Label, FontWeight.Medium, lineHeight = 15f)
        }
        Spacer(Modifier.height(3.75.dp))
        Row(
            Modifier.fillMaxWidth().height(50.8.dp).ring(invalid, p.Ring, 15.dp)
                .boxed(p.SelectBg, p.SelectBorder, 15.dp).tap(onClick).padding(horizontal = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val picture = account.picture
            if (picture != null) {
                Box(Modifier.size(30.dp).boxed(p.TagBg, p.SelectBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                    Text(picture, style = style(15f, p.Title, FontWeight.Normal, 22.5f, TextAlign.Center))
                }
            } else {
                Box(Modifier.size(30.dp).boxed(p.TagBg, p.TagBorder, 11.25.dp), contentAlignment = Alignment.Center) {
                    Text("🏷️", style = style(11.25f, p.TagText, FontWeight.Normal, 15f, TextAlign.Center))
                }
            }
            Spacer(Modifier.width(9.375.dp))
            Column(Modifier.weight(1f)) {
                val name = account.name
                if (name != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WebText(name, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f)
                        account.logo?.let { logo -> BankMark(logo, account.logoBackground, p) }
                    }
                } else {
                    WebText(account.placeholder, 11.25f, p.Placeholder, lineHeight = 15f)
                }
            }
            Spacer(Modifier.width(9.375.dp))
            LucideIcon(Lucide.ChevronDown, 17.dp, p.Sub)
        }
    }
}

/** `hesabno-bank-mark` (069): کادر ۱۸ با گوشهٔ ۶ و تصویر ۱۶، ۴px پس از نام. */
@Composable
private fun BankMark(logo: ByteArray, background: Long?, p: RecurringFormPalette) {
    val bitmap = remember(logo) { BitmapFactory.decodeByteArray(logo, 0, logo.size)?.asImageBitmap() } ?: return
    Spacer(Modifier.width(4.dp))
    Box(
        Modifier.size(18.dp).boxed(background?.let { Color(it) } ?: Color(0xFFD9EEF7), p.MarkBorder, 6.dp).padding(2.dp),
        contentAlignment = Alignment.Center,
    ) { Image(bitmap, contentDescription = null, modifier = Modifier.size(14.dp)) }
}

@Composable
private fun SectionBox(content: @Composable ColumnScope.() -> Unit, p: RecurringFormPalette) {
    Column(
        Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.BoxBg).padding(13.125.dp),
        verticalArrangement = Arrangement.spacedBy(11.25.dp),
        content = content,
    )
}

@Composable
private fun ScheduleBox(form: RecurringFormUi, p: RecurringFormPalette, actions: RecurringDialogActions) {
    val draft = form.draft
    SectionBox({
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Clock, 14.dp, p.ScheduleTitle.takeIf { !p.isLight } ?: p.Amber)
            Spacer(Modifier.width(5.625.dp))
            WebText("زمان‌بندی دوره تکرار", 11.25f, p.ScheduleTitle, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f))
            WebText("سررسیدهای منظم", 10f, p.Sub, lineHeight = 15f)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
            Column(Modifier.weight(1f)) {
                Label("دوره تکرار", p)
                Row(
                    Modifier.fillMaxWidth().height(37.dp).boxed(p.SelectBg.takeIf { false } ?: p.BoxBg, p.InputBorder, 11.25.dp)
                        .tap { actions.openSelect(RecurringSelectUi.Kind.FREQUENCY) }.padding(horizontal = 11.25.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText(form.frequencyLabel, 12f, p.InputText, lineHeight = 16f, modifier = Modifier.weight(1f))
                    LucideIcon(Lucide.ChevronDown, 14.dp, p.InputText)
                }
            }
            Column(Modifier.weight(1f)) {
                if (draft.frequency == "monthly") {
                    Label("روز ماه (۱ تا ۳۱)", p)
                    TextInput(form.dayText, actions.day, "", 33f, p, align = TextAlign.Center, numeric = true, horizontal = 11.25.dp)
                } else {
                    Label("فاصله تکرار (ضریب)", p)
                    TextInput(form.intervalText, actions.interval, "", 33f, p, align = TextAlign.Center, numeric = true, horizontal = 11.25.dp)
                }
            }
        }
        Column(Modifier.padding(top = 3.75.dp), verticalArrangement = Arrangement.spacedBy(9.375.dp)) {
            Column {
                Label("تاریخ شروع (شمسی)", p)
                DateBox(form, p, actions)
            }
            Column {
                Label("حداکثر دفعات اجرا", p)
                TextInput(form.maxText, actions.max, "نامحدود", 40.5f, p, align = TextAlign.Center, numeric = true, radius = 15.dp, horizontal = 11.25.dp)
            }
        }
    }, p)
}

/** ردیف تاریخ `B0` (۵۳٫۸): تقویم + برچسب، روز قبل/بعد (بی سقف: `allowFuture`). */
@Composable
private fun DateBox(form: RecurringFormUi, p: RecurringFormPalette, actions: RecurringDialogActions) {
    Row(
        Modifier.fillMaxWidth().height(53.8.dp).boxed(p.SelectBg, p.SelectBorder, 15.dp).tap(actions.openDate).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(3.75.dp))
        LucideIcon(Lucide.Calendar, 18.dp, p.Sub)
        Spacer(Modifier.width(11.25.dp))
        WebText(form.dateLabel, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f), mono = true)
        Box(Modifier.size(29.3.dp).boxed(p.StepBg, null, 7.5.dp).tap { actions.shiftDate(-1) }, contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.ChevronRight, 18.dp, p.StepIcon)
        }
        Spacer(Modifier.width(3.75.dp))
        Box(Modifier.size(29.3.dp).boxed(p.StepBg, null, 7.5.dp).tap { actions.shiftDate(1) }, contentAlignment = Alignment.Center) {
            LucideIcon(Lucide.ChevronLeft, 18.dp, p.StepIcon)
        }
        Spacer(Modifier.width(3.75.dp))
    }
}

@Composable
private fun RegistrationBox(form: RecurringFormUi, p: RecurringFormPalette, actions: RecurringDialogActions) {
    SectionBox({
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Bell, 14.dp, p.Emerald)
            Spacer(Modifier.width(5.625.dp))
            WebText("نحوه ثبت و یادآوری", 11.25f, p.Emerald, FontWeight.Bold, lineHeight = 15f)
        }
        OptionRow("ثبت کاملاً خودکار", "در روز سررسید، تراکنش بدون نیاز به تأیید ثبت شود", p) {
            val on = form.draft.autoCreate
            Box(
                Modifier.size(15.dp).boxed(if (on) p.Emerald else p.InputBg, if (on) null else p.RowBorder, 3.dp).tap { actions.autoCreate(!on) }
                    .semantics { contentDescription = "ثبت کاملاً خودکار" },
                contentAlignment = Alignment.Center,
            ) { if (on) LucideIcon(Lucide.Check, 11.dp, Color.White, strokeWidth = 3f) }
        }
        OptionRow("یادآوری قبل از سررسید", "چند روز زودتر اعلان یا نشان هشدار نمایش داده شود", p) {
            Row(
                Modifier.height(29.5.dp).boxed(p.SmallSelectBg, p.InputBorder, 7.5.dp).tap { actions.openSelect(RecurringSelectUi.Kind.REMINDER) }
                    .padding(horizontal = 9.375.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WebText(form.reminderLabel, 12f, p.SmallSelectText, lineHeight = 16f)
                Spacer(Modifier.width(5.625.dp))
                LucideIcon(Lucide.ChevronDown, 12.dp, p.SmallSelectText)
            }
        }
    }, p)
}

@Composable
private fun OptionRow(title: String, sub: String, p: RecurringFormPalette, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.6.dp).boxed(p.BoxBg, p.RowBorder, 11.25.dp).padding(horizontal = 9.375.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            WebText(title, 11.25f, p.RowTitle, FontWeight.Bold, lineHeight = 15f)
            Spacer(Modifier.height(1.875.dp))
            WebText(sub, 10f, p.Sub, lineHeight = 15f)
        }
        Spacer(Modifier.width(9.375.dp))
        trailing()
    }
}

/** برگهٔ گزینه‌های `<select>` (WebView فهرست بومی Android را نشان می‌دهد). */
@Composable
private fun SelectSheet(select: RecurringSelectUi, p: RecurringFormPalette, actions: RecurringDialogActions) {
    Box(Modifier.fillMaxSize().background(p.Scrim).pointerInput(Unit) { detectTapGestures { actions.closeSelect() } }, contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 30.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(18.75.dp), p.CardBg).blockLayer().padding(vertical = 9.375.dp)) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.75.dp).height(33.dp), contentAlignment = Alignment.CenterStart) {
                WebText(select.title, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
            }
            select.options.forEachIndexed { i, label ->
                Row(
                    Modifier.fillMaxWidth().height(41.25.dp).clickable { actions.chooseSelect(i) }.padding(horizontal = 18.75.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText(label, 12f, if (i == select.selected) p.Amber else p.InputText, if (i == select.selected) FontWeight.Bold else FontWeight.Normal, lineHeight = 16f, modifier = Modifier.weight(1f))
                    if (i == select.selected) LucideIcon(Lucide.Check, 16.dp, p.Amber)
                }
            }
        }
    }
}

// ── پایین‌برگهٔ میانبر (`P9`) ────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun ShortcutFormPage(form: ShortcutFormUi, p: RecurringFormPalette, actions: RecurringDialogActions) {
    val draft = form.draft
    val income = form.income
    val accent = if (income) p.ScIncome else p.ScExpense
    val show = form.submitted
    Column(Modifier.fillMaxSize().background(p.ScPage).blockLayer().windowInsetsPadding(WindowInsets.statusBars)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.75.dp)) {
            // سربرگ (`border-b pb-3`، ۴۶).
            Row(
                Modifier.fillMaxWidth().height(46.dp).drawBehind {
                    drawLine(p.Divider, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
                }.padding(bottom = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(30.dp).boxed(if (income) p.IncomeBg else p.ExpenseBg, null, 11.25.dp),
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.Zap, 16.dp, if (income) p.Emerald else p.Rose.takeIf { !p.isLight } ?: p.ExpenseText) }
                Spacer(Modifier.width(7.5.dp))
                Column(Modifier.weight(1f)) {
                    WebText(if (form.editing) "ویرایش میانبر" else "میانبر جدید", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
                    WebText("قالب آماده برای ثبت سریع تراکنش", 10f, p.Sub, if (p.isLight) FontWeight.Medium else FontWeight.Normal, lineHeight = 15f)
                }
                Box(
                    Modifier.size(29.3.dp).boxed(p.CloseBg, null, 11.25.dp).clickable(onClick = actions.closeShortcut)
                        .semantics { contentDescription = "بستن" },
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
            }
            Spacer(Modifier.height(15.dp))
            Row(Modifier.fillMaxWidth().height(39.5.dp).boxed(p.ScSegBg, p.Divider, 15.dp).padding(3.75.dp)) {
                ScTypeButton("درآمد", Lucide.TrendingUp, income, p.ScIncome, p) { actions.shortcutType("income") }
                ScTypeButton("هزینه", Lucide.TrendingDown, !income, p.ScExpense, p) { actions.shortcutType("expense") }
            }
            Spacer(Modifier.height(15.dp))
            Column(verticalArrangement = Arrangement.spacedBy(13.125.dp)) {
                Column {
                    ScLabelRow(p, required = true, error = if (show && form.errors.name) "الزامی است" else null) {
                        WebText("عنوان میانبر", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
                    }
                    Spacer(Modifier.height(3.75.dp))
                    TextInput(draft.name, actions.shortcutName, "مثلاً خرید نان، حقوق، بنزین، اجاره...", 36.8f, p, invalid = show && form.errors.name, horizontal = 11.25.dp)
                }
                Column {
                    ScLabelRow(p, required = true, error = if (show && form.errors.to) "انتخاب الزامی است" else null) {
                        LucideIcon(Lucide.Layers, 13.dp, if (income) p.Emerald else p.Rose)
                        Spacer(Modifier.width(5.625.dp))
                        WebText(form.toLabel, 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
                    }
                    Spacer(Modifier.height(3.75.dp))
                    ScAccountButton(form.to, Lucide.Layers, if (income) p.IncomeBg else p.ExpenseBg, if (income) p.Emerald else p.Rose, p, show && form.errors.to,
                        onClick = { actions.openPicker(RecurringPickerTarget.SHORTCUT_TO) }, onClear = actions.clearShortcutTo)
                }
                Column {
                    // B229: «از حساب/به حساب» اختیاری (بی حساب ⇒ فرم تراکنش با حساب خالی).
                    ScLabelRow(p, optional = true, error = if (show && form.errors.from) "انتخاب الزامی است" else null) {
                        LucideIcon(Lucide.Landmark, 13.dp, p.Amber)
                        Spacer(Modifier.width(5.625.dp))
                        WebText(form.fromLabel, 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
                    }
                    Spacer(Modifier.height(3.75.dp))
                    ScAccountButton(form.from, Lucide.Landmark, p.IconBg, p.Amber, p, show && form.errors.from,
                        onClick = { actions.openPicker(RecurringPickerTarget.SHORTCUT_FROM) }, onClear = actions.clearShortcutFrom)
                }
                Column {
                    ScLabelRow(p, optional = true) { WebText("مبلغ (${form.currency})", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f) }
                    Spacer(Modifier.height(3.75.dp))
                    Row(
                        Modifier.fillMaxWidth().height(36.8.dp).boxed(p.InputBg, p.InputBorder, 11.25.dp).tap { actions.openKeypad(true) }.padding(horizontal = 11.25.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val empty = form.amountText.isEmpty()
                        Text(
                            if (empty) "در صورت متغیر بودن خالی بگذارید..." else form.amountText,
                            style = style(12f, if (empty) p.Placeholder else p.InputText, FontWeight.Normal, 16f, mono = true),
                            maxLines = 1, modifier = Modifier.weight(1f),
                        )
                        if (!empty) WebText(form.currency, 10f, p.Sub, lineHeight = 15f)
                    }
                }
                Column {
                    ScLabelRow(p, optional = true) {
                        LucideIcon(Lucide.FileText, 13.dp, p.Sub)
                        Spacer(Modifier.width(3.75.dp))
                        WebText("شرح / بابت", 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f)
                    }
                    Spacer(Modifier.height(3.75.dp))
                    TextInput(draft.description, actions.shortcutDescription, "توضیحات پیش‌فرض سند (اختیاری)...", 36.8f, p, horizontal = 11.25.dp)
                }
            }
        }
        // `hesabno-sticky-form-footer`: «انصراف» و «ذخیره میانبر».
        Row(
            Modifier.fillMaxWidth().height(62.dp).background(p.ScPage).padding(horizontal = 18.75.dp).drawBehind {
                drawLine(p.Divider, Offset(0f, 0.5.dp.toPx()), Offset(size.width, 0.5.dp.toPx()), 1.dp.toPx())
            }.padding(top = 12.25.dp, bottom = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.height(33.8.dp).appButtonTonal(p.Sub, RoundedCornerShape(11.25.dp)).tap(actions.closeShortcut).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                WebText("انصراف", 11.25f, p.Sub, FontWeight.Bold, lineHeight = 15f)
            }
            Spacer(Modifier.width(7.5.dp))
            Row(
                Modifier.weight(1f).height(34.8.dp).appButtonSurface(accent, RoundedCornerShape(11.25.dp)).clickable(onClick = actions.saveShortcut),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val fg = if (income && !p.isLight) Color(0xFF0C0A09) else p.ScActiveText
                LucideIcon(Lucide.Check, 16.dp, fg)
                Spacer(Modifier.width(5.625.dp))
                WebText("ذخیره میانبر", 11.25f, fg, if (p.isLight) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun RowScope.ScTypeButton(label: String, icon: Lucide, active: Boolean, bg: Color, p: RecurringFormPalette, onClick: () -> Unit) {
    Row(
        Modifier.weight(1f).height(30.dp).boxed(if (active) bg else null, null, 11.25.dp).tap(onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (!active) p.SegIdle else if (bg == p.ScIncome && !p.isLight) Color(0xFF0C0A09) else p.ScActiveText
        LucideIcon(icon, 15.dp, fg)
        Spacer(Modifier.width(5.625.dp))
        WebText(label, 11.25f, fg, if (p.isLight) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
    }
}

@Composable
private fun ScLabelRow(p: RecurringFormPalette, required: Boolean = false, optional: Boolean = false, error: String? = null, label: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(if (optional) 19.1.dp else 15.dp), verticalAlignment = Alignment.CenterVertically) {
        label()
        if (required) {
            Spacer(Modifier.width(3.75.dp))
            WebText("*", 11.25f, p.Rose, FontWeight.Bold, lineHeight = 15f)
        }
        Spacer(Modifier.weight(1f))
        if (error != null) WebText(error, 10f, p.Rose, FontWeight.Medium, lineHeight = 13.33f)
        if (optional) {
            Box(Modifier.height(19.1.dp).boxed(p.ScOptionalBg, p.Divider, 3.75.dp).padding(horizontal = 5.625.dp), contentAlignment = Alignment.Center) {
                WebText("اختیاری", 10f, p.ScOptionalText, FontWeight.Medium, lineHeight = 13.33f)
            }
        }
    }
}

@Composable
private fun ScAccountButton(
    account: FormAccountUi,
    icon: Lucide,
    activeBg: Color,
    activeFg: Color,
    p: RecurringFormPalette,
    invalid: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(43.3.dp).ring(invalid, p.Ring, 11.25.dp).boxed(p.ScFieldBg, p.Divider, 11.25.dp).tap(onClick).padding(horizontal = 11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val name = account.name
        Box(
            Modifier.size(22.5.dp).boxed(if (name != null) activeBg else p.ScIconBg, if (name != null) null else p.ScIconBorder, 7.5.dp),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(icon, 13.dp, if (name != null) activeFg else p.Sub) }
        Spacer(Modifier.width(7.5.dp))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            if (name != null) {
                WebText(name, 11.25f, p.Title, FontWeight.Bold, lineHeight = 15f)
                account.logo?.let { BankMark(it, account.logoBackground, p) }
            } else {
                WebText(account.placeholder, 11.25f, p.ScPlaceholder, if (p.isLight) FontWeight.Medium else FontWeight.Normal, lineHeight = 15f)
            }
        }
        if (name != null) {
            Box(
                Modifier.size(20.5.dp).boxed(p.CloseBg, null, 5.625.dp).tap(onClear).semantics { contentDescription = "حذف انتخاب" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 13.dp, p.Sub) }
            Spacer(Modifier.width(5.625.dp))
        }
        LucideIcon(Lucide.ChevronLeft, 14.dp, p.ScChevron)
    }
}

/** پنجرهٔ «حذف میانبر؟» (۳۶۰ × ۱۳۸، `rounded-3xl`). */
@Composable
private fun DeleteDialog(p: RecurringFormPalette, actions: RecurringDialogActions) {
    Box(Modifier.fillMaxSize().background(p.Scrim).blockLayer(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 16.5.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).padding(19.75.dp)) {
            WebText("حذف میانبر؟", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
            Spacer(Modifier.height(11.25.dp))
            WebText("این میانبر از داشبورد صفحه اصلی نیز حذف خواهد شد.", 11.25f, p.Sub, if (p.isLight) FontWeight.Medium else FontWeight.Normal, lineHeight = 15f)
            Spacer(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.BoxBorder))
            Spacer(Modifier.height(11.25.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(Modifier.height(30.dp).appButtonTonal(p.Sub, RoundedCornerShape(11.25.dp)).clickable(onClick = actions.cancelDelete).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                    WebText("انصراف", 11.25f, p.Sub, FontWeight.Bold, lineHeight = 15f)
                }
                Spacer(Modifier.width(7.5.dp))
                Box(Modifier.height(30.dp).boxed(p.DeleteBg, null, 11.25.dp).clickable(onClick = actions.confirmDelete).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                    WebText("حذف", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
    }
}

/** پیام `alert` (004) برای رد «ثبت نوبت». */
@Composable
private fun AlertDialog(message: String, p: RecurringFormPalette, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(p.Scrim).blockLayer(), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 24.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(18.75.dp), p.CardBg).padding(18.75.dp)) {
            Text(message, style = style(12f, p.Title, FontWeight.Normal, 18f))
            Spacer(Modifier.height(15.dp))
            Box(
                Modifier.fillMaxWidth().height(36.dp).boxed(p.SubmitFrom, null, 11.25.dp).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) { WebText("باشه", 11.25f, p.SubmitText, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}
