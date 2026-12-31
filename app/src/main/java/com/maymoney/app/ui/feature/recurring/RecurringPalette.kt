package com.maymoney.app.ui.feature.recurring

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های صفحهٔ دوتایی «دوره‌ای و میانبرهای سریع» (بند ۳) در دو تم، از computed style تیره/روشن DOM WebView (`Aq`/`P9`،
 * Chromium ۳۹۳px، مرجع `work/ref-item3/c-*.txt`؛ oklch/oklab تیلویند به sRGB). [Kind] رنگ‌های یک نوع (هزینه/درآمد/انتقال/
 * ناشناخته) و [Filter] رنگ دکمهٔ فیلتر فعال. رنگ‌های «انتقال» و «ناشناخته»ِ ردیف میانبر و کارت ناشناخته در WebView وجود ندارند
 * (اصلاح‌های ۱ و ۸) و از همان رنگ‌های کارت انتقال و نشان «متوقف شده» گرفته شده‌اند؛ «میانبر» کهربایی ردیف بی‌نوع (تصمیم
 * صاحب پروژه) از کهربایی‌های همین صفحه.
 */
class RecurringPalette(
    val Page: Color,
    val Box: Color,
    val Border: Color,
    val BackBg: Color,
    val BackIcon: Color,
    val Title: Color,
    val Muted: Color,
    val Meta: Color,
    val TabActiveRecurring: Color,
    val TabActiveShortcuts: Color,
    val TabActiveShortcutsText: Color,
    val TabIdleText: Color,
    val AddRecurringFrom: Color,
    val AddRecurringTo: Color,
    val AddRecurringText: Color,
    val AddShortcutBg: Color,
    val AddShortcutText: Color,
    val SummaryExpenseLabel: Color,
    val SummaryExpenseIcon: Color,
    val SummaryIncomeLabel: Color,
    val SummaryIncomeIcon: Color,
    val SummaryValue: Color,
    val BannerBg: Color,
    val BannerBorder: Color,
    val BannerIcon: Color,
    val BannerText: Color,
    val FilterIdleBg: Color,
    val FilterIdleBorder: Color,
    val FilterIdleText: Color,
    val FilterAll: Filter,
    val FilterExpense: Filter,
    val FilterIncome: Filter,
    val FilterTransfer: Filter,
    val FilterPaused: Filter,
    val CardDueBorder: Color,
    val CardPausedBorder: Color,
    val PausedChipBg: Color,
    val PausedChipBorder: Color,
    val PausedChipText: Color,
    val DueBoxBg: Color,
    val DueBoxBorder: Color,
    val DueLabel: Color,
    val DueIcon: Color,
    val DueDate: Color,
    val DueDateOverdue: Color,
    val DueChipBg: Color,
    val DueChipText: Color,
    val FooterLine: Color,
    val RegisterBg: Color,
    val RegisterBorder: Color,
    val RegisterIcon: Color,
    val RegisterText: Color,
    val IconButton: Color,
    val PlayIcon: Color,
    val TrashBg: Color,
    val TrashIcon: Color,
    val BankMarkBg: Color,
    val BankMarkBorder: Color,
    val EmptyIconBg: Color,
    val EmptyIcon: Color,
    val EmptyTitle: Color,
    val EmptyBody: Color,
    val EmptyButtonBg: Color,
    val EmptyButtonText: Color,
    val EmptyDashedBorder: Color,
    val InfoBg: Color,
    val InfoBorder: Color,
    val InfoIcon: Color,
    val InfoText: Color,
    val Grip: Color,
    val ShortcutTrash: Color,
    val ShortcutTrashBg: Color,
    val ToggleOnBg: Color,
    val ToggleOnBorder: Color,
    val ToggleOnKnob: Color,
    val ToggleOffBg: Color,
    val ToggleOffBorder: Color,
    val ToggleOffKnob: Color,
    val ToggleOffKnobBorder: Color,
    val Expense: Kind,
    val Income: Kind,
    val Transfer: Kind,
    val Unknown: Kind,
    val ShortcutExpense: Kind,
    val ShortcutIncome: Kind,
    val ShortcutTransfer: Kind,
    val ShortcutOther: Kind,
) {
    /** جعبهٔ آیکون (زمینه/حاشیه/آیکون)، نشان (زمینه/متن) و رنگ مبلغ یک نوع. */
    class Kind(val boxBg: Color, val boxBorder: Color, val icon: Color, val badgeBg: Color, val badgeText: Color, val amount: Color)

    /** دکمهٔ فیلتر فعال (بدون حاشیه). */
    class Filter(val bg: Color, val text: Color)

    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */

    val isLight: Boolean get() = this === Light


    companion object {
        private fun c(v: Long) = Color(v)

        val Dark = RecurringPalette(
            Page = c(0xFF0B111A), Box = c(0xFF252A32), Border = Color(0x17FFFFFF), BackBg = c(0xFF2C323B), BackIcon = c(0xFFCBD5E1),
            Title = c(0xFFF8FAFC), Muted = c(0xFF94A3B8), Meta = c(0xFF94A3B8),
            TabActiveRecurring = c(0xFFAD46FF), TabActiveShortcuts = c(0xFFFE9A00), TabActiveShortcutsText = c(0xFF0C0A09), TabIdleText = c(0xFF94A3B8),
            AddRecurringFrom = c(0xFFFE9A00), AddRecurringTo = c(0xFFE17100), AddRecurringText = c(0xFF0C0A09),
            AddShortcutBg = c(0xFF00BC7D), AddShortcutText = c(0xFF0C0A09),
            SummaryExpenseLabel = c(0xFFFF637E), SummaryExpenseIcon = c(0xFFFF637E), SummaryIncomeLabel = c(0xFF00D492), SummaryIncomeIcon = c(0xFF00D492),
            SummaryValue = c(0xFFF8FAFC),
            BannerBg = c(0x1AFE9A00), BannerBorder = c(0x4CFE9A00), BannerIcon = c(0xFFFFB900), BannerText = c(0xFFFFD230),
            FilterIdleBg = c(0xFF252A32), FilterIdleBorder = Color(0x17FFFFFF), FilterIdleText = c(0xFF94A3B8),
            FilterAll = Filter(c(0xFFFE9A00), c(0xFF0C0A09)), FilterExpense = Filter(c(0xFFFF2056), c(0xFFFFFFFF)),
            FilterIncome = Filter(c(0xFF00BC7D), c(0xFF0C0A09)), FilterTransfer = Filter(c(0xFF00A6F4), c(0xFFFFFFFF)),
            FilterPaused = Filter(c(0xFF44403B), c(0xFFF8FAFC)),
            CardDueBorder = c(0x66FE9A00), CardPausedBorder = Color(0x17FFFFFF),
            PausedChipBg = c(0xFF44403B), PausedChipBorder = Color(0x17FFFFFF), PausedChipText = c(0xFFCBD5E1),
            DueBoxBg = c(0xFF2C323B), DueBoxBorder = Color(0x17FFFFFF), DueLabel = c(0xFFCBD5E1), DueIcon = c(0xFFFFB900),
            DueDate = c(0xFFF8FAFC), DueDateOverdue = c(0xFFFFB900), DueChipBg = c(0x33FE9A00), DueChipText = c(0xFFFFB900),
            FooterLine = c(0xFF39414D),
            RegisterBg = c(0x3300BC7D), RegisterBorder = c(0x6600BC7D), RegisterIcon = c(0xFF5EE9B5), RegisterText = c(0xFF5EE9B5),
            IconButton = c(0xFF94A3B8), PlayIcon = c(0xFF00D492), TrashBg = Color.Transparent, TrashIcon = c(0xFF94A3B8),
            BankMarkBg = c(0xFFD9EEF7), BankMarkBorder = c(0x7394A3B8),
            EmptyIconBg = c(0xFF2C323B), EmptyIcon = c(0xFF94A3B8), EmptyTitle = c(0xFFCBD5E1), EmptyBody = c(0xFF64748B),
            EmptyButtonBg = c(0xFFFE9A00), EmptyButtonText = c(0xFF0C0A09), EmptyDashedBorder = Color(0x17FFFFFF),
            InfoBg = c(0x1A00A6F4), InfoBorder = c(0x3300A6F4), InfoIcon = c(0xFF00BCFF), InfoText = c(0xFF74D4FF),
            Grip = c(0xFF57534D), ShortcutTrash = c(0xFFFF637E), ShortcutTrashBg = Color.Transparent,
            ToggleOnBg = c(0xFF10B981), ToggleOnBorder = c(0xFF34D399), ToggleOnKnob = c(0xFF101214),
            ToggleOffBg = c(0xFF374151), ToggleOffBorder = c(0xFF64748B), ToggleOffKnob = c(0xFF0B111A), ToggleOffKnobBorder = c(0xFF94A3B8),
            Expense = Kind(c(0x33FF2056), c(0x4CFF2056), c(0xFFFFA1AD), c(0x33FF2056), c(0xFFFFA1AD), c(0xFFFF637E)),
            Income = Kind(c(0x3300BC7D), c(0x4C00BC7D), c(0xFF5EE9B5), c(0x3300BC7D), c(0xFF5EE9B5), c(0xFF00D492)),
            Transfer = Kind(c(0x3300A6F4), c(0x4C00A6F4), c(0xFF74D4FF), c(0x3300A6F4), c(0xFF74D4FF), c(0xFF00BCFF)),
            Unknown = Kind(c(0xFF44403B), c(0xFF39414D), c(0xFFCBD5E1), c(0xFF44403B), c(0xFFCBD5E1), c(0xFFF8FAFC)),
            ShortcutExpense = Kind(c(0x26FF2056), c(0x40FF2056), c(0xFFFF637E), c(0x33FF2056), c(0xFFFFA1AD), c(0xFFFF637E)),
            ShortcutIncome = Kind(c(0x2600BC7D), c(0x4000BC7D), c(0xFF00D492), c(0x3300BC7D), c(0xFF5EE9B5), c(0xFF00D492)),
            ShortcutTransfer = Kind(c(0x2600A6F4), c(0x4000A6F4), c(0xFF00BCFF), c(0x3300A6F4), c(0xFF74D4FF), c(0xFF00BCFF)),
            // میانبر بی‌نوع (تصمیم صاحب پروژه): همان کهربایی ردیف‌ها با `amber-500/15`، `amber-500/25`، `amber-400`، `amber-500/20`، `amber-300`.
            ShortcutOther = Kind(c(0x26FE9A00), c(0x40FE9A00), c(0xFFFFB900), c(0x33FE9A00), c(0xFFFFD230), c(0xFFFFB900)),
        )

        val Light = RecurringPalette(
            Page = c(0xFFDFE8EE), Box = c(0xFFE1E8ED), Border = Color(0x1F0F2A3A), BackBg = c(0xFFE1E8ED), BackIcon = c(0xFF475569),
            Title = c(0xFF26343E), Muted = c(0xFF475569), Meta = c(0xFF3F4C60),
            TabActiveRecurring = c(0xFF79618F), TabActiveShortcuts = c(0xFFB48A35), TabActiveShortcutsText = c(0xFFFFFFFF), TabIdleText = c(0xFF475569),
            AddRecurringFrom = c(0xFFFE9A00), AddRecurringTo = c(0xFFE17100), AddRecurringText = c(0xFF0C0A09),
            AddShortcutBg = c(0xFF2B8A73), AddShortcutText = c(0xFFFFFFFF),
            SummaryExpenseLabel = c(0xFF911B32), SummaryExpenseIcon = c(0xFFC91C36), SummaryIncomeLabel = c(0xFF065337), SummaryIncomeIcon = c(0xFF007B40),
            SummaryValue = c(0xFF26343E),
            BannerBg = c(0xFFF5EFE0), BannerBorder = c(0xFFD9C28C), BannerIcon = c(0xFF986F14), BannerText = c(0xFF614C1D),
            FilterIdleBg = c(0xFFF1F5F9), FilterIdleBorder = Color(0x1F0F2A3A), FilterIdleText = c(0xFF475569),
            FilterAll = Filter(c(0xFFB48A35), c(0xFFFFFFFF)), FilterExpense = Filter(c(0xFFC75C6C), c(0xFFFFFFFF)),
            FilterIncome = Filter(c(0xFF2B8A73), c(0xFFFFFFFF)), FilterTransfer = Filter(c(0xFF5C90AC), c(0xFFFFFFFF)),
            FilterPaused = Filter(c(0xFF0F172A), c(0xFFFFFFFF)),
            CardDueBorder = c(0x66FE9A00), CardPausedBorder = Color(0x1F0F2A3A),
            PausedChipBg = c(0xFFF8FAFC), PausedChipBorder = Color(0x1F0F2A3A), PausedChipText = c(0xFF475569),
            DueBoxBg = c(0xFFD5E0E6), DueBoxBorder = Color(0x1F0F2A3A), DueLabel = c(0xFF394659), DueIcon = c(0xFF986F14),
            DueDate = c(0xFF26343E), DueDateOverdue = c(0xFF54431F), DueChipBg = c(0xFFF5EFE0), DueChipText = c(0xFF614C1D),
            FooterLine = c(0xFFC8D5DE),
            RegisterBg = c(0xFFE3F1EB), RegisterBorder = c(0xFF9BCFBA), RegisterIcon = c(0xFF167257), RegisterText = c(0xFF14574A),
            IconButton = c(0xFF475569), PlayIcon = c(0xFF007B40), TrashBg = c(0xFFF7E8E9), TrashIcon = c(0xFFB23A4B),
            BankMarkBg = c(0xFFE1F5FE), BankMarkBorder = c(0x5994A3B8),
            EmptyIconBg = c(0xFFD5E0E6), EmptyIcon = c(0xFF475569), EmptyTitle = c(0xFF475569), EmptyBody = c(0xFF3F4A5A),
            EmptyButtonBg = c(0xFFB48A35), EmptyButtonText = c(0xFFFFFFFF), EmptyDashedBorder = Color(0x1F0F2A3A),
            InfoBg = c(0xFFE8F1F6), InfoBorder = c(0xFFB6CCD9), InfoIcon = c(0xFF2E6786), InfoText = c(0xFF26536F),
            Grip = c(0xFFA8B5BF), ShortcutTrash = c(0xFFB23A4B), ShortcutTrashBg = c(0xFFF7E8E9),
            ToggleOnBg = c(0xFF059669), ToggleOnBorder = c(0xFF047857), ToggleOnKnob = c(0xFFD9E3E9),
            ToggleOffBg = c(0xFFCBD5E1), ToggleOffBorder = c(0xFF94A3B8), ToggleOffKnob = c(0xFFFFFFFF), ToggleOffKnobBorder = c(0xFF64748B),
            Expense = Kind(c(0xFFF7E8E9), c(0xFFE2B4BA), c(0xFFB23A4B), c(0xFFF7E8E9), c(0xFF813041), c(0xFF911B32)),
            Income = Kind(c(0xFFE3F1EB), c(0xFF9BCFBA), c(0xFF167257), c(0xFFE3F1EB), c(0xFF14574A), c(0xFF065337)),
            Transfer = Kind(c(0xFFE8F1F6), c(0xFFB6CCD9), c(0xFF2E6786), c(0xFFE8F1F6), c(0xFF26536F), c(0xFF254F6A)),
            Unknown = Kind(c(0xFFF8FAFC), c(0xFFC8D5DE), c(0xFF475569), c(0xFFF8FAFC), c(0xFF475569), c(0xFF26343E)),
            ShortcutExpense = Kind(c(0xFFF7E8E9), c(0xFFE2B4BA), c(0xFFB23A4B), c(0xFFF7E8E9), c(0xFF813041), c(0xFFB23A4B)),
            ShortcutIncome = Kind(c(0xFFE3F1EB), c(0xFF9BCFBA), c(0xFF167257), c(0xFFE3F1EB), c(0xFF14574A), c(0xFF167257)),
            ShortcutTransfer = Kind(c(0xFFE8F1F6), c(0xFFB6CCD9), c(0xFF2E6786), c(0xFFE8F1F6), c(0xFF26536F), c(0xFF2E6786)),
            // کهربایی تم روشن (`pg`) مثل بنر و نشان «سررسید شده» همین صفحه.
            ShortcutOther = Kind(c(0xFFF5EFE0), c(0xFFD9C28C), c(0xFF986F14), c(0xFFF5EFE0), c(0xFF614C1D), c(0xFF986F14)),
        )

        /** قاعدهٔ `pg`: فقط `light` روشن است. */
        fun forTheme(raw: String?): RecurringPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
