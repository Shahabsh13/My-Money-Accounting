package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها و وزن‌های انتخابگر درختی حساب (`Mr`) در دو تم، از جفت computed style تیره/روشن همان DOM WebView (Chromium،
 * ۳۹۳px، سرفصل‌های پیش‌فرض، «پرداخت به:» و «از حساب:»؛ باز، سنجاق‌شده، انتخاب‌شده، جست‌وجو، جست‌وجوی بی‌نتیجه، اشخاص،
 * دارایی‌ها، بانک‌ها و صندوق‌ها؛ تم روشن با `hesabno:theme = "light"` و اسکریپت 901). حالت‌هایی که در دادهٔ پیش‌فرض
 * نیستند (جعبهٔ «این سرگروه هنوز حساب تفصیلی ندارد»، «(فاقد حساب تفصیلی)»، نام سرگروه انتخاب‌شده، حاشیهٔ لوگوی بانک)
 * با همان کلاس‌ها در یک عنصر آزمایشی داخل همان انتخابگر اندازه‌گیری شدند. CSS اپ زمینهٔ ردیف انتخاب‌شده را خنثی
 * می‌کند؛ در روشن فقط حاشیهٔ ردیف زیرمجموعهٔ انتخاب‌شده سبز کم‌رنگ می‌شود.
 */
