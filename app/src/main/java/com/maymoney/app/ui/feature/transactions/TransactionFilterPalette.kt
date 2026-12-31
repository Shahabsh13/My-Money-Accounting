package com.maymoney.app.ui.feature.transactions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های «فیلتر تراکنش» (فاز C، C-1c) در دو تم، از computed style مرجع موبایل WebView
 * (`tools/reference-capture/screens/transactions-filter.cjs`: `tx-filter-sheet*`، `tx-filter-advanced*`، `tx-filter-active`):
 * برگهٔ پایین `F9`، نمای کامل «فیلتر پیشرفته»، دکمهٔ فیلتر سرصفحه در حالت فعال و نوار بنفش `he > 0`.
 * B44: در تم روشن WebView کادر خاموش تیک تیره (`#1E293B`) دارد؛ Native تیک کادر خاموش را نمی‌کشد (کادر خاموش فقط [CheckOffBg] و [CheckOffBorder] است).
 */
class TransactionFilterPalette private constructor(val isLight: Boolean) {
    private fun pick(dark: Long, light: Long) = Color(if (isLight) light else dark)
    private fun weight(dark: FontWeight, light: FontWeight) = if (isLight) light else dark

    // برگهٔ پایین.
    // UI-M7 (نمونهٔ طراحی ۷): سبک برگهٔ تأییدشده — سطح روشن سفید (مثل انتخابگر تاریخ)، دستگیره و خطوط نرم ۹٪/۱۲٪.
    val Sheet = pick(0xFF181B20, 0xFFFFFFFF)
    val Handle = pick(0x33FFFFFF, 0x2E0F2A3A)
    val Divider = pick(0x17FFFFFF, 0x1F0F2A3A)
    val SheetTitle = pick(0xFFF8FAFC, 0xFF26343E)
    val CloseBg = pick(0xFF252A32, 0xFFF1F5F9)
    val CloseIcon = pick(0xFF94A3B8, 0xFF475569)
    val SectionTitle = pick(0xFFCBD5E1, 0xFF475569)
    val ToggleLabel = pick(0xFFE5E7EB, 0xFF475569)

    // کادر انتخاب `z`.
    val CheckOnBg = pick(0xFF00BC7D, 0xFF2B8A73)
    val CheckOnBorder = Color(0xFF00BC7D)
    val CheckOffBg = pick(0xFF252A32, 0xFFF3F6F9)
    val CheckOffBorder = pick(0x17FFFFFF, 0x1F0F2A3A)

    // کادرهای تاریخ و مبلغ (همان کادر جست‌وجو).
    val InputBg = pick(0xFF1E242D, 0xFFF3F6F9)
    val InputBorder = pick(0x17FFFFFF, 0x1F0F2A3A)
    val InputText = pick(0xFFF8FAFC, 0xFF17212B)
    val Placeholder = pick(0xFF64748B, 0xFF8796A3)
    val InputIcon = pick(0xFF94A3B8, 0xFF475569)

    // «فقط تراکنش‌های دارای پیوست» (کادر بومی `input[type=checkbox]` کرومیوم).
    val AttachBg = pick(0xFF1E242D, 0xFFF3F6F9)
    val AttachBorder = pick(0x17FFFFFF, 0x1F0F2A3A)
    val AttachIcon = pick(0xFF00D492, 0xFF007B40)
    val AttachText = pick(0xFFE5E7EB, 0xFF253441)
    // UI-M7: کادر «فقط دارای پیوست» همان کادر انتخاب برگه (پیش‌تر کادر آبی کرومیوم).
    val NativeCheckBg = CheckOffBg
    val NativeCheckBorder = CheckOffBorder
    val NativeCheckOn = CheckOnBg
    val NativeCheckMark = Color(0xFFFFFFFF)

    // پایین برگه.
    val Footer = pick(0xFF181B20, 0xFFFFFFFF)
    val AdvancedBg = pick(0xFF2C323B, 0xFFE1E8ED)
    val AdvancedBorder = pick(0x17FFFFFF, 0x1F0F2A3A)
    val AdvancedIcon = pick(0xFFC27AFF, 0xFF695085)
    val AdvancedText = pick(0xFFCBD5E1, 0xFF3F4C60)
    val Apply = Color(0xFF8200DB)
    val ApplyText = Color(0xFFFFFFFF)

    // نمای کامل «فیلتر پیشرفته».
    val Page = pick(0xFF121519, 0xFFFFFFFF)
    val HeaderText = pick(0xFFF8FAFC, 0xFF0F172A)
    val FieldBg = pick(0xFF1E242D, 0xFFF3F6F9)
    val FieldBorder = pick(0x17FFFFFF, 0x1F0F2A3A)
    val ReceiveIcon = pick(0xFF00D492, 0xFF007B40)
    val PayIcon = pick(0xFFFF637E, 0xFFC91C36)
    val FieldLabel = pick(0xFF94A3B8, 0xFF475569)
    val TextAreaText = pick(0xFFF8FAFC, 0xFF26343E)
    val RowDivider = pick(0x17FFFFFF, 0x1F0F2A3A)
    val ProjectIcon = pick(0xFFC27AFF, 0xFF695085)
    val MemberIcon = pick(0xFF00BCFF, 0xFF2E6786)
    val SelectBg = pick(0xFF1E242D, 0xFFF3F6F9)
    val SelectBorder = pick(0x17FFFFFF, 0x1F0F2A3A)
    val SelectText = pick(0xFFE5E7EB, 0xFF475569)
    val PageFooter = pick(0xFF121519, 0xFFFFFFFF)
    val PageFooterBorder = pick(0x17FFFFFF, 0x1F0F2A3A)

    // دکمهٔ فیلتر سرصفحه در حالت فعال (`he > 0`) و نوار بنفش.
    val ActiveButtonBg = pick(0x33FE9A00, 0xFFF5EFE0)
    val ActiveButtonBorder = pick(0x99FE9A00, 0xFFD9C28C)
    val ActiveButtonRing = Color(0x66FE9A00)
    val ActiveButtonIcon = pick(0xFFFFD230, 0xFF986F14)
    val BannerBg = Color(0x803C0366)
    val BannerBorder = Color(0x996E11B0)
    val BannerText = Color(0xFFE9D4FF)
    val BannerWeight = weight(FontWeight.Normal, FontWeight.Medium)
    val BannerIcon = pick(0xFFC27AFF, 0xFF695085)
    val ClearText = pick(0xFFDAB2FF, 0xFF695085)
    val ClearWeight = weight(FontWeight.Bold, FontWeight.Medium)

    companion object {
        val Dark = TransactionFilterPalette(isLight = false)
        val Light = TransactionFilterPalette(isLight = true)

        /** فقط "light" روشن است. */
        fun forTheme(themeRaw: String?): TransactionFilterPalette = if (themeRaw == "light") Light else Dark
    }
}
