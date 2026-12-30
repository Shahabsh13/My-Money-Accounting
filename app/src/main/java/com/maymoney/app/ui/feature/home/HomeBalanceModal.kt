package com.maymoney.app.ui.feature.home

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * پنجرهٔ «موجودی نقد و بانک» (`T9` در 067، لایهٔ پنجرهٔ 210) تیره/روشن: سربرگ با «موجودی داشبورد»، کلید «محاسبه داشبورد»
 * («بانک + صندوق» / «فقط بانک‌ها»)، زبانه‌های «بانک‌ها»/«صندوق‌ها» با شمار، جمع زبانه و ردیف‌ها (لمس ⇒ صورتحساب تمام‌صفحه).
 * لمس بیرون کارت و Back می‌بندند. ابعاد از مرجع `docs/references/phaseC/home-balance-modal{,-cash,-banks-only}-*` (۳۶۳ × ۶۴۶).
 */
@Composable
internal fun HomeBalanceModal(
    ui: HomeBalanceModalUi,
    light: Boolean,
    onClose: () -> Unit,
    onTab: (String) -> Unit,
    onToggleIncludeCash: () -> Unit,
    onRow: (String) -> Unit,
) {
    val p = BalanceModalPalette(light)
    BackHandler(onBack = onClose)
    Box(
        Modifier.fillMaxSize().background(Color(0xBF000000)).clickable(remember { MutableInteractionSource() }, null, onClick = onClose),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = 15.dp).fillMaxWidth().height(646.dp).clip(RoundedCornerShape(22.5.dp)).background(p.card)
                .border(1.dp, p.cardBorder, RoundedCornerShape(22.5.dp)).padding(1.dp)
                .clickable(remember { MutableInteractionSource() }, null) {}.testTag("home-balance-modal"),
        ) {
            Header(ui, p, onClose)
            ToggleStrip(ui, p, onToggleIncludeCash)
            Tabs(ui, p, onTab)
            Column(
                Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(7.5.dp),
            ) {
                if (ui.rows.isEmpty()) Empty(ui.tab == "cash", p)
                ui.rows.forEach { r -> LiquidityRow(r, p) { onRow(r.accountId) } }
            }
        }
    }
}