class AccountPickerPalette(
    /** زمینهٔ صفحه، سربرگ و نوار زبانه‌ها. */
    val Panel: Color,
    /** نوار «N سرفصل/حساب». */
    val CountBg: Color,
    val CountText: Color,
    val Divider: Color,
    /** عنوان سربرگ (`h1`) و نام سرگروه/فهرست ساده. */
    val Title: Color,
    /** آیکون‌های خاکستری (برگشت، ×، جست‌وجو، سنجاق، فلش سرگروه بسته)، «تفصیلی N» و «N / ۱۵». */
    val Muted: Color,
    /** فلش ردیف (`chevron-left`) و سنجاق‌برداری تراشه. */
    val Chevron: Color,
    /** متن `text-stone-500` (حالت خالی، شرح ردیف). */
    val FaintText: Color,
    val Placeholder: Color,
    val HeaderButton: Color,
    val TabBg: Color,
    val TabBorder: Color,
    val TabActiveBg: Color,
    val TabActiveText: Color,
    val TabIcon: Color,
    val TabLabel: Color,
    val SearchBg: Color,
    val SearchBorder: Color,
    val SearchText: Color,
    /** کارت سرگروه و ردیف زیرمجموعه/تراشه. */
    val Card: Color,
    val CardBorder: Color,
    val FlatCard: Color,
    val ChildArea: Color,
    val ChildName: Color,
    val ChildPicture: Color,
    val ChildSelectedBorder: Color,
    val PictureBox: Color,
    val PinnedBox: Color,
    val PinnedBorder: Color,
    val PinnedIcon: Color,
    val PinnedLabel: Color,
    val ChipText: Color,
    val ChipBorder: Color,
    val ChipSelectedBg: Color,
    val ChipSelectedBorder: Color,
    val ChipSelectedText: Color,
    /** نام انتخاب‌شده در ردیف زیرمجموعه و فهرست ساده. */
    val SelectedName: Color,
    /** نام سرگروه انتخاب‌شده (`text-emerald-300 font-black`). */
    val SelectedParentName: Color,
    val PinActiveBg: Color,
    val PinActiveIcon: Color,
    val CheckBg: Color,
    val CheckIcon: Color,
    /** فلش سرگروه باز و آیکون + دکمه‌ها. */
    val Accent: Color,
    val AddButtonBg: Color,
    val AddButtonBorder: Color,
    val AddButtonLabel: Color,
    val AddChildBg: Color,
    val AddChildBorder: Color,
    val AddChildLabel: Color,
    val EmptyParentBg: Color,
    val EmptyParentBorder: Color,
    val EmptyParentText: Color,
    val FirstChildBg: Color,
    val FirstChildText: Color,
    val Amber: Color,
    val BankLogoBorder: Color,
    val BankDefaultIcon: Color,
    /** وزن برچسب زبانه و دکمه‌های «افزودن …» (تیره ۷۰۰، روشن ۵۰۰). */
    val LabelWeight: FontWeight,
    /** وزن شمارنده و متن جعبهٔ سرگروه خالی (تیره ۴۰۰، روشن ۵۰۰). */
    val PlainWeight: FontWeight,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = AccountPickerPalette(
            Panel = Color(0xFF181B20), CountBg = Color(0xFF181B20), CountText = Color(0xFF94A3B8), Divider = Color(0xFF39414D),
            Title = Color(0xFFF8FAFC), Muted = Color(0xFF94A3B8), Chevron = Color(0xFF64748B), FaintText = Color(0xFF64748B),
            Placeholder = Color(0xFF64748B), HeaderButton = Color(0xFF252A32),
            TabBg = Color(0xFF252A32), TabBorder = Color(0x17FFFFFF), TabActiveBg = Color(0xFF00BC7D), TabActiveText = Color(0xFF0C0A09),
            TabIcon = Color(0xFF94A3B8), TabLabel = Color(0xFF94A3B8),
            SearchBg = Color(0xFF181B20), SearchBorder = Color(0x17FFFFFF), SearchText = Color(0xFFF8FAFC),
            Card = Color(0xFF252A32), CardBorder = Color(0x17FFFFFF), FlatCard = Color(0xFF2C323B), ChildArea = Color(0xFF181B20),
            ChildName = Color(0xFFE5E7EB), ChildPicture = Color(0xFF252A32), ChildSelectedBorder = Color(0x17FFFFFF),
            PictureBox = Color(0x9944403B), PinnedBox = Color(0xFF20242B), PinnedBorder = Color(0x17FFFFFF),
            PinnedIcon = Color(0xFF00D492), PinnedLabel = Color(0xFF00D492),
            ChipText = Color(0xFFE5E7EB), ChipBorder = Color(0x17FFFFFF), ChipSelectedBg = Color(0x3300BC7D),
            ChipSelectedBorder = Color(0xFF00D492), ChipSelectedText = Color(0xFF5EE9B5),
            SelectedName = Color(0xFF5EE9B5), SelectedParentName = Color(0xFF5EE9B5),
            PinActiveBg = Color(0x1A00BC7D), PinActiveIcon = Color(0xFF00D492), CheckBg = Color(0xFF00BC7D), CheckIcon = Color(0xFF0C0A09),
            Accent = Color(0xFF00D492), AddButtonBg = Color(0xFF252A32), AddButtonBorder = Color(0x17FFFFFF), AddButtonLabel = Color(0xFFCBD5E1),
            AddChildBg = Color(0x0D00BC7D), AddChildBorder = Color(0x6600BC7D), AddChildLabel = Color(0xFF00D492),
            EmptyParentBg = Color(0xFF181B20), EmptyParentBorder = Color(0x17FFFFFF), EmptyParentText = Color(0xFF94A3B8),
            FirstChildBg = Color(0x3300BC7D), FirstChildText = Color(0xFF5EE9B5),
            Amber = Color(0xCCFFB900), BankLogoBorder = Color(0x17FFFFFF), BankDefaultIcon = Color(0xFF0288D1),
            LabelWeight = FontWeight.Bold, PlainWeight = FontWeight.Normal,
        )

        val Light = AccountPickerPalette(
            Panel = Color(0xFFEEF3F6), CountBg = Color(0xFFF1F5F9), CountText = Color(0xFF445266), Divider = Color(0xFFC8D5DE),
            Title = Color(0xFF26343E), Muted = Color(0xFF475569), Chevron = Color(0xFF8796A3), FaintText = Color(0xFF455060),
            Placeholder = Color(0xFF8796A3), HeaderButton = Color(0xFFF1F5F9),
            TabBg = Color(0xFFE1E8ED), TabBorder = Color(0x1F0F2A3A), TabActiveBg = Color(0xFF2B8A73), TabActiveText = Color(0xFFFFFFFF),
            TabIcon = Color(0xFF475569), TabLabel = Color(0xFF3F4C60),
            SearchBg = Color(0xFFF8FAFB), SearchBorder = Color(0x1F0F2A3A), SearchText = Color(0xFF17212B),
            Card = Color(0xFFE1E8ED), CardBorder = Color(0x1F0F2A3A), FlatCard = Color(0xFFD5E0E6), ChildArea = Color(0xFFEEF3F6),
            ChildName = Color(0xFF475569), ChildPicture = Color(0xFFE1E8ED), ChildSelectedBorder = Color(0xFF9BCFBA),
            PictureBox = Color(0xFFE2E8F0), PinnedBox = Color(0xFFE6EDF1), PinnedBorder = Color(0x1F0F2A3A),
            PinnedIcon = Color(0xFF007B40), PinnedLabel = Color(0xFF055838),
            ChipText = Color(0xFF3F4C60), ChipBorder = Color(0x1F0F2A3A), ChipSelectedBg = Color(0xFFE3F1EB),
            ChipSelectedBorder = Color(0xFF9BCFBA), ChipSelectedText = Color(0xFF14574A),
            SelectedName = Color(0xFF065337), SelectedParentName = Color(0xFF055D39),
            PinActiveBg = Color(0xFFE3F1EB), PinActiveIcon = Color(0xFF167257), CheckBg = Color(0xFF2B8A73), CheckIcon = Color(0xFFFFFFFF),
            Accent = Color(0xFF007B40), AddButtonBg = Color(0xFFE1E8ED), AddButtonBorder = Color(0x1F0F2A3A), AddButtonLabel = Color(0xFF3F4C60),
            AddChildBg = Color(0xFFE3F1EB), AddChildBorder = Color(0xFF9BCFBA), AddChildLabel = Color(0xFF14574A),
            EmptyParentBg = Color(0xFFEEF3F6), EmptyParentBorder = Color(0x1F0F2A3A), EmptyParentText = Color(0xFF475569),
            FirstChildBg = Color(0xFFE3F1EB), FirstChildText = Color(0xFF14574A),
            Amber = Color(0xFF57481D), BankLogoBorder = Color(0x1F0F2A3A), BankDefaultIcon = Color(0xFF0288D1),
            LabelWeight = FontWeight.Medium, PlainWeight = FontWeight.Medium,
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): AccountPickerPalette = if (raw == "light") Light else Dark
    }
}
