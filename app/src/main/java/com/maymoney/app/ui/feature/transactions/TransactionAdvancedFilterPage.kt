package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.feature.home.WebText
import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * نمای کامل «فیلتر پیشرفته» (`F9` حالت `advanced`، `.hesabno-advanced-filter`، فاز C برش C-1c) با ابعاد computed مرجع موبایل
 * (`tx-filter-advanced`، `tx-filter-advanced-end`): سربرگ «بازگشت»/«ریست»، نوع و روش، بازهٔ زمانی، «دریافت از»/«پرداخت به»،
 * بازهٔ مبلغ (ریال، `Ot`)، توضیحات، پروژه، اعضا، پیوست و «اعمال فیلتر» ثابت پایین.
 *
 * B43 (اصلاح فقط Native): در WebView اسکریپت 087 این نما را به‌خاطر متن «انتخاب پروژه» برگهٔ انتخاب پروژه می‌پندارد و سبک آن
 * ناحیهٔ اسکرول را ۵۱۰px می‌کند؛ نواری ~۲۱۵px خالی بالای «اعمال فیلتر» می‌ماند و بقیهٔ فیلترها فقط در همان ۵۱۰px دیده می‌شوند.
 * Native ناحیهٔ اسکرول را تا بالای پایین‌صفحه پر می‌کند.
 */
@Composable
internal fun TransactionAdvancedFilterPage(panel: TransactionFilterPanelUi, palette: TransactionFilterPalette, actions: TransactionFilterActions) {
    val draft = panel.draft
    Column(Modifier.fillMaxSize().background(palette.Page).blockTouches().windowInsetsPadding(WindowInsets.statusBars).padding(top = 7.5.dp)) {
        // `header px-4 py-2 border-b`؛ دکمه‌ها `min-height: 44px` (235).
        Row(
            Modifier.fillMaxWidth().height(59.dp).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            HeaderButton(Lucide.ChevronRight, 18f, "بازگشت", palette) { actions.onMode(false) }
            HeaderButton(Lucide.RotateCcw, 16f, "ریست", palette, actions.onReset)
        }
        FilterDivider(palette.Divider)
        // B43: ناحیهٔ اسکرول تا «اعمال فیلتر» (`px-4 py-5 space-y-6`).
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 15.dp, vertical = 18.75.dp)) {
            FilterSection("نوع تراکنش :", palette, 11.25f) { TypeToggles(draft, palette, actions) }
            Spacer(Modifier.height(22.5.dp))
            FilterSection("روش تراکنش :", palette, 11.25f) { MethodToggles(draft, palette, actions) }
            Spacer(Modifier.height(22.5.dp))
            FilterSection("بازه زمانی :", palette, 7.5f) { DateFields(draft, palette, actions, height = 41.2f, iconSize = 16f, lineHeight = 19.2f) }
            Spacer(Modifier.height(22.5.dp))
            FilterSection("دسته‌بندی :", palette, 9.375f) {
                CategoryField(Lucide.HandCoins, palette.ReceiveIcon, "دریافت از:", "انتخاب یا تایپ سرفصل دریافت...", draft.receivedFrom, palette) {
                    actions.onText(TransactionFilterActions.RECEIVED_FROM, it)
                }
                Spacer(Modifier.height(9.375.dp))
                CategoryField(Lucide.CreditCard, palette.PayIcon, "پرداخت به:", "انتخاب یا تایپ سرفصل پرداخت...", draft.paidTo, palette) {
                    actions.onText(TransactionFilterActions.PAID_TO, it)
                }
            }
            Spacer(Modifier.height(22.5.dp))
            FilterSection("انتخاب بازه مبلغ :", palette, 7.5f) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
                    AmountField("مبلغ از", draft.minAmount, palette, Modifier.weight(1f)) { actions.onText(TransactionFilterActions.MIN_AMOUNT, it) }
                    AmountField("مبلغ تا", draft.maxAmount, palette, Modifier.weight(1f)) { actions.onText(TransactionFilterActions.MAX_AMOUNT, it) }
                }
            }
            Spacer(Modifier.height(22.5.dp))
            // `div.space-y-1.5` ۹۲px است نه ۱۵ + ۵٫۶۲۵ + ۶۲٫۹: `textarea` درون‌خطی (inline-block) روی خط پایه می‌نشیند و نیم‌پایین خط
            // `15px/22.5px` (~۸٫۵px) زیر آن می‌ماند؛ بی آن ردیف‌های «انتخاب پروژه»/«انتخاب اعضا» ۶٫۵dp بالاتر از مرجع بودند.
            Box(Modifier.fillMaxWidth().heightIn(min = 92.dp)) {
                FilterSection("توضیحات :", palette, 5.625f) { DescriptionField(draft.description, palette) { actions.onText(TransactionFilterActions.DESCRIPTION, it) } }
            }
            Spacer(Modifier.height(22.5.dp))
            // `pt-2 border-t`، ردیف `py-2` با `select`.
            FilterDivider(palette.RowDivider)
            Spacer(Modifier.height(7.5.dp))
            SelectRow(Lucide.FolderKanban, palette.ProjectIcon, "انتخاب پروژه :", "همه پروژه‌ها", draft.project, panel.projects, palette, actions.onProject)
            Spacer(Modifier.height(22.5.dp))
            FilterDivider(palette.RowDivider)
            Spacer(Modifier.height(3.75.dp))
            SelectRow(Lucide.Users, palette.MemberIcon, "انتخاب اعضا :", "همه اعضا", draft.member, panel.members, palette, actions.onMember)
            Spacer(Modifier.height(22.5.dp))
            FilterDivider(palette.RowDivider)
            Spacer(Modifier.height(3.75.dp))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RowLabel(Lucide.Paperclip, palette.AttachIcon, "فیلتر پیوست :", palette)
                FilterToggle("فقط دارای پیوست", draft.hasAttachmentOnly, palette) { actions.onToggle(TransactionFilterActions.ATTACHMENT) }
            }
        }
        // `footer.hesabno-filter-submit-footer` (۸۰px) با دکمهٔ `hesabno-sticky-page-submit` (۱۶ از دو سو، ۲۶٫۸ از بالا).
        Column(Modifier.fillMaxWidth().height(80.dp).background(palette.PageFooter)) {
            FilterDivider(palette.PageFooterBorder)
            Box(
                Modifier.padding(start = 16.dp, end = 16.dp, top = 25.8.dp).fillMaxWidth().height(41.25.dp)
                    .appButtonSurface(palette.Apply, RoundedCornerShape(11.25.dp)).clickable(onClick = actions.onApply),
                contentAlignment = Alignment.Center,
            ) { WebText("اعمال فیلتر", 13.125f, palette.ApplyText, FontWeight.Bold, lineHeight = 18.75f) }
        }
    }
}

