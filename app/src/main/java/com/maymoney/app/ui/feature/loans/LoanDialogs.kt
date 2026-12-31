package com.maymoney.app.ui.feature.loans

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.feature.home.softCard
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.LocalWebTabularDigits
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.datepicker.JalaliDatePickerSheet
import com.maymoney.app.ui.feature.addtransaction.AccountPickerPalette
import com.maymoney.app.ui.feature.addtransaction.AccountPickerSheet
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPalette
import com.maymoney.app.ui.feature.addtransaction.AmountKeypadPanel
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.transactions.TransactionToast
import com.maymoney.app.ui.theme.Vazirmatn

/** کنش‌های پنجره‌های نوشتن صفحهٔ وام‌ها (فاز C، C-5)؛ هر کدام به [LoansViewModel]. */
data class LoanDialogActions(
    val closePay: () -> Unit = {},
    val payShift: (Int) -> Unit = {},
    val payNotes: (String) -> Unit = {},
    val openPayDate: () -> Unit = {},
    val openPayPicker: () -> Unit = {},
    val confirmPay: () -> Unit = {},
    val closeLottery: () -> Unit = {},
    val openLotteryDate: () -> Unit = {},
    val openLotteryPicker: () -> Unit = {},
    val confirmLottery: () -> Unit = {},
    val confirmYes: () -> Unit = {},
    val confirmNo: () -> Unit = {},
    val closeAlert: () -> Unit = {},
    val pickerTab: (String) -> Unit = {},
    val pickerSearch: (String) -> Unit = {},
    val pickerToggle: (Int) -> Unit = {},
    val pickerChoose: (Int) -> Unit = {},
    val closePicker: () -> Unit = {},
    val datePicked: (com.maymoney.app.domain.JalaliDate) -> Unit = {},
    val closeDatePicker: () -> Unit = {},
    val consumeToast: () -> Unit = {},
    // C-5b: فرم افزودن/ویرایش و صفحه‌کلید مبلغ آن.
    val form: LoanFormActions = LoanFormActions(),
    val keypadDigits: (String) -> Unit = {},
    val keypadBackspace: () -> Unit = {},
    val keypadClear: () -> Unit = {},
    val keypadConfirm: () -> Unit = {},
    val keypadClose: () -> Unit = {},
) {
    companion object {
        fun of(vm: LoansViewModel) = LoanDialogActions(
            closePay = vm::closePay, payShift = vm::payShift, payNotes = vm::payNotes, openPayDate = vm::openPayDatePicker,
            openPayPicker = vm::openPayPicker, confirmPay = vm::confirmPay, closeLottery = vm::closeLottery,
            openLotteryDate = vm::openLotteryDatePicker, openLotteryPicker = vm::openLotteryPicker, confirmLottery = vm::confirmLottery,
            confirmYes = vm::confirmYes, confirmNo = vm::closeConfirm, closeAlert = vm::closeAlert, pickerTab = vm::pickerTab,
            pickerSearch = vm::pickerSearch, pickerToggle = vm::pickerToggle, pickerChoose = vm::pickerChoose, closePicker = vm::closePicker,
            datePicked = vm::datePicked, closeDatePicker = vm::closeDatePicker, consumeToast = vm::consumeToast,
            form = LoanFormActions.of(vm), keypadDigits = vm::keypadDigits, keypadBackspace = vm::keypadBackspace,
            keypadClear = vm::keypadClear, keypadConfirm = vm::keypadConfirm, keypadClose = vm::keypadClose,
        )
    }
}

