package com.maymoney.app.ui.feature.transactions

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها (و چند وزن قلم) صفحهٔ «دفتر تراکنش‌ها و اسناد» در دو تم WebView، از computed style صفحهٔ واقعی در
 * Chromium (۳۹۳×۸۷۳، seed9) پس از اسکریپت‌های 101/207/901 و CSSهای 080/235؛ مثل [com.maymoney.app.ui.feature.home.HomePalette]
 * تم با `hesabno:theme` انتخاب می‌شود (فقط "light" روشن است). در تم روشن WebView چند وزن قلم ۵۰۰ می‌شود و
 * ارقام چند متن (تاریخ روز، تعداد اسناد، مبلغ اصلاحی/انتقال) رنگ کمی تیره‌تر از بقیهٔ متن دارند.
 */
class TransactionsPalette private constructor(val isLight: Boolean) {
    private fun pick(dark: Long, light: Long) = Color(if (isLight) light else dark)
    private fun pick(dark: Color, light: Color) = if (isLight) light else dark
    private fun weight(dark: FontWeight, light: FontWeight) = if (isLight) light else dark

    // سرصفحه.
    val Main = pick(0xFF0B111A, 0xFFE7EFF5)
    val Title = pick(0xFFF8FAFC, 0xFF26343E)
    val TitleWeight = weight(FontWeight.Black, FontWeight.Medium)
    val Muted = pick(0xFF94A3B8, 0xFF475569)
    val CountDigits = pick(0xFF94A3B8, 0xFF414F63)
    val CountWeight = weight(FontWeight.Normal, FontWeight.Medium)
    val ButtonBg = pick(0xFF2C323B, 0xFFE1E8ED)
    val ButtonBorder = pick(0xFF46515F, 0xFFC8D5DE)

    // جست‌وجو و زبانه‌ها.
    val Panel = pick(0xFF202833, 0xFFEDF4F7)
    val PanelBorder = pick(0xFF46515F, 0xFFAEBFC9)
    val InputBg = pick(0xFF181B20, 0xFFF8FAFB)
    val InputBorder = pick(0xFF46515F, 0xFFC3D1DB)
    val InputText = pick(0xFFF8FAFC, 0xFF17212B)
    val Placeholder = pick(0xFF64748B, 0xFF8796A3)
    val ChipsBg = pick(0xFF252A32, 0xFFF1F6F9)
    val ChipsBorder = pick(0xFF46515F, 0xFFC5D3DE)
    val ChipText = pick(0xFF94A3B8, 0xFF475569)
    val ReversalChipLabel = pick(0xFF94A3B8, 0xFF445266)
    val ReversalChipWeight = weight(FontWeight.Bold, FontWeight.Medium)
    val ReversalIcon = pick(0xFFFFB900, 0xFF986F14)
    val ReversalBadgeBg = pick(Color(0xFFFE9A00).copy(alpha = 0.3f), Color(0xFFF5EFE0))
    val ReversalBadgeText = pick(0xFFFEE685, 0xFF614C1D)

    /** زبانهٔ فعال: زمینه، متن، حاشیه (null یعنی بی‌حاشیه)، وزن. */
    val ChipAll = ChipColors(pick(0xFF44403B, 0xFF0F172A), pick(0xFFF8FAFC, 0xFFFFFFFF), null, FontWeight.Bold)
    val ChipIncome = tinted(0xFF00BC7D, 0xFF5EE9B5, 0xFFE3F1EB, 0xFF9BCFBA)
    val ChipExpense = tinted(0xFFFF2056, 0xFFFFA1AD, 0xFFF7E8E9, 0xFFE2B4BA)
    val ChipTransfer = tinted(0xFF00A6F4, 0xFF74D4FF, 0xFFE8F1F6, 0xFFB6CCD9)
    val ChipCheck = tinted(0xFFFE9A00, 0xFFFFD230, 0xFFF5EFE0, 0xFFD9C28C)
    val ChipReversal = if (isLight) {
        ChipColors(Color(0xFFF5EFE0), Color(0xFF414F63), Color(0xFFD9C28C), FontWeight.Medium)
    } else {
        ChipColors(Color(0xFFFE9A00).copy(alpha = 0.25f), Color(0xFFFFD230), Color(0xFFFE9A00).copy(alpha = 0.4f), FontWeight.Black)
    }

