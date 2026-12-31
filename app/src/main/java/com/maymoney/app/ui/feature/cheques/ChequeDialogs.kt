package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.appButtonSurface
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.ui.components.LocalWebTextMetrics
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.datepicker.JalaliDatePickerSheet
import com.maymoney.app.ui.feature.addtransaction.AccountPickerPalette
import com.maymoney.app.ui.feature.addtransaction.AccountPickerSheet
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.feature.transactions.TransactionToast
import com.maymoney.app.ui.theme.Vazirmatn
import kotlinx.coroutines.delay

/**
 * کنش‌های پنجره‌های چک (فاز C، برش C-4)؛ [of] همه را به [ChequesViewModel] وصل می‌کند. صفحهٔ «مدیریت چک‌ها» و فهرست تراکنش‌ها
 * (دکمه‌های چک کارت بازشده) همین پنجره‌ها را با [ChequeOverlays] نشان می‌دهند.
 */
data class ChequeDialogActions(
    val passConfirm: () -> Unit = {},
    val closePass: () -> Unit = {},
    val settlementShift: (Int) -> Unit = {},
    val openSettlementPicker: () -> Unit = {},
    val pickerTab: (String) -> Unit = {},
    val pickerSearch: (String) -> Unit = {},
    val pickerToggle: (Int) -> Unit = {},
    val pickerChoose: (Int) -> Unit = {},
    val closePicker: () -> Unit = {},
    val statusOption: (String) -> Unit = {},
    val closeStatus: () -> Unit = {},
    val returnClose: () -> Unit = {},
    val returnCancelDebt: () -> Unit = {},
    val returnAccount: () -> Unit = {},
    val paymentBack: () -> Unit = {},
    val paymentOpenAccounts: () -> Unit = {},
    val paymentAmount: (String) -> Unit = {},
    val paymentNotes: (String) -> Unit = {},
    val paymentShift: (Int) -> Unit = {},
    val paymentOpenDatePicker: () -> Unit = {},
    val paymentSave: () -> Unit = {},
    val confirmYes: () -> Unit = {},
    val confirmNo: () -> Unit = {},
    val datePicked: (JalaliDate) -> Unit = {},
    val closeDatePicker: () -> Unit = {},
    val consumeToast: () -> Unit = {},
    val consumeNotice: () -> Unit = {},
) {
    companion object {
        fun of(vm: ChequesViewModel) = ChequeDialogActions(
            passConfirm = vm::passConfirm,
            closePass = vm::closePass,
            settlementShift = vm::settlementShift,
            openSettlementPicker = vm::openSettlementPicker,
            pickerTab = vm::pickerTab,
            pickerSearch = vm::pickerSearch,
            pickerToggle = vm::pickerToggle,
            pickerChoose = vm::pickerChoose,
            closePicker = vm::closePicker,
            statusOption = vm::statusOption,
            closeStatus = vm::closeStatus,
            returnClose = vm::returnClose,
            returnCancelDebt = vm::returnCancelDebt,
            returnAccount = vm::returnAccount,
            paymentBack = vm::paymentBack,
            paymentOpenAccounts = vm::paymentOpenAccounts,
            paymentAmount = vm::paymentAmount,
            paymentNotes = vm::paymentNotes,
            paymentShift = vm::paymentShift,
            paymentOpenDatePicker = vm::paymentOpenDatePicker,
            paymentSave = vm::paymentSave,
            confirmYes = vm::confirmYes,
            confirmNo = vm::confirmNo,
            datePicked = vm::datePicked,
            closeDatePicker = vm::closeDatePicker,
            consumeToast = vm::consumeToast,
            consumeNotice = vm::consumeNotice,
        )
    }
}

/**
 * لایه‌های کنش چک روی صفحهٔ میزبان (درون یک `Box` تمام‌صفحه): «پیگیری برگشت چک» (144)، انتخابگر حساب (`Mr`/144)، پنجرهٔ پاس، «وضعیت
 * چک N»، `confirm` 004، تقویم، پیام کهربایی 143 و `.hn-toast`. Back هر لایهٔ باز را می‌بندد.
 */