@Composable
private fun HeaderButton(icon: Lucide, iconSize: Float, label: String, palette: TransactionFilterPalette, onClick: () -> Unit) {
    Row(
        Modifier.height(44.dp).clickable(onClick = onClick).padding(horizontal = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.75.dp),
    ) {
        LucideIcon(icon, iconSize.dp, palette.HeaderText)
        WebText(label, 13.125f, palette.HeaderText, FontWeight.Bold, lineHeight = 18.75f)
    }
}

private fun inputStyle(color: Color, lineHeight: Float, mono: Boolean = false) = TextStyle(
    fontFamily = Vazirmatn,
    fontSize = 12.sp,
    lineHeight = lineHeight.sp,
    color = color,
    textDirection = TextDirection.Rtl,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebMetrics.Motion,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/** «دریافت از:»/«پرداخت به:» (`p-3 rounded-xl`): آیکون ۱۸، برچسب، کادر متن و ✕ پاک کردن وقتی مقدار دارد. */
@Composable
private fun CategoryField(icon: Lucide, iconColor: Color, label: String, placeholder: String, value: String, palette: TransactionFilterPalette, onValue: (String) -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        Modifier.fillMaxWidth().height(43.7.dp).clip(shape).background(palette.FieldBg).border(1.dp, palette.FieldBorder, shape).padding(horizontal = 12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            LucideIcon(icon, 18.dp, iconColor)
            WebText(label, 11.25f, palette.FieldLabel, lineHeight = 15f)
            val style = inputStyle(palette.InputText, 19.2f)
            BasicTextField(
                value = value,
                onValueChange = onValue,
                singleLine = true,
                textStyle = style,
                cursorBrush = SolidColor(palette.InputText),
                modifier = Modifier.weight(1f).height(19.2.dp).semantics { contentDescription = placeholder },
                decorationBox = { inner ->
                    Box(Modifier.fillMaxSize().background(palette.InputBg).padding(start = 3.75.dp), contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) Text(placeholder, Modifier.webLineBox(12f, 19.2f), style = style.copy(color = palette.Placeholder), maxLines = 1)
                        inner()
                    }
                },
            )
        }
        if (value.isNotEmpty()) {
            Box(Modifier.padding(start = 3.75.dp).clickable { onValue("") }) { LucideIcon(Lucide.X, 14.dp, palette.FieldLabel) }
        }
    }
}