    private fun tinted(dark500: Long, dark300: Long, lightBg: Long, lightBorder: Long) = if (isLight) {
        ChipColors(Color(lightBg), Color(0xFF414F63), Color(lightBorder), FontWeight.Bold)
    } else {
        ChipColors(Color(dark500).copy(alpha = 0.2f), Color(dark300), Color(dark500).copy(alpha = 0.3f), FontWeight.Bold)
    }

    // سرتیتر روز (اسکریپت 207).
    val DayBg = pick(0xFF202833, 0xFFEDF4F7)
    val DayBorder = pick(0xFF46515F, 0xFFCBD8E2)
    val DayRadius = if (isLight) 15f else 16f
    val DayPaddingH = if (isLight) 11.25f else 12f
    val DayIcon = pick(0xFFFFB900, 0xFF986F14)
    val DayDate = pick(0xFFCBD5E1, 0xFF64748B)
    val DayDateDigits = pick(0xFFCBD5E1, 0xFF424F64)
    val DayRule = pick(Color(0xFF94A3B8).copy(alpha = 0.34f), Color(0xFF64748B).copy(alpha = 0.35f))
    val DayBalance = pick(0xFFE2E8F0, 0xFF1E293B)
    val DayBalanceWeight = weight(FontWeight.Bold, FontWeight.Medium)

    // کارت سند.
    val CardBg = pick(0xFF252A32, 0xFFE1E8ED)
    val CardBorder = pick(0xFF46515F, 0xFFC8D5DE)
    val Chevron = pick(0xFF94A3B8, 0xFF475569)
    val IconBoxBg = pick(0xFF35291F, 0xFFFFF4E4)
    val IconBoxBorder = pick(0xFFD9954A, 0xFFD6AA65)
    val CardTitle = pick(0xFFF8FAFC, 0xFF26343E)
    val CardTitleStruck = pick(0xFF94A3B8, 0xFF475569)
    val Income = pick(0xFF00D492, 0xFF00752B)
    val Expense = pick(0xFFFF637E, 0xFFC90025)
    val Transfer = pick(0xFF00BCFF, 0xFF254F6A)
    val Reversal = pick(0xFFFFB900, 0xFF5A471E)

    /** وزن ارقام مبلغ (علامت و واحد همیشه ۹۰۰ هستند). */
    val AmountDigitsWeight = weight(FontWeight.Black, FontWeight.Medium)
    val FeeText = pick(0xFFFBBF24, 0xFFB45309)
    val FeeBg = pick(0xFF3B2F1A, 0xFFFFF7ED)
    val FeeBorder = pick(0xFF92400E, 0xFFFDBA74)
    val FooterLine = pick(0xFF39414D, 0xFFC8D5DE)
    val FooterChipBg = pick(0xFF332B20, 0xFFFFF7E8)
    val FooterChipText = pick(0xFFF2C77C, 0xFF8A5C16)
    val StatusBadgeBorder = pick(0xFF6C5637, 0xFFE7C995)
    val ReversalFooterWeight = weight(FontWeight.ExtraBold, FontWeight.Medium)
    val CorrectedChipBg = pick(0xFF342327, 0xFFFFF1F2)
    val CorrectedChipBorder = pick(0xFF70464D, 0xFFF0C2C7)
    val CorrectedChipText = pick(0xFFF0B1BA, 0xFF9F3844)

    /** نشان «سند مرکب»؛ در seed9 نبود، مقادیر روشن تقریبی‌اند (محدودیت ثبت‌شده در ممیزی ۵ج). */
    val CompoundBg = pick(Color(0xFF8E51FF).copy(alpha = 0.15f), Color(0xFFEDE7FB))
    val CompoundBorder = pick(Color(0xFF8E51FF).copy(alpha = 0.3f), Color(0xFFC9B6F2))
    val CompoundText = pick(0xFFC4B4FF, 0xFF5B3BA8)

    companion object {
        val Dark = TransactionsPalette(isLight = false)
        val Light = TransactionsPalette(isLight = true)

        /** همان قاعدهٔ `pg` در WebView: فقط "light" روشن است. */
        fun forTheme(themeRaw: String?): TransactionsPalette = if (themeRaw == "light") Light else Dark
    }
}
