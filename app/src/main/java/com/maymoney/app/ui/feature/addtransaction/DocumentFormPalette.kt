package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color

/**
 * رنگ‌های بخش‌های فاز C (C-2) فرم سند: سند مرکب و جعبهٔ «تراز حسابداری سند»، «سند اصلاحی» و پنل «برگشت وجه»، پیوست و
 * «گزینه‌ها و امکانات بیشتر». تیره از کلاس‌های تیل‌ویند همان DOM (`emerald-*`، `amber-*`، `rose-*`، stone بازنگاشت‌شدهٔ WebView)؛
 * روشن هم‌خانوادهٔ رنگ‌های روشن [AddTransactionPalette] (اسکریپت 901) و با مرجع روشن سنجیده می‌شود.
 */
class DocumentFormPalette(
    /** `text-emerald-300`/`400` (نشان «تراز شد»، «کاملاً تراز»، متن پیوست). */
    val Emerald: Color,
    /** `border-emerald-500/40` جعبهٔ تراز. */
    val EmeraldBorder: Color,
    /** `bg-emerald-500/20` و `border-emerald-500/30` نشان. */
    val EmeraldBadgeBg: Color,
    val EmeraldBadgeBorder: Color,
    /** `border-emerald-500/20` کارت «همیشه در حالت گزینه‌های بیشتر». */
    val EmeraldSoftBorder: Color,
    /** `text-amber-300`/`400`. */
    val Amber: Color,
    val AmberIcon: Color,
    val AmberBorder: Color,
    val AmberBadgeBg: Color,
    val AmberBadgeBorder: Color,
    /** جعبهٔ «سند اصلاحی» (`bg-amber-500/10`، `border-amber-500/25`). */
    val NoticeBg: Color,
    val NoticeBorder: Color,
    /** نقطهٔ عنوان بخش (`bg-amber-400/80`). */
    val Dot: Color,
    /** دکمهٔ ثبت سند اصلاحی (`bg-amber-500 text-stone-950`). */
    val AmberSolid: Color,
    val OnAmber: Color,
    /** نشان «عطف به سند #» (`rose-500/15`، `rose-500/30`، `text-rose-300`). */
    val RoseBadgeBg: Color,
    val RoseBadgeBorder: Color,
    val Rose: Color,
    /** دکمهٔ «حذف» پیش‌نمایش (`bg-rose-500/10`، `border-rose-500/20`، `text-rose-400`). */
    val RoseButtonBg: Color,
    val RoseButtonBorder: Color,
    val RoseText: Color,
    /** زمینهٔ ردیف‌های مرکب و فیلدها (`bg-stone-900/90`). */
    val RowBg: Color,
    /** دکمهٔ حساب و مبلغ ردیف (`bg-stone-800`، `border-stone-700`). */
    val FieldBg: Color,
    val FieldBorder: Color,
    /** جعبهٔ تراز و پیوست (`bg-stone-850/90`). */
    val DeepPanel: Color,
    /** خط جداکنندهٔ جعبهٔ تراز، پیوست و برگه‌ها (`border-stone-800`). */
    val Divider: Color,
    /** خط زیر سربرگ بخش‌های سند مرکب (`border-stone-700/50`). */
    val SectionDivider: Color,
    /** ورودی مبلغ ردیف مرکب (`input` با `bg-stone-800` که CSS فرم آن را `stone-900` می‌کند). */
    val AmountBg: Color,
    val AmountBorder: Color,
    /** قاب ورودی «شرح کلی سند» (`border-stone-700/60`). */
    val DescriptionBorder: Color,
    /** متن دکمه‌های خط‌چین «افزودن …» (`text-stone-300`). */
    val AddText: Color,
    /** برگه‌های انتخاب پروژه/عضو (`bg-stone-800`، `border-stone-700`، فهرست `bg-stone-900`). */
    val Sheet: Color,
    val SheetBorder: Color,
    val ListBg: Color,
    /** قاب فهرست برگه و فاصلهٔ درونی آن (CSS روشن `padding: 4px`). */
    val ListBorder: Color,
    val ListPadding: Float,
    /** زمینهٔ ردیف‌های فهرست، خط میان ردیف‌ها (`divide-stone-800`، روشن بی‌خط) و جعبهٔ «هنوز … تعریف نشده است.» (`hesabno-catalog-empty`، 087). */
    val OptionRowBg: Color,
    val OptionDivider: Color,
    val EmptyBg: Color,
    val EmptyBorder: Color,
    val EmptyText: Color,
    /** پردهٔ برگه (`bg-black/75` که `hesabno-overlay-motion` آن را `rgba(2,8,23,.45)` / روشن `rgba(15,23,42,.6)` می‌کند). */
    val Scrim: Color,
    /** پنل برگشت وجه (`bg-stone-800/60`، مات در WebView) و ورودی مبلغ آن (`bg-stone-950`/`border-stone-600` که CSS فرم `stone-900`/`stone-700` می‌کند). */
    val RefundPanel: Color,
    val RefundInput: Color,
    val RefundInputBorder: Color,
    /** دکمهٔ «ثبت برگشت وجه» (`bg-emerald-500 text-stone-950`). */
    val EmeraldSolid: Color,
    val OnEmerald: Color,
    /** نمای تمام‌صفحهٔ تصویر (`bg-black/85`، سربرگ `bg-stone-950/80`). */
    val ViewerScrim: Color,
    val ViewerHeader: Color,
) {
    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = DocumentFormPalette(
            Emerald = Color(0xFF5EE9B5), EmeraldBorder = Color(0x6600BC7D), EmeraldBadgeBg = Color(0x3300BC7D),
            EmeraldBadgeBorder = Color(0x4D00BC7D), EmeraldSoftBorder = Color(0x3300BC7D),
            Amber = Color(0xFFFFD230), AmberIcon = Color(0xFFFFB900), AmberBorder = Color(0x66FE9A00), AmberBadgeBg = Color(0x33FE9A00),
            AmberBadgeBorder = Color(0x4DFE9A00), NoticeBg = Color(0x1AFE9A00), NoticeBorder = Color(0x40FE9A00), Dot = Color(0xCCFFB900),
            AmberSolid = Color(0xFFFE9A00), OnAmber = Color(0xFF0C0A09),
            RoseBadgeBg = Color(0x26FF2056), RoseBadgeBorder = Color(0x4DFF2056), Rose = Color(0xFFFDA4AF),
            RoseButtonBg = Color(0x1AFF2056), RoseButtonBorder = Color(0x33FF2056), RoseText = Color(0xFFFF637E),
            RowBg = Color(0xFF181B20), FieldBg = Color(0xFF252A32), FieldBorder = Color(0x17FFFFFF), DeepPanel = Color(0xFF20242B),
            Divider = Color(0xFF39414D), SectionDivider = Color(0xFF3F4A57), AmountBg = Color(0xFF181B20), AmountBorder = Color(0x17FFFFFF),
            DescriptionBorder = Color(0x17FFFFFF), AddText = Color(0xFFCBD5E1), Sheet = Color(0xFF252A32), SheetBorder = Color(0x17FFFFFF), ListBg = Color(0xFF202833),
            ListBorder = Color(0x17FFFFFF), ListPadding = 0f, OptionRowBg = Color(0xFF252A32), OptionDivider = Color(0xFF292524),
            EmptyBg = Color(0x00000000), EmptyBorder = Color(0x00000000), EmptyText = Color(0xFF94A3B8),
            Scrim = Color(0x73020817), RefundPanel = Color(0xFF252A32), RefundInput = Color(0xFF181B20), RefundInputBorder = Color(0x17FFFFFF),
            EmeraldSolid = Color(0xFF00BC7D), OnEmerald = Color(0xFF0C0A09), ViewerScrim = Color(0xD9000000), ViewerHeader = Color(0xCC0B111A),
        )

        val Light = DocumentFormPalette(
            Emerald = Color(0xFF007B40), EmeraldBorder = Color(0x662B8A73), EmeraldBadgeBg = Color(0x262B8A73),
            EmeraldBadgeBorder = Color(0x4D2B8A73), EmeraldSoftBorder = Color(0x332B8A73),
            Amber = Color(0xFF614C1D), AmberIcon = Color(0xFF986F14), AmberBorder = Color(0xFFD9C28C), AmberBadgeBg = Color(0xFFF5EFE0),
            AmberBadgeBorder = Color(0xFFD9C28C), NoticeBg = Color(0xFFF5EFE0), NoticeBorder = Color(0xFFD9C28C), Dot = Color(0xCCFFB900),
            AmberSolid = Color(0xFFC08A2C), OnAmber = Color(0xFFFFFFFF),
            RoseBadgeBg = Color(0xFFF6E3E6), RoseBadgeBorder = Color(0xFFE2B4BA), Rose = Color(0xFFB42318),
            RoseButtonBg = Color(0xFFF6E3E6), RoseButtonBorder = Color(0xFFE2B4BA), RoseText = Color(0xFFC91C36),
            RowBg = Color(0xFFEEF3F6), FieldBg = Color(0xFFE1E8ED), FieldBorder = Color(0x1F0F2A3A), DeepPanel = Color(0xFFE6EDF1),
            Divider = Color(0xFFC8D5DE), SectionDivider = Color(0xFFC8D5DE), AmountBg = Color(0xFFF8FAFB), AmountBorder = Color(0x1F0F2A3A),
            DescriptionBorder = Color(0x1F0F2A3A), AddText = Color(0xFF445266), Sheet = Color(0xFFEEF3F6), SheetBorder = Color(0x1F0F2A3A), ListBg = Color(0xFFE3EDF2),
            ListBorder = Color(0x1F0F2A3A), ListPadding = 4f, OptionRowBg = Color(0xFFF8FBFD), OptionDivider = Color(0x00000000),
            EmptyBg = Color(0xFFF8FBFD), EmptyBorder = Color(0x1F0F2A3A), EmptyText = Color(0xFF4B566A),
            Scrim = Color(0x990F172A), RefundPanel = Color(0xFFE1E8ED), RefundInput = Color(0xFFF8FAFB), RefundInputBorder = Color(0x1F0F2A3A),
            EmeraldSolid = Color(0xFF2B8A73), OnEmerald = Color(0xFFFFFFFF), ViewerScrim = Color(0xD9000000), ViewerHeader = Color(0xFFEEF3F6),
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): DocumentFormPalette = if (raw == "light") Light else Dark
    }
}
