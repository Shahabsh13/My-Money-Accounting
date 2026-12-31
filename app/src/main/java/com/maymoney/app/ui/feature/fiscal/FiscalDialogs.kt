package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.ui.components.appButtonTonal
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox

/*
 * پنجره‌های نوشتنی «سال مالی و دوره‌ها» (فاز C، C-9 بخش ۱) روی صفحه: لایهٔ `fixed inset-0 z-60` با `p-3` و کارت `max-w-md`
 * (`bg-stone-900 border rounded-3xl p-5 space-y-4`، ۳۷۰٫۵ عرض روی ۳۹۳) وسط صفحه؛ «بازگشایی» `z-65` با `p-4` و `max-w-sm` (۳۶۰).
 * اندازه‌ها از computed style مرجع‌های `docs/references/phaseC/fiscal-*` (px وب = dp). محوشدگی پس‌زمینه (`backdrop-blur-xs`) کشیده
 * نمی‌شود (مثل پنجره‌های C-7b؛ تفاوت شناخته‌شده). لمس لایهٔ پشت پنجره را نمی‌بندد (WebView `onClick` روی لایه ندارد).
 */

/** «تعریف دوره مالی جدید»: عنوان (با حلقهٔ صورتی پس از «ثبت» با عنوان خالی)، «بازهٔ دوره مالی» (انتخابگر `ul`)، یادداشت، دو دکمه. */
@Composable
internal fun FiscalNewPeriodDialog(form: FiscalNewPeriodUi, p: FiscalDialogPalette, actions: FiscalDialogActions) {
    DialogFrame(p, outer = 11.25f, maxWidth = 448f) {
        DialogHeader(Lucide.Plus, "تعریف دوره مالی جدید", p, actions.onCloseNewPeriod, "بستن تعریف دوره مالی")
        Spacer(Modifier.height(15.dp))
        FieldLabel("عنوان دوره مالی:", p)
        TitleInput(form, p, actions.onTitle)
        Spacer(Modifier.height(11.25.dp))
        FieldLabel("بازهٔ دوره مالی:", p)
        RangeButton(form, p, actions.onOpenRange)
        Spacer(Modifier.height(11.25.dp))
        FieldLabel("یادداشت / توضیحات:", p)
        NotesInput(form.notes, p, actions.onNotes)
        // `textarea` درون‌خطی است: جعبهٔ سطر والد ۸٫۶ زیر آن جا می‌گذارد (گروه ۷۶٫۳ = ۱۵ + ۳٫۷۵ + ۴۹ + ۸٫۵۵).
        Spacer(Modifier.height(8.55.dp))
        Spacer(Modifier.height(15.dp))
        ButtonRow {
            DialogButton("انصراف", p.CancelBg, p.CancelText, FontWeight.Bold, tonal = true, onClick = actions.onCloseNewPeriod)
            DialogButton("ثبت دوره مالی", p.SubmitBg, FiscalDialogPalette.White, FontWeight.Black, onClick = actions.onSubmitNewPeriod)
        }
    }
}

