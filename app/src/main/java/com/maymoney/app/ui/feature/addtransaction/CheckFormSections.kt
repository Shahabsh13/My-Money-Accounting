package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.ui.feature.home.softCard
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText

/**
 * رنگ‌های روش «چک صیادی» فرم سند (فاز C، C-4b) از computed style مرجع موبایل WebView (`check-form-*`، تیره/روشن):
 * زبانهٔ فعال `bg-amber-500 text-stone-950` (روشن ‎#B48A35/سفید)، بخش `bg-stone-850/95 border-amber-500/35`، جعبهٔ سررسید
 * `bg-stone-900/90 border-amber-500/40`، نشان سررسید 235 (`--hesabno-check-due-*`، در هر دو تم روشن)، دکمه‌های «+N ماه»، فیلدها و
 * جعبهٔ حساب واسط (`bg-stone-900/60 opacity-80`).
 */
class CheckFormPalette(
    val TabActive: Color,
    val TabActiveText: Color,
    val SectionBg: Color,
    val SectionBorder: Color,
    val Title: Color,
    val TitleIcon: Color,
    val ChipBg: Color,
    val ChipBorder: Color,
    val ChipText: Color,
    val DueBg: Color,
    val DueBorder: Color,
    val DueLabel: Color,
    val DueIcon: Color,
    val BadgeBg: Color,
    val BadgeBorder: Color,
    val BadgeText: Color,
    val QuickBg: Color,
    val QuickBorder: Color,
    val QuickText: Color,
    val Label: Color,
    val Optional: Color,
    val Required: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val InputIcon: Color,
    val Placeholder: Color,
    val ButtonBg: Color,
    val ButtonBorder: Color,
    val ButtonPlaceholder: Color,
    val ButtonText: Color,
    val SystemBg: Color,
    val SystemBorder: Color,
    val SystemText: Color,
    val SystemChipBg: Color,
    val SystemChipBorder: Color,
    val SystemChipText: Color,
    val SystemHint: Color,
    val ErrorText: Color,
    val ErrorSmall: Color,
    val ErrorRing: Color,
    val ErrorBorder: Color,
) {
    companion object {
        val Dark = CheckFormPalette(
            TabActive = Color(0xFFFE9A00), TabActiveText = Color(0xFF0C0A09),
            SectionBg = Color(0xFF20242B), SectionBorder = Color(0x59FE9A00), Title = Color(0xFFFFB900), TitleIcon = Color(0xFFFFB900),
            ChipBg = Color(0x26FE9A00), ChipBorder = Color(0x4DFE9A00), ChipText = Color(0xFFFFD230),
            DueBg = Color(0xFF181B20), DueBorder = Color(0x66FE9A00), DueLabel = Color(0xFFFFD230), DueIcon = Color(0xFFFFB900),
            BadgeBg = Color(0xFFFFF5CF), BadgeBorder = Color(0xFFD7B45B), BadgeText = Color(0xFF8A5D0C),
            QuickBg = Color(0xFF252A32), QuickBorder = Color(0xFF596575), QuickText = Color(0xFFCBD5E1),
            Label = Color(0xFFCBD5E1), Optional = Color(0xFF64748B), Required = Color(0xFFFF637E),
            InputBg = Color(0xFF181B20), InputBorder = Color(0xFF39414D), InputText = Color(0xFFF8FAFC), InputIcon = Color(0xFF94A3B8),
            Placeholder = Color(0xFF64748B),
            ButtonBg = Color(0xFF181B20), ButtonBorder = Color(0xFF39414D), ButtonPlaceholder = Color(0xFF64748B), ButtonText = Color(0xFFF8FAFC),
            SystemBg = Color(0xFF181B20), SystemBorder = Color(0xFF3F4A57), SystemText = Color(0xFFE5E7EB),
            SystemChipBg = Color(0xFF252A32), SystemChipBorder = Color(0xFF39414D), SystemChipText = Color(0xFF94A3B8), SystemHint = Color(0xFF64748B),
            ErrorText = Color(0xFFFDA4AF), ErrorSmall = Color(0xFFFF637E), ErrorRing = Color(0x59F43F5E), ErrorBorder = Color(0xCCFF2056),
        )
        val Light = CheckFormPalette(
            TabActive = Color(0xFFB48A35), TabActiveText = Color(0xFFFFFFFF),
            SectionBg = Color(0xFFE6EDF1), SectionBorder = Color(0x59FE9A00), Title = Color(0xFF5A471E), TitleIcon = Color(0xFF986F14),
            ChipBg = Color(0xFFF5EFE0), ChipBorder = Color(0xFFD9C28C), ChipText = Color(0xFF614C1D),
            DueBg = Color(0xFFEEF3F6), DueBorder = Color(0x66FE9A00), DueLabel = Color(0xFF614C1D), DueIcon = Color(0xFF986F14),
            BadgeBg = Color(0xFFFFF5CF), BadgeBorder = Color(0xFFD7B45B), BadgeText = Color(0xFF6B4C14),
            QuickBg = Color(0xFFE1E8ED), QuickBorder = Color(0xFFD9C28C), QuickText = Color(0xFF475569),
            Label = Color(0xFF475569), Optional = Color(0xFF3F4A5A), Required = Color(0xFF911B32),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0xFFC3D1DB), InputText = Color(0xFF17212B), InputIcon = Color(0xFF475569),
            Placeholder = Color(0xFF8796A3),
            ButtonBg = Color(0xFFEEF3F6), ButtonBorder = Color(0xFFC8D5DE), ButtonPlaceholder = Color(0xFF455060), ButtonText = Color(0xFF0F172A),
            SystemBg = Color(0xFFEEF3F6), SystemBorder = Color(0xFFC8D5DE), SystemText = Color(0xFF475569),
            SystemChipBg = Color(0xFFF1F5F9), SystemChipBorder = Color(0xFFE2E8F0), SystemChipText = Color(0xFF475569), SystemHint = Color(0xFF455060),
            ErrorText = Color(0xFFB42318), ErrorSmall = Color(0xFF911B32), ErrorRing = Color(0x59F43F5E), ErrorBorder = Color(0xFFE2B4BA),
        )

        fun forTheme(raw: String?): CheckFormPalette = if (raw == "light") Light else Dark
    }
}