@Composable
private fun Header(ui: HomeBalanceModalUi, p: BalanceModalPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth().height(68.5.dp).background(p.header)) {
        Row(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                Box(Modifier.size(37.5.dp).clip(RoundedCornerShape(15.dp)).background(p.skyBg).border(1.dp, p.skyBorder, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                    LucideIcon(Lucide.Wallet, 20.dp, p.sky)
                }
                Column(Modifier.height(41.3.dp)) {
                    WebText("موجودی نقد و بانک", 13.125f, p.title, FontWeight.Bold, lineHeight = 18.75f)
                    Spacer(Modifier.height(4.05.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WebText("موجودی داشبورد:", 11f, p.muted, lineHeight = 16.5f)
                        Spacer(Modifier.width(3.dp))
                        // مرجع: مبلغ ۱٫۱ و «(…)» ۱٫۴ بالاتر از وسط خط ۱۶٫۵ (هم‌خط‌پایه در `p`؛ Row وسط‌چین است).
                        WebText(ui.dashboardText, 11f, if (ui.dashboardNegative) p.rose else p.emerald, FontWeight.Black, lineHeight = 16.5f, mono = true, modifier = Modifier.offset(y = (-1.1).dp))
                        Spacer(Modifier.width(3.75.dp))
                        WebText("(" + (if (ui.includeCash) "بانک + صندوق" else "فقط بانک‌ها") + ")", 9.5f, p.faint, lineHeight = 14.25f, modifier = Modifier.offset(y = (-1.4).dp))
                    }
                }
            }
            Box(
                Modifier.size(31.3.dp).clip(RoundedCornerShape(11.25.dp)).background(p.button).border(1.dp, p.line, RoundedCornerShape(11.25.dp))
                    .clickable(onClick = onClose).semantics { contentDescription = "بستن پنجره" },
                contentAlignment = Alignment.Center,
            ) { LucideIcon(Lucide.X, 18.dp, p.muted) }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    }
}

@Composable
private fun ToggleStrip(ui: HomeBalanceModalUi, p: BalanceModalPalette, onToggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().height(36.8.dp).background(p.strip)) {
        Row(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = 13.125.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
                WebText("محاسبه داشبورد:", 11.25f, p.label, FontWeight.Bold, lineHeight = 15f)
                val on = ui.includeCash
                Box(
                    Modifier.height(20.8.dp).clip(RoundedCornerShape(5.625.dp)).background(if (on) p.badgeOnBg else p.badgeOffBg)
                        .border(1.dp, if (on) p.badgeOnBorder else p.badgeOffBorder, RoundedCornerShape(5.625.dp)).padding(horizontal = 8.5.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText(if (on) "بانک + صندوق" else "فقط بانک‌ها", 10f, if (on) p.badgeOnText else p.badgeOffText, FontWeight.Bold, lineHeight = 15f) }
            }
            val on = ui.includeCash
            Box(
                Modifier.width(37.5.dp).height(20.6.dp).clip(CircleShape).background(if (on) p.switchOn else p.switchOff)
                    .border(1.dp, if (on) p.switchOnBorder else p.switchOffBorder, CircleShape)
                    .clickable(onClick = onToggle).semantics { contentDescription = "تغییر نحوه محاسبه موجودی در صفحه داشبورد" }
                    .testTag("home-include-cash-toggle"),
            ) {
                // `-translate-x-4.5` روشن (چپ) و `translate-x-0` خاموش (شروع RTL، راست).
                Box(
                    Modifier.align(Alignment.CenterStart).offset(x = if (on) 16.85.dp else 2.875.dp).size(15.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) LucideIcon(Lucide.Check, 10.dp, Color(0xFF007A55), strokeWidth = 3f)
                    else Box(Modifier.size(3.75.dp).clip(CircleShape).background(Color(0xFFA6A09B)))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.line))
    }
}

@Composable
private fun Tabs(ui: HomeBalanceModalUi, p: BalanceModalPalette, onTab: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().height(84.3.dp).background(p.card).padding(start = 15.dp, end = 15.dp, top = 11.3.dp)) {
        Row(
            Modifier.fillMaxWidth().height(43.3.dp).clip(RoundedCornerShape(15.dp)).background(p.tabsBg).border(1.dp, p.line, RoundedCornerShape(15.dp))
                .padding(4.75.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
        ) {
            TabButton("بانک‌ها", Lucide.Landmark, ui.bankCount, ui.tab == "bank", p.bankActive, p.bankPill, p, Modifier.weight(1f)) { onTab("bank") }
            TabButton("صندوق‌ها", Lucide.Banknote, ui.cashCount, ui.tab == "cash", p.cashActive, p.cashPill, p, Modifier.weight(1f)) { onTab("cash") }
        }
        // مرجع: جعبهٔ «مانده کل …» فقط به پهنای برچسب + مبلغ (۲۲۰٫۳ در ۳۳۱، `justify-between` بی فاصلهٔ اضافه) در سمت راست است،
        // نه تمام‌عرض؛ خط متن ۱۶٫۵ از ۲۴ − ۷٫۵ کمی بالاتر از وسط می‌نشیند (برچسب ۲۸۰٫۷ با جعبهٔ ۲۷۴٫۲).
        Row(
            Modifier.height(24.dp).padding(start = 7.5.dp, end = 7.5.dp, top = 6.5.dp),
            verticalAlignment = Alignment.Top,
        ) {
            WebText(if (ui.tab == "bank") "مانده کل حساب‌های بانکی:" else "مانده کل صندوق‌ها:", 11f, p.muted, lineHeight = 16.5f)
            WebText(ui.totalText, 11.25f, if (ui.totalNegative) p.rose else p.emerald, FontWeight.Black, lineHeight = 15f, mono = true)
        }
    }
}

@Composable
private fun TabButton(
    label: String, icon: Lucide, count: String, active: Boolean, activeBg: Color, activePill: Color, p: BalanceModalPalette, modifier: Modifier, onClick: () -> Unit,
) {
    val fg = if (active) Color.White else p.muted
    Row(
        modifier.height(33.8.dp).clip(RoundedCornerShape(11.25.dp)).background(if (active) activeBg else p.card).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp, Alignment.CenterHorizontally),
    ) {
        LucideIcon(icon, 15.dp, fg)
        WebText(label, 11.25f, fg, if (p.light) FontWeight.Medium else FontWeight.Bold, lineHeight = 15f)
        Box(Modifier.height(13.3.dp).clip(CircleShape).background(if (active) activePill else p.pill).padding(horizontal = 5.625.dp), contentAlignment = Alignment.Center) {
            WebText(count, 10f, fg, FontWeight.Bold, lineHeight = 13.33f, mono = true)
        }
    }
}

