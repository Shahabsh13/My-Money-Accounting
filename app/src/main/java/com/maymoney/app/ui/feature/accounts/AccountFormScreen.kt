package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * فرم «تعریف/ویرایش حساب» (`wk` در `067-inline.js`، فاز C، C-3) به شکل لایهٔ تمام‌صفحهٔ 210 (`hesabno-fullpage-layer`): سربرگ با
 * عنوان، نشان «گروه › سرگروه» و «کد: X» و دکمهٔ ×؛ فرم ساده (نام با شکلک، توضیحات، «انتخاب آیکون و نماد») یا فرم بانکی (بانک،
 * شماره حساب، عنوان، شعبه، کارت، شبا، مانده، توضیحات)؛ پای ثابت «ذخیره سرفصل»/«ثبت و ذخیره بانک». ابعاد از computed style مرجع
 * موبایل (۳۹۳dp). کادر مانده مثل 214 صفحه‌کلید مبلغ را باز می‌کند.
 */
@Composable
fun AccountFormLayer(form: AccountFormUiState, p: AccountFormPalette, actions: AccountActions) {
    Column(Modifier.fillMaxSize().background(p.Page).tapOnly {}) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 18.75.dp, end = 18.75.dp, top = 18.75.dp),
        ) {
            FormHeader(form, p, actions.onFormClose)
            Spacer(Modifier.height(15.dp))
            if (form.bank) BankFields(form, p, actions) else PlainFields(form, p, actions)
            Spacer(Modifier.height(15.dp))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.75.dp)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            Box(
                Modifier
                    .padding(top = 11.25.dp, bottom = 15.dp)
                    .fillMaxWidth()
                    .height(33.75.dp)
                    .clip(RoundedCornerShape(11.25.dp))
                    .background(if (form.bank) p.BankSaveBg else p.SaveBg)
                    .clickable(onClick = actions.onFormSubmit),
                contentAlignment = Alignment.Center,
            ) { WebText(form.submitLabel, 11.25f, if (form.bank) Color.White else p.SaveText, FontWeight.Bold, lineHeight = 15f) }
        }
    }
}

@Composable
internal fun Modifier.tapOnly(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** شکلک با جعبهٔ سطر وسط‌چین (بی padding قلم). */
@Composable
private fun EmojiText(text: String, size: Float, color: Color) {
    Text(
        text,
        maxLines = 1,
        style = TextStyle(fontSize = size.sp, color = color, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)),
    )
}

/** آیکون lucide که در فهرست مشترک نیست (`hash`، `building`). */
@Composable
private fun PathIcon(paths: List<String>, size: Dp, color: Color) {
    val parsed = remember(paths) { paths.map { PathParser().parsePathString(it).toPath() } }
    Canvas(Modifier.size(size)) {
        val factor = this.size.minDimension / 24f
        scale(factor, factor, pivot = Offset.Zero) {
            val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            parsed.forEach { drawPath(it, color = color, style = stroke) }
        }
    }
}

private val HASH = listOf("M4 9h16", "M4 15h16", "M10 3 8 21", "M16 3l-2 18")
private val BUILDING = listOf(
    "M6 2h12a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2z", "M9 22v-4h6v4", "M8 6h.01", "M16 6h.01", "M12 6h.01",
    "M12 10h.01", "M12 14h.01", "M16 10h.01", "M16 14h.01", "M8 10h.01", "M8 14h.01",
)

@Composable
private fun FormHeader(form: AccountFormUiState, p: AccountFormPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(end = 3.75.dp), verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    if (form.bank) {
                        Box(Modifier.size(26.25.dp).clip(RoundedCornerShape(11.25.dp)).background(p.BankIconBg), contentAlignment = Alignment.Center) {
                            LucideIcon(Lucide.Landmark, 15.dp, p.BankIcon)
                        }
                    }
                    WebText(form.title, 13.125f, p.Title, p.TitleWeight, lineHeight = 18.75f)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    val chip = RoundedCornerShape(7.5.dp)
                    Row(
                        Modifier.height(22.25.dp).background(p.ChipBg, chip).border(1.dp, p.ChipBorder, chip).padding(horizontal = 8.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
                    ) {
                        WebText(form.groupLabel, 11f, p.ChipText, FontWeight.Medium, lineHeight = 16.5f)
                        form.parentName?.let {
                            LucideIcon(Lucide.ChevronLeft, 12.dp, p.ChipChevron)
                            WebText(it, 11f, p.ChipParent, FontWeight.Bold, lineHeight = 16.5f)
                        }
                    }
                    Box(
                        Modifier.height(20.75.dp).background(p.CodeBg, chip).border(1.dp, p.CodeBorder, chip).padding(horizontal = 8.5.dp),
                        contentAlignment = Alignment.Center,
                    ) { WebText(form.codeText, 10f, p.CodeText, lineHeight = 15f, mono = true) }
                }
            }
            Box(
                Modifier.size(25.5.dp).clip(CircleShape).background(p.CloseBg).clickable(onClick = onClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
    }
}

