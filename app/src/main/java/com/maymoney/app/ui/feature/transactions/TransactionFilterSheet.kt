package com.maymoney.app.ui.feature.transactions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.components.appButtonTonal

/**
 * برگهٔ پایین «فیلتر تراکنش» (`F9` حالت `basic`، فاز C برش C-1c) با ابعاد computed مرجع موبایل (`tx-filter-sheet`،
 * `tx-filter-sheet-filled`): در WebView لایهٔ `hesabno-fullpage-layer` برگه را تمام‌صفحه می‌کند (سربرگ ۶۰٫۳، بدنهٔ `p-5`،
 * پایین `p-4` و باقی صفحه همان رنگ برگه). نوع و روش تراکنش، بازهٔ تاریخ (انتخابگر `ul`)، «فقط تراکنش‌های دارای پیوست»،
 * «فیلتر پیشرفته» و «اعمال فیلتر». هیچ چیز ذخیره نمی‌شود.
 */
@Composable
internal fun TransactionFilterSheet(panel: TransactionFilterPanelUi, palette: TransactionFilterPalette, actions: TransactionFilterActions) {
    val draft = panel.draft
    Column(Modifier.fillMaxSize().background(palette.Sheet).blockTouches().windowInsetsPadding(WindowInsets.statusBars)) {
        // `pt-3 pb-2 px-4`: دستگیره ۳٫۷۵ با `mb-2`، ردیف ۲۹٫۳ (دکمهٔ ✕ `p-1.5`)، `border-b`.
        Column(Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 11.25.dp, bottom = 7.5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.width(37.5.dp).height(3.75.dp).clip(CircleShape).background(palette.Handle))
            Spacer(Modifier.height(7.5.dp))
            Box(Modifier.fillMaxWidth().height(29.25.dp)) {
                WebText("فیلتر تراکنش", 15f, palette.SheetTitle, FontWeight.Bold, lineHeight = 22.5f, modifier = Modifier.align(Alignment.Center))
                Box(
                    Modifier.align(Alignment.CenterEnd).size(29.25.dp).clip(CircleShape).background(palette.CloseBg)
                        .semantics { contentDescription = "بستن" }.clickable(onClick = actions.onClose),
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.X, 18.dp, palette.CloseIcon) }
            }
        }
        FilterDivider(palette.Divider)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(18.75.dp)) {
            FilterSection("نوع تراکنش :", palette, 9.375f) { TypeToggles(draft, palette, actions) }
            Spacer(Modifier.height(22.5.dp))
            FilterSection("روش تراکنش :", palette, 9.375f) { MethodToggles(draft, palette, actions) }
            Spacer(Modifier.height(22.5.dp))
            FilterSection("نشان دادن گزارش با بازه زمانی :", palette, 9.375f) {
                DateFields(draft, palette, actions, height = 38f, iconSize = 15f, lineHeight = 16f)
            }
            Spacer(Modifier.height(22.5.dp))
            // `pt-2 border-t`: برچسب `p-3` با کادر بومی ۲۰px.
            FilterDivider(palette.Divider)
            Spacer(Modifier.height(7.5.dp))
            val shape = RoundedCornerShape(11.25.dp)
            Row(
                Modifier.fillMaxWidth().height(44.5.dp).clip(shape).background(palette.AttachBg).border(1.dp, palette.AttachBorder, shape)
                    .semantics { contentDescription = "فقط تراکنش‌های دارای پیوست" }
                    .clickable(role = Role.Checkbox) { actions.onToggle(TransactionFilterActions.ATTACHMENT) }
                    .padding(horizontal = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                    LucideIcon(Lucide.Paperclip, 16.dp, palette.AttachIcon)
                    WebText("فقط تراکنش‌های دارای پیوست", 11.25f, palette.AttachText, FontWeight.Bold, lineHeight = 15f)
                }
                NativeCheckbox(draft.hasAttachmentOnly, palette)
            }
        }
        // `p-4 border-t … flex gap-3`: «فیلتر پیشرفته» (راست) و «اعمال فیلتر» (چپ، `grow`).
        FilterDivider(palette.Divider)
        Row(
            Modifier.fillMaxWidth().background(palette.Footer).padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            val shape = RoundedCornerShape(11.25.dp)
            Row(
                // UI-M7: دکمهٔ ثانویهٔ تأییدشده (تُنال هم‌رنگ آیکون، بی حاشیه)؛ اندازه همان.
                Modifier.height(35.75.dp).appButtonTonal(palette.AdvancedIcon, shape)
                    .clickable { actions.onMode(true) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.625.dp),
            ) {
                LucideIcon(Lucide.SlidersHorizontal, 14.dp, palette.AdvancedIcon)
                WebText("فیلتر پیشرفته", 11.25f, palette.AdvancedIcon, FontWeight.Bold, lineHeight = 15f)
            }
            Box(
                // UI-M7: دکمهٔ اصلی به سبک دکمهٔ ثبت (گرادیان ملایم + سایهٔ نرم هم‌رنگ)؛ اندازه همان.
                Modifier.weight(1f).height(33.75.dp).appButtonSurface(palette.Apply, shape).clickable(onClick = actions.onApply),
                contentAlignment = Alignment.Center,
            ) { WebText("اعمال فیلتر", 11.25f, palette.ApplyText, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}

/** لمس پس‌زمینهٔ لایه به فهرست زیر نمی‌رسد (بی معناشناسی کلیک تا متن‌ها و اسکرول لایه جدا بمانند). */
internal fun Modifier.blockTouches(): Modifier = this.pointerInput(Unit) { detectTapGestures { } }

@Composable
internal fun FilterDivider(color: Color) = Box(Modifier.fillMaxWidth().height(1.dp).background(color))

/** `h3.text-xs.font-bold` و فاصلهٔ [gap] (`space-y-*`) تا محتوا. */
@Composable
internal fun FilterSection(title: String, palette: TransactionFilterPalette, gap: Float, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        WebText(title, 11.25f, palette.SectionTitle, FontWeight.Bold, lineHeight = 15f)
        Spacer(Modifier.height(gap.dp))
        content()
    }
}

/** «دریافت»، «پرداخت»، «انتقال» (`gap-6 pr-1`). */
@Composable
internal fun TypeToggles(draft: TransactionAdvancedFilter, palette: TransactionFilterPalette, actions: TransactionFilterActions) {
    Row(Modifier.padding(start = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(22.5.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterToggle("دریافت", draft.income, palette) { actions.onToggle(TransactionFilterActions.INCOME) }
        FilterToggle("پرداخت", draft.expense, palette) { actions.onToggle(TransactionFilterActions.EXPENSE) }
        FilterToggle("انتقال", draft.transfer, palette) { actions.onToggle(TransactionFilterActions.TRANSFER) }
    }
}

/** «نقد»، «بانک»، «چک» (`gap-5 pr-1`). */
@Composable
internal fun MethodToggles(draft: TransactionAdvancedFilter, palette: TransactionFilterPalette, actions: TransactionFilterActions) {
    Row(Modifier.padding(start = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(18.75.dp), verticalAlignment = Alignment.CenterVertically) {
        FilterToggle("نقد", draft.cash, palette) { actions.onToggle(TransactionFilterActions.CASH) }
        FilterToggle("بانک", draft.bank, palette) { actions.onToggle(TransactionFilterActions.BANK) }
        FilterToggle("چک", draft.check, palette) { actions.onToggle(TransactionFilterActions.CHECK) }
    }
}

/** کامپوننت `z`: کادر `w-5 h-5 rounded-md` و برچسب `text-sm font-bold` با `gap-2`. */
@Composable
internal fun FilterToggle(label: String, checked: Boolean, palette: TransactionFilterPalette, onClick: () -> Unit) {
    Row(
        Modifier.semantics { contentDescription = label }.clickable(role = Role.Checkbox, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        FilterCheck(checked, palette)
        WebText(label, 13.125f, palette.ToggleLabel, FontWeight.Bold, lineHeight = 18.75f)
    }
}

/** کادر `z`؛ B44: کادر خاموش هیچ تیکی ندارد (WebView روشن تیک تیره می‌کشد). */
@Composable
internal fun FilterCheck(checked: Boolean, palette: TransactionFilterPalette) {
    val shape = RoundedCornerShape(5.625.dp)
    Box(
        Modifier.size(18.75.dp).clip(shape).background(if (checked) palette.CheckOnBg else palette.CheckOffBg)
            .border(1.dp, if (checked) palette.CheckOnBorder else palette.CheckOffBorder, shape),
        contentAlignment = Alignment.Center,
    ) { if (checked) LucideIcon(Lucide.Check, 14.dp, Color.White, strokeWidth = 3f) }
}

/** `input[type=checkbox]` بومی کرومیوم (۲۰px، گوشهٔ ۲٫۵). */
@Composable
private fun NativeCheckbox(checked: Boolean, palette: TransactionFilterPalette) {
    val shape = RoundedCornerShape(2.5.dp)
    Box(
        Modifier.size(20.dp).clip(shape).background(if (checked) palette.NativeCheckOn else palette.NativeCheckBg)
            .border(1.dp, if (checked) palette.NativeCheckOn else palette.NativeCheckBorder, shape),
        contentAlignment = Alignment.Center,
    ) { if (checked) LucideIcon(Lucide.Check, 15.dp, palette.NativeCheckMark, strokeWidth = 3f) }
}

/** «از تاریخ» (راست) و «تا تاریخ» (چپ)، `grid-cols-2 gap-3`؛ لمس هر کدام انتخابگر بازه را از مرحلهٔ ۱ باز می‌کند (`ul`). */
@Composable
internal fun DateFields(
    draft: TransactionAdvancedFilter,
    palette: TransactionFilterPalette,
    actions: TransactionFilterActions,
    height: Float,
    iconSize: Float,
    lineHeight: Float,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
        DateField("از تاریخ", draft.startDate, palette, height, iconSize, lineHeight, actions.onDates, Modifier.weight(1f))
        DateField("تا تاریخ", draft.endDate, palette, height, iconSize, lineHeight, actions.onDates, Modifier.weight(1f))
    }
}

@Composable
private fun DateField(
    placeholder: String,
    value: String,
    palette: TransactionFilterPalette,
    height: Float,
    iconSize: Float,
    lineHeight: Float,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier.height(height.dp).clip(shape).background(palette.InputBg).border(1.dp, palette.InputBorder, shape)
            .semantics { contentDescription = placeholder }.clickable(onClick = onClick)
            .padding(start = 13.dp, end = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                WebText(placeholder, 12f, palette.Placeholder, lineHeight = lineHeight)
            } else {
                // `font-mono`: مقدار خام انتخابگر (`1405/09/10`).
                WebText(value, 12f, palette.InputText, lineHeight = lineHeight, mono = true)
            }
        }
        LucideIcon(Lucide.Calendar, iconSize.dp, palette.InputIcon)
    }
}
