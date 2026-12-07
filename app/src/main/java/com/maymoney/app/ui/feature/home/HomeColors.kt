package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های خانه در تم تیره، از مقادیر محاسبه‌شدهٔ (computed style) صفحهٔ واقعی WebView در Chromium
 * (oklch/oklab رنگ‌های Tailwind v4 به sRGB تبدیل شده‌اند). تم روشن در زیرمرحلهٔ بعد اضافه می‌شود.
 */
object HomeColors {
    val ShellBackground = Color(0xFF181B20)
    val MainBackground = Color(0xFF0B111A)
    val Chip = Color(0xFF252A32)
    val Border = Color(0xFF39414D)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
    val TextFaint = Color(0xFF64748B)
    val DateGold = Color(0xFFF2D18A)
    val Amber = Color(0xFFFFB900)
    val White = Color(0xFFFFFFFF)
    val IconOnSolid = Color(0xFF0C0A09)
    val Stone900 = Color(0xFF1C1917)

    val Emerald500 = Color(0xFF00BC7D)
    val Emerald400 = Color(0xFF00D492)
    val Emerald300a80 = Color(0xCC5EE9B5)
    val Emerald600 = Color(0xFF009966)
    val Teal500 = Color(0xFF00BBA7)
    val Rose500 = Color(0xFFFF2056)
    val Rose400 = Color(0xFFFF637E)
    val Rose300a80 = Color(0xCCFFA1AD)
    val Sky500 = Color(0xFF00A6F4)
    val Sky400 = Color(0xFF00BCFF)
    val BalanceKind = Color(0xFF9AC8B6)

    val Emerald300 = Color(0xFF5EE9B5)
    val Rose300 = Color(0xFFFFA1AD)

    // کارت‌های ثابت «چک‌ها»/«پیامبانک» (استایل اسکریپت 090، مقادیر computed).
    val FixedCardStart = Color(0xFF14232B)
    val FixedCardEnd = Color(0xFF101A21)
    val FixedCardBorder = Color(0xFF2B414B)
    val FixedCardHeaderLine = Color(0x2994A3B8)
    val FixedCardTitle = Color(0xFFE2EDF1)
    val FixedCardArrow = Color(0xFF91A8B3)
    val FixedCardLabel = Color(0xFFB8C8CF)
    val BadgeRoseBg = Color(0xFF7A3452)
    val BadgeRoseText = Color(0xFFFFD9E5)
    val BadgeAmberBg = Color(0xFF8B571B)
    val BadgeAmberText = Color(0xFFFFE6B0)
    val BadgeGreenBg = Color(0xFF176D59)
    val BadgeGreenText = Color(0xFFC4F7E4)

    // پوستهٔ ویجت‌ها (`Ji`) و نوار اشخاص.
    val WidgetSurface = Color(0xFF181B20)
    val WidgetIconBorder = Color(0xFF46515F)
    val WidgetMenuButton = Color(0xFF2C323B)

    // ویجت امروز (`w9` + CSS 149/235؛ مقادیر computed صفحهٔ WebView).
    val Amber500 = Color(0xFFFE9A00)
    val Amber300 = Color(0xFFFFD230)
    /** `divide-stone-800/70` روی پس‌زمینهٔ ردیف. */
    val TodayDivider = Color(0xB3292524)

    // نمودار افقی سرفصل‌ها (`j9` + اسکریپت 159 + CSS 070).
    val Purple600 = Color(0xFF9810FA)
    val CategoryName = Color(0xFFE5E7EB)

    // نمودار دایره‌ای (`N9`).
    val Cyan500 = Color(0xFF00B8DB)
    val Cyan300 = Color(0xFF53EAFD)
    val DonutTrack = Color(0xFF292524)
    val DonutRow = Color(0xFF20242B)

    // میانبرها و تراکنش‌های دوره‌ای.
    val Purple500 = Color(0xFFAD46FF)
    val Purple400 = Color(0xFFC27AFF)
    val Purple300 = Color(0xFFDAB2FF)
    /** `border-stone-700/70` دکمهٔ عنوان ویجت. */
    val WidgetActionBorder = Color(0xFF596575)
    /** `bg-stone-700/60`. */
    val Stone700a60 = Color(0x9944403B)
    /** حاشیهٔ مربع سفید لوگوی وام (`rgba(148,163,184,.45)` اسکریپت 069). */
    val LoanLogoBorder = Color(0x7394A3B8)
    /** `divide-stone-800/80`. */
    val BankDivider = Color(0xCC292524)
    /** `.hesabno-recent-account-logo` تیره (235). */
    val RecentLogoBg = Color(0x1F94A3B8)
    val RecentLogoBorder = Color(0x5294A3B8)
    /** زمینهٔ `.hesabno-bank-mark` در تم تیره. */
    val BankMarkBg = Color(0xFFD9EEF7)
    /** رنگ آیکون پیش‌فرض بانک (`Pa`). */
    val BankDefaultIcon = Color(0xFF0288D1)

    val HeroStart = Color(0xFF072428)
    val HeroMiddle = Color(0xFF092D34)
    val HeroEnd = Color(0xFF072126)
}