/** ردیف برچسب (`mb-1.5`): برچسب پررنگ راست، متن کوچک چپ. */
@Composable
private fun LabelRow(label: String, p: AccountFormPalette, trailing: String? = null, trailingMono: Boolean = true) {
    Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
        WebText(label, 11.25f, p.Label, FontWeight.Bold, lineHeight = 15f, modifier = Modifier.weight(1f))
        trailing?.let { WebText(it, 10f, p.Count, lineHeight = 13.33f, mono = trailingMono) }
    }
    Spacer(Modifier.height(5.625.dp))
}

private fun fieldStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight, ltr: Boolean, mono: Boolean) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    color = color,
    textDirection = if (ltr) TextDirection.Ltr else TextDirection.Rtl,
    textAlign = if (ltr) TextAlign.Left else TextAlign.Start,
    textMotion = WebMetrics.Motion,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
    letterSpacing = if (mono && ltr) (size * 0.05f).sp else 0.sp,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/**
 * کادر متن تک‌خطی: [height] ارتفاع CSS، [start]/[end] padding افقی (راست/چپ در RTL)، [icon] آیکون راست، [suffix] متن چپ.
 */
@Composable
private fun InputBox(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    p: AccountFormPalette,
    height: Dp,
    size: Float,
    lineHeight: Float,
    weight: FontWeight = FontWeight.Normal,
    ltr: Boolean = false,
    mono: Boolean = false,
    start: Dp = 11.25.dp,
    end: Dp = 11.25.dp,
    invalid: Boolean = false,
    keyboard: KeyboardType = KeyboardType.Text,
    icon: (@Composable () -> Unit)? = null,
    iconStart: Dp = 13.125.dp,
    suffix: String? = null,
    onTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(11.25.dp)
    val style = fieldStyle(size, lineHeight, p.InputText, weight, ltr, mono)
    Box(
        modifier
            .fillMaxWidth()
            .then(if (invalid) Modifier.border(1.dp, p.Invalid, RoundedCornerShape(12.25.dp)) else Modifier)
            .height(height)
            .clip(shape)
            .background(p.InputBg)
            .border(1.dp, p.InputBorder, shape),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (onTap != null) {
            Box(Modifier.fillMaxSize().tapOnly(onTap).padding(start = start + 1.dp, end = end + 1.dp), contentAlignment = if (ltr) Alignment.CenterEnd else Alignment.CenterStart) {
                Text(value.ifEmpty { placeholder }, maxLines = 1, style = style.copy(color = if (value.isEmpty()) p.Placeholder else p.InputText))
            }
        } else {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(p.InputText),
                keyboardOptions = KeyboardOptions(keyboardType = keyboard),
                modifier = Modifier.fillMaxWidth().padding(start = start + 1.dp, end = end + 1.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = if (ltr) Alignment.CenterEnd else Alignment.CenterStart) {
                        if (value.isEmpty()) Text(placeholder, maxLines = 1, overflow = TextOverflow.Clip, style = style.copy(color = p.Placeholder))
                        inner()
                    }
                },
            )
        }
        icon?.let { Box(Modifier.align(Alignment.CenterStart).padding(start = iconStart)) { it() } }
        suffix?.let { Box(Modifier.align(Alignment.CenterEnd).padding(end = 11.25.dp)) { WebText(it, 11f, p.Muted, lineHeight = 14.67f) } }
    }
}

