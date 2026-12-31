package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.ui.components.appButtonSurface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.feature.addtransaction.AddTransactionPalette
import com.maymoney.app.ui.feature.addtransaction.DocumentFormPalette
import com.maymoney.app.ui.feature.addtransaction.webStyle
import com.maymoney.app.ui.feature.home.WebText

private fun Modifier.box(bg: Color, border: Color, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return clip(shape).background(bg).border(1.dp, border, shape)
}

/**
 * پنجرهٔ «ویرایش مبلغ برگشت وجه» (`data-hesabno-payment-refund-dialog`، اسکریپت 132): `max-w-sm rounded-2xl p-4 space-y-4`، سربرگ با
 * ×، زبانه‌های «اصلاح سند» (غیرفعال برای رسید) / «برگشت وجه» (`bg-emerald-600`)، جعبهٔ حساب‌ها، ورودی مبلغ، خطا و دکمهٔ سبز.
 */
@Composable
fun RefundReceiptDialog(ui: RefundReceiptDialogUi, themeRaw: String?, onAmount: (String) -> Unit, onSave: () -> Unit, onDismiss: () -> Unit) {
    val c = AddTransactionPalette.forTheme(themeRaw)
    val p = DocumentFormPalette.forTheme(themeRaw)
    ActionOverlay(Color(0xCC000000), onDismiss) {
        Column(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().box(c.InputBg, c.InputBorder, 15.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp),
        ) {
            Column {
                Row(Modifier.fillMaxWidth().padding(bottom = 11.25.dp), verticalAlignment = Alignment.CenterVertically) {
                    WebText(ui.title, 13.125f, c.Title, FontWeight.Black, lineHeight = 18.75f, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.clip(RoundedCornerShape(7.5.dp)).clickable(onClick = onDismiss).semantics { contentDescription = "بستن" }
                            .padding(horizontal = 7.5.dp, vertical = 3.75.dp),
                    ) { WebText("×", 15f, c.Muted, lineHeight = 22.5f) }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.25.dp)).background(c.Main).padding(3.75.dp), horizontalArrangement = Arrangement.spacedBy(3.75.dp)) {
                Box(Modifier.weight(1f).height(31.dp).alpha(0.5f), contentAlignment = Alignment.Center) {
                    WebText("اصلاح سند", 11.25f, c.Muted, FontWeight.Bold, lineHeight = 15f)
                }
                Box(Modifier.weight(1f).height(31.dp).clip(RoundedCornerShape(7.5.dp)).background(p.EmeraldSolid), contentAlignment = Alignment.Center) {
                    WebText("برگشت وجه", 11.25f, Color.White, FontWeight.Bold, lineHeight = 15f)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
                WebText(ui.reference, 11f, c.Muted, lineHeight = 16.5f)
                Column(Modifier.fillMaxWidth().box(c.Main.copy(alpha = 0.6f), c.InputBorder, 11.25.dp).padding(12.25.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        WebText("از سرفصل درآمد", 11.25f, c.Muted, lineHeight = 15f, modifier = Modifier.weight(1f))
                        WebText("برگشت وجه", 11.25f, p.Emerald, FontWeight.Bold, lineHeight = 15f)
                    }
                    Row(Modifier.fillMaxWidth()) {
                        WebText("واریز به حساب پرداخت اصلی", 11.25f, c.Muted, lineHeight = 15f, modifier = Modifier.weight(1f))
                        WebText(ui.account, 11.25f, c.Title, FontWeight.Bold, lineHeight = 15f)
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(p.Divider))
                    Row(Modifier.fillMaxWidth()) {
                        WebText("ماندهٔ قابل برگشت", 11.25f, c.Muted, lineHeight = 15f, modifier = Modifier.weight(1f))
                        WebText(ui.remaining, 11.25f, c.Label, FontWeight.Bold, lineHeight = 15f)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    WebText("مبلغ برگشتی", 11.25f, c.Soft, FontWeight.Bold, lineHeight = 15f)
                    val style = webStyle(13.125f, c.Title, lineHeight = 18.75f).copy(textDirection = TextDirection.Ltr)
                    BasicTextField(
                        value = ui.amountText,
                        onValueChange = onAmount,
                        singleLine = true,
                        textStyle = style,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        cursorBrush = SolidColor(c.Title),
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "مبلغ برگشتی" },
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth().height(45.dp).box(c.Main, c.InputBorder, 11.25.dp).padding(horizontal = 12.25.dp), contentAlignment = Alignment.CenterEnd) {
                                if (ui.amountText.isEmpty()) WebText("فقط مبلغ را وارد کنید", 13.125f, c.Faint, lineHeight = 18.75f)
                                inner()
                            }
                        },
                    )
                }
                ui.error?.let { WebText(it, 11f, p.Rose, lineHeight = 16.5f) }
                Box(
                    Modifier.fillMaxWidth().height(39.dp).appButtonSurface(p.EmeraldSolid, RoundedCornerShape(11.25.dp)).clickable(onClick = onSave),
                    contentAlignment = Alignment.Center,
                ) { WebText("ثبت واریزی برگشت وجه", 11.25f, p.OnEmerald, FontWeight.Black, lineHeight = 15f) }
            }
        }
    }
}
