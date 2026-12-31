package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.ui.components.appButtonSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/*
 * پنجرهٔ چهارمرحله‌ای «بستن دستی سال مالی» (`P` در `Lq`؛ فاز C، C-9 بخش ۲). روی ۳۹۳px کارت `max-w-lg … max-h-[90vh]` تمام‌صفحه است (مرجع
 * `fiscal-manual-step*`: ۰،۰ ۳۹۳×۸۷۳): سربرگ ۵۶٫۵ (`p-4 border-b`)، زبانه‌های `grid-cols-4` ۳۳ (۳۲ + حاشیه)، بدنهٔ `p-4 flex-1
 * overflow-y-auto` و پانویس ۵۳٫۵ (`p-3 border-t`) با «مرحله قبل» (غیرفعال در گام ۱، `opacity-40`) و «مرحله بعد»/«تایید و صدور اسناد».
 * اندازه‌ها px وب = dp. لمس پشت پنجره هیچ نمی‌کند.
 */

private val TAB_LABELS = listOf("۱. تاریخ و شرح", "۲. سود/زیان", "۳. حساب‌های دائم", "۴. سال جدید")

@Composable
internal fun FiscalManualCloseDialog(ui: FiscalManualCloseUi, p: FiscalManualPalette, yp: FiscalYearsPalette, actions: FiscalDialogActions) {
    Column(
        Modifier.fillMaxSize().background(p.Bg).pointerInput(Unit) { detectTapGestures { } }.windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(Modifier.fillMaxWidth().height(55.5.dp).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.SlidersHorizontal, 20.dp, p.HeaderIcon)
            Spacer(Modifier.width(7.5.dp))
            FT(ui.headerText, 13.125f, p.Title, FontWeight.Black, 18.75f, mono = true)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(25.5.dp).fiscalBox(null, null, CircleShape).fiscalTap(actions.onCloseManual)
                    .semantics { contentDescription = "بستن پنجرهٔ بستن دستی" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.X, 18.dp, p.Close)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border))
        Row(Modifier.fillMaxWidth().height(32.dp).background(p.TabBg)) {
            TAB_LABELS.forEachIndexed { i, label ->
                val active = ui.step == i + 1
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    FT(
                        label, 10f, if (active) p.TabActive else p.TabIdle, FontWeight.Bold, 15f, mono = true, align = TextAlign.Center,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 7.5.dp),
                    )
                    if (active) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(FiscalManualPalette.TabLine))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border))
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(15.dp)) {
            when (ui.step) {
                1 -> StepOne(ui, p, actions)
                2 -> StepTwo(ui, p, actions)
                3 -> StepThree(ui, p, yp)
                else -> StepFour(ui, p, actions)
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border))
        Row(Modifier.fillMaxWidth().height(52.5.dp).padding(11.25.dp), verticalAlignment = Alignment.CenterVertically) {
            FooterButton("مرحله قبل", p.PrevBg, p.PrevText, FontWeight.Bold, enabled = ui.step > 1, onClick = actions.onManualPrevious)
            Spacer(Modifier.weight(1f))
            if (ui.step < 4) FooterButton("مرحله بعد", p.NextBg, FiscalManualPalette.White, FontWeight.Bold, onClick = actions.onManualNext)
            else FooterButton("تایید و صدور اسناد", p.SubmitBg, FiscalManualPalette.White, FontWeight.Black, onClick = actions.onManualSubmit)
        }
    }
}

@Composable
private fun ColumnScope.StepOne(ui: FiscalManualCloseUi, p: FiscalManualPalette, actions: FiscalDialogActions) {
    Label("تاریخ سند اختتامیه:", p)
    TextInput(ui.closingDate, p, actions.onManualClosingDate, "تاریخ سند اختتامیه", ltr = true, placeholder = "1405/12/29")
    Spacer(Modifier.height(11.25.dp))
    Label("یادداشت سند اختتامیه:", p)
    BasicTextField(
        value = ui.notes,
        onValueChange = actions.onManualNotes,
        textStyle = fiscalStyle(12f, p.FieldText, FontWeight.Normal, 16f),
        cursorBrush = SolidColor(p.FieldText),
        modifier = Modifier.fillMaxWidth().height(65.dp).box(p.FieldBg, p.FieldBorder).semantics { contentDescription = "یادداشت سند اختتامیه" },
        decorationBox = { inner -> Box(Modifier.fillMaxSize().padding(horizontal = 12.25.dp, vertical = 8.5.dp), contentAlignment = Alignment.TopStart) { inner() } },
    )
}