@Composable
private fun TextArea(value: String, onChange: (String) -> Unit, placeholder: String, p: AccountFormPalette) {
    val shape = RoundedCornerShape(11.25.dp)
    val style = fieldStyle(12f, 16f, p.TextAreaText, FontWeight.Normal, ltr = false, mono = false)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = style,
        cursorBrush = SolidColor(p.TextAreaText),
        modifier = Modifier.fillMaxWidth().height(49.dp),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxSize().clip(shape).background(p.TextAreaBg).border(1.dp, p.TextAreaBorder, shape).padding(horizontal = 12.25.dp, vertical = 8.5.dp),
            ) {
                if (value.isEmpty()) Text(placeholder, maxLines = 2, style = style.copy(color = p.Placeholder))
                inner()
            }
        },
    )
    // `textarea` inline-block: فاصلهٔ خط پایهٔ ۵dp زیر آن (گروه ۷۴٫۶ = ۱۵ + ۵٫۶ + ۴۹ + ۵).
    Spacer(Modifier.height(5.dp))
}

@Composable
private fun PlainFields(form: AccountFormUiState, p: AccountFormPalette, actions: AccountActions) {
    LabelRow(form.nameLabel, p, form.nameCount)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
        val shape = RoundedCornerShape(11.25.dp)
        Box(Modifier.size(37.5.dp).background(p.PictureBg, shape).border(1.dp, p.PictureBorder, shape), contentAlignment = Alignment.Center) {
            EmojiText(form.picture, 22.5f, p.InputText)
        }
        InputBox(
            form.name, actions.onName, form.namePlaceholder, p, height = 39.4.dp, size = 14f, lineHeight = 18.67f, weight = FontWeight.Medium,
            invalid = form.nameInvalid, modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(13.125.dp))
    LabelRow("توضیحات یا یادداشت (اختیاری)", p)
    TextArea(form.description, actions.onDescription, "توضیحات کاربردی در مورد این حساب...", p)
    Spacer(Modifier.height(13.125.dp))
    IconPicker(form, p, actions)
}