/** تأیید «بستن اتوماتیک سال مالی»: شرح، جعبهٔ چهار ردیفه، تیک «صحت مانده‌ها…» و دکمهٔ سبز که بی تیک کم‌رنگ و غیرفعال است. */
@Composable
internal fun FiscalAutoCloseDialog(ui: FiscalAutoCloseUi, p: FiscalDialogPalette, actions: FiscalDialogActions, onConfirm: () -> Unit) {
    DialogFrame(p, outer = 11.25f, maxWidth = 448f) {
        DialogHeader(Lucide.Sparkles, "بستن اتوماتیک سال مالی", p, actions.onCloseAutoClose, "بستن پنجرهٔ بستن اتوماتیک")
        Spacer(Modifier.height(15.dp))
        Paragraph("با تایید این مرحله، عملیات بستن اتوماتیک دوره مالی ", ui.yearTitle, " به شرح زیر انجام می‌شود:", p.Body, p.Strong)
        Spacer(Modifier.height(15.dp))
        Column(
            Modifier.fillMaxWidth().softCard(p.isLight, RoundedCornerShape(15.dp), p.BoxBg).padding(14.125.dp),
        ) {
            SummaryRow("سود (زیان) خالص دوره:", ui.netText, if (ui.netPositive) p.Positive else p.Negative, p, mono = true)
            Spacer(Modifier.height(7.5.dp))
            SummaryRow("تعداد حساب‌های موقت صفر شونده:", ui.temporaryText, p.Count, p, mono = true)
            Spacer(Modifier.height(7.5.dp))
            SummaryRow("تعداد حساب‌های دائم انتقالی:", ui.permanentText, p.Count, p, mono = true)
            Spacer(Modifier.height(7.5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.CardBorder))
            Spacer(Modifier.height(7.5.dp))
            SummaryRow("عنوان دوره مالی جدید:", ui.newYearTitle, p.Positive, p, mono = true)
        }
        Spacer(Modifier.height(15.dp))
        Row(
            Modifier.fillMaxWidth().height(32.dp).box(p.CheckRowBg, p.CheckRowBorder, 11.25f)
                .fiscalTap { actions.onAutoConfirmed(!ui.confirmed) }
                .semantics { role = Role.Checkbox; selected = ui.confirmed }
                .padding(horizontal = 8.5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NativeCheckbox(ui.confirmed, p)
            Spacer(Modifier.width(9.375.dp))
            FT("صحت مانده‌ها و صدور اسناد را تایید می‌کنم.", 11.25f, p.CheckRowText, FontWeight.Normal, 15f)
        }
        Spacer(Modifier.height(15.dp))
        ButtonRow {
            DialogButton("انصراف", p.CancelBg, p.CancelText, FontWeight.Bold, tonal = true, onClick = actions.onCloseAutoClose)
            DialogButton(
                "بستن و ایجاد دوره جدید", p.SubmitBg, FiscalDialogPalette.White, FontWeight.Black,
                enabled = ui.confirmed, onClick = onConfirm,
            )
        }
    }
}

/** تأیید «بازگشایی سال مالی بسته‌شده» (کارت ۳۶۰، آیکون `CircleAlert` کهربایی، عنوان ۱۳٫۱۲۵). */
@Composable
internal fun FiscalReopenDialog(ui: FiscalReopenUi, p: FiscalDialogPalette, actions: FiscalDialogActions, onConfirm: () -> Unit) {
    DialogFrame(p, outer = 15f, maxWidth = 360f) {
        Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.CircleAlert, 22.dp, p.Amber)
            Spacer(Modifier.width(7.5.dp))
            FT("بازگشایی سال مالی بسته‌شده", 13.125f, p.Title, FontWeight.Black, 18.75f)
        }
        Spacer(Modifier.height(15.dp))
        Paragraph(
            "آیا از بازگشایی دوره مالی ", ui.title,
            " مطمئن هستید؟ این دوره به عنوان دوره فعال جاری تنظیم شده و اسناد آن قابل ویرایش خواهد بود.", p.Body, p.AmberStrong,
        )
        Spacer(Modifier.height(15.dp))
        ButtonRow {
            DialogButton("انصراف", p.CancelBg, p.CancelText, FontWeight.Bold, tonal = true, onClick = actions.onCloseReopen)
            DialogButton("تایید بازگشایی", p.AmberBg, p.AmberText, FontWeight.Black, onClick = onConfirm)
        }
    }
}

// ---- اجزای مشترک ---------------------------------------------------------------------------------------------------

@Composable
private fun DialogFrame(p: FiscalDialogPalette, outer: Float, maxWidth: Float, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(p.Scrim).pointerInput(Unit) { detectTapGestures { } }
            .windowInsetsPadding(WindowInsets.statusBars).padding(outer.dp),
        contentAlignment = Alignment.Center,
    ) {
        // حاشیهٔ ۱ + `p-5` (۱۸٫۷۵) = ۱۹٫۷۵. لمس جای خالی کارت به لایه می‌رسد و آن هم هیچ نمی‌کند (کارت گره لمس‌پذیر نیست تا متن دکمهٔ
        // غیرفعال در آن ادغام نشود).
        Column(Modifier.widthIn(max = maxWidth.dp).fillMaxWidth().softCard(p.isLight, RoundedCornerShape(22.5.dp), p.CardBg).padding(19.75.dp)) {
            content()
        }
    }
}

