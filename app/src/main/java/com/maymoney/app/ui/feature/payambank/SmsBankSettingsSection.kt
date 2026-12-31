package com.maymoney.app.ui.feature.payambank

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.theme.Vazirmatn

private fun style(size: Float, color: Color, weight: FontWeight, lineHeight: Float = size * 1.55f) = TextStyle(
    fontFamily = Vazirmatn, fontSize = size.sp, lineHeight = lineHeight.sp, color = color, fontWeight = weight,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
)

/**
 * N29: بخش «بانک‌های شناخته‌شده» درون زبانهٔ «الگوهای پیامک» (دستور مالک: بی صفحهٔ تازه). هر بانکی که کاربر حساب بانکی‌اش را دارد با
 * لوگو، شماره‌های فرستنده (مثل `B.QMEHRIRAN`)، پسوندهای آموخته‌شده و حسابشان (دکمهٔ حذف)، پسوندهای نادیده (برگرداندن) و کلید
 * «نادیده گرفتن همه پیامک‌های این بانک».
 */
@Composable
internal fun SmsBankSettingsSection(items: List<SmsBankSettingsUi>, w: PayambankWritePalette, actions: PayambankActions) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(11.25.dp)) {
        Text("بانک‌های شناخته‌شده و حساب‌های آموخته‌شده:", style = style(11.25f, w.Label, FontWeight.Bold), modifier = Modifier.padding(horizontal = 3.75.dp))
        items.forEach { b -> BankRow(b, w, actions) }
    }
}

@Composable
private fun BankRow(b: SmsBankSettingsUi, w: PayambankWritePalette, actions: PayambankActions) {
    Column(Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(15.dp), w.Card).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                val bitmap = remember(b.logo) { b.logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
                if (bitmap != null) Image(bitmap, null, Modifier.size(26.dp), contentScale = ContentScale.Fit) else LucideIcon(Lucide.Landmark, 16.dp, w.Muted)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(b.name, style = style(12.5f, w.Title, FontWeight.Black), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(b.accountsText, style = style(10.5f, w.Muted, FontWeight.Medium))
            }
        }
        if (b.senders.isNotEmpty()) {
            Text(
                "فرستنده: " + b.senders,
                style = style(10.5f, w.Muted, FontWeight.Medium).copy(textDirection = TextDirection.ContentOrRtl),
            )
        }
        b.learned.forEach { l ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(w.ChipBg).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(l.label, style = style(11.5f, w.Value, FontWeight.Bold))
                Spacer(Modifier.width(6.dp))
                LucideIcon(Lucide.ChevronLeft, 12.dp, w.Muted)
                Spacer(Modifier.width(6.dp))
                Text(l.accountName.orEmpty(), style = style(11.5f, w.Value, FontWeight.Medium), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(
                    Modifier.size(28.dp).clip(CircleShape).semantics { contentDescription = "حذف ${l.label}"; role = Role.Button }
                        .clickable { actions.onForgetLearned(b.bankKey, l.suffix) },
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(Lucide.Trash2, 14.dp, w.ExpenseText) }
            }
        }
        b.ignoredSuffixes.forEach { l ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(w.ChipBg).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                LucideIcon(Lucide.EyeOff, 13.dp, w.Muted)
                Spacer(Modifier.width(6.dp))
                Text("پیامک‌های ${l.label} نادیده", style = style(11.5f, w.Muted, FontWeight.Medium), modifier = Modifier.weight(1f))
                Text(
                    "برگرداندن", style = style(11f, w.Primary, FontWeight.Bold),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { actions.onUnignoreSuffix(b.bankKey, l.suffix) }.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        IgnoreSwitchRow(b, w) { actions.onBankIgnored(b.bankKey, !b.ignored) }
    }
}

@Composable
private fun IgnoreSwitchRow(b: SmsBankSettingsUi, w: PayambankWritePalette, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(10.dp))
            .semantics { role = Role.Switch; stateDescription = if (b.ignored) "روشن" else "خاموش" }
            .clickable(onClick = onToggle),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("نادیده گرفتن همه پیامک‌های این بانک", style = style(11.5f, w.Title, FontWeight.Medium), modifier = Modifier.weight(1f))
        val track = if (b.ignored) w.ExpenseText else w.Muted.copy(alpha = 0.35f)
        Box(Modifier.size(width = 38.dp, height = 22.dp).clip(CircleShape).background(track).padding(3.dp), contentAlignment = if (b.ignored) Alignment.CenterStart else Alignment.CenterEnd) {
            Box(Modifier.size(16.dp).clip(CircleShape).background(Color.White))
        }
    }
}
