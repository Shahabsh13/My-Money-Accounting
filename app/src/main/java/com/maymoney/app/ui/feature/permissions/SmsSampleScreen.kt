package com.maymoney.app.ui.feature.permissions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * صفحهٔ «آموزش پیامک بانک» (B179، ۲۰۲۶-۱۲-۳۰؛ صفحهٔ تازه بیرون از هم‌ارزی WebView، با رنگ‌های «مدیریت دسترسی‌ها»): سربرگ با برگشت؛
 * متن پیامک نامفهوم؛ «مبلغ کدام است؟» (عددهای متن)؛ «نوع تراکنش» (برداشت/واریز)؛ «بانک» (بانک‌های حساب‌دار کاربر)؛ «شمارهٔ فرستنده»؛
 * پیام خطا؛ «ذخیره» و (با نمونه) «کنار گذاشتن نمونه».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmsSampleScreen(
    state: SmsSampleUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAmount: (Int) -> Unit = {},
    onType: (String) -> Unit = {},
    onBank: (String) -> Unit = {},
    onSender: (String) -> Unit = {},
    onSave: () -> Unit = {},
    onDismissSample: () -> Unit = {},
) {
    val density = LocalDensity.current
    val p = PermissionsPalette.forTheme(state.themeRaw)
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        Column(modifier.fillMaxSize().background(p.Panel).padding(15.dp)) {
            Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(35.dp).background(p.BackBg, RoundedCornerShape(11.25.dp)).tap(onBack)
                        .semantics { contentDescription = SmsSampleTexts.BACK },
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.ArrowRight, 20.dp, p.BackIcon) }
                Spacer(Modifier.width(11.25.dp))
                Label(SmsSampleTexts.TITLE, 13.125f, p.Title, FontWeight.Bold)
            }
            Spacer(Modifier.height(7.5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
            Spacer(Modifier.height(11.25.dp))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                val body = state.body
                if (body != null) {
                    Section(SmsSampleTexts.SMS_TEXT, p)
                    Box(Modifier.fillMaxWidth().background(p.BoxBg, RoundedCornerShape(11.25.dp)).border(1.dp, p.BoxBorder, RoundedCornerShape(11.25.dp)).padding(10.dp)) {
                        Label(body, 11.25f, p.WhyText, FontWeight.Normal, single = false)
                    }
                    Spacer(Modifier.height(11.25.dp))
                    Section(SmsSampleTexts.AMOUNT, p)
                    if (state.choices.isEmpty()) {
                        Label(SmsSampleTexts.NO_NUMBERS, 10.5f, p.Subtitle, FontWeight.Normal, single = false)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                            state.choices.forEachIndexed { i, c -> Chip(c, state.selectedChoice == i, p) { onAmount(i) } }
                        }
                    }
                    Spacer(Modifier.height(11.25.dp))
                    Section(SmsSampleTexts.TYPE, p)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        Chip(SmsSampleTexts.EXPENSE, state.type == "expense", p) { onType("expense") }
                        Chip(SmsSampleTexts.INCOME, state.type == "income", p) { onType("income") }
                    }
                    Spacer(Modifier.height(11.25.dp))
                } else {
                    Label(SmsSampleTexts.SENDER_ONLY_HINT, 10.5f, p.Subtitle, FontWeight.Normal, single = false)
                    Spacer(Modifier.height(11.25.dp))
                }
                Section(SmsSampleTexts.BANK, p)
                if (state.banks.isEmpty()) {
                    Label(SmsSampleTexts.NO_BANKS, 10.5f, p.Subtitle, FontWeight.Normal, single = false)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.5.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                        state.banks.forEach { b -> Chip(b.name, state.selectedBank == b.key, p) { onBank(b.key) } }
                    }
                }
                Spacer(Modifier.height(11.25.dp))
                Section(SmsSampleTexts.SENDER, p)
                BasicTextField(
                    value = state.sender,
                    onValueChange = onSender,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    cursorBrush = SolidColor(PermissionsPalette.GrantIcon),
                    textStyle = style(12f, p.CardTitle, FontWeight.Medium).copy(textAlign = TextAlign.Start),
                    modifier = Modifier.fillMaxWidth().height(40.dp).background(p.BoxBg, RoundedCornerShape(11.25.dp))
                        .border(1.dp, p.BoxBorder, RoundedCornerShape(11.25.dp)).padding(horizontal = 11.25.dp, vertical = 10.dp)
                        .semantics { contentDescription = SmsSampleTexts.SENDER },
                )
                Spacer(Modifier.height(5.dp))
                Label(SmsSampleTexts.SENDER_HINT, 10f, p.Subtitle, FontWeight.Normal, single = false)
                state.message?.let {
                    Spacer(Modifier.height(11.25.dp))
                    Label(it, 11.25f, p.DeniedText, FontWeight.Medium, single = false)
                }
            }
            Spacer(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.Line))
            Spacer(Modifier.height(7.5.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (state.body != null) {
                    Row(
                        Modifier.height(32.dp).background(p.ResetBg, RoundedCornerShape(11.25.dp)).tap(onDismissSample).padding(horizontal = 11.25.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LucideIcon(Lucide.Trash2, 14.dp, p.ResetIcon)
                        Spacer(Modifier.width(3.75.dp))
                        Label(SmsSampleTexts.DISMISS, 11.25f, p.ResetText, p.ButtonWeight)
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.height(32.dp).background(PermissionsPalette.ConfirmBg, RoundedCornerShape(11.25.dp)).tap(onSave).padding(horizontal = 18.75.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(Lucide.CircleCheck, 15.dp, PermissionsPalette.ConfirmText)
                    Spacer(Modifier.width(5.625.dp))
                    Label(SmsSampleTexts.SAVE, 11.25f, PermissionsPalette.ConfirmText, p.ConfirmWeight)
                }
            }
        }
    }
}

@Composable
private fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

private fun style(size: Float, color: Color, weight: FontWeight) = TextStyle(
    fontFamily = Vazirmatn, fontSize = size.sp, lineHeight = (size * 1.6f).sp, fontWeight = weight, color = color,
)

@Composable
private fun Label(text: String, size: Float, color: Color, weight: FontWeight, single: Boolean = true) {
    Text(text = text, maxLines = if (single) 1 else Int.MAX_VALUE, softWrap = !single, style = style(size, color, weight))
}

@Composable
private fun Section(text: String, p: PermissionsPalette) {
    Label(text, 11.25f, p.CardTitle, FontWeight.Bold)
    Spacer(Modifier.height(5.625.dp))
}

@Composable
private fun Chip(text: String, selected: Boolean, p: PermissionsPalette, onClick: () -> Unit) {
    val bg = if (selected) PermissionsPalette.GrantBg else p.BoxBg
    val border = if (selected) PermissionsPalette.GrantIcon else p.BoxBorder
    Box(
        Modifier.height(32.dp).background(bg, RoundedCornerShape(11.25.dp)).border(1.dp, border, RoundedCornerShape(11.25.dp))
            .tap(onClick).padding(horizontal = 11.25.dp),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, 11.25f, if (selected) p.GrantText else p.CardTitle, if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}