@Composable
private fun ColumnScope.StepTwo(ui: FiscalManualCloseUi, p: FiscalManualPalette, actions: FiscalDialogActions) {
    Column(Modifier.fillMaxWidth().box(p.BoxBg, p.Border, 15f).padding(12.25.dp)) {
        SumRow("درآمد کل:", ui.incomeText, p.RowLabel, p.Positive, FontWeight.Normal)
        Spacer(Modifier.height(7.5.dp))
        SumRow("هزینه کل:", ui.expenseText, p.RowLabel, p.Negative, FontWeight.Normal)
        Spacer(Modifier.height(7.5.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Border))
        Spacer(Modifier.height(5.625.dp))
        SumRow("سود (زیان) خالص:", ui.netText, p.NetLabel, if (ui.netPositive) p.Positive else p.Negative, FontWeight.Bold)
    }
    Spacer(Modifier.height(11.25.dp))
    Label("حساب مقصد سود/زیان:", p)
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().height(37.dp).box(p.FieldBg, p.FieldBorder).fiscalTap { open = true }
                .semantics { contentDescription = "حساب مقصد سود/زیان"; role = Role.Button }
                .padding(start = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FT(ui.destinationLabel, 12f, p.FieldText, FontWeight.Normal, 18.75f)
            Spacer(Modifier.weight(1f))
            // فلش بومی `select` Chromium (~۸٫۷×۴٫۴، مرکز ۸dp از لبهٔ چپ کادر).
            LucideIcon(Lucide.ChevronDown, 17.dp, p.FieldText, strokeWidth = 3f)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            FiscalManualCloseUi.DESTINATIONS.forEach { (value, label) ->
                DropdownMenuItem(
                    text = { Text(label, style = fiscalStyle(12f, Color.Unspecified, FontWeight.Normal, 18.75f)) },
                    onClick = {
                        open = false
                        actions.onManualDestination(value)
                    },
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.StepThree(ui: FiscalManualCloseUi, p: FiscalManualPalette, yp: FiscalYearsPalette) {
    FT("مانده‌های حساب‌های دائم که به سال مالی بعد منتقل می‌شوند:", 11.25f, p.Label, FontWeight.Normal, 15f)
    Spacer(Modifier.height(11.25.dp))
    // `max-h-60 overflow-y-auto p-2` روی همان جعبه: padding درون ناحیهٔ اسکرول است، پس ردیف‌ها تا لبهٔ جعبه دیده می‌شوند (نه تا لبهٔ padding؛
    // مقایسهٔ `fiscal-manual-step3` در run 52473604792: ردیف آخر ۸٫۵dp زودتر بریده می‌شد).
    Column(Modifier.fillMaxWidth().heightIn(max = 225.dp).box(p.BoxBg, p.Border, 15f)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(8.5.dp)) {
            ui.permanentRows.forEachIndexed { i, row ->
                if (p.dividerOnTop && i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(p.ListDivider))
                val logo = row.logo
                // `py-2` (۷٫۵) + سطر ۱۵ = ۳۰، با لوگوی ۱۸ = ۳۳: ارتفاع صریح، چون padding ۷٫۵ در ۳x (۲۲٫۵px) هر سو گرد می‌شود و هر ردیف
                // ۰٫۳۳dp پایین‌تر می‌رفت (مقایسهٔ `fiscal-manual-step3` در run 52472147728: تا ۲٫۹dp در ردیف هشتم).
                Row(Modifier.fillMaxWidth().background(p.ListRowBg).height(if (logo != null) 33.dp else 30.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (logo != null) {
                        BankMark(logo, row.name, yp)
                        Spacer(Modifier.width(4.dp))
                    }
                    FT(row.name, 11.25f, p.ListText, FontWeight.Normal, 15f)
                    Spacer(Modifier.weight(1f))
                    FT(row.amountText, 11.25f, p.ListAmount, FontWeight.Bold, 15f, mono = true)
                }
                if (!p.dividerOnTop && i < ui.permanentRows.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(p.ListDivider))
            }
        }
    }
}

@Composable
private fun ColumnScope.StepFour(ui: FiscalManualCloseUi, p: FiscalManualPalette, actions: FiscalDialogActions) {
    Label("عنوان سال جدید:", p)
    TextInput(ui.title, p, actions.onManualTitle, "عنوان سال جدید", ltr = false, placeholder = null)
    Spacer(Modifier.height(11.25.dp))
    Label("بازهٔ سال مالی جدید:", p)
    Row(
        Modifier.fillMaxWidth().height(49.1.dp).box(p.FieldBg, p.FieldBorder).fiscalTap(actions.onManualRange)
            .semantics { contentDescription = "بازهٔ سال مالی از تا" }
            .padding(horizontal = 12.25.dp),
        horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            FT("از تاریخ", 10f, p.FieldSmall, FontWeight.Normal, 13.3333f)
            FT(ui.startDate, 11.25f, p.FieldText, FontWeight.Normal, 15f, mono = true)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            FT("تا تاریخ", 10f, p.FieldSmall, FontWeight.Normal, 13.3333f)
            FT(ui.endDate, 11.25f, p.FieldText, FontWeight.Normal, 15f, mono = true)
        }
    }
}

@Composable
private fun Label(text: String, p: FiscalManualPalette) {
    FT(text, 11.25f, p.Label, FontWeight.Bold, 15f)
    Spacer(Modifier.height(3.75.dp))
}

/** کادر `px-3 py-2 rounded-xl text-xs` (۳۳ بلند)؛ [ltr] = تاریخ `font-mono text-left dir-ltr`. */
@Composable
private fun TextInput(value: String, p: FiscalManualPalette, onChange: (String) -> Unit, label: String, ltr: Boolean, placeholder: String?) {
    val style = fiscalStyle(12f, p.InputText, FontWeight.Normal, 16f, mono = ltr).let {
        if (ltr) it.copy(textDirection = TextDirection.Ltr, textAlign = TextAlign.Left) else it
    }
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(p.InputText),
        modifier = Modifier.fillMaxWidth().height(33.dp).box(p.InputBg, p.InputBorder).semantics { contentDescription = label },
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxSize().padding(horizontal = 12.25.dp),
                contentAlignment = if (ltr) AbsoluteAlignment.CenterLeft else Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder != null) FT(placeholder, 12f, p.FieldSmall, FontWeight.Normal, 16f, mono = ltr)
                inner()
            }
        },
    )
}

@Composable
private fun SumRow(label: String, value: String, labelColor: Color, valueColor: Color, weight: FontWeight) {
    Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
        FT(label, 11.25f, labelColor, weight, 15f)
        Spacer(Modifier.weight(1f))
        FT(value, 11.25f, valueColor, weight, 15f, mono = true)
    }
}

/** دکمهٔ `px-4 py-2 rounded-xl text-xs` (۳۰ بلند، عرض متن + ۳۰)؛ غیرفعال ⇒ `opacity-40` و بی لمس. */
@Composable
private fun FooterButton(text: String, bg: Color, color: Color, weight: FontWeight, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.height(30.dp).alpha(if (enabled) 1f else 0.4f).appButtonSurface(bg, RoundedCornerShape(11.25.dp), enabled)
            .then(if (enabled) Modifier.fiscalTap(onClick) else Modifier)
            .semantics { role = Role.Button }
            .padding(horizontal = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        FT(text, 11.25f, color, weight, 15f)
    }
}

private fun Modifier.box(bg: Color?, border: Color?, radius: Float = 11.25f): Modifier = this.fiscalBox(bg, border, RoundedCornerShape(radius.dp))