/** سربرگ `flex justify-between border-b pb-3`: آیکون ۲۰ زمردی + عنوان ۱۵/۹۰۰ در راست، ✕ ۱۸ (دکمهٔ ۲۵٫۵) در چپ. */
@Composable
private fun DialogHeader(icon: Lucide, title: String, p: FiscalDialogPalette, onClose: () -> Unit, closeLabel: String) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(25.5.dp), verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(icon, 20.dp, p.HeaderIcon)
            Spacer(Modifier.width(7.5.dp))
            FT(title, 15f, p.Title, FontWeight.Black, 22.5f)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(25.5.dp).fiscalBox(null, null, CircleShape).fiscalTap(onClose).semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.X, 18.dp, p.Close)
            }
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.CardBorder))
    }
}

@Composable
private fun FieldLabel(text: String, p: FiscalDialogPalette) {
    FT(text, 11.25f, p.Label, FontWeight.Bold, 15f)
    Spacer(Modifier.height(3.75.dp))
}

/** کادر عنوان `px-3 py-2 rounded-xl text-xs` (۳۳ بلند)؛ نامعتبر ⇒ حلقهٔ `ring-1 ring-rose-500/30` بیرون حاشیه (حاشیه همان رنگ تم). */
@Composable
private fun TitleInput(form: FiscalNewPeriodUi, p: FiscalDialogPalette, onChange: (String) -> Unit) {
    val ring = if (form.invalid) FiscalDialogPalette.ErrorRing else null
    BasicTextField(
        value = form.title,
        onValueChange = onChange,
        singleLine = true,
        textStyle = fiscalStyle(12f, p.InputText, FontWeight.Normal, 16f),
        cursorBrush = SolidColor(p.InputText),
        modifier = Modifier.fillMaxWidth().height(33.dp)
            .drawBehind {
                if (ring != null) {
                    val w = 1.dp.toPx()
                    val r = 11.25.dp.toPx() + w / 2
                    drawRoundRect(ring, Offset(-w / 2, -w / 2), Size(size.width + w, size.height + w), CornerRadius(r, r), style = Stroke(w))
                }
            }
            .box(p.InputBg, p.InputBorder, 11.25f)
            .semantics { contentDescription = "عنوان دوره مالی" },
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 12.25.dp), contentAlignment = Alignment.CenterStart) {
                if (form.title.isEmpty()) FT("مثلاً سال مالی ۱۴۰۶ یا دوره مالی تابستان", 12f, p.Placeholder, FontWeight.Normal, 16f)
                inner()
            }
        },
    )
}

/** دکمهٔ بازه (`px-3 py-2.5`، ۴۹٫۱): دو ستون `flex-1` با «از تاریخ»/«تا تاریخ» ۱۰ و تاریخ خام ۱۱٫۲۵ `font-mono`. */
@Composable
private fun RangeButton(form: FiscalNewPeriodUi, p: FiscalDialogPalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(49.1.dp).box(p.FieldBg, p.FieldBorder, 11.25f).fiscalTap(onClick)
            .semantics { contentDescription = "بازهٔ دوره مالی از تا" }
            .padding(horizontal = 12.25.dp),
        horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            FT("از تاریخ", 10f, p.FieldSmall, FontWeight.Normal, 13.3333f)
            FT(form.startDate, 11.25f, p.FieldText, FontWeight.Normal, 15f, mono = true)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            FT("تا تاریخ", 10f, p.FieldSmall, FontWeight.Normal, 13.3333f)
            FT(form.endDate, 11.25f, p.FieldText, FontWeight.Normal, 15f, mono = true)
        }
    }
}

