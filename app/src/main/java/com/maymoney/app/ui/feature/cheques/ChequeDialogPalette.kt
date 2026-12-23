package com.maymoney.app.ui.feature.cheques

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌های پنجره‌های کنش چک (فاز C، برش C-4) از computed style مرجع WebView (`docs/references/phaseC/cheque-*-{dark,light}.txt`،
 * `tools/reference-capture/screens/cheques-actions.cjs`). در تم روشن WebView وزن بیشتر متن‌های پررنگ را ۵۰۰ می‌کند ([strong]).
 */
data class ChequeDialogPalette(
    val isLight: Boolean,
    // پنجرهٔ وسط (`bg-black/80` پاس و وضعیت).
    val Scrim: Color,
    val Card: Color,
    val CardBorder: Color,
    val Title: Color,
    val Divider: Color,
    val CloseText: Color,
    val CloseBg: Color,
    // پنجرهٔ پاس.
    val PassTitle: Color,
    val PassIcon: Color,
    val Question: Color,
    val Rose: Color,
    val InfoBg: Color,
    val InfoBorder: Color,
    val InfoLabel: Color,
    val InfoAmount: Color,
    val InfoValue: Color,
    val InfoBank: Color,
    val ConfirmBg: Color,
    val ConfirmText: Color,
    val CancelBg: Color,
    val CancelText: Color,
    // ردیف تاریخ وصول 142.
    val SettleBg: Color,
    val SettleBorder: Color,
    val SettleIcon: Color,
    val SettleLabel: Color,
    val SettleBadge: Color,
    val DateBg: Color,
    val DateBorder: Color,
    val DateIcon: Color,
    val DateText: Color,
    val StepBg: Color,
    val StepIcon: Color,
    // «وضعیت چک N».
    val StatusIcon: Color,
    val StatusListBg: Color,
    val StatusListBorder: Color,
    val StatusRowBg: Color,
    val StatusRowText: Color,
    val StatusRowDivider: Color,
    // 144.
    val PageBg: Color,
    val ReturnTitle: Color,
    val ReturnInfoText: Color,
    val CancelOptionBg: Color,
    val CancelOptionBorder: Color,
    val CancelOptionText: Color,
    val PayOptionBg: Color,
    val PayOptionBorder: Color,
    val PayOptionText: Color,
    val OptionSub: Color,
    val Note: Color,
    val FieldLabel: Color,
    val Optional: Color,
    val RemainingBg: Color,
    val RemainingText: Color,
    val InputBg: Color,
    val InputBorder: Color,
    val InputText: Color,
    val AccountBg: Color,
    val AccountBorder: Color,
    val AccountText: Color,
    val AccountIconBg: Color,
    val AccountIconBorder: Color,
    val ChevronIcon: Color,
    val NotesBg: Color,
    val NotesBorder: Color,
    val Placeholder: Color,
    val AttachSectionBg: Color,
    val AttachSectionBorder: Color,
    val AttachIcon: Color,
    val AttachTitle: Color,
    val SaveBg: Color,
    val Error: Color,
    // پیام قفل 143.
    val LockBg: Color,
    val LockBorder: Color,
    val LockText: Color,
    // پنجرهٔ `confirm` 004.
    val HnScrim: Color,
    val HnCard: Color,
    val HnText: Color,
) {
    /** `font-bold` (۷۰۰)؛ تم روشن WebView ۵۰۰. */
    val strong: FontWeight get() = if (isLight) FontWeight.Medium else FontWeight.Bold

    /** `font-black` (۹۰۰)؛ تم روشن WebView ۵۰۰. */
    val black: FontWeight get() = if (isLight) FontWeight.Medium else FontWeight.Black

    companion object {
        val Dark = ChequeDialogPalette(
            isLight = false,
            Scrim = Color(0x73020817), Card = Color(0xFF181B20), CardBorder = Color(0xFF39414D), Title = Color(0xFFF8FAFC),
            Divider = Color(0xFF39414D), CloseText = Color(0xFF94A3B8), CloseBg = Color(0xFF252A32),
            PassTitle = Color(0xFFFF637E), PassIcon = Color(0xFF00D492), Question = Color(0xFFE5E7EB), Rose = Color(0xFFFF637E),
            InfoBg = Color(0xFF252A32), InfoBorder = Color(0xFF46515F), InfoLabel = Color(0xFF94A3B8), InfoAmount = Color(0xFFFF637E),
            InfoValue = Color(0xFFE5E7EB), InfoBank = Color(0xFF00D492), ConfirmBg = Color(0xFF00BC7D), ConfirmText = Color(0xFF0C0A09),
            CancelBg = Color(0xFF252A32), CancelText = Color(0xFFCBD5E1),
            SettleBg = Color(0x0F10B981), SettleBorder = Color(0x4710B981), SettleIcon = Color(0xFF00D492), SettleLabel = Color(0xFFB8CEC7),
            SettleBadge = Color(0xFFF8FAFC), DateBg = Color(0xFF20242B), DateBorder = Color(0xFF39414D), DateIcon = Color(0xFF94A3B8),
            DateText = Color(0xFFF8FAFC), StepBg = Color(0xFF252A32), StepIcon = Color(0xFFCBD5E1),
            StatusIcon = Color(0xFFFFB900), StatusListBg = Color(0xFF101214), StatusListBorder = Color(0xFF39414D),
            StatusRowBg = Color(0xFF252A32), StatusRowText = Color(0xFFCBD5E1), StatusRowDivider = Color(0x99292524),
            PageBg = Color(0xFF181B20), ReturnTitle = Color(0xFFFFA1AD), ReturnInfoText = Color(0xFFF8FAFC),
            CancelOptionBg = Color(0x1AFF2056), CancelOptionBorder = Color(0x4DFF2056), CancelOptionText = Color(0xFFFFCCD3),
            PayOptionBg = Color(0x1A00A6F4), PayOptionBorder = Color(0x4D00A6F4), PayOptionText = Color(0xFFB8E6FE),
            OptionSub = Color(0xFF94A3B8), Note = Color(0xFF64748B), FieldLabel = Color(0xFFCBD5E1), Optional = Color(0xFF64748B),
            RemainingBg = Color(0xFF252A32), RemainingText = Color(0xFFCBD5E1), InputBg = Color(0xFF181B20), InputBorder = Color(0xFF39414D),
            InputText = Color(0xFFF8FAFC), AccountBg = Color(0xFF20242B), AccountBorder = Color(0xFF39414D), AccountText = Color(0xFFF8FAFC),
            AccountIconBg = Color(0xFF252A32), AccountIconBorder = Color(0xFF39414D), ChevronIcon = Color(0xFF94A3B8),
            NotesBg = Color(0xFF252A32), NotesBorder = Color(0xFF46515F), Placeholder = Color(0xFF64748B),
            AttachSectionBg = Color(0xFF20242B), AttachSectionBorder = Color(0xFF3F4A57), AttachIcon = Color(0xFF00D492),
            AttachTitle = Color(0xFFE5E7EB), SaveBg = Color(0xFF009966), Error = Color(0xFFFF637E),
            LockBg = Color(0xFF181B20), LockBorder = Color(0x4DFE9A00), LockText = Color(0xFFFEE685),
            HnScrim = Color(0xFF181B20), HnCard = Color(0xFF1F2937), HnText = Color(0xFFF3F4F6),
        )

        val Light = ChequeDialogPalette(
            isLight = true,
            Scrim = Color(0x990F172A), Card = Color(0xFFEEF3F6), CardBorder = Color(0xFFC8D5DE), Title = Color(0xFF26343E),
            Divider = Color(0xFFC8D5DE), CloseText = Color(0xFF475569), CloseBg = Color(0xFFF1F5F9),
            PassTitle = Color(0xFF9B1B33), PassIcon = Color(0xFF007B40), Question = Color(0xFF475569), Rose = Color(0xFF9B1B33),
            InfoBg = Color(0xFFE1E8ED), InfoBorder = Color(0xFFC8D5DE), InfoLabel = Color(0xFF475569), InfoAmount = Color(0xFF911B32),
            InfoValue = Color(0xFF475569), InfoBank = Color(0xFF065337), ConfirmBg = Color(0xFF2B8A73), ConfirmText = Color(0xFFFFFFFF),
            CancelBg = Color(0xFFE1E8ED), CancelText = Color(0xFF475569),
            SettleBg = Color(0x0F10B981), SettleBorder = Color(0x4710B981), SettleIcon = Color(0xFF007B40), SettleLabel = Color(0xFF055D39),
            SettleBadge = Color(0xFF0F172A), DateBg = Color(0xFFEEF3F6), DateBorder = Color(0xFFC8D5DE), DateIcon = Color(0xFF475569),
            DateText = Color(0xFF26343E), StepBg = Color(0xFFF1F5F9), StepIcon = Color(0xFF475569),
            StatusIcon = Color(0xFF986F14), StatusListBg = Color(0xFFF1F5F9), StatusListBorder = Color(0xFFC8D5DE),
            StatusRowBg = Color(0xFFE1E8ED), StatusRowText = Color(0xFF3F4C60), StatusRowDivider = Color(0xFFD5E0EA),
            PageBg = Color(0xFFFFFFFF), ReturnTitle = Color(0xFFAD1B34), ReturnInfoText = Color(0xFF1E293B),
            CancelOptionBg = Color(0xFFF7E8E9), CancelOptionBorder = Color(0xFFE2B4BA), CancelOptionText = Color(0xFF813041),
            PayOptionBg = Color(0xFFE8F1F6), PayOptionBorder = Color(0xFFB6CCD9), PayOptionText = Color(0xFF26536F),
            OptionSub = Color(0xFF3F4B5C), Note = Color(0xFF4B5767), FieldLabel = Color(0xFF4B5A68), Optional = Color(0xFF4B5767),
            RemainingBg = Color(0xFFE1E8ED), RemainingText = Color(0xFF3C4959), InputBg = Color(0xFFF8FAFB), InputBorder = Color(0xFFC3D1DB),
            InputText = Color(0xFF17212B), AccountBg = Color(0xFFFFFFFF), AccountBorder = Color(0xFFE2E8F0), AccountText = Color(0xFF26343E),
            AccountIconBg = Color(0xFFE1E8ED), AccountIconBorder = Color(0xFFC8D5DE), ChevronIcon = Color(0xFF667684),
            NotesBg = Color(0xFFE1E8ED), NotesBorder = Color(0xFFC8D5DE), Placeholder = Color(0xFF64748B),
            AttachSectionBg = Color(0xFFE6EDF1), AttachSectionBorder = Color(0xFFC8D5DE), AttachIcon = Color(0xFF01763F),
            AttachTitle = Color(0xFF374650), SaveBg = Color(0xFF277C68), Error = Color(0xFF9B1B33),
            LockBg = Color(0xFFEEF3F6), LockBorder = Color(0xFFFDE68A), LockText = Color(0xFF0F172A),
            HnScrim = Color(0xFFFFFFFF), HnCard = Color(0xFFFFFFFF), HnText = Color(0xFF1F2937),
        )

        fun forTheme(raw: String?): ChequeDialogPalette = if (raw == "light") Light else Dark
    }
}