@Composable
private fun IconPicker(form: AccountFormUiState, p: AccountFormPalette, actions: AccountActions) {
    Row(Modifier.fillMaxWidth().height(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
            LucideIcon(Lucide.Sparkles, 13.dp, p.Sparkles)
            WebText("انتخاب آیکون و نماد", 11.25f, p.IconLabel, p.IconLabelWeight, lineHeight = 15f)
        }
        WebText("تنوع کامل نمادها", 10f, p.Count, lineHeight = 13.33f)
    }
    Spacer(Modifier.height(5.625.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 5.625.dp),
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        AccountIcons.CATEGORIES.forEach { c ->
            val active = c.id == form.iconCategory
            val shape = RoundedCornerShape(7.5.dp)
            Box(
                Modifier
                    .height(24.2.dp)
                    .clip(shape)
                    .background(if (active) p.CategoryActiveBg else p.CategoryBg)
                    .border(1.dp, if (active) p.CategoryActiveBorder else p.CategoryBorder, shape)
                    .clickable { actions.onIconCategory(c.id) }
                    .padding(horizontal = 10.375.dp),
                contentAlignment = Alignment.Center,
            ) { WebText(c.label, 11f, if (active) p.CategoryActiveText else p.CategoryText, if (active) FontWeight.Bold else FontWeight.Medium, lineHeight = 14.67f) }
        }
    }
    Spacer(Modifier.height(3.75.dp))
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .height(135.dp)
            .clip(shape)
            .background(p.GridBg)
            .border(1.dp, p.GridBorder, shape)
            .verticalScroll(rememberScrollState())
            .padding(8.5.dp),
        verticalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        AccountIcons.emojis(form.iconCategory).chunked(8).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                row.forEach { emoji -> EmojiCell(emoji, emoji == form.picture, p, Modifier.weight(1f)) { actions.onPicture(emoji) } }
                repeat(8 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun EmojiCell(emoji: String, selected: Boolean, p: AccountFormPalette, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Box(modifier.height(37.4.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .scale(if (selected) 1.05f else 1f)
                .clip(shape)
                .background(if (selected) p.CellSelectedBg else p.Cell)
                .then(if (selected) Modifier.border(2.dp, p.CellSelectedBorder, shape) else Modifier)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { EmojiText(emoji, 16.875f, p.InputText) }
        if (selected) {
            Box(
                Modifier.align(Alignment.TopEnd).offset(x = 3.75.dp, y = (-3.75).dp).size(13.8.dp).clip(CircleShape).background(p.CheckBg),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.Check, 9.4.dp, p.CheckIcon, strokeWidth = 3f) }
        }
    }
}

@Composable
private fun BankFields(form: AccountFormUiState, p: AccountFormPalette, actions: AccountActions) {
    form.error?.let { message ->
        val shape = RoundedCornerShape(15.dp)
        Row(
            Modifier.fillMaxWidth().background(p.ErrorBg, shape).border(1.dp, p.ErrorBorder, shape).padding(12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.375.dp),
        ) {
            LucideIcon(Lucide.CircleAlert, 16.dp, p.ErrorIcon)
            // C-3 مقایسه: جعبهٔ سطر CSS (۱۵)؛ بی آن پیام ۱۷٫۶۷ بلند بود و بقیهٔ فرم ~۱٫۹dp پایین می‌رفت (مرجع account-bank-invalid).
            Text(message, Modifier.weight(1f).webLineBox(11.25f, 15f), style = fieldStyle(11.25f, 15f, p.ErrorText, FontWeight.Medium, ltr = false, mono = false))
        }
        Spacer(Modifier.height(13.125.dp))
    }
    LabelRow("۱. انتخاب بانک *", p, "از بین ۴۲ بانک و مؤسسه کشور", trailingMono = false)
    BankButton(form, p, actions.onOpenBankPicker)
    Spacer(Modifier.height(13.125.dp))
    LabelRow("۲. شماره حساب *", p, form.accountDigits)
    InputBox(
        form.accountNumber, actions.onAccountNumber, "0123456789", p, height = 40.8.dp, size = 14f, lineHeight = 20f, ltr = true, mono = true,
        start = 37.5.dp, end = 13.125.dp, invalid = form.accountInvalid, keyboard = KeyboardType.Number,
        icon = { PathIcon(HASH, 15.dp, p.FieldIcon) },
    )
    Spacer(Modifier.height(13.125.dp))
    LabelRow("۳. عنوان حساب (اختیاری)", p, form.titleCount)
    InputBox(form.customTitle, actions.onTitle, "مثلاً جاری، پس‌انداز، حقوق، شخصی...", p, height = 39.4.dp, size = 14f, lineHeight = 18.67f, weight = FontWeight.Medium, start = 13.125.dp, end = 13.125.dp)
    Spacer(Modifier.height(13.125.dp + 3.75.dp))
    LabelRow("نام یا کد شعبه (اختیاری)", p)
    InputBox(
        form.branch, actions.onBranch, "مثلاً شعبه مرکزی، کد ۱۲۳", p, height = 35.7.dp, size = 14f, lineHeight = 18.67f, start = 33.75.dp,
        icon = { PathIcon(BUILDING, 14.dp, p.FieldIcon) }, iconStart = 11.25.dp,
    )
    Spacer(Modifier.height(11.25.dp))
    LabelRow("شماره کارت ۱۶ رقمی (اختیاری)", p, form.cardCount)
    InputBox(
        form.cardNumber, actions.onCardNumber, "6037-9971-XXXX-XXXX", p, height = 33.dp, size = 12f, lineHeight = 16f, ltr = true, mono = true,
        start = 37.5.dp, keyboard = KeyboardType.Number, icon = { LucideIcon(Lucide.CreditCard, 15.dp, p.FieldIcon) },
    )
    Spacer(Modifier.height(13.125.dp))
    LabelRow("شماره شبا (IBAN)", p)
    InputBox(
        form.sheba, actions.onSheba, "IR000000000000000000000000", p, height = 33.dp, size = 12f, lineHeight = 16f, ltr = true, mono = true,
        start = 37.5.dp, icon = { WebText("IR", 10f, p.Iban, FontWeight.Bold, lineHeight = 13.33f, mono = true) },
    )
    Spacer(Modifier.height(13.125.dp))
    LabelRow("مانده اولیه (موجودی اولیه به ریال)", p)
    InputBox(
        form.balanceText, {}, "0", p, height = 40.8.dp, size = 14f, lineHeight = 20f, weight = FontWeight.Bold, ltr = true, mono = true,
        start = 33.75.dp, end = 52.5.dp, icon = { LucideIcon(Lucide.Coins, 14.dp, p.FieldIcon) }, iconStart = 11.25.dp, suffix = "ریال",
        onTap = actions.onOpenKeypad,
    )
    Spacer(Modifier.height(13.125.dp))
    LabelRow("توضیحات تکمیلی (اختیاری)", p)
    TextArea(form.description, actions.onDescription, "مثلاً کارت مربوط به تنخواه دفتر، نام صاحب حساب و...", p)
}

@Composable
private fun BankButton(form: AccountFormUiState, p: AccountFormPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (form.bankInvalid) Modifier.border(1.dp, p.Invalid, RoundedCornerShape(16.dp)) else Modifier)
            // C-3 مقایسه: با بانک انتخاب‌شده لوگوی ۳۶ + `p-3` ⇒ ۶۰٫۵ (مرجع account-bank-filled)؛ بی بانک جعبهٔ ۳۳٫۷۵ ⇒ ۵۸٫۳.
            .height(if (form.bankName != null) 60.5.dp else 58.3.dp)
            .clip(shape)
            .background(p.BankButtonBg)
            .border(1.dp, if (form.bankInvalid) p.BankButtonInvalidBorder else p.BankButtonBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
            if (form.bankName != null) {
                LogoBox(form.bankBackground ?: 0xFFF1F5F9, form.bankLogo, 36.dp, p)
            } else {
                val box = RoundedCornerShape(11.25.dp)
                Box(Modifier.size(33.75.dp).background(p.BankBoxBg, box).border(1.dp, p.BankBoxBorder, box), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Landmark, 18.dp, p.BankIcon)
                }
            }
            Column(Modifier.weight(1f)) {
                WebText(form.bankName ?: "برای انتخاب بانک اینجا کلیک کنید...", 11.25f, p.BankTitle, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                WebText(
                    if (form.bankName != null) "بانک انتخاب شد (جهت تغییر کلیک کنید)" else "فهرست رسمی تمام بانک‌ها و مؤسسات اعتباری",
                    10f, p.Muted, lineHeight = 13.33f, modifier = Modifier.padding(top = 1.875.dp),
                )
            }
        }
        LucideIcon(Lucide.ChevronDown, 16.dp, p.Muted)
    }
}