/** `ring-1`: خط ۱px بیرون قاب. */
private fun Modifier.outerRing(color: Color, radius: Dp): Modifier = if (color.alpha == 0f) this else this.drawBehind {
    val w = 1.dp.toPx()
    drawRoundRect(color, Offset(-w / 2f, -w / 2f), Size(size.width + w, size.height + w), CornerRadius(radius.toPx() + w / 2f), style = Stroke(w))
}

/**
 * زبانه‌های روش («عادی (نقد / واریز بانکی)» / «چک صیادی»، `grid-cols-2 gap-1 p-1`): زبانهٔ فعال `bg-stone-700` یا کهربایی چک؛ فرم ویرایش
 * زبانهٔ مقابل را قفل می‌کند (`data-hesabno-tx-edit-mode-locked`، `opacity: .38`). [enabled] false ⇒ لمس بی‌اثر (فرم اصلاحی، انتقال).
 */
@Composable
internal fun MethodTabs(method: String, locked: Boolean, enabled: Boolean, themeRaw: String?, onMethod: (String) -> Unit) {
    val p = CheckFormPalette.forTheme(themeRaw)
    val check = method == "check"
    Row(
        modifier = Modifier.fillMaxWidth().softCard(AddTransactionColors.isLight, RoundedCornerShape(11.25.dp), AddTransactionColors.Panel).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        MethodTab(active = !check, locked = locked && check, activeBg = AddTransactionColors.MethodActive, enabled = enabled, onClick = { onMethod("normal") }) {
            WebText("عادی (نقد / واریز بانکی)", 11.25f, if (!check) AddTransactionColors.MethodActiveText else AddTransactionColors.Muted, FontWeight.Bold, lineHeight = 15f)
        }
        MethodTab(active = check, locked = locked && !check, activeBg = p.TabActive, enabled = enabled, onClick = { onMethod("check") }) {
            val color = if (check) p.TabActiveText else AddTransactionColors.Muted
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (check) 3.75.dp else 7.5.dp)) {
                LucideIcon(Lucide.ReceiptText, if (check) 14.dp else 15.dp, color)
                WebText("چک صیادی", 11.25f, color, FontWeight.Bold, lineHeight = 15f)
            }
        }
    }
}

