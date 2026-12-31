package com.maymoney.app.ui.feature.payambank

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های نماهای نوشتنی «پیامبانک هوشمند» (فاز C، C-4b): زبانهٔ «پردازش و تست پیامک»، زبانهٔ «الگوهای پیامک»، فرم الگو، برگهٔ
 * «انتخاب بانک» و پنجرهٔ `confirm` 004؛ از computed style مرجع موبایل `docs/references/phaseC/payambank-*` (تیره/روشن، oklch/oklab
 * تیلویند به sRGB با `tools/reference-capture/lib/colors.cjs`).
 */
class PayambankWritePalette(
    val Card: Color, val CardBorder: Color, val Title: Color, val Muted: Color, val Label: Color,
    val SkyBg: Color, val SkyBorder: Color, val SkyText: Color, val SkyIcon: Color,
    val TextArea: Color, val TextAreaBorder: Color, val TextAreaText: Color, val Placeholder: Color,
    val Outline: Color, val OutlineText: Color,
    val ChipBg: Color, val ChipBorder: Color, val ChipText: Color,
    val ResultBg: Color, val ResultBorder: Color, val ToggleBg: Color, val ToggleIdle: Color,
    val IncomeBg: Color, val IncomeBorder: Color, val IncomeText: Color,
    val ExpenseBg: Color, val ExpenseBorder: Color, val ExpenseText: Color,
    val Value: Color, val MatchBg: Color, val MatchBorder: Color, val MatchText: Color, val MatchStrong: Color, val MatchIcon: Color,
    val NeutralButtonBg: Color, val NeutralButtonText: Color, val Primary: Color,
    val AmberBg: Color, val AmberBorder: Color, val AmberTitle: Color, val AmberBody: Color, val AmberButton: Color,
    val PurpleIconBg: Color, val PurpleIcon: Color, val PurpleButton: Color, val PurpleBorder: Color, val PurpleDot: Color,
    val Field: Color, val FieldBorder: Color, val FieldText: Color, val Select: Color, val SelectBorder: Color,
    val BankButton: Color, val BankButtonBorder: Color, val BankButtonText: Color,
    val Star: Color, val Invalid: Color, val InvalidBg: Color,
    val Keyword: Color, val IncomeWord: Color, val ExpenseWord: Color, val Trash: Color, val SampleBg: Color, val SampleText: Color,
    val MarkBg: Color, val MarkBorder: Color,
    val Page: Color, val PickerRow: Color, val PickerText: Color, val PickerLogoBorder: Color, val PickerInput: Color, val PickerInputBorder: Color,
    val HnScrim: Color, val HnCard: Color, val HnText: Color,
    /** وزن متن‌های معمولی: تم روشن WebView متن‌ها را ۵۰۰ می‌کند (لایهٔ رنگ روشن). */
    val light: Boolean,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = PayambankWritePalette(
            Card = Color(0xFF181B20), CardBorder = Color(0x17FFFFFF), Title = Color(0xFFF8FAFC), Muted = Color(0xFF94A3B8), Label = Color(0xFFCBD5E1),
            SkyBg = Color(0x2600A6F4), SkyBorder = Color(0x4D00A6F4), SkyText = Color(0xFF00BCFF), SkyIcon = Color(0xFF00BCFF),
            TextArea = Color(0xFF101214), TextAreaBorder = Color(0x17FFFFFF), TextAreaText = Color(0xFFF8FAFC), Placeholder = Color(0xFF64748B),
            Outline = Color(0xFFF8FAFC), OutlineText = Color(0xFFF8FAFC),
            ChipBg = Color(0xFF2C323B), ChipBorder = Color(0x17FFFFFF), ChipText = Color(0xFFCBD5E1),
            ResultBg = Color(0xFF101214), ResultBorder = Color(0x4D00A6F4), ToggleBg = Color(0xFF181B20), ToggleIdle = Color(0xFF94A3B8),
            IncomeBg = Color(0x3300BC7D), IncomeBorder = Color(0x6600BC7D), IncomeText = Color(0xFF00D492),
            ExpenseBg = Color(0x33FF2056), ExpenseBorder = Color(0x66FF2056), ExpenseText = Color(0xFFFF637E),
            Value = Color(0xFFF8FAFC), MatchBg = Color(0x1A00A6F4), MatchBorder = Color(0x3300A6F4), MatchText = Color(0xFFB8E6FE),
            MatchStrong = Color(0xFFFFFFFF), MatchIcon = Color(0xFF00BCFF),
            NeutralButtonBg = Color(0xFF2C323B), NeutralButtonText = Color(0xFFE5E7EB), Primary = Color(0xFF0084D1),
            AmberBg = Color(0x1AFE9A00), AmberBorder = Color(0x4DFE9A00), AmberTitle = Color(0xFFFFD230), AmberBody = Color(0xE6FEE685),
            AmberButton = Color(0xFFE17100),
            PurpleIconBg = Color(0x26AD46FF), PurpleIcon = Color(0xFFC27AFF), PurpleButton = Color(0xFF9810FA), PurpleBorder = Color(0x66AD46FF),
            PurpleDot = Color(0xFFC27AFF),
            Field = Color(0xFF181B20), FieldBorder = Color(0x17FFFFFF), FieldText = Color(0xFFF8FAFC),
            Select = Color(0xFF101214), SelectBorder = Color(0x17FFFFFF),
            BankButton = Color(0xFF252A32), BankButtonBorder = Color(0x17FFFFFF), BankButtonText = Color(0xFFF8FAFC),
            Star = Color(0xFFFF637E), Invalid = Color(0xCCFF2056), InvalidBg = Color(0x0DFF2056),
            Keyword = Color(0xFFE5E7EB), IncomeWord = Color(0xFF00D492), ExpenseWord = Color(0xFFFF637E), Trash = Color(0xFF64748B),
            SampleBg = Color(0xFF101214), SampleText = Color(0xFF94A3B8),
            MarkBg = Color(0xFFD9EEF7), MarkBorder = Color(0x7394A3B8),
            Page = Color(0xFF181B20), PickerRow = Color(0xFF252A32), PickerText = Color(0xFFF8FAFC), PickerLogoBorder = Color(0x17FFFFFF),
            PickerInput = Color(0xFF181B20), PickerInputBorder = Color(0x17FFFFFF),
            HnScrim = Color(0xFF181B20), HnCard = Color(0xFF1F2937), HnText = Color(0xFFF3F4F6),
            light = false,
        )

        val Light = PayambankWritePalette(
            Card = Color(0xFFEEF3F6), CardBorder = Color(0x1F0F2A3A), Title = Color(0xFF26343E), Muted = Color(0xFF475569), Label = Color(0xFF475569),
            SkyBg = Color(0xFFE8F1F6), SkyBorder = Color(0xFFB6CCD9), SkyText = Color(0xFF26536F), SkyIcon = Color(0xFF2E6786),
            TextArea = Color(0xFFD9E3E9), TextAreaBorder = Color(0x1F0F2A3A), TextAreaText = Color(0xFF26343E), Placeholder = Color(0xFF64748B),
            Outline = Color(0xFF0F172A), OutlineText = Color(0xFF0F172A),
            ChipBg = Color(0xFFE1E8ED), ChipBorder = Color(0x1F0F2A3A), ChipText = Color(0xFF475569),
            ResultBg = Color(0xFFD9E3E9), ResultBorder = Color(0xFFBAE6FD), ToggleBg = Color(0xFFEEF3F6), ToggleIdle = Color(0xFF445266),
            IncomeBg = Color(0xFFE3F1EB), IncomeBorder = Color(0xFF9BCFBA), IncomeText = Color(0xFF14574A),
            ExpenseBg = Color(0xFFF7E8E9), ExpenseBorder = Color(0xFFE2B4BA), ExpenseText = Color(0xFF813041),
            Value = Color(0xFF26343E), MatchBg = Color(0xFFE8F1F6), MatchBorder = Color(0xFFB6CCD9), MatchText = Color(0xFF26536F),
            MatchStrong = Color(0xFF3F4555), MatchIcon = Color(0xFF2E6786),
            NeutralButtonBg = Color(0xFFE1E8ED), NeutralButtonText = Color(0xFF475569), Primary = Color(0xFF0084D1),
            AmberBg = Color(0xFFF5EFE0), AmberBorder = Color(0xFFD9C28C), AmberTitle = Color(0xFF614C1D), AmberBody = Color(0xFF4B4B41),
            AmberButton = Color(0xFFE17100),
            PurpleIconBg = Color(0xFFEEEAF4), PurpleIcon = Color(0xFF695085), PurpleButton = Color(0xFF79618F), PurpleBorder = Color(0x66AD46FF),
            PurpleDot = Color(0xFFC27AFF),
            Field = Color(0xFFF8FAFB), FieldBorder = Color(0x1F0F2A3A), FieldText = Color(0xFF17212B),
            Select = Color(0xFFD9E3E9), SelectBorder = Color(0x1F0F2A3A),
            BankButton = Color(0xFFE1E8ED), BankButtonBorder = Color(0x1F0F2A3A), BankButtonText = Color(0xFF26343E),
            Star = Color(0xFF9B1B33), Invalid = Color(0xCCFF2056), InvalidBg = Color(0x0DFF2056),
            Keyword = Color(0xFF475569), IncomeWord = Color(0xFF055D39), ExpenseWord = Color(0xFF9B1B33), Trash = Color(0xFF8796A3),
            SampleBg = Color(0xFFD9E3E9), SampleText = Color(0xFF475569),
            MarkBg = Color(0xFFE1F5FE), MarkBorder = Color(0x5994A3B8),
            Page = Color(0xFFEEF3F6), PickerRow = Color(0xFFF1F5F9), PickerText = Color(0xFF26343E), PickerLogoBorder = Color(0x1F0F2A3A),
            PickerInput = Color(0xFFF8FAFB), PickerInputBorder = Color(0x1F0F2A3A),
            HnScrim = Color(0xFFFFFFFF), HnCard = Color(0xFFFFFFFF), HnText = Color(0xFF1F2937),
            light = true,
        )

        fun forTheme(raw: String?): PayambankWritePalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
