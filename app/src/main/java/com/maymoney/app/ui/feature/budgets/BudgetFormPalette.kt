package com.maymoney.app.ui.feature.budgets

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های فرم «تعریف/ویرایش بودجه‌بندی» (`Dq`)، ردیف «کل هزینه‌ها» انتخابگر (`specialOption` در `Mr`) و پنجرهٔ «مدل استاندارد
 * بودجه ۵۰-۳۰-۲۰» (فاز C، C-6) در دو تم، از computed style مرجع موبایل WebView (`tools/reference-capture/screens/budgets-actions.cjs`:
 * `budget-form-*`, `budget-model-dialog`؛ oklch تیلویند با `lib/colors.cjs` به sRGB). رنگ‌های `<input type=range>` و
 * `<input type=checkbox>` (`accent-sky-500`) از پیکسل همان عکس‌ها.
 */
class BudgetFormPalette(
    val dark: Boolean,
    /** نوار ۷٫۵ بالای لایه (`hesabno-fullpage-layer`) و زمینهٔ بیرون فرم. */
    val Layer: Color,
    val FormBg: Color,
    val HeaderBg: Color,
    val Divider: Color,
    val IconBoxBg: Color,
    val IconBoxBorder: Color,
    val IconBoxIcon: Color,
    val Title: Color,
    val Subtitle: Color,
    val CloseBg: Color,
    val CloseIcon: Color,
    val SuggestLabel: Color,
    val SuggestIcon: Color,
    val ChipBg: Color,
    val ChipBorder: Color,
    val ChipText: Color,
    val Label: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val Placeholder: Color,
    val InvalidRing: Color,
    val SelectorBg: Color,
    val SelectorBorder: Color,
    val SelectorName: Color,
    val SelectorPlaceholder: Color,
    val SelectorIconBg: Color,
    val SelectorTagBorder: Color,
    val SelectorPictureBorder: Color,
    val SelectorTag: Color,
    val Chevron: Color,
    val BoxBg: Color,
    val BoxBorder: Color,
    val PeriodHeader: Color,
    val SelectBg: Color,
    val SelectBorder: Color,
    val SelectText: Color,
    val AmberIcon: Color,
    val AmberValue: Color,
    val ThresholdLabel: Color,
    val Description: Color,
    val DescriptionNumber: Color,
    val RollTitle: Color,
    val RollDescription: Color,
    val CheckboxFill: Color,
    val CheckboxBorder: Color,
    val FooterBg: Color,
    val FooterBorder: Color,
    /** سایهٔ `shadow-lg shadow-sky-950/40` دکمهٔ ثبت فقط در تم روشن دیده می‌شود. */
    val ButtonShadow: Color?,
    /** وزن متن عادی (تم روشن 901 متن ۴۰۰ را ۵۰۰ می‌کند). */
    val PlainWeight: FontWeight,
    // ردیف «کل هزینه‌ها» انتخابگر.
    val SpecialBg: Color,
    val SpecialBorder: Color,
    val SpecialIconBg: Color,
    val SpecialLabel: Color,
    val SpecialDescription: Color,
    val SpecialCheckBg: Color,
    val SpecialCheck: Color,
    val SpecialIdleBg: Color,
    val SpecialIdleBorder: Color,
    val SpecialIdleLabel: Color,
    // پنجرهٔ مدل ۵۰-۳۰-۲۰.
    val Scrim: Color,
    val DialogBg: Color,
    val DialogBorder: Color,
    val DialogIcon: Color,
    val DialogTitle: Color,
    val DialogText: Color,
    val RowBg: Color,
    val RowBorder: Color,
    val RowText: Color,
    val Needs: Color,
    val Wants: Color,
    val Savings: Color,
    val CancelBg: Color,
    val CancelText: Color,
    val ApplyBg: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        /** رنگ‌های ثابت `<input type=range/checkbox>` با `accent-sky-500` (Chromium). */
        val Accent = Color(0xFF00A6F4)
        val TrackOff = Color(0xFF3B3B3B)
        val TrackBorder = Color(0xFF858585)
        val CheckMark = Color(0xFF3B3B3B)
        val ButtonFrom = Color(0xFF00A6F4)
        val ButtonTo = Color(0xFF0084D1)

        val Dark = BudgetFormPalette(
            dark = true,
            Layer = Color(0xFF121519), FormBg = Color(0xFF181B20), HeaderBg = Color(0xFF101214), Divider = Color(0xFF39414D),
            IconBoxBg = Color(0x3300A6F4), IconBoxBorder = Color(0x4D00A6F4), IconBoxIcon = Color(0xFF00BCFF),
            Title = Color(0xFFF8FAFC), Subtitle = Color(0xFF94A3B8), CloseBg = Color(0xFF252A32), CloseIcon = Color(0xFF94A3B8),
            SuggestLabel = Color(0xFF94A3B8), SuggestIcon = Color(0xFF00BCFF),
            ChipBg = Color(0xFF2C323B), ChipBorder = Color(0x17FFFFFF), ChipText = Color(0xFFCBD5E1),
            Label = Color(0xFFCBD5E1),
            InputBg = Color(0xFF181B20), InputBorder = Color(0x17FFFFFF), InputText = Color(0xFFF8FAFC), Placeholder = Color(0xFF64748B),
            InvalidRing = Color(0x59F43F5E),
            SelectorBg = Color(0xFF20242B), SelectorBorder = Color(0x17FFFFFF), SelectorName = Color(0xFFF8FAFC),
            SelectorPlaceholder = Color(0xFF64748B), SelectorIconBg = Color(0xFF252A32), SelectorTagBorder = Color(0x17FFFFFF),
            SelectorPictureBorder = Color(0x17FFFFFF), SelectorTag = Color(0xFF94A3B8), Chevron = Color(0xFF94A3B8),
            BoxBg = Color(0xFF252A32), BoxBorder = Color(0x17FFFFFF), PeriodHeader = Color(0xFF00BCFF),
            SelectBg = Color(0xFF252A32), SelectBorder = Color(0x17FFFFFF), SelectText = Color(0xFFF8FAFC),
            AmberIcon = Color(0xFFFFB900), AmberValue = Color(0xFFFFB900), ThresholdLabel = Color(0xFFCBD5E1),
            Description = Color(0xFF94A3B8), DescriptionNumber = Color(0xFF94A3B8),
            RollTitle = Color(0xFFE5E7EB), RollDescription = Color(0xFF94A3B8),
            CheckboxFill = Color(0xFF3B3B3B), CheckboxBorder = Color(0xFF636363),
            FooterBg = Color(0xFF1C1917), FooterBorder = Color(0x17FFFFFF), ButtonShadow = null,
            PlainWeight = FontWeight.Normal,
            SpecialBg = Color(0x3300A6F4), SpecialBorder = Color(0xFF00BCFF), SpecialIconBg = Color(0x9944403B),
            SpecialLabel = Color(0xFF74D4FF), SpecialDescription = Color(0xFF94A3B8), SpecialCheckBg = Color(0xFF00A6F4),
            SpecialCheck = Color(0xFF0C0A09),
            SpecialIdleBg = Color(0xE6292524), SpecialIdleBorder = Color(0xCC44403B), SpecialIdleLabel = Color(0xFF74D4FF),
            Scrim = Color(0x73020817), DialogBg = Color(0xFF20242B), DialogBorder = Color(0x17FFFFFF), DialogIcon = Color(0xFFC27AFF),
            DialogTitle = Color(0xFFF8FAFC), DialogText = Color(0xFFCBD5E1), RowBg = Color(0xFF252A32), RowBorder = Color(0x17FFFFFF),
            RowText = Color(0xFFCBD5E1), Needs = Color(0xFF00BCFF), Wants = Color(0xFFFFB900), Savings = Color(0xFF00D492),
            CancelBg = Color(0xFF2C323B), CancelText = Color(0xFFCBD5E1), ApplyBg = Color(0xFFAD46FF),
        )

        val Light = BudgetFormPalette(
            dark = false,
            Layer = Color(0xFFEEF3F6), FormBg = Color(0xFFEEF3F6), HeaderBg = Color(0xFFF1F5F9), Divider = Color(0xFFC8D5DE),
            IconBoxBg = Color(0xFFE8F1F6), IconBoxBorder = Color(0xFFB6CCD9), IconBoxIcon = Color(0xFF2E6786),
            Title = Color(0xFF26343E), Subtitle = Color(0xFF475569), CloseBg = Color(0xFFF1F5F9), CloseIcon = Color(0xFF475569),
            SuggestLabel = Color(0xFF475569), SuggestIcon = Color(0xFF2E6786),
            ChipBg = Color(0xFFE1E8ED), ChipBorder = Color(0x1F0F2A3A), ChipText = Color(0xFF475569),
            Label = Color(0xFF475569),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0x1F0F2A3A), InputText = Color(0xFF17212B), Placeholder = Color(0xFF8696A2),
            InvalidRing = Color(0x59F43F5E),
            SelectorBg = Color(0xFFEEF3F6), SelectorBorder = Color(0x1F0F2A3A), SelectorName = Color(0xFF26343E),
            SelectorPlaceholder = Color(0xFF64748B), SelectorIconBg = Color(0xFFE1E8ED), SelectorTagBorder = Color(0x1F0F2A3A),
            SelectorPictureBorder = Color(0x1F0F2A3A), SelectorTag = Color(0xFF475569), Chevron = Color(0xFF475569),
            BoxBg = Color(0xFFE1E8ED), BoxBorder = Color(0x1F0F2A3A), PeriodHeader = Color(0xFF254F6A),
            SelectBg = Color(0xFFE1E8ED), SelectBorder = Color(0x1F0F2A3A), SelectText = Color(0xFF26343E),
            AmberIcon = Color(0xFF986F14), AmberValue = Color(0xFF5A471E), ThresholdLabel = Color(0xFF475569),
            Description = Color(0xFF475569), DescriptionNumber = Color(0xFF3F4C60),
            RollTitle = Color(0xFF475569), RollDescription = Color(0xFF475569),
            CheckboxFill = Color(0xFFFFFFFF), CheckboxBorder = Color(0xFFB2B2B2),
            FooterBg = Color(0xFFEEF3F6), FooterBorder = Color(0x1F0F2A3A), ButtonShadow = Color(0x66082F49),
            PlainWeight = FontWeight.Medium,
            SpecialBg = Color(0xFFE8F1F6), SpecialBorder = Color(0xFFB6CCD9), SpecialIconBg = Color(0xFFE2E8F0),
            SpecialLabel = Color(0xFF26536F), SpecialDescription = Color(0xFF475569), SpecialCheckBg = Color(0xFF5C90AC),
            SpecialCheck = Color(0xFFFFFFFF),
            SpecialIdleBg = Color(0xFFE1E8ED), SpecialIdleBorder = Color(0x1F0F2A3A), SpecialIdleLabel = Color(0xFF26536F),
            Scrim = Color(0x990F172A), DialogBg = Color(0xFFE6EDF1), DialogBorder = Color(0x1F0F2A3A), DialogIcon = Color(0xFF695085),
            DialogTitle = Color(0xFF26343E), DialogText = Color(0xFF475569), RowBg = Color(0xFFE1E8ED), RowBorder = Color(0x1F0F2A3A),
            RowText = Color(0xFF1E293B), Needs = Color(0xFF254F6A), Wants = Color(0xFF5A471E), Savings = Color(0xFF065337),
            CancelBg = Color(0xFFD5E0E6), CancelText = Color(0xFF475569), ApplyBg = Color(0xFF79618F),
        )

        /** قاعدهٔ تم همهٔ صفحه‌ها: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): BudgetFormPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
