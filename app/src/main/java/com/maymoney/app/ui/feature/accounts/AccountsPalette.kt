package com.maymoney.app.ui.feature.accounts

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها و وزن‌های صفحهٔ «سرفصل حساب‌ها» (`I9`) در دو تم، از جفت computed style تیره/روشن همان DOM WebView (Chromium
 * ۳۹۳px، سرفصل‌های پیش‌فرض؛ سرگروه باز، سنجاق‌شده، غیرفعال، منوی ⋮ باز، فهرست ساده و «سیستمی»؛ روشن با
 * `hesabno:theme = "light"` و اسکریپت 901). شرح حساب (`text-stone-500`) در این صفحه روی دادهٔ واقعی دیده نشد و از
 * انتخابگر ۵ه-۳د گرفته شد.
 */
class AccountsPalette(
    /** زمینهٔ `main`. */
    val Page: Color,
    val Title: Color,
    val BackButton: Color,
    /** آیکون‌های خاکستری (برگشت، جست‌وجو، فلش بسته، سنجاق، ⋮)، «تفصیلی N»/«کد X» و «N / ۱۵». */
    val Muted: Color,
    val FilterBg: Color,
    val FilterBorder: Color,
    val TabBg: Color,
    val TabBorder: Color,
    val TabActiveBg: Color,
    val TabActiveText: Color,
    val TabIcon: Color,
    val TabLabel: Color,
    val TabActiveWeight: FontWeight,
    val SearchBg: Color,
    val SearchBorder: Color,
    val SearchText: Color,
    val Placeholder: Color,
    val CountText: Color,
    val PinnedBox: Color,
    val PinnedBorder: Color,
    val PinnedIcon: Color,
    val PinnedLabel: Color,
    val ChipBg: Color,
    val ChipBorder: Color,
    val ChipText: Color,
    val ChipUnpin: Color,
    val Card: Color,
    val CardBorder: Color,
    val PictureBox: Color,
    val Name: Color,
    val ChildArea: Color,
    val ChildBorder: Color,
    val ChildRow: Color,
    val ChildName: Color,
    val Description: Color,
    /** فلش سرگروه باز و آیکون + دکمه‌ها. */
    val Accent: Color,
    val PinActiveBg: Color,
    val PinActiveIcon: Color,
    /** زمینهٔ دکمهٔ ⋮ وقتی منوی آن باز است. */
    val MenuButtonOpen: Color,
    val MenuBg: Color,
    val MenuBorder: Color,
    val MenuIcon: Color,
    val MenuText: Color,
    val MenuDeleteBg: Color,
    val MenuDeleteIcon: Color,
    val MenuDeleteText: Color,
    val SystemBg: Color,
    val SystemText: Color,
    val AddChildBg: Color,
    val AddChildBorder: Color,
    val AddChildLabel: Color,
    val AddButtonBg: Color,
    val AddButtonBorder: Color,
    val AddButtonLabel: Color,
    val BankLogoBorder: Color,
    /** وزن برچسب زبانهٔ غیرفعال، دکمه‌های «افزودن …»، شمارنده، متن منو و «سیستمی» (تیره ۷۰۰/۴۰۰، روشن ۵۰۰). */
    val LabelWeight: FontWeight,
    val PlainWeight: FontWeight,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = AccountsPalette(
            Page = Color(0xFF0B111A), Title = Color(0xFFF8FAFC), BackButton = Color(0xFF252A32), Muted = Color(0xFF94A3B8),
            FilterBg = Color(0xFF202833), FilterBorder = Color(0x17FFFFFF),
            TabBg = Color(0xFF252A32), TabBorder = Color(0x17FFFFFF), TabActiveBg = Color(0xFF00BC7D), TabActiveText = Color(0xFF0C0A09),
            TabIcon = Color(0xFF94A3B8), TabLabel = Color(0xFF94A3B8), TabActiveWeight = FontWeight.Bold,
            SearchBg = Color(0xFF181B20), SearchBorder = Color(0x17FFFFFF), SearchText = Color(0xFFF8FAFC), Placeholder = Color(0xFF64748B),
            CountText = Color(0xFF94A3B8),
            PinnedBox = Color(0xFF20242B), PinnedBorder = Color(0x17FFFFFF), PinnedIcon = Color(0xFF00D492), PinnedLabel = Color(0xFF00D492),
            ChipBg = Color(0xFF252A32), ChipBorder = Color(0x17FFFFFF), ChipText = Color(0xFFE5E7EB), ChipUnpin = Color(0xFF64748B),
            Card = Color(0xFF252A32), CardBorder = Color(0x17FFFFFF), PictureBox = Color(0x9944403B), Name = Color(0xFFF8FAFC),
            ChildArea = Color(0xFF181B20), ChildBorder = Color(0x17FFFFFF), ChildRow = Color(0xFF252A32), ChildName = Color(0xFFE5E7EB),
            Description = Color(0xFF64748B), Accent = Color(0xFF00D492),
            PinActiveBg = Color(0x1A00BC7D), PinActiveIcon = Color(0xFF00D492), MenuButtonOpen = Color(0xFF44403B),
            MenuBg = Color(0xFF252A32), MenuBorder = Color(0x17FFFFFF), MenuIcon = Color(0xFFE5E7EB), MenuText = Color(0xFFE5E7EB),
            MenuDeleteBg = Color(0x00000000), MenuDeleteIcon = Color(0xFFFF637E), MenuDeleteText = Color(0xFFFF637E),
            SystemBg = Color(0xFF44403B), SystemText = Color(0xFFCBD5E1),
            AddChildBg = Color(0x0D00BC7D), AddChildBorder = Color(0x6600BC7D), AddChildLabel = Color(0xFF00D492),
            AddButtonBg = Color(0xFF252A32), AddButtonBorder = Color(0x17FFFFFF), AddButtonLabel = Color(0xFFCBD5E1),
            BankLogoBorder = Color(0x17FFFFFF),
            LabelWeight = FontWeight.Bold, PlainWeight = FontWeight.Normal,
        )

        val Light = AccountsPalette(
            Page = Color(0xFFDFE8EE), Title = Color(0xFF26343E), BackButton = Color(0xFFF1F5F9), Muted = Color(0xFF475569),
            FilterBg = Color(0xFFEDF4F7), FilterBorder = Color(0x1F0F2A3A),
            TabBg = Color(0xFFEEF3F6), TabBorder = Color(0x1F0F2A3A), TabActiveBg = Color(0xFF2B8A73), TabActiveText = Color(0xFFFFFFFF),
            TabIcon = Color(0xFF536979), TabLabel = Color(0xFF3F5061), TabActiveWeight = FontWeight.Medium,
            SearchBg = Color(0xFFF8FAFB), SearchBorder = Color(0x1F0F2A3A), SearchText = Color(0xFF17212B), Placeholder = Color(0xFF8796A3),
            CountText = Color(0xFF3F4C60),
            PinnedBox = Color(0xFFE6EDF1), PinnedBorder = Color(0x1F0F2A3A), PinnedIcon = Color(0xFF007B40), PinnedLabel = Color(0xFF055838),
            ChipBg = Color(0xFFE1E8ED), ChipBorder = Color(0x1F0F2A3A), ChipText = Color(0xFF475569), ChipUnpin = Color(0xFF8796A3),
            Card = Color(0xFFE1E8ED), CardBorder = Color(0x1F0F2A3A), PictureBox = Color(0xFFE2E8F0), Name = Color(0xFF26343E),
            ChildArea = Color(0xFFEEF3F6), ChildBorder = Color(0x1F0F2A3A), ChildRow = Color(0xFFE1E8ED), ChildName = Color(0xFF475569),
            Description = Color(0xFF455060), Accent = Color(0xFF007B40),
            PinActiveBg = Color(0xFFE3F1EB), PinActiveIcon = Color(0xFF167257), MenuButtonOpen = Color(0xFFF1F5F9),
            MenuBg = Color(0xFFE1E8ED), MenuBorder = Color(0x1F0F2A3A), MenuIcon = Color(0xFF475569), MenuText = Color(0xFF3F4C60),
            MenuDeleteBg = Color(0xFFF7E8E9), MenuDeleteIcon = Color(0xFFB23A4B), MenuDeleteText = Color(0xFF813041),
            SystemBg = Color(0xFFF8FAFC), SystemText = Color(0xFF475569),
            AddChildBg = Color(0xFFE3F1EB), AddChildBorder = Color(0xFF9BCFBA), AddChildLabel = Color(0xFF14574A),
            AddButtonBg = Color(0xFFE1E8ED), AddButtonBorder = Color(0x1F0F2A3A), AddButtonLabel = Color(0xFF3F4C60),
            BankLogoBorder = Color(0x1F0F2A3A),
            LabelWeight = FontWeight.Medium, PlainWeight = FontWeight.Medium,
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): AccountsPalette = if (raw == "light") Light else Dark
    }
}