/** رنگ‌های پنجره‌های نوشتن، سنجیده با مرجع‌های `docs/references/phaseC/loan-*` (تیره/روشن). */
data class LoanDialogPalette(
    val isLight: Boolean,
    val PageBg: Color, val Panel: Color, val Divider: Color, val CloseIcon: Color,
    val PayIcon: Color, val PayTitle: Color, val LotteryIcon: Color, val LotteryTitle: Color,
    val InfoBg: Color, val InfoBorder: Color, val InfoLabel: Color, val InfoName: Color, val InfoNumber: Color, val InfoAmount: Color,
    val Label: Color, val DateBg: Color, val DateBorder: Color, val DateIcon: Color, val DateText: Color,
    val StepBg: Color, val StepIcon: Color, val StepOff: Color,
    val SelectBg: Color, val SelectBorder: Color, val TagBg: Color, val TagBorder: Color, val TagText: Color, val SelectName: Color,
    val Placeholder: Color, val Chevron: Color,
    val FieldsBg: Color, val FieldsBorder: Color, val FieldsLabel: Color, val Optional: Color,
    val AreaBg: Color, val AreaBorder: Color, val AreaText: Color, val AreaPlaceholder: Color,
    val AttachTitle: Color, val AttachIcon: Color, val AttachButtonBg: Color, val AttachButtonBorder: Color, val AttachButtonText: Color,
    val PayButton: Color, val LotteryButton: Color, val LotteryButtonText: Color,
    val LotteryText: Color, val LotteryAmount: Color, val InputBg: Color, val InputBorder: Color, val InputText: Color,
    val Scrim: Color, val CardBg: Color, val CardBorder: Color, val CardTitle: Color, val CardText: Color, val CardNumber: Color,
    val AmberBoxBg: Color, val AmberBoxBorder: Color, val AmberIcon: Color, val AmberButton: Color, val AmberButtonText: Color,
    val RoseBoxBg: Color, val RoseBoxBorder: Color, val RoseIcon: Color, val RoseButton: Color,
    val CancelBg: Color, val CancelText: Color,
    val HnScrim: Color, val HnCard: Color, val HnText: Color,
    val labelWeight: FontWeight, val textWeight: FontWeight,
) {
    companion object {
        val Dark = LoanDialogPalette(
            isLight = false,
            PageBg = Color(0xFF0C0A09), Panel = Color(0xFF181B20), Divider = Color(0xFF39414D), CloseIcon = Color(0xFF94A3B8),
            PayIcon = Color(0xFF00D492), PayTitle = Color(0xFF00D492), LotteryIcon = Color(0xFFFFB900), LotteryTitle = Color(0xFFFFFFFF),
            InfoBg = Color(0xFF20242B), InfoBorder = Color(0xFF39414D), InfoLabel = Color(0xFF94A3B8), InfoName = Color(0xFFF8FAFC),
            InfoNumber = Color(0xFFE5E7EB), InfoAmount = Color(0xFF00D492),
            Label = Color(0xFFCBD5E1), DateBg = Color(0xFF20242B), DateBorder = Color(0xFF39414D), DateIcon = Color(0xFF94A3B8),
            DateText = Color(0xFFF8FAFC), StepBg = Color(0xFF252A32), StepIcon = Color(0xFFCBD5E1), StepOff = Color(0xFF57534D),
            SelectBg = Color(0xFF20242B), SelectBorder = Color(0xFF39414D), TagBg = Color(0xFF252A32), TagBorder = Color(0xFF46515F),
            TagText = Color(0xFF94A3B8), SelectName = Color(0xFFF8FAFC), Placeholder = Color(0xFF64748B), Chevron = Color(0xFF94A3B8),
            FieldsBg = Color(0xFF20242B), FieldsBorder = Color(0xFF3F4A57), FieldsLabel = Color(0xFFCBD5E1), Optional = Color(0xFF64748B),
            AreaBg = Color(0xFF252A32), AreaBorder = Color(0xFF46515F), AreaText = Color(0xFFF8FAFC), AreaPlaceholder = Color(0xFF64748B),
            AttachTitle = Color(0xFFE5E7EB), AttachIcon = Color(0xFF00D492), AttachButtonBg = Color(0xFF252A32),
            AttachButtonBorder = Color(0xFF39414D), AttachButtonText = Color(0xFFE5E7EB),
            PayButton = Color(0xFF009966), LotteryButton = Color(0xFFFE9A00), LotteryButtonText = Color(0xFF0C0A09),
            LotteryText = Color(0xFFCBD5E1), LotteryAmount = Color(0xFFFFB900), InputBg = Color(0xFF181B20), InputBorder = Color(0xFF39414D),
            InputText = Color(0xFFF8FAFC),
            Scrim = Color(0x73020817), CardBg = Color(0xFF181B20), CardBorder = Color(0xFF39414D), CardTitle = Color(0xFFFFFFFF),
            CardText = Color(0xFFCBD5E1), CardNumber = Color(0xFFCBD5E1),
            AmberBoxBg = Color(0x26FE9A00), AmberBoxBorder = Color(0x4DFE9A00), AmberIcon = Color(0xFFFFB900), AmberButton = Color(0xFFFE9A00),
            AmberButtonText = Color(0xFF0C0A09), RoseBoxBg = Color(0x26FF2056), RoseBoxBorder = Color(0x4DFF2056), RoseIcon = Color(0xFFFF637E),
            RoseButton = Color(0xFFEC003F), CancelBg = Color(0xFF2C323B), CancelText = Color(0xFFCBD5E1),
            HnScrim = Color(0xFF181B20), HnCard = Color(0xFF1F2937), HnText = Color(0xFFF3F4F6),
            labelWeight = FontWeight.Normal, textWeight = FontWeight.Normal,
        )
        val Light = LoanDialogPalette(
            isLight = true,
            PageBg = Color(0xFFEEF3F6), Panel = Color(0xFFEEF3F6), Divider = Color(0xFFC8D5DE), CloseIcon = Color(0xFF475569),
            PayIcon = Color(0xFF007B40), PayTitle = Color(0xFF055D39), LotteryIcon = Color(0xFF986F14), LotteryTitle = Color(0xFF4B515F),
            InfoBg = Color(0xFFE6EDF1), InfoBorder = Color(0xFFC8D5DE), InfoLabel = Color(0xFF475569), InfoName = Color(0xFF1C1917),
            InfoNumber = Color(0xFF475569), InfoAmount = Color(0xFF055838),
            Label = Color(0xFF475569), DateBg = Color(0xFFEEF3F6), DateBorder = Color(0xFFC8D5DE), DateIcon = Color(0xFF475569),
            DateText = Color(0xFF26343E), StepBg = Color(0xFFF1F5F9), StepIcon = Color(0xFF475569), StepOff = Color(0xFFA8B5BF),
            SelectBg = Color(0xFFEEF3F6), SelectBorder = Color(0xFFC8D5DE), TagBg = Color(0xFFE1E8ED), TagBorder = Color(0xFFC8D5DE),
            TagText = Color(0xFF475569), SelectName = Color(0xFF0F172A), Placeholder = Color(0xFF455060), Chevron = Color(0xFF475569),
            FieldsBg = Color(0xFFE6EDF1), FieldsBorder = Color(0xFFC8D5DE), FieldsLabel = Color(0xFF475569), Optional = Color(0xFF3F4A5A),
            AreaBg = Color(0xFFE1E8ED), AreaBorder = Color(0xFFC8D5DE), AreaText = Color(0xFF26343E), AreaPlaceholder = Color(0xFF455060),
            AttachTitle = Color(0xFF475569), AttachIcon = Color(0xFF007B40), AttachButtonBg = Color(0xFFE1E8ED),
            AttachButtonBorder = Color(0xFFC8D5DE), AttachButtonText = Color(0xFF3F4C60),
            PayButton = Color(0xFF277C68), LotteryButton = Color(0xFFB48A35), LotteryButtonText = Color(0xFFFFFFFF),
            LotteryText = Color(0xFF475569), LotteryAmount = Color(0xFF614C1D), InputBg = Color(0xFFF8FAFB), InputBorder = Color(0xFFC3D1DB),
            InputText = Color(0xFF17212B),
            Scrim = Color(0x990F172A), CardBg = Color(0xFFEEF3F6), CardBorder = Color(0xFFC8D5DE), CardTitle = Color(0xFF4B515F),
            CardText = Color(0xFF475569), CardNumber = Color(0xFF445266),
            AmberBoxBg = Color(0xFFF5EFE0), AmberBoxBorder = Color(0xFFD9C28C), AmberIcon = Color(0xFF986F14), AmberButton = Color(0xFFB48A35),
            AmberButtonText = Color(0xFFFFFFFF), RoseBoxBg = Color(0xFFF7E8E9), RoseBoxBorder = Color(0xFFE2B4BA), RoseIcon = Color(0xFFC91C36),
            RoseButton = Color(0xFFEC003F), CancelBg = Color(0xFFE1E8ED), CancelText = Color(0xFF475569),
            HnScrim = Color(0xFFFFFFFF), HnCard = Color(0xFFFFFFFF), HnText = Color(0xFF1F2937),
            labelWeight = FontWeight.Medium, textWeight = FontWeight.Medium,
        )

        fun forTheme(raw: String?): LoanDialogPalette = if (raw == "light") Light else Dark
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun Modifier.boxed(bg: Color, border: Color?, radius: Float): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return this.clip(shape).background(bg).then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)
}

