package com.maymoney.app.ui.feature.addtransaction

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها و وزن‌های فرم ثبت سند در دو تم، از جفت computed style تیره/روشن همان DOM فرم «پرداخت» WebView (Chromium،
 * ۳۹۳px؛ تم روشن با `hesabno:theme = "light"` و اسکریپت 901). چون یک رنگ تیره در تم روشن بسته به نقش به چند رنگ
 * می‌رسد، نقش‌ها جدا شده‌اند (مثلاً [InputBg] زمینهٔ مبلغ و [FieldBg] دکمهٔ انتخاب حساب).
 */
class AddTransactionPalette(
    val Main: Color,
    val Header: Color,
    val HeaderBorder: Color,
    val Title: Color,
    /** متن مقدار مبلغ‌ها (`input` مبلغ و کارمزد). */
    val AmountText: Color,
    val Muted: Color,
    /** برچسب‌های کم‌رنگ پررنگ‌شده در روشن (زبانهٔ غیرفعال، «مبلغ تراکنش»، دکمهٔ پیوست، گزینه‌های بیشتر). */
    val MutedLabel: Color,
    val Placeholder: Color,
    /** «(اختیاری)». */
    val Optional: Color,
    /** placeholder شرح و فلش ردیف حساب. */
    val Faint: Color,
    val Soft: Color,
    val Label: Color,
    val ButtonBg: Color,
    val Panel: Color,
    val PanelBorder: Color,
    val DateBg: Color,
    val DateBorder: Color,
    val InputBg: Color,
    val InputBorder: Color,
    /** زمینهٔ دکمهٔ انتخاب حساب. */
    val FieldBg: Color,
    val FeeInputBorder: Color,
    /** خط بالای بخش «مبلغ کارمزد» (`border-stone-700/40`). */
    val FeeDivider: Color,
    val MethodBorder: Color,
    val MethodActive: Color,
    val MethodActiveText: Color,
    val Disabled: Color,
    val MoreBg: Color,
    val AttachBg: Color,
    val AttachButtonBg: Color,
    val ToggleOff: Color,
    val ToggleOffBorder: Color,
    val ToggleOn: Color,
    val ToggleOnBorder: Color,
    val Knob: Color,
    val KnobBorder: Color,
    val KnobOn: Color,
    val BadgeText: Color,
    val BadgeBg: Color,
    val BadgeBorder: Color,
    val FeeIcon: Color,
    /**
     * خطاهای درون‌فیلد پس از «ثبت» (`gt` در 067 + 054–056 `040-settings-and-validation.css`): متن خطا ([InlineError])، قاب
     * بخش مبلغ ([AmountErrorBorder] و حلقهٔ ۱px بیرونی [AmountErrorRing]، `ring-rose-500/40`) و قاب دکمهٔ انتخاب حساب
     * ([FieldErrorBorder] و حلقهٔ [FieldErrorRing]، `ring-rose-500/30`). در تیره `border-rose-*` با قاب لایهٔ ظاهر پوشانده شده و
     * فقط حلقه دیده می‌شود؛ در روشن قاب صورتی است و بخش مبلغ حلقه ندارد.
     */
    val InlineError: Color,
    val AmountErrorBorder: Color,
    val AmountErrorRing: Color,
    val FieldErrorBorder: Color,
    val FieldErrorRing: Color,
    /** آیکون‌های زمردی گیرهٔ پیوست و «گزینه‌ها و امکانات بیشتر» (`text-emerald-400`). */
    val AttachIcon: Color,
    /** متن «انتخاب تصویر» (تیره `text-stone-200` ۷۰۰، روشن ۵۰۰). */
    val AttachButtonText: Color,
    /** متن «گزینه‌ها و امکانات بیشتر» (`text-stone-300`). */
    val MoreText: Color,
    private val solidExpense: Color,
    private val solidIncome: Color,
    private val solidTransfer: Color,
    private val onSolidIncome: Color,
    private val accentExpense: Color,
    private val accentIncome: Color,
    private val accentTransfer: Color,
    /** وزن برچسب زبانهٔ فعال و دکمهٔ ثبت (تیره ۹۰۰، روشن ۵۰۰). */
    val StrongWeight: FontWeight,
    /** وزن برچسب‌های پررنگ کم‌رنگ (تیره ۷۰۰، روشن ۵۰۰). */
    val LabelWeight: FontWeight,
    /** وزن زیرعنوان سربرگ و placeholder ردیف حساب (تیره ۴۰۰، روشن ۵۰۰). */
    val PlainWeight: FontWeight,
) {
    /** رنگ پُر نوع سند (زبانهٔ فعال و دکمهٔ ثبت: `btnClass`). */
    fun solid(type: String): Color = when (type) {
        "income" -> solidIncome
        "transfer" -> solidTransfer
        else -> solidExpense
    }

    /** رنگ متن/آیکون روی رنگ پُر (درآمد تیره: `text-stone-950`). */
    fun onSolid(type: String): Color = if (type == "income") onSolidIncome else Color.White

    /** رنگ متن نوع (`color`). */
    fun accent(type: String): Color = when (type) {
        "income" -> accentIncome
        "transfer" -> accentTransfer
        else -> accentExpense
    }

    /** UI-M5: تم روشن (برای سطح کارت‌ها با [com.maymoney.app.ui.feature.home.softCard]). */
    val isLight: Boolean get() = this === Light

    companion object {
        val Dark = AddTransactionPalette(
            Main = Color(0xFF0B111A), Header = Color(0xFF181B20), HeaderBorder = Color(0x17FFFFFF),
            Title = Color(0xFFF8FAFC), AmountText = Color(0xFFF8FAFC), Muted = Color(0xFF94A3B8), MutedLabel = Color(0xFF94A3B8),
            Placeholder = Color(0xFF64748B), Optional = Color(0xFF64748B), Faint = Color(0xFF64748B),
            Soft = Color(0xFFCBD5E1), Label = Color(0xFFE5E7EB), ButtonBg = Color(0xFF252A32), Panel = Color(0xFF252A32),
            PanelBorder = Color(0x17FFFFFF), DateBg = Color(0xFF20242B), DateBorder = Color(0x17FFFFFF),
            InputBg = Color(0xFF181B20), InputBorder = Color(0x17FFFFFF), FieldBg = Color(0xFF181B20), FeeInputBorder = Color(0x17FFFFFF), FeeDivider = Color(0xFF39414D),
            MethodBorder = Color(0x17FFFFFF), MethodActive = Color(0xFF44403B), MethodActiveText = Color(0xFFF8FAFC),
            Disabled = Color(0xFF57534D), MoreBg = Color(0xFF2C323B), AttachBg = Color(0xFF20242B), AttachButtonBg = Color(0xFF252A32),
            ToggleOff = Color(0xFF374151), ToggleOffBorder = Color(0xFF64748B), ToggleOn = Color(0xFF00BC7D),
            ToggleOnBorder = Color(0xFF00BC7D), Knob = Color(0xFF0B111A), KnobBorder = Color(0xFF94A3B8), KnobOn = Color(0xFF0B111A),
            BadgeText = Color(0xFFFFD230), BadgeBg = Color(0x26FE9A00), BadgeBorder = Color(0x4DFE9A00), FeeIcon = Color(0xFFFFB900),
            InlineError = Color(0xFFFDA4AF), AmountErrorBorder = Color(0xFF46515F), AmountErrorRing = Color(0x66FF2056),
            FieldErrorBorder = Color(0xFF39414D), FieldErrorRing = Color(0x4DFF2056),
            AttachIcon = Color(0xFF00D492), AttachButtonText = Color(0xFFE5E7EB), MoreText = Color(0xFFCBD5E1),
            solidExpense = Color(0xFFFF2056), solidIncome = Color(0xFF00BC7D), solidTransfer = Color(0xFF00A6F4),
            onSolidIncome = Color(0xFF0C0A09),
            accentExpense = Color(0xFFFF637E), accentIncome = Color(0xFF00D492), accentTransfer = Color(0xFF00BCFF),
            StrongWeight = FontWeight.Black, LabelWeight = FontWeight.Bold, PlainWeight = FontWeight.Normal,
        )

        val Light = AddTransactionPalette(
            Main = Color(0xFFDFE8EE), Header = Color(0xFFEEF3F6), HeaderBorder = Color(0x1F0F2A3A),
            Title = Color(0xFF26343E), AmountText = Color(0xFF17212B), Muted = Color(0xFF475569), MutedLabel = Color(0xFF3F4C60),
            Placeholder = Color(0xFF455060), Optional = Color(0xFF3F4A5A), Faint = Color(0xFF8796A3),
            Soft = Color(0xFF475569), Label = Color(0xFF475569), ButtonBg = Color(0xFFF1F5F9), Panel = Color(0xFFE1E8ED),
            PanelBorder = Color(0x1F0F2A3A), DateBg = Color(0xFFEEF3F6), DateBorder = Color(0x1F0F2A3A),
            InputBg = Color(0xFFF8FAFB), InputBorder = Color(0x1F0F2A3A), FieldBg = Color(0xFFEEF3F6), FeeInputBorder = Color(0x1F0F2A3A), FeeDivider = Color(0xFFC8D5DE),
            MethodBorder = Color(0x1F0F2A3A), MethodActive = Color(0xFF0F172A), MethodActiveText = Color(0xFFFFFFFF),
            Disabled = Color(0xFFA8B5BF), MoreBg = Color(0xFFE1E8ED), AttachBg = Color(0xFFE6EDF1), AttachButtonBg = Color(0xFFE1E8ED),
            ToggleOff = Color(0xFFCBD5E1), ToggleOffBorder = Color(0xFF94A3B8), ToggleOn = Color(0xFF059669),
            ToggleOnBorder = Color(0xFF047857), Knob = Color(0xFFFFFFFF), KnobBorder = Color(0xFF64748B), KnobOn = Color(0xFFD9E3E9),
            BadgeText = Color(0xFF614C1D), BadgeBg = Color(0xFFF5EFE0), BadgeBorder = Color(0xFFD9C28C), FeeIcon = Color(0xFF986F14),
            InlineError = Color(0xFFB42318), AmountErrorBorder = Color(0xFFE2B4BA), AmountErrorRing = Color(0x00000000),
            FieldErrorBorder = Color(0xFFE2B4BA), FieldErrorRing = Color(0x4DFF2056),
            AttachIcon = Color(0xFF007B40), AttachButtonText = Color(0xFF3F4C60), MoreText = Color(0xFF3F4C60),
            solidExpense = Color(0xFFC75C6C), solidIncome = Color(0xFF2B8A73), solidTransfer = Color(0xFF5C90AC),
            onSolidIncome = Color(0xFFFFFFFF),
            accentExpense = Color(0xFFC91C36), accentIncome = Color(0xFF007B40), accentTransfer = Color(0xFF2E6786),
            StrongWeight = FontWeight.Medium, LabelWeight = FontWeight.Medium, PlainWeight = FontWeight.Medium,
        )

        /** قاعدهٔ `pg`: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): AddTransactionPalette = if (raw == "light") Light else Dark
    }
}
