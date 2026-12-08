package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های فرم ثبت سند در تم تیره، از computed style فرم واقعی WebView (Chromium، ۳۹۳px، seed9، «پرداخت» خانه).
 * تم روشن این فرم هنوز بومی نشده است (محدودیت ثبت‌شده در ممیزی ۵د).
 */
object AddTransactionColors {
    val Main = Color(0xFF0B111A)
    val Header = Color(0xFF181B20)
    val HeaderBorder = Color(0xFF39414D)
    val Title = Color(0xFFF8FAFC)
    val Muted = Color(0xFF94A3B8)
    val Placeholder = Color(0xFF64748B)
    val Soft = Color(0xFFCBD5E1)
    val Label = Color(0xFFE5E7EB)
    val ButtonBg = Color(0xFF252A32)
    val Panel = Color(0xFF252A32)
    val PanelBorder = Color(0xFF46515F)
    val DateBg = Color(0xFF20242B)
    val DateBorder = Color(0xFF39414D)
    val InputBg = Color(0xFF181B20)
    val InputBorder = Color(0xFF39414D)
    val MethodBorder = Color(0xFF3F4A57)
    val MethodActive = Color(0xFF44403B)
    val Disabled = Color(0xFF57534D)
    val MoreBg = Color(0xFF2C323B)
    val ToggleOff = Color(0xFF374151)
    val ToggleOffBorder = Color(0xFF64748B)
    val ToggleOn = Color(0xFF00BC7D)
    val Knob = Color(0xFF0B111A)
    val Amber300 = Color(0xFFFFD230)
    val Amber400 = Color(0xFFFFB900)
    val Amber500 = Color(0xFFFE9A00)
    val Rose500 = Color(0xFFFF2056)
    val Rose400 = Color(0xFFFF637E)
    val Emerald500 = Color(0xFF00BC7D)
    val Emerald400 = Color(0xFF00D492)
    val Sky500 = Color(0xFF00A6F4)
    val Sky400 = Color(0xFF00BCFF)
    val ErrorBg = Color(0x26FF2056)
    val ErrorBorder = Color(0x4DFF2056)
    val ErrorText = Color(0xFFFFA1AD)

    /** رنگ پُر نوع سند (زبانهٔ فعال و دکمهٔ ثبت: `btnClass`). */
    fun solid(type: String): Color = when (type) {
        "income" -> Emerald500
        "transfer" -> Sky500
        else -> Rose500
    }

    /** رنگ متن نوع (`color`). */
    fun accent(type: String): Color = when (type) {
        "income" -> Emerald400
        "transfer" -> Sky400
        else -> Rose400
    }
}