private fun textStyle(size: Float, color: Color, weight: FontWeight, lineHeight: Float, align: TextAlign = TextAlign.Start) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textAlign = align,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
)

/**
 * پنجره‌های نوشتن صفحهٔ وام‌ها: «پرداخت و تسویه قسط» (تمام‌صفحه مثل `hesabno-fullpage-layer`)، «ثبت دریافت وجه قرعه‌کشی»، تأیید
 * «لغو وضعیت پرداخت قسط» / «حذف …»، انتخابگر حساب `Mr`، تقویم، `alert` 004 و `.hn-toast`. Back هر لایهٔ باز را می‌بندد.
 */
@Composable
fun BoxScope.LoanOverlays(state: LoansUiState, actions: LoanDialogActions) {
    val p = LoanDialogPalette.forTheme(state.themeRaw)
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) {
        state.form?.let { form ->
            val overlays = state.picker != null || state.datePicker != null || state.keypad != null || state.alert != null
            LoanFormPage(form, state.themeRaw, actions.form, overlays)
        }
        state.pay?.let { pay ->
            BackHandler(enabled = state.picker == null && state.datePicker == null) { actions.closePay() }
            PayPage(pay, p, actions)
        }
        state.lottery?.let { lottery ->
            BackHandler(enabled = state.picker == null && state.datePicker == null) { actions.closeLottery() }
            LotteryPage(lottery, p, actions)
        }
        state.confirm?.let { c ->
            BackHandler { actions.confirmNo() }
            ConfirmDialog(c, p, actions)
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
        state.keypad?.let { keypad ->
            BackHandler { actions.keypadClose() }
            CompositionLocalProvider(LocalWebTabularDigits provides true) {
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
        }
        state.datePicker?.let { d ->
            JalaliDatePickerSheet(
                value = d.value,
                today = d.today,
                onDateSelected = actions.datePicked,
                onDismiss = actions.closeDatePicker,
                maxDate = d.max,
                allowFuture = d.max == null,
                themeRaw = state.themeRaw,
            )
        }
        state.alert?.let { message ->
            BackHandler { actions.closeAlert() }
            HnAlert(message, p, actions.closeAlert)
        }
        state.toast?.let { t ->
            TransactionToast(t, onUndo = {}, onDone = actions.consumeToast, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
        }
    }
}

/** سربرگ تمام‌صفحه (`pb-2 border-b`): آیکون + عنوان در راست، دکمهٔ بستن در چپ؛ ۲۵٫۵ + ۷٫۵ + ۱. */
@Composable
private fun PageHeader(icon: Lucide, iconColor: Color, title: String, titleColor: Color, p: LoanDialogPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(25.5.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(icon, 18.dp, iconColor)
                WebText(title, 13.125f, titleColor, FontWeight.Bold, lineHeight = 18.75f)
            }
            Box(
                Modifier.size(25.5.dp).clip(RoundedCornerShape(7.5.dp)).clickable(onClick = onClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
        }
        Spacer(Modifier.height(7.5.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
    }
}

/**
 * برچسب فیلد (`text-xs font-medium`). [inline]: label درون‌خطی در سطر ۲۲٫۵ (جعبهٔ ۱۸ از ۲ پایین‌تر؛ `mb-1` اثر ندارد)؛ وگرنه بلوک ۱۵
 * با `mb-1` (۳٫۷۵).
 */
@Composable
private fun FieldLabel(text: String, p: LoanDialogPalette, inline: Boolean) {
    if (inline) {
        Box(Modifier.fillMaxWidth().height(22.5.dp)) {
            Box(Modifier.padding(top = 2.dp).height(18.dp), contentAlignment = Alignment.CenterStart) {
                WebText(text, 11.25f, p.Label, FontWeight.Medium, lineHeight = 15f)
            }
        }
    } else {
        Box(Modifier.fillMaxWidth().height(15.dp), contentAlignment = Alignment.CenterStart) {
            WebText(text, 11.25f, p.Label, FontWeight.Medium, lineHeight = 15f)
        }
        Spacer(Modifier.height(3.75.dp))
    }
}

/** جعبهٔ انتخاب حساب `Oo` (۵۰٫۸، `rounded-2xl`، شکلک ۳۰ و فلش). */
@Composable
private fun AccountSelect(account: LoanAccountUi, p: LoanDialogPalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(50.8.dp).boxed(p.SelectBg, p.SelectBorder, 15f).tap(onClick).padding(horizontal = 14.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(30.dp).boxed(p.TagBg, p.TagBorder, 11.25f), contentAlignment = Alignment.Center) {
            val picture = account.picture
            if (picture != null) Text(picture, style = textStyle(15f, p.SelectName, FontWeight.Normal, 22.5f, TextAlign.Center))
            else Text("🏷️", style = textStyle(11.25f, p.TagText, p.labelWeight, 15f, TextAlign.Center))
        }
        Spacer(Modifier.width(9.375.dp))
        val name = account.name
        if (name != null) WebText(name, 11.25f, p.SelectName, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f))
        else WebText(account.placeholder, 11.25f, p.Placeholder, lineHeight = 15f, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(9.375.dp))
        LucideIcon(Lucide.ChevronDown, 17.dp, p.Chevron)
    }
}

@Composable
private fun InfoRow(label: String, value: String, valueColor: Color, valueWeight: FontWeight, p: LoanDialogPalette, big: Boolean = false) {
    Row(Modifier.fillMaxWidth().height(if (big) 18.75.dp else 15.dp), verticalAlignment = Alignment.CenterVertically) {
        WebText(label, 11.25f, p.InfoLabel, p.labelWeight, lineHeight = 15f, modifier = Modifier.weight(1f))
        if (big) WebText(value, 13.125f, valueColor, FontWeight.Bold, lineHeight = 18.75f, mono = true)
        else WebText(value, 11.25f, valueColor, valueWeight, lineHeight = 15f, mono = valueWeight == FontWeight.Normal)
    }
}

// ── «پرداخت و تسویه قسط» ──────────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun PayPage(pay: LoanPayUi, p: LoanDialogPalette, actions: LoanDialogActions) {
    Box(Modifier.fillMaxSize().background(p.PageBg).tap {}) {
        Column(Modifier.fillMaxSize().background(p.Panel).padding(18.75.dp)) {
            PageHeader(Lucide.CircleCheck, p.PayIcon, "پرداخت و تسویه قسط", p.PayTitle, p, actions.closePay)
            Spacer(Modifier.height(15.dp))
            Column(Modifier.fillMaxWidth().boxed(p.InfoBg, p.InfoBorder, 15f).padding(14.125.dp)) {
                InfoRow("عنوان:", pay.loanName, p.InfoName, FontWeight.Bold, p)
                Spacer(Modifier.height(5.625.dp))
                InfoRow("شماره قسط:", pay.numberText, p.InfoNumber, FontWeight.Normal, p)
                Spacer(Modifier.height(5.625.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.InfoBorder))
                Spacer(Modifier.height(5.625.dp))
                InfoRow("مبلغ قسط:", pay.amountText, p.InfoAmount, FontWeight.Bold, p, big = true)
            }
            Spacer(Modifier.height(15.dp))
            FieldLabel("تاریخ پرداخت:", p, inline = true)
            DateRow(pay, p, actions)
            Spacer(Modifier.height(11.25.dp))
            FieldLabel("حساب پرداخت‌کننده قسط:", p, inline = false)
            AccountSelect(pay.account, p, actions.openPayPicker)
            Spacer(Modifier.height(11.25.dp))
            PaymentFields(pay, p, actions)
            Spacer(Modifier.height(22.5.dp))
            Box(
                Modifier.fillMaxWidth().height(37.5.dp).boxed(p.PayButton, null, 11.25f).clickable(onClick = actions.confirmPay),
                contentAlignment = Alignment.Center,
            ) { WebText("تایید و ثبت پرداخت قسط", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}

/** ردیف تاریخ `B0` (۵۳٫۸، `rounded-2xl p-3`): تقویم و برچسب، روز قبل (›) و روز بعد (‹، خاموش در سقف امروز). */
@Composable
private fun DateRow(pay: LoanPayUi, p: LoanDialogPalette, actions: LoanDialogActions) {
    Row(
        Modifier.fillMaxWidth().height(53.8.dp).boxed(p.DateBg, p.DateBorder, 15f).clickable(onClick = actions.openPayDate).padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).padding(start = 3.75.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            LucideIcon(Lucide.Calendar, 18.dp, p.DateIcon)
            WebText(pay.dateLabel, 11.25f, p.DateText, FontWeight.Bold, lineHeight = 15f)
        }
        Row(Modifier.padding(end = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            Box(
                Modifier.size(29.3.dp).boxed(p.StepBg, null, 7.5f).clickable { actions.payShift(-1) }.semantics { contentDescription = "روز قبل" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronRight, 18.dp, p.StepIcon) }
            Box(
                Modifier.size(29.3.dp).clip(RoundedCornerShape(7.5.dp)).then(if (pay.canNext) Modifier.background(p.StepBg).clickable { actions.payShift(1) } else Modifier)
                    .semantics { contentDescription = "روز بعد" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.ChevronLeft, 18.dp, if (pay.canNext) p.StepIcon else p.StepOff) }
        }
    }
}

/** جعبهٔ `data-hesabno-payment-fields`: «شرح / توضیحات (اختیاری)» و «تصویر فیش / سند پیوست» (انتخاب تصویر در C-5 فقط ظاهر). */
@Composable
private fun PaymentFields(pay: LoanPayUi, p: LoanDialogPalette, actions: LoanDialogActions) {
    Column(Modifier.fillMaxWidth().boxed(p.FieldsBg, p.FieldsBorder, 11.25f).padding(12.25.dp)) {
        Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
            WebText("شرح / توضیحات ", 11.25f, p.FieldsLabel, FontWeight.Bold, lineHeight = 15f)
            WebText("(اختیاری)", 10f, p.Optional, lineHeight = 40f / 3f)
        }
        Spacer(Modifier.height(5.625.dp))
        val style = textStyle(12f, p.AreaText, FontWeight.Normal, 16f)
        BasicTextField(
            value = pay.notes,
            onValueChange = actions.payNotes,
            textStyle = style,
            cursorBrush = SolidColor(p.AreaText),
            modifier = Modifier.fillMaxWidth().height(65.dp).boxed(p.AreaBg, p.AreaBorder, 11.25f).padding(horizontal = 11.25.dp, vertical = 7.5.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize()) {
                    if (pay.notes.isEmpty()) Text("توضیحاتی درباره این پرداخت بنویسید...", style = style.copy(color = p.AreaPlaceholder))
                    inner()
                }
            },
        )
        // textarea `inline-block` روی خط پایهٔ جعبهٔ ۱۵px: ۹۴٫۱ − ۱۵ − ۵٫۶۲۵ − ۶۵.
        Spacer(Modifier.height(8.475.dp))
        Spacer(Modifier.height(11.25.dp))
        Column(Modifier.fillMaxWidth().height(64.dp).boxed(p.AreaBg, p.AreaBorder, 11.25f).padding(12.25.dp)) {
            Row(Modifier.fillMaxWidth().height(28.3.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.Paperclip, 18.dp, p.AttachIcon)
                    WebText("تصویر فیش / سند پیوست", 11.25f, p.AttachTitle, FontWeight.Bold, lineHeight = 15f)
                }
                Row(
                    Modifier.height(28.3.dp).boxed(p.AttachButtonBg, p.AttachButtonBorder, 11.25f).padding(horizontal = 11.25.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Paperclip, 14.dp, p.AttachIcon)
                    WebText("انتخاب تصویر", 11.25f, p.AttachButtonText, if (p.isLight) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
    }
}

// ── «ثبت دریافت وجه قرعه‌کشی» ─────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun LotteryPage(lottery: LoanLotteryUi, p: LoanDialogPalette, actions: LoanDialogActions) {
    Box(Modifier.fillMaxSize().background(p.PageBg).tap {}) {
        Column(Modifier.fillMaxSize().background(p.Panel).padding(18.75.dp)) {
            PageHeader(Lucide.Gift, p.LotteryIcon, "ثبت دریافت وجه قرعه‌کشی", p.LotteryTitle, p, actions.closeLottery)
            Spacer(Modifier.height(15.dp))
            Text(
                buildAnnotatedString {
                    append("با ثبت این گزینه، مبلغ کل قرعه‌کشی (")
                    withStyle(SpanStyle(color = p.LotteryAmount, fontWeight = FontWeight.Bold)) { append(lottery.amountText) }
                    append(") به عنوان تراکنش واریز به حساب انتخابی ثبت خواهد شد.")
                },
                Modifier.fillMaxWidth(),
                style = textStyle(11.25f, p.LotteryText, p.textWeight, 18.28f),
            )
            Spacer(Modifier.height(15.dp))
            FieldLabel("تاریخ دریافت وجه:", p, inline = true)
            // B91: کادر متن آزاد WebView ⇒ همان جعبه که انتخابگر تقویمی را باز می‌کند (تاریخ همیشه معتبر).
            Box(
                Modifier.fillMaxWidth().height(33.dp).boxed(p.InputBg, p.InputBorder, 11.25f).clickable(onClick = actions.openLotteryDate)
                    .padding(horizontal = 12.25.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    WebText(lottery.dateText, 12f, p.InputText, lineHeight = 16f, ltr = true, mono = true, modifier = Modifier.fillMaxWidth())
                }
            }
            Spacer(Modifier.height(11.25.dp))
            FieldLabel("حساب واریز وجه قرعه‌کشی:", p, inline = false)
            AccountSelect(lottery.account, p, actions.openLotteryPicker)
            Spacer(Modifier.height(22.5.dp))
            Box(
                Modifier.fillMaxWidth().height(37.5.dp).boxed(p.LotteryButton, null, 11.25f).clickable(onClick = actions.confirmLottery),
                contentAlignment = Alignment.Center,
            ) { WebText("تایید دریافت و واریز به حساب", 11.25f, p.LotteryButtonText, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}

// ── تأیید وسط صفحه («لغو وضعیت پرداخت قسط» / «حذف …») ─────────────────────────────────────────────────────────────────

@Composable
private fun ConfirmDialog(c: LoanConfirmUi, p: LoanDialogPalette, actions: LoanDialogActions) {
    val delete = c.kind == LoanConfirmUi.Kind.DELETE
    Box(Modifier.fillMaxSize().background(p.Scrim).tap {}.padding(15.dp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 300.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).tap {}.padding(19.75.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.size(45.dp).boxed(if (delete) p.RoseBoxBg else p.AmberBoxBg, if (delete) p.RoseBoxBorder else p.AmberBoxBorder, 15f),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(if (delete) Lucide.Trash2 else Lucide.RotateCcw, 22.dp, if (delete) p.RoseIcon else p.AmberIcon) }
            Spacer(Modifier.height(15.dp))
            Text(c.title, Modifier.fillMaxWidth(), style = textStyle(13.125f, p.CardTitle, FontWeight.Bold, 18.75f, TextAlign.Center))
            Spacer(Modifier.height(3.75.dp))
            Text(c.message, Modifier.fillMaxWidth(), style = textStyle(11.25f, p.CardText, p.textWeight, 18.28f, TextAlign.Center))
            Spacer(Modifier.height(22.5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                Box(Modifier.weight(1f).height(33.8.dp).appButtonTonal(p.CancelText, RoundedCornerShape(11.25.dp)).clickable(onClick = actions.confirmNo), contentAlignment = Alignment.Center) {
                    WebText("انصراف", 11.25f, p.CancelText, FontWeight.Bold, lineHeight = 15f)
                }
                Box(
                    Modifier.weight(1f).height(33.8.dp).boxed(if (delete) p.RoseButton else p.AmberButton, null, 11.25f).clickable(onClick = actions.confirmYes),
                    contentAlignment = Alignment.Center,
                ) {
                    WebText(if (delete) "حذف کامل" else "تایید لغو پرداخت", 11.25f, if (delete) Color.White else p.AmberButtonText, FontWeight.Bold, lineHeight = 15f)
                }
            }
        }
    }
}

/** پیام `alert` اسکریپت 004 (`data-hn-dialog`، «باشه»). */
@Composable
private fun HnAlert(message: String, p: LoanDialogPalette, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize().background(p.HnScrim).tap {}.padding(20.dp), contentAlignment = Alignment.Center) {
        // سایهٔ کارت 004 (`0 10px 40px rgba(0,0,0,.3)`)؛ در تم روشن روی پس‌زمینهٔ سفید لبهٔ کارت را می‌سازد.
        val shadow = Color(0x4D000000)
        Column(
            Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(16.dp), ambientColor = shadow, spotColor = shadow)
                .boxed(p.HnCard, null, 16f).padding(20.dp),
        ) {
            Text(message, style = textStyle(15f, p.HnText, FontWeight.Normal, 28.5f))
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(44.dp).boxed(Color(0xFF2563EB), null, 12f).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                WebText("باشه", 16f, Color.White, lineHeight = 30.4f)
            }
        }
    }
}