@Composable
fun BoxScope.ChequeOverlays(state: ChequesUiState, actions: ChequeDialogActions) {
    val p = ChequeDialogPalette.forTheme(state.themeRaw)
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
        LocalWebTextMetrics provides true,
    ) {
        state.returnFlow?.let { flow ->
            BackHandler(enabled = state.picker == null && state.datePicker == null) {
                if (flow.payment != null) actions.paymentBack() else actions.returnClose()
            }
            ReturnPage(flow, p, actions)
        }
        state.pass?.let { pass ->
            BackHandler(enabled = state.datePicker == null) { actions.closePass() }
            PassDialog(pass, state.settlement, p, actions)
        }
        state.picker?.let { picker ->
            BackHandler(enabled = state.datePicker == null) { actions.closePicker() }
            val settlement = state.settlement
            AccountPickerSheet(
                state = picker,
                onTab = actions.pickerTab,
                onSearch = actions.pickerSearch,
                onToggle = actions.pickerToggle,
                onChoose = actions.pickerChoose,
                onDismiss = actions.closePicker,
                palette = AccountPickerPalette.forTheme(state.themeRaw),
                subtitle = state.pickerSubtitle,
                special = settlement?.let { s -> { Box(Modifier.fillMaxSize().padding(start = 15.dp, end = 15.dp, top = 17.25.dp)) { SettlementField(s, p, actions) } } },
                specialHeight = if (settlement != null) SETTLEMENT_HEIGHT + 17.25f else 0f,
                showAddButtons = false,
            )
        }
        state.statusSheet?.let { sheet ->
            BackHandler { actions.closeStatus() }
            StatusDialog(sheet, p, actions)
        }
        state.confirm?.let { c ->
            BackHandler { actions.confirmNo() }
            HnConfirm(c.message, p, actions)
        }
        state.datePicker?.let { d ->
            JalaliDatePickerSheet(
                value = d.value,
                today = d.today,
                onDateSelected = actions.datePicked,
                onDismiss = actions.closeDatePicker,
                minDate = d.min,
                maxDate = d.max,
                allowFuture = d.max == null,
                themeRaw = state.themeRaw,
            )
        }
        state.notice?.let { n -> LockNotice(n, p, actions.consumeNotice) }
        state.toast?.let { t ->
            TransactionToast(t, onUndo = {}, onDone = actions.consumeToast, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
        }
    }
}

/** ارتفاع CSS جعبهٔ «تاریخ واقعی وصول / پاس‌شدن» بی کادر خام تاریخ (B83). */
private const val SETTLEMENT_HEIGHT = 96.6f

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

/** متن چندخطی. */
@Composable
private fun Para(text: String, size: Float, color: Color, weight: FontWeight, lineHeight: Float, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(amountText, modifier, style = textStyle(size, amountColor, weight, lineHeight, align))
}

/** [Para] با جعبهٔ سطر CSS ([webLineBox]): صفحهٔ «پیگیری برگشت چک» و فرم پرداخت جایگزین (۱۱٫۲۵/۱۵ ⇒ ۱۵ نه ۱۷٫۶۷). */
@Composable
private fun LinePara(text: String, size: Float, color: Color, weight: FontWeight, lineHeight: Float) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(amountText, Modifier.webLineBox(size, lineHeight), style = textStyle(size, amountColor, weight, lineHeight))
}

/** دکمهٔ بستن ۲۳٫۵dp (`p-1 rounded-lg`، آیکون X). */
@Composable
private fun CloseButton(p: ChequeDialogPalette, onClick: () -> Unit) {
    Box(
        Modifier.size(23.5.dp).boxed(p.CloseBg, null, 7.5f).clickable(onClick = onClick).semantics { contentDescription = "بستن" },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(Lucide.X, 16.dp, p.CloseText) }
}

// ── پنجرهٔ «تایید پاس‌شدن چک و کسر از حساب» ───────────────────────────────────────────────────────────────────────────