/** یادداشت `textarea rows=2` (۴۹ بلند، `px-3 py-2`). */
@Composable
private fun NotesInput(value: String, p: FiscalDialogPalette, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = fiscalStyle(12f, p.FieldText, FontWeight.Normal, 16f),
        cursorBrush = SolidColor(p.FieldText),
        modifier = Modifier.fillMaxWidth().height(49.dp).box(p.FieldBg, p.FieldBorder, 11.25f).semantics { contentDescription = "یادداشت دوره مالی" },
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 12.25.dp, vertical = 8.5.dp), contentAlignment = Alignment.TopStart) {
                if (value.isEmpty()) FT("توضیحات اختیاری...", 12f, p.Placeholder, FontWeight.Normal, 16f)
                inner()
            }
        },
    )
}

/** شرح `text-xs leading-relaxed` با عنوان پررنگ رنگی میان آن (ارقام عنوان `font-mono`). */
@Composable
private fun Paragraph(before: String, strong: String, after: String, color: Color, strongColor: Color) {
    val text = buildAnnotatedString {
        append(before)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = strongColor, fontFeatureSettings = PROPORTIONAL_DIGITS)) { append(strong) }
        append(after)
    }
    Text(
        text,
        Modifier.fillMaxWidth().webLineBox(11.25f, 18.28125f),
        maxLines = 4,
        style = fiscalStyle(11.25f, color, FontWeight.Normal, 18.28125f),
    )
}

@Composable
private fun SummaryRow(label: String, value: String, valueColor: Color, p: FiscalDialogPalette, mono: Boolean) {
    Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
        FT(label, 11.25f, p.RowLabel, FontWeight.Normal, 15f)
        Spacer(Modifier.weight(1f))
        FT(value, 11.25f, valueColor, FontWeight.Bold, 15f, mono = mono)
    }
}

/** کادر تیک بومی Chromium ۱۵×۱۵ (حاشیهٔ ۱، گوشهٔ ۲)؛ تیک‌خورده: پر با رنگ تأکید و نشان ✓. */
@Composable
private fun NativeCheckbox(checked: Boolean, p: FiscalDialogPalette) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        Modifier.size(15.dp).fiscalBox(if (checked) p.CheckedFill else p.CheckFill, if (checked) null else p.CheckBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) LucideIcon(Lucide.Check, 13.dp, p.CheckMark, strokeWidth = 3.5f)
    }
}

@Composable
private fun ButtonRow(content: @Composable RowScope.() -> Unit) {
    // `flex gap-2 pt-2`؛ نخستین فرزند در راست (RTL).
    Spacer(Modifier.height(7.5.dp))
    Row(Modifier.fillMaxWidth().height(33.75.dp), horizontalArrangement = Arrangement.spacedBy(7.5.dp), content = content)
}

/** دکمهٔ `flex-1 py-2.5 rounded-xl text-xs`؛ غیرفعال ⇒ `opacity-40` و بی لمس. */
@Composable
private fun RowScope.DialogButton(
    text: String,
    bg: Color,
    color: Color,
    weight: FontWeight,
    enabled: Boolean = true,
    tonal: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        // UI-M7: «انصراف» به سبک دکمهٔ ثانویهٔ تأییدشده (تُنال هم‌رنگ متن، بی حاشیه و بی سایه).
        Modifier.weight(1f).height(33.75.dp).alpha(if (enabled) 1f else 0.4f)
            .then(if (tonal) Modifier.appButtonTonal(color, RoundedCornerShape(11.25.dp)) else Modifier.appButtonSurface(bg, RoundedCornerShape(11.25.dp), enabled))
            .then(if (enabled) Modifier.fiscalTap(onClick) else Modifier)
            .semantics { role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        FT(text, 11.25f, color, weight, 15f, align = TextAlign.Center)
    }
}

private fun Modifier.box(bg: Color?, border: Color?, radius: Float): Modifier = this.fiscalBox(bg, border, RoundedCornerShape(radius.dp))
