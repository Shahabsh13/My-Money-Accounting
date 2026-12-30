package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های پنجره‌های سربرگ خانه (تقویم 116 و «مرکز اعلان‌ها» `i9`) از computed style مرجع‌های
 * `docs/references/phaseC/home-{calendar,notifications}-{dark,light}` (`bg-stone-900`، `border-stone-750`، `bg-emerald-500/15` …
 * با بازنویسی‌های تم روشن CSS). پس‌زمینهٔ `bg-black/70` همان پردهٔ دیگر پنجره‌های Native است (محوشدگی کشیده نمی‌شود).
 */
class HomeDialogPalette(val light: Boolean) {
    private fun pick(dark: Long, light: Long) = Color(if (this.light) light else dark)

    val scrim = pick(0x73020817, 0x990F172A)
    val card = pick(0xFF181B20, 0xFFEEF3F6)
    val cardBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val title = pick(0xFFF8FAFC, 0xFF26343E)
    val iconBox = pick(0x2600BC7D, 0xFFE3F1EB)
    val icon = pick(0xFF00D492, 0xFF167257)
    // تقویم: جعبهٔ «روز هفته / ماه و سال / تاریخ میلادی».
    val infoBox = pick(0xFF20242B, 0xFFE6EDF1)
    val infoBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val infoLabel = pick(0xFF94A3B8, 0xFF414F63)
    val infoValue = pick(0xFFE5E7EB, 0xFF475569)
    val infoYear = pick(0xFFE5E7EB, 0xFF414F63)
    // دکمهٔ «×» تقویم (235؛ در هر دو تم یکسان).
    val closeCircleBg = Color(0x73FFFFFF)
    val closeCircleBorder = Color(0x40475569)
    val closeCircleText = Color(0xFF475569)
    // «مرکز اعلان‌ها».
    val subtitle = pick(0xFF94A3B8, 0xFF435060)
    val divider = pick(0xFF39414D, 0xFFC8D5DE)
    val closeBg = pick(0xFF252A32, 0xFFF1F5F9)
    val closeIcon = pick(0xFF94A3B8, 0xFF475569)
    val list = pick(0xFFCBD5E1, 0xFF4B5A68)
    val button = pick(0xFF009966, 0xFF277C68)
    val unreadBg = pick(0x1A00BC7D, 0xFFE3F1EB)
    val unreadBorder = pick(0xFF00BC7D, 0xFF9BCFBA)
    val unreadText = pick(0xFFCBD5E1, 0xFF14574A)
    val readBg = pick(0xFF20242B, 0xFFE6EDF1)
    val readBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val readText = pick(0xFFCBD5E1, 0xFF1E293B)
}