@Composable
private fun RowScope.MethodTab(active: Boolean, locked: Boolean, activeBg: Color, enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .weight(1f)
            .height(30.dp)
            .alpha(if (locked) 0.38f else 1f)
            .clip(RoundedCornerShape(7.5.dp))
            .then(if (active) Modifier.background(activeBg) else Modifier)
            .clickable(enabled = enabled && !active && !locked, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * ردیف دوم «مسیر حساب‌ها» در فرم چک «در جریان»: جعبهٔ غیرفعال حساب واسط (`Kt`) با نماد، نام و نشان «در جریان» (`opacity-80`).
 * زیرعنوان «حساب واسط تا زمان وصول یا پاس‌شدن» فقط در چک دریافتی دیده می‌شود (مرجع `check-form-income-*`: جعبهٔ ۵۶٫۴، نام و نشان
 * در سطر ۱۵)؛ در چک پرداختی لایه‌های WebView آن را پنهان می‌کنند (جعبهٔ ۵۰٫۸، نام در سطر ۱۴٫۶۲۵ و نشان در سطر ۱۲).
 */
@Composable
internal fun CheckSystemRow(label: String, check: CheckFormUi, themeRaw: String?) {
    val p = CheckFormPalette.forTheme(themeRaw)
    val hint = check.systemHint
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        WebText(label, 11.25f, AddTransactionColors.Muted, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.width(63.8.dp))
        Row(
            Modifier.weight(1f).height(if (hint != null) 56.4.dp else 50.8.dp).alpha(0.8f).panel(p.SystemBg, p.SystemBorder, 11.25.dp)
                .padding(horizontal = 12.25.dp)
                .semantics { contentDescription = check.systemName },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.25.dp),
        ) {
            WebText(check.systemPicture, 16.875f, AddTransactionColors.Title, lineHeight = 26.25f)
            Column(Modifier.weight(1f)) {
                WebText(
                    check.systemName, 11.25f, p.SystemText, FontWeight.Bold,
                    lineHeight = if (hint != null) 15f else 14.625f, overflow = TextOverflow.Ellipsis,
                )
                if (hint != null) {
                    WebText(hint, 10f, p.SystemHint, FontWeight.Medium, lineHeight = 15f, modifier = Modifier.padding(top = 1.875.dp))
                }
            }
            Box(Modifier.panel(p.SystemChipBg, p.SystemChipBorder, 3.75.dp).padding(horizontal = 8.5.dp, vertical = 2.875.dp)) {
                WebText(check.statusLabel, 10f, p.SystemChipText, lineHeight = if (hint != null) 15f else 12f)
            }
        }
    }
}

/** بخش «مشخصات چک صیادی» (`zt && section`). */
@Composable
internal fun CheckSection(type: String, check: CheckFormUi, errors: Map<String, String>, themeRaw: String?, actions: DocumentFormActions) {
    val p = CheckFormPalette.forTheme(themeRaw)
    Column(
        Modifier.fillMaxWidth().softCard(AddTransactionColors.isLight, RoundedCornerShape(15.dp), p.SectionBg).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(13.125.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(if (check.chip != null) 21.5.dp else 17.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                LucideIcon(Lucide.ReceiptText, 17.dp, p.TitleIcon)
                WebText("مشخصات چک صیادی", 11.25f, p.Title, FontWeight.Black, lineHeight = 15f)
            }
            check.chip?.let { chip ->
                Box(Modifier.panel(p.ChipBg, p.ChipBorder, 50.dp).padding(horizontal = 10.375.dp, vertical = 2.875.dp)) {
                    WebText(chip, 10.5f, p.ChipText, FontWeight.Bold, lineHeight = 15.75f)
                }
            }
        }
        DueBox(check, errors["dueDate"], p, actions)
        Column(verticalArrangement = Arrangement.spacedBy(9.375.dp)) {
            Column {
                FieldLabel("شماره سریال چک *", null, p)
                CheckInput(check.number, "شماره برگ چک...", Lucide.Hash, 14.dp, 30.dp, errors["checkNumber"] != null, p, KeyboardType.Number, actions.onCheckNumber)
                errors["checkNumber"]?.let { SmallError(it, p) }
            }
            Column {
                FieldLabel("شناسه ۱۶ رقمی صیاد ", "(اختیاری)", p)
                CheckInput(check.sayadiId, "شناسه ۱۶ رقمی صیادی...", null, 0.dp, 11.25.dp, false, p, KeyboardType.Number, actions.onSayadiId)
            }
        }
        if (type == "expense") {
            CheckBankField(check, errors["checkBank"], p, actions.onCheckBank)
        } else {
            Column {
                FieldLabel("بانک و شعبه صادرکننده چک ", "(الزامی)", p, required = true)
                CheckInput(check.issuerBank, "مثلاً بانک تجارت شعبه مرکزی", Lucide.Landmark, 15.dp, 33.75.dp, errors["checkIssuerBank"] != null, p, KeyboardType.Text, actions.onIssuerBank)
                errors["checkIssuerBank"]?.let { SmallError(it, p) }
            }
        }
    }
}

