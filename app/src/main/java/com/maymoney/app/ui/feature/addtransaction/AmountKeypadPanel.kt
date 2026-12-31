package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.feature.home.WebText

/**
 * صفحه‌کلید مبلغ بومی (پورت اسکریپت 214 با ظاهر 225/235): پرده‌ای که لمسش فقط صفحه‌کلید را می‌بندد، نمایشگر پیش‌نویس با
 * واحد پول و دکمهٔ ×، و شبکهٔ ۴ستونی ⌫ ۱ ۲ ۳ / C ۴ ۵ ۶ / ۰۰۰ ۷ ۸ ۹ / ۰۰ ۰ «تأیید» (چیدمان چپ‌به‌راست مثل WebView).
 * ابعاد از computed صفحه در ۳۹۳px. سایه‌ها و حالت فشرده (`hkap-pressed`) رسم نمی‌شوند.
 */
@Composable
fun AmountKeypadPanel(
    state: AmountKeypadUiState,
    palette: AmountKeypadPalette,
    onDigits: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onConfirm: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        // پرده: لمس بیرون صفحه‌کلید پیش‌نویس را دور می‌ریزد و لمس به فرم زیر نمی‌رسد (`cancelOutsideActivation`).
        Box(
            Modifier
                .fillMaxSize()
                .background(palette.scrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(palette.panel)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(palette.panelBorder))
            Column(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 10.dp, end = 10.dp, top = 6.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Display(state, palette)
                    Key(palette.closeBg, palette.closeBorder, 14.dp, Modifier.width(48.dp), onClose) {
                        WebText("×", 24f, palette.closeText, FontWeight.Medium, lineHeight = 24f)
                    }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    KeyRow {
                        Utility("⌫", 21f, palette.backspaceBg, palette.backspaceBorder, palette.backspaceText, onBackspace)
                        Digit("1", palette, onDigits); Digit("2", palette, onDigits); Digit("3", palette, onDigits)
                    }
                    KeyRow {
                        Utility("C", 21f, palette.clearBg, palette.clearBorder, palette.clearText, onClear)
                        Digit("4", palette, onDigits); Digit("5", palette, onDigits); Digit("6", palette, onDigits)
                    }
                    KeyRow {
                        Utility("۰۰۰", 19f, palette.zerosBg, palette.zerosBorder, palette.zerosText) { onDigits("000") }
                        Digit("7", palette, onDigits); Digit("8", palette, onDigits); Digit("9", palette, onDigits)
                    }
                    KeyRow {
                        Utility("۰۰", 19f, palette.zerosBg, palette.zerosBorder, palette.zerosText) { onDigits("00") }
                        Digit("0", palette, onDigits)
                        val shape = RoundedCornerShape(13.dp)
                        Box(
                            Modifier
                                .weight(2f)
                                .height(48.dp)
                                // UI-M5: هم‌سبک دکمهٔ ثبت UI-M1 — سایهٔ نرم هم‌رنگ و بی حاشیهٔ سنگین؛ اندازه همان.
                                .shadow(6.dp, shape, clip = false, ambientColor = palette.confirmTo.copy(alpha = 0.35f), spotColor = palette.confirmTo.copy(alpha = 0.35f))
                                .clip(shape)
                                .background(Brush.linearGradient(listOf(palette.confirmFrom, palette.confirmTo)))
                                .clickable(onClick = onConfirm),
                            contentAlignment = Alignment.Center,
                        ) { WebText("تأیید", 16f, Color.White, FontWeight.ExtraBold, lineHeight = 24f) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.Display(state: AmountKeypadUiState, palette: AmountKeypadPalette) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .weight(1f)
            .height(52.dp)
            .clip(shape)
            .background(palette.display)
            .border(1.dp, palette.displayBorder, shape)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // `input.hkap-value`: عرض ذاتی ۱۸۳px، چپ‌به‌راست و `text-align: right` (فیزیکی راست؛ در Row راست‌به‌چپ `CenterEnd` چپ بود)،
        // `font-mono` با `tabular-nums` و `letter-spacing: -0.5px`، با زمینهٔ خود input.
        Box(Modifier.width(183.dp).height(16.8.dp).background(palette.valueBg), contentAlignment = AbsoluteAlignment.CenterRight) {
            WebText(state.display, 14f, palette.value, FontWeight.ExtraBold, lineHeight = 16.8f, ltr = true, overflow = TextOverflow.Ellipsis, mono = true, letterSpacingPx = -0.5f)
        }
        // `.hkap-currency`: `padding-inline-start: 10px` و `border-inline-start` (خط ۱px سمت راست «ریال»، میان آن و مبلغ).
        Row(Modifier.height(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(1.dp).fillMaxHeight().background(palette.currencyDivider))
            WebText(state.currency, 12f, palette.currency, FontWeight.Bold, lineHeight = 18f, modifier = Modifier.padding(start = 10.dp))
        }
    }
}

@Composable
private fun KeyRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

@Composable
private fun RowScope.Digit(value: String, palette: AmountKeypadPalette, onDigits: (String) -> Unit) {
    Key(palette.digitBg, palette.digitBorder, 13.dp, Modifier.weight(1f), { onDigits(value) }) {
        WebText(AmountKeypadRules.display(value), 21f, palette.digitText, FontWeight.Bold, lineHeight = 31.5f)
    }
}

@Composable
private fun RowScope.Utility(label: String, size: Float, bg: Color, border: Color, text: Color, onClick: () -> Unit) {
    Key(bg, border, 13.dp, Modifier.weight(1f), onClick) {
        WebText(label, size, text, FontWeight.Bold, lineHeight = size * 1.5f)
    }
}

@Composable
private fun Key(bg: Color, border: Color, radius: Dp, modifier: Modifier, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(radius)
    Box(
        modifier.fillMaxSize().clip(shape).background(bg).border(1.dp, border, shape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}