@Composable
private fun PassDialog(pass: ChequePassUi, settlement: ChequeSettlementUi?, p: ChequeDialogPalette, actions: ChequeDialogActions) {
    Box(Modifier.fillMaxSize().background(p.Scrim).tap {}.padding(15.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 360.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.Card).tap {}.padding(19.75.dp)) {
            Row(Modifier.fillMaxWidth().height(23.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.CircleCheck, 18.dp, p.PassIcon)
                    WebText("تایید پاس‌شدن چک و کسر از حساب", 13.125f, p.PassTitle, p.black, lineHeight = 18.75f)
                }
                CloseButton(p, actions.closePass)
            }
            Spacer(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            Spacer(Modifier.height(15.dp))
            Text(
                buildAnnotatedString {
                    append("آیا از پاس‌شدن چک زیر و ")
                    withStyle(SpanStyle(color = p.Rose, fontWeight = FontWeight.Bold)) { append("کسر قطعی از حساب بانکی") }
                    append(" اطمینان دارید؟")
                },
                style = textStyle(11.25f, p.Question, if (p.isLight) FontWeight.Medium else FontWeight.Normal, 18.28f),
            )
            Spacer(Modifier.height(9.375.dp))
            Column(Modifier.fillMaxWidth().boxed(p.InfoBg, p.InfoBorder, 11.25f).padding(12.25.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                InfoRow("مبلغ چک:", pass.amountText, p.InfoAmount, p)
                InfoRow("شماره چک:", pass.numberText, p.InfoValue, p)
                InfoRow("حساب بانکی دسته‌چک:", pass.bankText, p.InfoBank, p)
            }
            if (settlement != null) {
                Spacer(Modifier.height(24.75.dp))
                SettlementField(settlement, p, actions)
            }
            Spacer(Modifier.height(if (settlement != null) 22.5.dp else 22.5.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).height(34.8.dp).boxed(p.ConfirmBg, null, 11.25f).clickable(onClick = actions.passConfirm),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.Check, 16.dp, p.ConfirmText)
                    WebText("تایید و کسر از حساب", 11.25f, p.ConfirmText, p.strong, lineHeight = 15f)
                }
                Box(Modifier.height(33.8.dp).appButtonTonal(p.CancelText, RoundedCornerShape(11.25.dp)).clickable(onClick = actions.closePass).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                    WebText("انصراف", 11.25f, p.CancelText, p.strong, lineHeight = 15f)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, color: Color, p: ChequeDialogPalette) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        WebText(label, 11.25f, p.InfoLabel, if (p.isLight) FontWeight.Medium else FontWeight.Normal, lineHeight = 15f, modifier = Modifier.weight(1f))
        WebText(value, 11.25f, color, FontWeight.Bold, lineHeight = 15f, mono = true)
    }
}

/** «تاریخ واقعی وصول / پاس‌شدن» (142): برچسب، «وصول: …»، دکمهٔ تاریخ با روز قبل/بعد. کادر خام تاریخ (B83) کشیده نمی‌شود. */
@Composable
private fun SettlementField(s: ChequeSettlementUi, p: ChequeDialogPalette, actions: ChequeDialogActions) {
    Column(
        Modifier.fillMaxWidth().height(SETTLEMENT_HEIGHT.dp).boxed(p.SettleBg, p.SettleBorder, 12f).padding(horizontal = 12.25.dp, vertical = 10.75.dp),
        verticalArrangement = Arrangement.spacedBy(5.25.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.CalendarDays, 16.dp, p.SettleIcon)
                WebText("تاریخ واقعی وصول / پاس‌شدن", 11f, p.SettleLabel, if (p.isLight) FontWeight.Medium else FontWeight.ExtraBold, lineHeight = 14.67f)
            }
            WebText(s.badge, 10f, p.SettleBadge, FontWeight.Bold, lineHeight = 15f, mono = true)
        }
        DateButton(s.label, s.canPrevious, true, p, actions.openSettlementPicker, { actions.settlementShift(-1) }, { actions.settlementShift(1) })
    }
}