/** «مبلغ از»/«مبلغ تا» (`font-mono`، `Ot`) با «ریال» ۱۰px در چپ (`left-3`). */
@Composable
private fun AmountField(placeholder: String, value: String, palette: TransactionFilterPalette, modifier: Modifier, onValue: (String) -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    val style = inputStyle(palette.InputText, 19.2f, mono = true)
    BasicTextField(
        value = value,
        onValueChange = onValue,
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(palette.InputText),
        modifier = modifier.height(39.95.dp).semantics { contentDescription = placeholder },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxSize().clip(shape).background(palette.InputBg).border(1.dp, palette.InputBorder, shape).padding(horizontal = 12.25.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, Modifier.webLineBox(12f, 19.2f), style = style.copy(color = palette.Placeholder, fontFeatureSettings = null), maxLines = 1)
                    inner()
                }
                WebText("ریال", 10f, palette.FieldLabel, lineHeight = 15f)
            }
        },
    )
}

/** `textarea rows=2` (`p-3`، ۱۲px/۱۹٫۲). */
@Composable
private fun DescriptionField(value: String, palette: TransactionFilterPalette, onValue: (String) -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    val style = inputStyle(palette.TextAreaText, 19.2f)
    BasicTextField(
        value = value,
        onValueChange = onValue,
        textStyle = style,
        cursorBrush = SolidColor(palette.TextAreaText),
        modifier = Modifier.fillMaxWidth().heightIn(min = 62.9.dp).semantics { contentDescription = "توضیحات" },
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = 62.9.dp).clip(shape).background(palette.FieldBg).border(1.dp, palette.FieldBorder, shape).padding(12.25.dp),
            ) {
                if (value.isEmpty()) Text("جستجو", Modifier.webLineBox(12f, 19.2f), style = style.copy(color = palette.Placeholder), maxLines = 1)
                inner()
            }
        },
    )
}

@Composable
private fun RowLabel(icon: Lucide, iconColor: Color, label: String, palette: TransactionFilterPalette) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
        LucideIcon(icon, 14.dp, iconColor)
        WebText(label, 11.25f, palette.SectionTitle, FontWeight.Bold, lineHeight = 15f)
    }
}

/** ردیف «انتخاب پروژه»/«انتخاب اعضا» با `select` (۳۴px، `rounded-lg`)؛ فهرست گزینه‌ها با لمس باز می‌شود. */
@Composable
private fun SelectRow(
    icon: Lucide,
    iconColor: Color,
    label: String,
    allLabel: String,
    value: String,
    options: List<String>,
    palette: TransactionFilterPalette,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        RowLabel(icon, iconColor, label, palette)
        Box {
            val shape = RoundedCornerShape(10.dp)
            Row(
                Modifier.height(34.dp).clip(shape).background(palette.SelectBg).border(1.dp, palette.SelectBorder, shape)
                    .semantics { contentDescription = label }.clickable { open = true }.padding(start = 11.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WebText(value.ifEmpty { allLabel }, 12f, palette.SelectText, lineHeight = 18f)
                Spacer(Modifier.width(9.dp))
                LucideIcon(Lucide.ChevronDown, 13.dp, palette.SelectText, strokeWidth = 3f)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                (listOf("" to allLabel) + options.map { it to it }).forEach { (key, text) ->
                    DropdownMenuItem(
                        text = { Text(text, style = TextStyle(fontFamily = Vazirmatn, fontSize = 12.sp)) },
                        onClick = {
                            open = false
                            onSelect(key)
                        },
                    )
                }
            }
        }
    }
}
