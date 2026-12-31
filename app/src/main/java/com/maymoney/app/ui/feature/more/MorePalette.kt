package com.maymoney.app.ui.feature.more

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها و وزن‌های صفحهٔ «بیشتر و امکانات» در دو تم، از جفت computed style تیره/روشن همان DOM WebView (Chromium
 * ۳۹۳px؛ روشن با `hesabno:theme = "light"` و اسکریپت 901). در تم روشن فهرست کارت دربرگیرنده ندارد (CSS 051).
 */
class MorePalette(
    val Page: Color,
    val Title: Color,
    /** زمینهٔ کارت پروفایل: تیره گرادیان افقی شفاف ← [ProfileEnd]، روشن رنگ یکدست. */
    val ProfileStart: Color,
    val ProfileEnd: Color,
    val ProfileBorder: Color,
    val Name: Color,
    val Subtitle: Color,
    val SubtitleWeight: FontWeight,
    val Edit: Color,
    /** کارت دربرگیرندهٔ فهرست (فقط تیره). */
    val ListCard: Color?,
    val ListBorder: Color?,
    val Heading: Color,
    val ItemBg: Color,
    val ItemBorder: Color,
    /** فاصلهٔ عمودی گزینه‌ها (margin جمع‌شده: تیره ۳، روشن ۴). */
    val ItemGap: Float,
    val IconBox: Color,
    val IconBoxBorder: Color,
    val Icon: Color,
    val ItemTitle: Color,
    val ItemDescription: Color,
    val DescriptionWeight: FontWeight,
    val Chevron: Color,
    val EmojiBox: Color,
    val EmojiBoxBorder: Color,
    val EmojiText: Color,
    val Version: Color,
    val VersionDigits: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = MorePalette(
            Page = Color(0xFF0B111A), Title = Color(0xFFF8FAFC),
            ProfileStart = Color(0x00292524), ProfileEnd = Color(0xFF292524), ProfileBorder = Color(0x17FFFFFF),
            Name = Color(0xFFF8FAFC), Subtitle = Color(0xFF94A3B8), SubtitleWeight = FontWeight.Normal, Edit = Color(0xFF94A3B8),
            ListCard = Color(0xFF202833), ListBorder = Color(0x17FFFFFF),
            Heading = Color(0xFF82939E),
            ItemBg = Color(0xFF252C35), ItemBorder = Color(0x17FFFFFF), ItemGap = 3f,
            IconBox = Color(0xFF2C323B), IconBoxBorder = Color(0x17FFFFFF), Icon = Color(0xFFCBD5E1),
            ItemTitle = Color(0xFFF8FAFC), ItemDescription = Color(0xFF94A3B8), DescriptionWeight = FontWeight.Normal,
            Chevron = Color(0xFF64748B),
            // bg-emerald-500/15 و border-emerald-500/25 روی زمینهٔ گزینه.
            EmojiBox = Color(0x2600BC7D), EmojiBoxBorder = Color(0x4000BC7D), EmojiText = Color(0xFF5EE9B5),
            Version = Color(0xFF94A3B8), VersionDigits = Color(0xFF94A3B8),
        )

        val Light = MorePalette(
            Page = Color(0xFFDFE8EE), Title = Color(0xFF26343E),
            ProfileStart = Color(0xFFFFFFFF), ProfileEnd = Color(0xFFFFFFFF), ProfileBorder = Color(0x1F0F2A3A),
            Name = Color(0xFF26343E), Subtitle = Color(0xFF475569), SubtitleWeight = FontWeight.Medium, Edit = Color(0xFF475569),
            ListCard = null, ListBorder = null,
            Heading = Color(0xFF3C4C5D),
            ItemBg = Color(0xFFF8FBFD), ItemBorder = Color(0x1F0F2A3A), ItemGap = 4f,
            IconBox = Color(0xFFD5E0E6), IconBoxBorder = Color(0x1F0F2A3A), Icon = Color(0xFF475569),
            ItemTitle = Color(0xFF26343E), ItemDescription = Color(0xFF475569), DescriptionWeight = FontWeight.Medium,
            Chevron = Color(0xFF8796A3),
            EmojiBox = Color(0xFFE3F1EB), EmojiBoxBorder = Color(0xFF9BCFBA), EmojiText = Color(0xFF167257),
            // اسکریپت 901 ارقام `font-mono` نسخه را جدا تیره می‌کند.
            Version = Color(0xFF475569), VersionDigits = Color(0xFF3F4C60),
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): MorePalette = if (raw == "light") Light else Dark

        /**
         * گرادیان `bg-gradient-to-tr` آواتار: جدول ۹ رنگی `mb`/`Jj` (اصلاح B10 بند ۸؛ کارت «بیشتر» WebView فقط ۶ رنگ دارد و
         * teal/purple/stone را زمردی می‌کشد). رنگ‌ها oklch تیلویند به sRGB (مرجع‌های ۵g-1 و `docs/references/item8`). در تم روشن
         * CSS 013 (`html[data-theme="light"] [class*="from-stone-"]`) گرادیان سنگی را حذف و زمینه را سفید می‌کند (تصمیم ۹ بند ۸):
         * [light] = true برای «stone» دو رنگ سفید می‌دهد.
         */
        fun avatarGradient(color: String, light: Boolean = false): List<Color> = when (color) {
            "violet" -> listOf(Color(0xFF7F22FE), Color(0xFFAD46FF))
            "sky" -> listOf(Color(0xFF0084D1), Color(0xFF2B7FFF))
            "amber" -> listOf(Color(0xFFE17100), Color(0xFFF0B100))
            "rose" -> listOf(Color(0xFFEC003F), Color(0xFFF6339A))
            "indigo" -> listOf(Color(0xFF4F39F6), Color(0xFF00B8DB))
            "teal" -> listOf(Color(0xFF009689), Color(0xFF00BC7D))
            "purple" -> listOf(Color(0xFF9810FA), Color(0xFFE12AFB))
            "stone" -> if (light) listOf(Color.White, Color.White) else listOf(Color(0xFF44403B), Color(0xFF1C1917))
            else -> listOf(Color(0xFF009966), Color(0xFF00BBA7))
        }
    }
}
