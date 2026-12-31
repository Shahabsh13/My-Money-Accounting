package com.maymoney.app.ui.feature.payambank

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های صفحهٔ «پیامبانک هوشمند» (۵l) در دو تم، از computed style تیره/روشن DOM WebView (Chromium ۳۹۳px، مرجع
 * `work/ref-5l/colors-sms*.txt`؛ oklch/oklab تیلویند به sRGB). [Tone] رنگ‌های واریز (سبز) و برداشت (قرمز)؛ [Neutral] کارت
 * نوع ناشناخته (اصلاح Native؛ در WebView وجود ندارد و از خاکستری‌های همین صفحه، مثل دکمهٔ «در انتظار ثبت»، گرفته شده).
 */
class PayambankPalette(
    val Page: Color,
    val HeaderBg: Color,
    val Border: Color,
    val BackBg: Color,
    val BackIcon: Color,
    val Title: Color,
    val TitleIcon: Color,
    val BadgeBg: Color,
    val BadgeBorder: Color,
    val BadgeText: Color,
    val TabIdleBg: Color,
    val TabIdleText: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val Placeholder: Color,
    val SearchIcon: Color,
    val FilterActiveBg: Color,
    val FilterActiveText: Color,
    val FilterIdleText: Color,
    val FetchBg: Color,
    val FetchBorder: Color,
    val FetchText: Color,
    val FetchIcon: Color,
    val ClearBg: Color,
    val ClearBorder: Color,
    val ClearIcon: Color,
    val Bank: Color,
    val Received: Color,
    val ToggleBg: Color,
    val ToggleIdle: Color,
    val Muted: Color,
    val RawBg: Color,
    val RawText: Color,
    val PendingBg: Color,
    val PendingBorder: Color,
    val PendingText: Color,
    val PendingIcon: Color,
    val Account: Color,
    val TrashBg: Color,
    val TrashIcon: Color,
    val ReActionBg: Color,
    val ReActionText: Color,
    val ReActionIcon: Color,
    val EmptyIconBg: Color,
    val EmptyIcon: Color,
    val EmptyTitle: Color,
    val EmptyBody: Color,
    val EmptyButtonBg: Color,
    val EmptyButtonText: Color,
    val Income: Tone,
    val Expense: Tone,
    val Neutral: Tone,
    val done: Done,
) {
    /**
     * رنگ‌های یک نوع: دایرهٔ آیکون بانک، دکمهٔ فعال «واریز/پرداخت»، مبلغ و دکمهٔ «ثبت تراکنش» (وضعیت «ثبت شده» در `Done`).
     */
    class Tone(
        val iconBg: Color,
        val iconBorder: Color,
        val icon: Color,
        val activeBg: Color,
        val activeBorder: Color,
        val activeText: Color,
        val check: Color,
        val amount: Color,
        val action: Color,
    )

    /** رنگ‌های دکمهٔ «ثبت شده ✓» (همان سبز) در هر تم. */
    class Done(val bg: Color, val border: Color, val text: Color, val icon: Color)

    val TabActiveBg: Color get() = Color(0xFF0084D1)
    val TabBadgeText: Color get() = Color(0xFF0069A8)

    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */

    val isLight: Boolean get() = this === Light


    companion object {
        val Dark = PayambankPalette(
            Page = Color(0xFF181B20), HeaderBg = Color(0xFF181B20), Border = Color(0x17FFFFFF),
            BackBg = Color(0xFF2C323B), BackIcon = Color(0xFFCBD5E1), Title = Color(0xFFF8FAFC), TitleIcon = Color(0xFF00BCFF),
            BadgeBg = Color(0x2600BC7D), BadgeBorder = Color(0x4000BC7D), BadgeText = Color(0xFF5EE9B5),
            TabIdleBg = Color(0xFF252A32), TabIdleText = Color(0xFF94A3B8),
            InputBg = Color(0xFF181B20), InputBorder = Color(0x17FFFFFF), InputText = Color(0xFFF8FAFC),
            Placeholder = Color(0xFF64748B), SearchIcon = Color(0xFF64748B),
            FilterActiveBg = Color(0xFF2C323B), FilterActiveText = Color(0xFF00BCFF), FilterIdleText = Color(0xFF94A3B8),
            FetchBg = Color(0x2600A6F4), FetchBorder = Color(0x4D00A6F4), FetchText = Color(0xFF74D4FF), FetchIcon = Color(0xFF74D4FF),
            ClearBg = Color(0xFF181B20), ClearBorder = Color(0x17FFFFFF), ClearIcon = Color(0xFF94A3B8),
            Bank = Color(0xFFF8FAFC), Received = Color(0xFF94A3B8),
            ToggleBg = Color(0xFF101214), ToggleIdle = Color(0xFF94A3B8), Muted = Color(0xFF94A3B8),
            RawBg = Color(0xFF101214), RawText = Color(0xFFE5E7EB),
            PendingBg = Color(0xFF252A32), PendingBorder = Color(0x17FFFFFF), PendingText = Color(0xFF94A3B8), PendingIcon = Color(0xFF94A3B8),
            Account = Color(0xFF00BCFF), TrashBg = Color(0xFF252A32), TrashIcon = Color(0xFF94A3B8),
            ReActionBg = Color(0xFF252A32), ReActionText = Color(0xFFCBD5E1), ReActionIcon = Color(0xFFCBD5E1),
            EmptyIconBg = Color(0xFF252A32), EmptyIcon = Color(0xFF64748B), EmptyTitle = Color(0xFFCBD5E1), EmptyBody = Color(0xFF94A3B8),
            EmptyButtonBg = Color(0xFF2C323B), EmptyButtonText = Color(0xFFCBD5E1),
            Income = Tone(
                iconBg = Color(0x2600BC7D), iconBorder = Color(0x4D00BC7D), icon = Color(0xFF00D492),
                activeBg = Color(0x3300BC7D), activeBorder = Color(0x6600BC7D), activeText = Color(0xFF00D492), check = Color(0xFF00D492),
                amount = Color(0xFF00D492), action = Color(0xFF009966),
            ),
            Expense = Tone(
                iconBg = Color(0x26FF2056), iconBorder = Color(0x4DFF2056), icon = Color(0xFFFF637E),
                activeBg = Color(0x33FF2056), activeBorder = Color(0x66FF2056), activeText = Color(0xFFFF637E), check = Color(0xFFFF637E),
                amount = Color(0xFFFF637E), action = Color(0xFFEC003F),
            ),
            Neutral = Tone(
                iconBg = Color(0xFF252A32), iconBorder = Color(0x17FFFFFF), icon = Color(0xFF94A3B8),
                activeBg = Color(0xFF2C323B), activeBorder = Color(0x17FFFFFF), activeText = Color(0xFFCBD5E1), check = Color(0xFFCBD5E1),
                amount = Color(0xFFCBD5E1), action = Color(0xFF475569),
            ),
            done = Done(Color(0x1A00BC7D), Color(0x4D00BC7D), Color(0xFF00D492), Color(0xFF00D492)),
        )

        val Light = PayambankPalette(
            Page = Color(0xFFDFE8EE), HeaderBg = Color(0xFFEEF3F6), Border = Color(0x1F0F2A3A),
            BackBg = Color(0xFFE1E8ED), BackIcon = Color(0xFF475569), Title = Color(0xFF26343E), TitleIcon = Color(0xFF2E6786),
            BadgeBg = Color(0xFFE3F1EB), BadgeBorder = Color(0xFF9BCFBA), BadgeText = Color(0xFF14574A),
            TabIdleBg = Color(0xFFE1E8ED), TabIdleText = Color(0xFF3F4C60),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0x1F0F2A3A), InputText = Color(0xFF17212B),
            Placeholder = Color(0xFF8796A3), SearchIcon = Color(0xFF8796A3),
            FilterActiveBg = Color(0xFFD5E0E6), FilterActiveText = Color(0xFF224761), FilterIdleText = Color(0xFF475569),
            FetchBg = Color(0xFFE8F1F6), FetchBorder = Color(0xFFB6CCD9), FetchText = Color(0xFF26536F), FetchIcon = Color(0xFF2E6786),
            ClearBg = Color(0xFFF1F5F9), ClearBorder = Color(0x1F0F2A3A), ClearIcon = Color(0xFF475569),
            Bank = Color(0xFF26343E), Received = Color(0xFF475569),
            ToggleBg = Color(0xFFD9E3E9), ToggleIdle = Color(0xFF3C495C), Muted = Color(0xFF475569),
            RawBg = Color(0xFFF1F5F9), RawText = Color(0xFF475569),
            PendingBg = Color(0xFFF1F5F9), PendingBorder = Color(0x1F0F2A3A), PendingText = Color(0xFF445266), PendingIcon = Color(0xFF475569),
            Account = Color(0xFF26536F), TrashBg = Color(0xFFF1F5F9), TrashIcon = Color(0xFF475569),
            ReActionBg = Color(0xFFE1E8ED), ReActionText = Color(0xFF3F4C60), ReActionIcon = Color(0xFF475569),
            EmptyIconBg = Color(0xFFE1E8ED), EmptyIcon = Color(0xFF8796A3), EmptyTitle = Color(0xFF475569), EmptyBody = Color(0xFF475569),
            EmptyButtonBg = Color(0xFFE1E8ED), EmptyButtonText = Color(0xFF475569),
            Income = Tone(
                iconBg = Color(0xFFE3F1EB), iconBorder = Color(0xFF9BCFBA), icon = Color(0xFF167257),
                activeBg = Color(0xFFE3F1EB), activeBorder = Color(0xFF9BCFBA), activeText = Color(0xFF14574A), check = Color(0xFF007B40),
                amount = Color(0xFF007B40), action = Color(0xFF277C68),
            ),
            Expense = Tone(
                iconBg = Color(0xFFF7E8E9), iconBorder = Color(0xFFE2B4BA), icon = Color(0xFFB23A4B),
                activeBg = Color(0xFFF7E8E9), activeBorder = Color(0xFFE2B4BA), activeText = Color(0xFF813041), check = Color(0xFFC91C36),
                amount = Color(0xFFC91C36), action = Color(0xFFEC003F),
            ),
            Neutral = Tone(
                iconBg = Color(0xFFF1F5F9), iconBorder = Color(0x1F0F2A3A), icon = Color(0xFF475569),
                activeBg = Color(0xFFE1E8ED), activeBorder = Color(0x1F0F2A3A), activeText = Color(0xFF3F4C60), check = Color(0xFF475569),
                amount = Color(0xFF26343E), action = Color(0xFF64748B),
            ),
            done = Done(Color(0xFFE3F1EB), Color(0xFF9BCFBA), Color(0xFF14574A), Color(0xFF007B40)),
        )

        /** قاعدهٔ تم همهٔ صفحه‌ها: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): PayambankPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