@Composable
private fun Empty(cash: Boolean, p: BalanceModalPalette) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(p.row).border(1.dp, p.line, RoundedCornerShape(15.dp)).padding(30.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        LucideIcon(if (cash) Lucide.Banknote else Lucide.Landmark, 32.dp, p.faint)
        WebText(if (cash) "هیچ صندوق فعالی ثبت نشده است." else "هیچ حساب بانکی فعالی تعریف نشده است.", 11.25f, p.label, FontWeight.Bold, lineHeight = 15f)
        WebText(
            if (cash) "برای مدیریت پول نقد، از منوی حساب‌ها یک صندوق اضافه نمایید." else "از منوی حساب‌ها می‌توانید بانک‌های خود را تعریف کنید.",
            11f, p.faint, lineHeight = 16.5f, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LiquidityRow(r: HomeLiquidityRowUi, p: BalanceModalPalette, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(if (r.cash) 62.dp else 64.5.dp).clip(RoundedCornerShape(15.dp)).background(p.row)
            .border(1.dp, p.line, RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(horizontal = 12.25.dp)
            .semantics { contentDescription = if (r.cash) "مشاهده صورتحساب تمام‌صفحه این صندوق" else "مشاهده صورتحساب تمام‌صفحه این بانک" }
            .testTag("home-liquidity-row"),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
            if (r.cash) {
                Box(Modifier.size(37.5.dp).clip(RoundedCornerShape(15.dp)).background(p.amberBg).border(1.dp, p.amberBorder, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                    WebText(r.emoji, 18.75f, p.amber, lineHeight = 18.75f)
                }
            } else BankLogoBox(r, 40.dp, p)
            // ستون متن بانک ۳۷٫۵ بلند است و نام از بالای آن شروع می‌شود (مرجع: نام ۳۳۲٫۵، زیرنویس ۳۵۱٫۵ کنار لوگوی ۴۰).
            Column(if (r.cash) Modifier else Modifier.height(37.5.dp)) {
                WebText(r.name, 11.25f, p.title, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(if (r.cash) 1.9.dp else 4.dp))
                WebText(r.sub, 10f, if (r.subMuted) p.faint else p.sub, if (p.light) FontWeight.Medium else FontWeight.Normal, lineHeight = 15f, overflow = TextOverflow.Ellipsis, mono = !r.cash)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WebText(r.amountText, 11.25f, if (r.negative) p.rose else p.rowAmount, FontWeight.Black, lineHeight = 15f, mono = true)
            LucideIcon(Lucide.ChevronLeft, 16.dp, p.chevron)
        }
    }
}

@Composable
private fun BankLogoBox(r: HomeLiquidityRowUi, size: Dp, p: BalanceModalPalette) {
    val bitmap = remember(r.logo) { r.logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(15.dp)).background(Color(r.logoBackground)).border(1.dp, p.line, RoundedCornerShape(15.dp)).padding(1.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) Image(bitmap, r.name, Modifier.fillMaxSize().padding(1.875.dp), contentScale = ContentScale.Fit)
        else LucideIcon(Lucide.Landmark, size * 0.5f, Color(0xFF64748B))
    }
}

/** رنگ‌های پنجره از computed style مرجع‌های تیره/روشن (oklch/oklab به sRGB با `lib/colors.cjs`). */
private class BalanceModalPalette(val light: Boolean) {
    private fun c(dark: Long, light: Long) = Color(if (this.light) light else dark)
    val card = c(0xFF181B20, 0xFFEEF3F6)
    val cardBorder = c(0xFF364152, 0xFFC8D5DE)
    val header = c(0xFF101214, 0xFFF1F5F9)
    val line = c(0xFF39414D, 0xFFC8D5DE)
    val strip = c(0xFF20242B, 0xFFE6EDF1)
    val sky = c(0xFF00BCFF, 0xFF2E6786)
    val skyBg = c(0x2600A6F4, 0xFFE8F1F6)
    val skyBorder = c(0x4D00A6F4, 0xFFB6CCD9)
    val title = c(0xFFF8FAFC, 0xFF26343E)
    val muted = c(0xFF94A3B8, 0xFF475569)
    val faint = c(0xFF64748B, 0xFF455060)
    val label = c(0xFFCBD5E1, 0xFF475569)
    val emerald = c(0xFF00D492, 0xFF055D39)
    val rowAmount = c(0xFF00D492, 0xFF055838)
    val rose = c(0xFFFF637E, 0xFF9B1B33)
    val button = c(0xFF252A32, 0xFFE6EDF1)
    val badgeOnText = c(0xFF5EE9B5, 0xFF14574A)
    val badgeOnBg = c(0x3300BC7D, 0xFFE3F1EB)
    val badgeOnBorder = c(0x4D00BC7D, 0xFF9BCFBA)
    val badgeOffText = c(0xFF74D4FF, 0xFF14574A)
    val badgeOffBg = c(0x3300A6F4, 0xFFE8F1F6)
    val badgeOffBorder = c(0x4D00A6F4, 0xFFB6CCD9)
    val switchOn = c(0xFF009966, 0xFF277C68)
    val switchOnBorder = Color(0xFF00BC7D)
    val switchOff = c(0xFF44403B, 0xFFF8FAFC)
    val switchOffBorder = c(0xFF39414D, 0xFFC8D5DE)
    val tabsBg = c(0xFF101214, 0xFFD9E3E9)
    val bankActive = Color(0xFF0084D1)
    val bankPill = Color(0xCC0069A8)
    val cashActive = Color(0xFFE17100)
    val cashPill = Color(0xCCBB4D00)
    val pill = c(0xFF252A32, 0xFFF1F5F9)
    val row = c(0xFF252A32, 0xFFE6EDF1)
    val sub = c(0xFF94A3B8, 0xFF414F63)
    val chevron = c(0xFF64748B, 0xFF8796A3)
    val amber = c(0xFFFFB900, 0xFF986F14)
    val amberBg = c(0x26FE9A00, 0xFFF5EFE0)
    val amberBorder = c(0x40FE9A00, 0xFFD9C28C)
}
