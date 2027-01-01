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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.maymoney.app.ui.components.appButtonSurface
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.heightIn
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
        // N31: «افزودن شماره» (فیلد LTR درون‌خطی + «افزودن»)، «آخرین پیامک پیدا‌شده» و «ساخت الگو از این نمونه».
        var adding by remember(b.bankKey) { mutableStateOf(false) }
        var expanded by remember(b.bankKey) { mutableStateOf(false) }
        if (adding) AddSenderRow(w, onCancel = { adding = false }) { number -> actions.onAddSender(b.bankKey, number); adding = false }
        Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(w.CardBorder))
        LatestSms(b, expanded, w) { expanded = !expanded }
        // N31 (اصلاح تأییدشدهٔ مالک ۲۰۲۷-۰۱-۰۱): «ساخت الگو از این نمونه» فقط وقتی الگوهای کنونی آخرین نمونه را نمی‌خوانند.
        val sample = b.latestBody != null && !b.latestRecognized
        val showAdd = !adding && b.canAddSender
        if (showAdd || sample) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                if (showAdd) {
                    TonalAction(Lucide.Plus, "افزودن شماره", w.NeutralButtonBg, w.NeutralButtonText, Modifier.weight(1f)) { adding = true }
                }
                if (sample) {
                    TonalAction(Lucide.Sparkles, "ساخت الگو از این نمونه", w.PurpleIcon.copy(alpha = 0.14f), w.PurpleIcon, Modifier.weight(1.35f)) {
                        actions.onPatternFromLatest(b.bankKey)
                    }
                } else if (showAdd) {
                    Spacer(Modifier.weight(1.35f))
                }
            }
        }
        IgnoreSwitchRow(b, w) { actions.onBankIgnored(b.bankKey, !b.ignored) }
    }
}

/** N31: دکمهٔ تُنال کارت بانک (۳۲dp، گوشهٔ ۱۱٫۲۵). */
@Composable
private fun TonalAction(icon: Lucide, label: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(32.dp).clip(RoundedCornerShape(11.25.dp)).background(bg).semantics { role = Role.Button }.clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon, 14.dp, fg)
        Spacer(Modifier.width(5.6.dp))
        Text(label, style = style(11.25f, fg, FontWeight.Medium), maxLines = 1)
    }
}

/** N31: فیلد شمارهٔ فرستندهٔ تازه (LTR) با «افزودن» و بستن؛ زیرش توضیح کوتاه. */
@Composable
private fun AddSenderRow(w: PayambankWritePalette, onCancel: () -> Unit, onAdd: (String) -> Unit) {
    var value by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val fieldStyle = style(14f, w.FieldText, FontWeight.Normal, 18f).copy(textDirection = TextDirection.Ltr)
            Box(
                Modifier.weight(1f).height(35.7.dp).clip(RoundedCornerShape(11.25.dp)).background(w.Field)
                    .border(1.dp, w.Primary, RoundedCornerShape(11.25.dp)).padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        singleLine = true,
                        textStyle = fieldStyle,
                        cursorBrush = SolidColor(w.FieldText),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (value.isEmpty()) Text("+98…", style = fieldStyle.copy(color = w.Placeholder))
                                inner()
                            }
                        },
                    )
                }
            }
            Row(
                Modifier.height(35.7.dp).appButtonSurface(w.Primary, RoundedCornerShape(11.25.dp)).semantics { role = Role.Button }
                    .clickable { if (value.isNotBlank()) onAdd(value) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(Lucide.Check, 14.dp, Color.White)
                Spacer(Modifier.width(5.dp))
                Text("افزودن", style = style(11.25f, Color.White, if (w.light) FontWeight.Medium else FontWeight.Bold), maxLines = 1)
            }
            Box(
                Modifier.size(width = 32.dp, height = 35.7.dp).semantics { contentDescription = "بستن"; role = Role.Button }.clickable(onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 16.dp, w.Muted) }
        }
        Text("پیامک‌های این شماره هم به همین بانک نسبت داده می‌شود.", style = style(10.5f, w.Muted, FontWeight.Medium, 16f))
    }
}

/**
 * N31 «آخرین پیامک پیدا‌شده» — B226 (تست گوشی مالک ۲۰۲۷-۰۱-۰۱): متن به‌طور پیش‌فرض بسته است تا کارت‌ها کوتاه شوند؛ لمس سربرگ بخش
 * (با تاریخ · ساعت در کنار و فلش) جعبهٔ فرستنده، تاریخ و متن کامل را باز/بسته می‌کند. نبود پیامک ⇒ پس از باز کردن همان متن کم‌رنگ.
 */
@Composable
private fun LatestSms(b: SmsBankSettingsUi, expanded: Boolean, w: PayambankWritePalette, onToggle: () -> Unit) {
    val body = b.latestBody
    val normal = if (w.light) FontWeight.Medium else FontWeight.Normal
    Row(
        Modifier.fillMaxWidth().heightIn(min = 30.dp).clip(RoundedCornerShape(8.dp))
            .semantics { role = Role.Button; stateDescription = if (expanded) "باز" else "بسته" }
            .clickable(onClick = onToggle).testTag("sms-bank-latest-${b.bankKey}").padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("آخرین پیامک پیدا‌شده", style = style(11.25f, w.Label, FontWeight.Bold, 15f), modifier = Modifier.weight(1f), maxLines = 1)
        if (!expanded && body != null && b.latestLabel.isNotEmpty()) {
            Text(b.latestLabel, style = style(10f, w.Muted, normal), maxLines = 1)
            Spacer(Modifier.width(6.dp))
        }
        LucideIcon(if (expanded) Lucide.ChevronUp else Lucide.ChevronDown, 15.dp, w.Primary)
    }
    if (!expanded) return
    if (body == null) {
        Box(Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(11.25.dp), w.SampleBg).padding(10.dp), contentAlignment = Alignment.Center) {
            Text("هنوز پیامکی از این بانک پیدا نشده", style = style(11f, w.Muted, normal, 16.5f))
        }
        return
    }
    Column(
        Modifier.fillMaxWidth().softCard(w.isLight, RoundedCornerShape(11.25.dp), w.SampleBg).padding(horizontal = 10.dp, vertical = 8.5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LucideIcon(Lucide.MessageSquareText, 12.dp, w.Muted)
            Spacer(Modifier.width(5.dp))
            Text(b.latestSender.orEmpty().ifEmpty { "—" }, style = style(10.5f, w.Value, FontWeight.Bold).copy(textDirection = TextDirection.Ltr), maxLines = 1)
            Spacer(Modifier.weight(1f))
            Text(b.latestLabel, style = style(10f, w.Muted, normal), maxLines = 1)
        }
        Text(body.trim(), style = style(10f, w.SampleText, normal, 15f).copy(textDirection = TextDirection.ContentOrRtl))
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