/** لوگوی `Pa`: تصویر رسمی روی رنگ بانک یا آیکون پیش‌فرض بانک. */
@Composable
private fun LogoBox(background: Long, logo: ByteArray?, size: Dp, p: AccountFormPalette) {
    val shape = RoundedCornerShape(15.dp)
    val bitmap = remember(logo) { logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    Box(Modifier.size(size).clip(shape).background(Color(background)).border(1.dp, p.LogoBorder, shape), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(2.875.dp))
        } else {
            LucideIcon(Lucide.Landmark, size * 0.5f, Color(0xFF0288D1))
        }
    }
}

/** «انتخاب بانک» (`b` در `wk`): سربرگ، جست‌وجو و فهرست بانک‌ها با ✓ روی بانک انتخاب‌شده. */
@Composable
fun AccountBankPickerLayer(picker: AccountBankPickerUiState, p: AccountFormPalette, actions: AccountActions) {
    Column(Modifier.fillMaxSize().background(p.Page).tapOnly {}) {
        Row(
            Modifier.fillMaxWidth().height(69.dp).background(p.PickerHeader).padding(horizontal = 18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                Box(Modifier.size(33.75.dp).clip(RoundedCornerShape(11.25.dp)).background(p.BankIconBg), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Landmark, 18.dp, p.BankIcon)
                }
                Column {
                    WebText("انتخاب بانک", 15f, p.Title, FontWeight.Bold, lineHeight = 22.5f)
                    WebText(picker.countText, 11f, p.Muted, FontWeight.Medium, lineHeight = 16.5f)
                }
            }
            Box(
                Modifier.size(29.25.dp).clip(CircleShape).background(p.CloseBg).clickable(onClick = actions.onBankPickerClose).semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, p.CloseIcon) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
        Box(Modifier.fillMaxWidth().padding(11.25.dp)) {
            InputBox(
                picker.query, actions.onBankSearch, "جستجو", p, height = 36.8.dp, size = 12f, lineHeight = 16f, start = 37.5.dp, end = 33.75.dp,
                icon = { LucideIcon(Lucide.Search, 16.dp, p.Muted) },
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(11.25.dp),
            verticalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
            picker.banks.forEach { bank -> BankRow(bank, p) { actions.onBankSelect(bank.name) } }
            if (picker.banks.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                    WebText("بانکی با این نام پیدا نشد.", 11.25f, p.Muted, lineHeight = 15f)
                }
            }
        }
    }
}