/** جعبهٔ «تاریخ سررسید چک» (`#field-due-date`، برچسب 115، نشان 235، ردیف `B0 allowFuture` و «+N ماه»). */
@Composable
private fun DueBox(check: CheckFormUi, error: String?, p: CheckFormPalette, actions: DocumentFormActions) {
    Column(
        Modifier.fillMaxWidth().outerRing(if (error != null) p.ErrorRing else Color.Transparent, 11.25.dp)
            .panel(p.DueBg, if (error != null) p.ErrorBorder else p.DueBorder, 11.25.dp).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(7.5.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(19.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                LucideIcon(Lucide.CalendarDays, 16.dp, p.DueIcon)
                WebText("تاریخ سررسید چک *", 11.25f, p.DueLabel, FontWeight.Black, lineHeight = 15f)
            }
            Box(Modifier.height(19.dp).panel(p.BadgeBg, p.BadgeBorder, 7.dp).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
                WebText(check.dueBadge, 10f, p.BadgeText, FontWeight.Bold, lineHeight = 13f)
            }
        }
        // `B0`: همان ردیف تاریخ سند با روز قبل/بعد (بی سقف)؛ لمس ردیف انتخابگر تقویمی.
        Row(
            Modifier.fillMaxWidth().height(53.8.dp).panel(AddTransactionColors.DateBg, AddTransactionColors.DateBorder, 15.dp)
                .clickable(onClick = actions.onDuePicker).padding(horizontal = 12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).padding(start = 3.75.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
                LucideIcon(Lucide.Calendar, 18.dp, AddTransactionColors.Muted)
                WebText(check.dueLabel.ifEmpty { "انتخاب نشده" }, 11.25f, AddTransactionColors.Title, FontWeight.Bold, lineHeight = 15f)
            }
            Row(Modifier.padding(end = 3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                DueStep(Lucide.ChevronRight, "روز قبل سررسید", actions.onDuePrevious)
                DueStep(Lucide.ChevronLeft, "روز بعد سررسید", actions.onDueNext)
            }
        }
        if (error != null) Text(error, Modifier.webLineBox(11f, 16.5f), style = webStyle(11f, p.ErrorSmall, FontWeight.Medium, lineHeight = 16.5f))
        Row(Modifier.fillMaxWidth().padding(top = 1.875.dp), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
            for ((months, label) in listOf(1 to "+۱ ماه", 2 to "+۲ ماه", 3 to "+۳ ماه", 6 to "+۶ ماه")) {
                Box(
                    Modifier.weight(1f).height(29.8.dp).panel(p.QuickBg, p.QuickBorder, 7.5.dp).clickable { actions.onQuickDue(months) },
                    contentAlignment = Alignment.Center,
                ) { WebText(label, 11f, p.QuickText, FontWeight.Bold, lineHeight = 16.5f) }
            }
        }
    }
}

@Composable
private fun DueStep(icon: Lucide, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(29.3.dp).clip(RoundedCornerShape(7.5.dp)).background(AddTransactionColors.ButtonBg).clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { LucideIcon(icon, 18.dp, AddTransactionColors.Soft) }
}

/** برچسب `block text-[11px] text-stone-300 mb-1 font-bold` با پسوند ۱۰px «(اختیاری)»/«(الزامی)». */
@Composable
private fun FieldLabel(text: String, suffix: String?, p: CheckFormPalette, required: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(bottom = 3.75.dp).height(16.5.dp), verticalAlignment = Alignment.CenterVertically) {
        WebText(text, 11f, p.Label, FontWeight.Bold, lineHeight = 16.5f)
        if (suffix != null) WebText(suffix, 10f, if (required) p.Required else p.Optional, lineHeight = 15f)
    }
}