/** دکمهٔ تاریخ (`w-full … rounded-2xl p-3`): آیکون تقویم، برچسب، روز قبل (›) و روز بعد (‹). */
@Composable
private fun DateButton(
    label: String,
    canPrevious: Boolean,
    canNext: Boolean,
    p: ChequeDialogPalette,
    onOpen: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    bg: Color = p.DateBg,
    border: Color = p.DateBorder,
) {
    Row(
        Modifier.fillMaxWidth().height(53.8.dp).boxed(bg, border, 15f).clickable(onClick = onOpen).padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f).padding(start = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.Calendar, 18.dp, p.DateIcon)
            WebText(label, 11.25f, p.DateText, p.strong, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.padding(end = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
            StepButton(Lucide.ChevronRight, canPrevious, p, onPrevious)
            StepButton(Lucide.ChevronLeft, canNext, p, onNext)
        }
    }
}

@Composable
private fun StepButton(icon: Lucide, enabled: Boolean, p: ChequeDialogPalette, onClick: () -> Unit) {
    Box(
        Modifier.size(29.3.dp).alpha(if (enabled) 1f else 0.2f).boxed(p.StepBg, null, 7.5f).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 18.dp, p.StepIcon) }
}

// ── «وضعیت چک N» ───────────────────────────────────────────────────────────────────────────────────────────────────

private class StatusTone(val bg: Color, val text: Color, val icon: Color)

/** رنگ ردیف وضعیت فعلی (`bg-X-500/15 text-X-300`، آیکون `text-X-400`)؛ «در جریان» از مرجع، بقیه با همان الگو. */
private fun tone(status: String, p: ChequeDialogPalette): StatusTone = if (p.isLight) when (status) {
    "in_bank" -> StatusTone(Color(0xFFE3EEF6), Color(0xFF1D4F6E), Color(0xFF0E6A93))
    "cleared" -> StatusTone(Color(0xFFDFF0E8), Color(0xFF14533A), Color(0xFF007B40))
    "refunded" -> StatusTone(Color(0xFFEDE6F6), Color(0xFF4C2E73), Color(0xFF6B3FA0))
    "bounced" -> StatusTone(Color(0xFFF7E8E9), Color(0xFF813041), Color(0xFF9B1B33))
    else -> StatusTone(Color(0xFFF5EFE0), Color(0xFF614C1D), Color(0xFF986F14))
} else when (status) {
    "in_bank" -> StatusTone(Color(0x2600A6F4), Color(0xFF74D4FF), Color(0xFF00BCFF))
    "cleared" -> StatusTone(Color(0x2600BC7D), Color(0xFF5EE9B5), Color(0xFF00D492))
    "refunded" -> StatusTone(Color(0x26AD46FF), Color(0xFFDAB2FF), Color(0xFFC27AFF))
    "bounced" -> StatusTone(Color(0x26FF2056), Color(0xFFFFA1AD), Color(0xFFFF637E))
    else -> StatusTone(Color(0x26FE9A00), Color(0xFFFFD230), Color(0xFFFFB900))
}

/** وضعیت فعلی هر ردیف (`in_progress` شامل `received`/`issued`). */
private fun activeRow(current: String?): String? = when (current) {
    "in_progress", "received", "issued" -> "in_progress"
    "in_bank", "cleared", "refunded", "bounced" -> current
    else -> null
}