@Composable
private fun BankRow(bank: AccountBankOptionUi, p: AccountFormPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(shape)
            .background(if (bank.selected) p.PickerSelectedRow else p.PickerRow)
            .border(1.dp, if (bank.selected) p.PickerSelectedBorder else p.PickerRowBorder, shape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "انتخاب ${bank.shortName}" }
            .padding(horizontal = 14.125.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            LogoBox(bank.background, bank.logo, 42.dp, p)
            Column {
                WebText(bank.shortName, 13.125f, p.Title, FontWeight.Bold, lineHeight = 18.75f)
                WebText(bank.name, 11f, p.Muted, lineHeight = 16.5f, modifier = Modifier.padding(top = 1.875.dp), overflow = TextOverflow.Ellipsis)
            }
        }
        val check = Modifier.size(22.5.dp).clip(CircleShape)
        if (bank.selected) {
            Box(check.background(p.CodeBg).border(1.dp, p.CodeBorder, CircleShape), contentAlignment = Alignment.Center) {
                WebText("✓", 11.25f, p.CodeText, FontWeight.Bold, lineHeight = 15f)
            }
        } else {
            Box(check.border(1.dp, p.PickerRowBorder, CircleShape))
        }
    }
}

/** پنجرهٔ وسط «حذف «X»؟» (`k` در `I9`). */
@Composable
fun AccountDeleteDialog(name: String, p: AccountFormPalette, actions: AccountActions) {
    Box(Modifier.fillMaxSize().background(p.DialogScrim).tapOnly(actions.onDialogDismiss).padding(15.dp), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(22.5.dp)
        Column(
            Modifier.width(360.dp).clip(shape).background(p.DialogBg).border(1.dp, p.DialogBorder, shape).tapOnly {}.padding(19.75.dp),
        ) {
            WebText("حذف «$name»؟", 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
            Spacer(Modifier.height(11.25.dp))
            Text(
                "در صورتی که این سرفصل در تراکنش‌های قبلی ثبت شده باشد، جهت حفظ اسناد و گزارش‌ها به صورت خودکار به وضعیت «غیرفعال» منتقل می‌گردد.",
                style = fieldStyle(11.25f, 18.28f, p.DialogText, FontWeight.Normal, ltr = false, mono = false),
            )
            Spacer(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.DialogDivider))
            Spacer(Modifier.height(11.25.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.height(30.dp).clip(RoundedCornerShape(11.25.dp)).clickable(onClick = actions.onDialogDismiss).padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                    WebText("انصراف", 11.25f, p.DialogText, FontWeight.Bold, lineHeight = 15f)
                }
                Box(
                    Modifier.height(30.dp).clip(RoundedCornerShape(11.25.dp)).background(p.DeleteBg).clickable(onClick = actions.onDialogConfirm).padding(horizontal = 15.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText("تأیید و حذف", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f) }
            }
        }
    }
}

/** پنجرهٔ `alert`/`confirm` اسکریپت 004 (`data-hn-dialog`): متن ۱۵px، «بله»/«انصراف» یا «باشه». */
@Composable
fun AccountHnDialog(message: String, confirm: Boolean, p: AccountFormPalette, actions: AccountActions) {
    Box(Modifier.fillMaxSize().background(p.HnScrim).tapOnly {}.padding(20.dp), contentAlignment = Alignment.Center) {
        val shape = RoundedCornerShape(16.dp)
        Column(Modifier.fillMaxWidth().clip(shape).background(p.HnCard).padding(20.dp)) {
            Text(message, style = fieldStyle(15f, 28.5f, p.HnText, FontWeight.Normal, ltr = false, mono = false))
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HnButton(if (confirm) "بله" else "باشه", true, Modifier.weight(1f), actions.onDialogConfirm)
                if (confirm) HnButton("انصراف", false, Modifier.weight(1f), actions.onDialogDismiss)
            }
        }
    }
}

@Composable
private fun HnButton(label: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(if (primary) Color(0xFF2563EB) else Color.White)
            .then(if (primary) Modifier else Modifier.border(1.dp, Color(0xFFD1D5DB), shape))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { WebText(label, 16f, if (primary) Color.White else Color(0xFF374151), lineHeight = 30.4f) }
}