@Composable
private fun SmallError(text: String, p: CheckFormPalette) {
    Text(text, Modifier.padding(top = 3.75.dp).webLineBox(10f, 15f), style = webStyle(10f, p.ErrorSmall, FontWeight.Medium, lineHeight = 15f))
}

/** `input` ۳۳ (`py-2 text-xs rounded-xl`) با نماد مطلق سمت راست ([icon]) و padding راست [start]. */
@Composable
private fun CheckInput(
    value: String, placeholder: String, icon: Lucide?, iconSize: Dp, start: Dp, error: Boolean, p: CheckFormPalette, keyboard: KeyboardType,
    onChange: (String) -> Unit,
) {
    val style = webStyle(12f, p.InputText, lineHeight = 16f)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = style,
        singleLine = true,
        cursorBrush = SolidColor(p.InputText),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().height(33.dp).outerRing(if (error) p.ErrorRing else Color.Transparent, 11.25.dp)
                    .panel(p.InputBg, p.InputBorder, 11.25.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().padding(start = start, end = 12.25.dp)) {
                    if (value.isEmpty()) Text(placeholder, Modifier.webLineBox(12f, 16f), style = style.copy(color = p.Placeholder), maxLines = 1)
                    inner()
                }
                if (icon != null) Box(Modifier.padding(start = 12.25.dp)) { LucideIcon(icon, iconSize, p.InputIcon) }
            }
        },
    )
}

/**
 * «حساب بانکی صاحب دسته‌چک *» (`#field-check-bank`): دکمهٔ تمام‌عرض زیر برچسب؛ با خطا مثل 054–056 (`div:has(> label + button + p)`) برچسب
 * کنار دکمه (۱۴۰٫۶) و متن خطا روی دکمه با محتوای پنهان.
 */
@Composable
private fun CheckBankField(check: CheckFormUi, error: String?, p: CheckFormPalette, onClick: () -> Unit) {
    val content: @Composable (Modifier) -> Unit = { modifier ->
        Box(
            modifier.height(if (error != null) 50.8.dp else 36.8.dp)
                .outerRing(if (error != null) AddTransactionColors.FieldErrorRing else Color.Transparent, 11.25.dp)
                .panel(p.ButtonBg, if (error != null) p.ErrorBorder else p.ButtonBorder, 11.25.dp)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "حساب بانکی صاحب دسته‌چک" },
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 10.375.dp).alpha(if (error != null) 0f else 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.25.dp),
            ) {
                val name = check.checkBankName
                if (name != null) {
                    check.checkBankPicture?.takeIf { it.isNotEmpty() }?.let { WebText(it, 15f, p.ButtonText, lineHeight = 22.5f) }
                    Box(Modifier.weight(1f)) { WebText(name, 11.25f, p.ButtonText, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis) }
                } else {
                    Box(Modifier.weight(1f)) { WebText("انتخاب حساب بانکی دسته‌چک...", 11.25f, p.ButtonPlaceholder, lineHeight = 15f) }
                    LucideIcon(Lucide.ChevronLeft, 16.dp, p.ButtonPlaceholder)
                }
            }
            if (error != null) {
                Text(
                    error,
                    Modifier.fillMaxWidth().padding(horizontal = 11.25.dp).webLineBox(11f, 15.95f),
                    style = webStyle(11f, p.ErrorText, FontWeight.Medium, lineHeight = 15.95f),
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
    if (error != null) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            WebText("حساب بانکی صاحب دسته‌چک *", 11f, p.Label, FontWeight.Bold, lineHeight = 16.5f, modifier = Modifier.width(140.6.dp))
            content(Modifier.weight(1f))
        }
    } else {
        Column {
            FieldLabel("حساب بانکی صاحب دسته‌چک *", null, p)
            content(Modifier.fillMaxWidth())
        }
    }
}