@Composable
private fun StatusDialog(sheet: ChequeStatusSheetUi, p: ChequeDialogPalette, actions: ChequeDialogActions) {
    val rows = listOf("in_progress" to "در جریان", "in_bank" to "خوابیده در بانک", "cleared" to "وصول شده", "refunded" to "مسترد شده", "bounced" to "برگشت خورده")
    val active = activeRow(sheet.current)
    Box(Modifier.fillMaxSize().background(p.Scrim).tap {}.padding(15.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.width(300.dp).softCard(p.isLight, RoundedCornerShape(15.dp), p.Card).tap {}.padding(16.dp)) {
            Row(Modifier.fillMaxWidth().height(23.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    LucideIcon(Lucide.FileCheck2, 16.dp, p.StatusIcon)
                    WebText("وضعیت چک " + sheet.numberText, 13.125f, p.Title, p.black, lineHeight = 18.75f)
                }
                CloseButton(p, actions.closeStatus)
            }
            Spacer(Modifier.height(7.5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            Spacer(Modifier.height(11.25.dp))
            Column(Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(11.25.dp), p.StatusListBg).padding(1.dp)) {
                rows.forEachIndexed { i, (key, label) ->
                    val selected = key == active
                    val t = tone(key, p)
                    if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(p.StatusRowDivider))
                    Row(
                        Modifier.fillMaxWidth().height(37.5.dp).background(if (selected) t.bg else p.StatusRowBg)
                            .clickable { actions.statusOption(key) }.padding(horizontal = 11.25.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WebText(label, 11.25f, if (selected) t.text else p.StatusRowText, p.strong, lineHeight = 15f, modifier = Modifier.weight(1f))
                        if (selected) LucideIcon(Lucide.Check, 16.dp, t.icon)
                    }
                }
            }
        }
    }
}

// ── «پیگیری برگشت چک» (144) ────────────────────────────────────────────────────────────────────────────────────────

@Composable
private fun ReturnPage(flow: ChequeReturnUi, p: ChequeDialogPalette, actions: ChequeDialogActions) {
    Column(Modifier.fillMaxSize().background(p.PageBg).tap {}.windowInsetsPadding(WindowInsets.statusBars)) {
        // سربرگ `sticky … pt-1 pb-3`: ۳٫۷۵ بالای ردیف عنوان.
        Column(Modifier.fillMaxWidth().padding(start = 18.75.dp, end = 18.75.dp, top = 22.5.dp)) {
            Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                WebText("پیگیری برگشت چک", 13.125f, p.ReturnTitle, p.black, lineHeight = 18.75f, modifier = Modifier.weight(1f))
                Box(Modifier.width(15.dp).height(30.dp).boxed(p.CloseBg, null, 7.5f).clickable(onClick = actions.returnClose).semantics { contentDescription = "بستن" }, contentAlignment = Alignment.Center) {
                    WebText("×", 15f, p.CloseText, lineHeight = 22.5f)
                }
            }
            Spacer(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = 18.75.dp, end = 18.75.dp, top = 18.75.dp, bottom = 18.75.dp),
            verticalArrangement = Arrangement.spacedBy(18.75.dp),
        ) {
            Column(Modifier.fillMaxWidth().boxed(p.InfoBg, p.InfoBorder, 11.25f).padding(12.25.dp), verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
                Text(
                    buildAnnotatedString { append("مبلغ چک: "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(flow.amountText) } },
                    Modifier.webLineBox(11.25f, 15f),
                    style = textStyle(11.25f, p.ReturnInfoText, FontWeight.Normal, 15f),
                )
                Text(
                    buildAnnotatedString { append("شماره چک: "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(flow.numberText) } },
                    Modifier.webLineBox(11.25f, 15f),
                    style = textStyle(11.25f, p.ReturnInfoText, FontWeight.Normal, 15f),
                )
            }
            val payment = flow.payment
            if (payment == null) {
                if (flow.settled) {
                    LinePara(flow.note, 11.25f, p.FieldLabel, FontWeight.Normal, 15f)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        Option("معامله / ماندهٔ بدهی لغو شده", "چک برگشتی می‌ماند؛ سند مالی تازه ساخته نمی‌شود.", p.CancelOptionBg, p.CancelOptionBorder, p.CancelOptionText, p, actions.returnCancelDebt)
                        Option("ثبت پرداخت جایگزین", "فقط مبلغی که واقعاً پرداخت کرده‌اید ثبت کنید.", p.PayOptionBg, p.PayOptionBorder, p.PayOptionText, p, actions.returnAccount)
                    }
                }
            } else {
                PaymentForm(payment, p, actions)
            }
            Para(flow.footer, 10f, p.Note, FontWeight.Normal, 15f)
        }
    }
}

@Composable
private fun Option(title: String, sub: String, bg: Color, border: Color, text: Color, p: ChequeDialogPalette, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().height(56.6.dp).boxed(bg, border, 11.25f).clickable(onClick = onClick).padding(horizontal = 12.25.dp, vertical = 12.25.dp)) {
        WebText(title, 11.25f, text, p.strong, lineHeight = 15f)
        Spacer(Modifier.height(3.75.dp))
        WebText(sub, 10f, p.OptionSub, FontWeight.Normal, lineHeight = 13.33f)
    }
}

@Composable
private fun Label(text: String, p: ChequeDialogPalette, weight: FontWeight = if (p.isLight) FontWeight.Medium else FontWeight.Bold) {
    WebText(text, 11.25f, p.FieldLabel, weight, lineHeight = 15f)
}

@Composable
private fun PaymentForm(f: ChequePaymentUi, p: ChequeDialogPalette, actions: ChequeDialogActions) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
        if (f.intro.isNotEmpty()) LinePara(f.intro, 11.25f, p.FieldLabel, FontWeight.Normal, 15f)
        Box(Modifier.fillMaxWidth().boxed(p.RemainingBg, null, 7.5f).padding(horizontal = 11.25.dp, vertical = 7.5.dp)) {
            LinePara(f.remainingText, 11f, p.RemainingText, p.strong, 16.5f)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.75.dp)) {
            Label("حساب پرداخت‌کننده", p, FontWeight.Medium)
            Row(
                Modifier.fillMaxWidth().height(50.8.dp).boxed(p.AccountBg, p.AccountBorder, 15f).clickable(onClick = actions.paymentOpenAccounts).padding(horizontal = 14.125.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).boxed(p.AccountIconBg, p.AccountIconBorder, 11.25f), contentAlignment = Alignment.Center) {
                        WebText(f.accountPicture, 15f, p.AccountText, lineHeight = 22.5f)
                    }
                    WebText(f.accountName, 11.25f, p.AccountText, p.strong, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                }
                LucideIcon(Lucide.ChevronDown, 17.dp, p.ChevronIcon)
            }
        }
        Column {
            // `<span>` درون `label.block` (15px/22.5): سطر ۲۲٫۵ و متن وسط آن، ورودی بی فاصله زیرش.
            Box(Modifier.fillMaxWidth().height(22.5.dp), contentAlignment = Alignment.CenterStart) { Label("مبلغ پرداختی", p, FontWeight.Medium) }
            Field(f.amountText, "", p, 33f, KeyboardType.Number, singleLine = true, onChange = actions.paymentAmount)
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
            Label("تاریخ پرداخت", p)
            // روشن: جعبهٔ تاریخ فرم 144 سفید با کادر `slate-200` (جعبهٔ تاریخ وصول 142 همان `DateBg`).
            DateButton(
                f.dateLabel, f.canPrevious, f.canNext, p, actions.paymentOpenDatePicker, { actions.paymentShift(-1) }, { actions.paymentShift(1) },
                bg = if (p.isLight) Color.White else p.DateBg,
                border = if (p.isLight) Color(0xFFE2E8F0) else p.DateBorder,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.75.dp), verticalAlignment = Alignment.CenterVertically) {
                Label("شرح / توضیحات", p)
                WebText("(اختیاری)", 10f, p.Optional, FontWeight.Normal, lineHeight = 13.33f)
            }
            Field(f.notes, "توضیحاتی درباره این پرداخت بنویسید...", p, 65f, KeyboardType.Text, singleLine = false, notes = true, onChange = actions.paymentNotes)
            // `textarea` درون‌خطی روی خط پایه: بلوک ۹۴٫۱ = ۱۵ + ۵٫۶۲۵ + ۶۵ + ۸٫۵.
            Spacer(Modifier.height(2.875.dp))
        }
        // تصویر فیش: انتخاب تصویر برای پرداخت جایگزین در C-4 وصل نیست (ممیزی «فاز C — C-4»).
        Box(Modifier.fillMaxWidth().boxed(p.AttachSectionBg, p.AttachSectionBorder, 11.25f).padding(12.25.dp)) {
            // ردیف ۲۸٫۳ بالای جعبهٔ ۶۴ (`p-3`، ردیف با `mb` ۱۱٫۲۵ و پیش‌نمایش خالی زیرش)، نه وسط آن.
            Row(
                Modifier.fillMaxWidth().height(64.dp).boxed(p.NotesBg, p.NotesBorder, 11.25f).padding(start = 12.25.dp, end = 12.25.dp, top = 12.25.dp, bottom = 23.45.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(9.375.dp), verticalAlignment = Alignment.CenterVertically) {
                    WebText("▣", 16.875f, p.AttachIcon, lineHeight = 26.25f)
                    WebText("تصویر فیش / سند پیوست", 11.25f, p.AttachTitle, p.strong, lineHeight = 15f)
                }
                Row(
                    Modifier.height(28.3.dp).boxed(p.AccountIconBg, p.AccountIconBorder, 11.25f).padding(horizontal = 12.25.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WebText("＋", 11.25f, p.AttachIcon, p.strong, lineHeight = 15f)
                    WebText("انتخاب تصویر", 11.25f, p.AttachTitle, p.strong, lineHeight = 15f)
                }
            }
        }
        f.error?.let { LinePara(it, 11.25f, p.Error, p.strong, 15f) }
        Row(Modifier.fillMaxWidth().padding(vertical = 11.25.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            Box(
                // دکمهٔ غیرفعال 144 (`disabled` بی حساب/مانده) ظاهری مثل فعال دارد.
                Modifier.weight(1f).height(33.8.dp).appButtonSurface(p.SaveBg, RoundedCornerShape(11.25.dp), f.canSave).clickable(enabled = f.canSave, onClick = actions.paymentSave),
                contentAlignment = Alignment.Center,
            ) { WebText("ثبت پرداخت جایگزین", 11.25f, Color.White, p.strong, lineHeight = 15f) }
            Box(Modifier.height(33.8.dp).appButtonTonal(p.RemainingText, RoundedCornerShape(11.25.dp)).clickable(onClick = actions.paymentBack).padding(horizontal = 11.25.dp), contentAlignment = Alignment.Center) {
                WebText("بازگشت", 11.25f, p.RemainingText, FontWeight.Normal, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun Field(
    value: String,
    placeholder: String,
    p: ChequeDialogPalette,
    height: Float,
    keyboard: KeyboardType,
    singleLine: Boolean,
    notes: Boolean = false,
    onChange: (String) -> Unit,
) {
    val style = textStyle(12f, p.InputText, FontWeight.Normal, 16f)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = style,
        cursorBrush = SolidColor(p.InputText),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth().height(height.dp)
            .boxed(if (notes) p.NotesBg else p.InputBg, if (notes) p.NotesBorder else p.InputBorder, 11.25f),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxSize().padding(horizontal = 12.25.dp, vertical = 8.5.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, style = style.copy(color = p.Placeholder))
                inner()
            }
        },
    )
}

// ── `confirm` 004 و پیام قفل 143 ───────────────────────────────────────────────────────────────────────────────────

/** پنجرهٔ `confirm` اسکریپت 004 (`data-hn-dialog`): متن ۱۵px، «بله»/«انصراف» (مثل `AccountHnDialog`). */
@Composable
private fun HnConfirm(message: String, p: ChequeDialogPalette, actions: ChequeDialogActions) {
    Box(Modifier.fillMaxSize().background(p.HnScrim).tap {}.padding(20.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth().boxed(p.HnCard, null, 16f).padding(20.dp)) {
            Para(message, 15f, p.HnText, FontWeight.Normal, 28.5f)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HnButton("بله", true, Modifier.weight(1f), actions.confirmYes)
                HnButton("انصراف", false, Modifier.weight(1f), actions.confirmNo)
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

/** پیام کهربایی 143 (`fixed bottom-24 … max-w-sm`، ۳٫۵ ثانیه). */
@Composable
private fun BoxScope.LockNotice(n: ChequeNoticeUi, p: ChequeDialogPalette, onDone: () -> Unit) {
    LaunchedEffect(n.id) {
        delay(3_500)
        onDone()
    }
    Box(
        Modifier.align(Alignment.BottomCenter).padding(start = 16.5.dp, end = 16.5.dp, bottom = 90.dp).widthIn(max = 360.dp).fillMaxWidth()
            .boxed(p.LockBg, p.LockBorder, 11.25f).padding(horizontal = 16.dp, vertical = 12.25.dp),
        contentAlignment = Alignment.Center,
    ) { Para(n.text, 11.25f, p.LockText, FontWeight.Bold, 15f, align = TextAlign.Center) }
}
