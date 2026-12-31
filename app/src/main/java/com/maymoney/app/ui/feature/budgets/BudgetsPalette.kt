package com.maymoney.app.ui.feature.budgets

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.maymoney.app.domain.model.BudgetStatusLevel

/**
 * رنگ‌های صفحهٔ «بودجه‌بندی هوشمند» (۵k) در دو تم، از computed style تیره/روشن DOM WebView (Chromium ۳۹۳px، مرجع
 * `work/ref-5k/colors-budget*.txt`؛ oklch/oklab تیلویند به sRGB). [level] رنگ‌های سطح مصرف (`ae`).
 */
class BudgetsPalette(
    val dark: Boolean,
    val Page: Color,
    val Title: Color,
    val BackBg: Color,
    val BackBorder: Color,
    val BackIcon: Color,
    val AddText: Color,
    val BoxBg: Color,
    val BoxBorder: Color,
    val Sky: Color,
    val Label: Color,
    val Muted: Color,
    val ModelBg: Color,
    val ModelBorder: Color,
    val ModelIcon: Color,
    val ModelText: Color,
    val HeroBg: Color?,
    val HeroBorder: Color,
    val Glow: Color,
    val SkyBoxBg: Color,
    val SkyBoxBorder: Color,
    val Spent: Color,
    val Remaining: Color,
    val HeroTrack: Color,
    val DailyBg: Color,
    val DailyText: Color,
    val DailyIcon: Color,
    val DailyValue: Color,
    val LimitText: Color,
    val Usage: Color,
    val CardTrack: Color,
    val RollBg: Color,
    val RollText: Color,
    val RollBorder: Color,
    val FooterBorder: Color,
    val ExpenseBg: Color,
    val ExpenseBorder: Color,
    val ExpenseIcon: Color,
    val ExpenseText: Color,
    val IconButton: Color,
    val TrashBg: Color?,
    val TrashIcon: Color,
    val EmptyIconBg: Color,
    val EmptyTitle: Color,
    val EmptyBody: Color,
    val EmptyButtonBg: Color,
    val EmptyButtonBorder: Color?,
    private val levels: Map<BudgetStatusLevel, LevelColors>,
    /** وزن متن «سقف هزینه روزانه برای …» (روشن ۵۰۰ در dump مرجع؛ پهنای آن شکستن سطر را تعیین می‌کند، C-6). */
    val DailyWeight: FontWeight = FontWeight.Normal,
) {
    /** رنگ‌های یک سطح: نشان (زمینه/حاشیه/متن)، نوار و متن «مانده». */
    class LevelColors(val chipBg: Color, val chipBorder: Color, val chipText: Color, val bar: Color, val text: Color)

    fun level(level: BudgetStatusLevel): LevelColors = levels.getValue(level)

    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */

    val isLight: Boolean get() = this === Light


    companion object {
        val Dark = BudgetsPalette(
            dark = true,
            Page = Color(0xFF0B111A), Title = Color(0xFFF8FAFC),
            BackBg = Color(0xFF252A32), BackBorder = Color(0x17FFFFFF), BackIcon = Color(0xFFCBD5E1),
            AddText = Color.White,
            BoxBg = Color(0xFF252A32), BoxBorder = Color(0x17FFFFFF),
            Sky = Color(0xFF00BCFF), Label = Color(0xFFCBD5E1), Muted = Color(0xFF94A3B8),
            ModelBg = Color(0x33AD46FF), ModelBorder = Color(0x4DAD46FF), ModelIcon = Color(0xFFDAB2FF), ModelText = Color(0xFFDAB2FF),
            HeroBg = null, HeroBorder = Color(0x17FFFFFF), Glow = Color(0x1A00A6F4),
            SkyBoxBg = Color(0x3300A6F4), SkyBoxBorder = Color(0x4D00A6F4),
            Spent = Color(0xFFFF637E), Remaining = Color(0xFF00D492), HeroTrack = Color(0xCC44403B),
            DailyBg = Color(0xFF2C323B), DailyText = Color(0xFFCBD5E1), DailyIcon = Color(0xFF00D492), DailyValue = Color(0xFF00D492),
            LimitText = Color(0xFFE5E7EB), Usage = Color(0xFF94A3B8), CardTrack = Color(0xFF44403B),
            RollBg = Color(0xFF2C323B), RollText = Color(0xFF00BCFF), RollBorder = Color(0x17FFFFFF),
            FooterBorder = Color(0x17FFFFFF),
            ExpenseBg = Color(0x26FF2056), ExpenseBorder = Color(0x4DFF2056), ExpenseIcon = Color(0xFFFFA1AD), ExpenseText = Color(0xFFFFA1AD),
            IconButton = Color(0xFF94A3B8), TrashBg = null, TrashIcon = Color(0xFF94A3B8),
            EmptyIconBg = Color(0xFF2C323B), EmptyTitle = Color(0xFFCBD5E1), EmptyBody = Color(0xFF64748B),
            EmptyButtonBg = Color(0xFF00A6F4), EmptyButtonBorder = null,
            levels = mapOf(
                BudgetStatusLevel.SAFE to LevelColors(Color(0x1A00BC7D), Color(0x3300BC7D), Color(0xFF00D492), Color(0xFF00BC7D), Color(0xFF00D492)),
                BudgetStatusLevel.MANAGE to LevelColors(Color(0x1AFE9A00), Color(0x33FE9A00), Color(0xFFFFB900), Color(0xFFFE9A00), Color(0xFFFFB900)),
                BudgetStatusLevel.NEAR_LIMIT to LevelColors(Color(0x1AFF2056), Color(0x33FF2056), Color(0xFFFF637E), Color(0xFFFF2056), Color(0xFFFF637E)),
                BudgetStatusLevel.OVER to LevelColors(Color(0x33FB2C36), Color(0x66FB2C36), Color(0xFFFFA2A2), Color(0xFFFB2C36), Color(0xFFFF6467)),
            ),
        )

        val Light = BudgetsPalette(
            dark = false,
            Page = Color(0xFFDFE8EE), Title = Color(0xFF26343E),
            BackBg = Color(0xFFE1E8ED), BackBorder = Color(0x1F0F2A3A), BackIcon = Color(0xFF475569),
            AddText = Color(0xFF0C0A09),
            BoxBg = Color(0xFFE1E8ED), BoxBorder = Color(0x1F0F2A3A),
            Sky = Color(0xFF2E6786), Label = Color(0xFF475569), Muted = Color(0xFF475569),
            ModelBg = Color(0xFFEEEAF4), ModelBorder = Color(0xFFC9BADB), ModelIcon = Color(0xFF695085), ModelText = Color(0xFF574573),
            HeroBg = Color.White, HeroBorder = Color(0x1F0F2A3A), Glow = Color(0xFFE8F1F6),
            SkyBoxBg = Color(0xFFE8F1F6), SkyBoxBorder = Color(0xFFB6CCD9),
            Spent = Color(0xFFAD1B34), Remaining = Color(0xFF04623B), HeroTrack = Color(0xCC44403B),
            DailyBg = Color(0xFFD5E0E6), DailyText = Color(0xFF394659), DailyIcon = Color(0xFF007B40), DailyValue = Color(0xFF074E36),
            LimitText = Color(0xFF475569), Usage = Color(0xFF3F4C60), CardTrack = Color(0xFFF8FAFC),
            RollBg = Color(0xFFD5E0E6), RollText = Color(0xFF224761), RollBorder = Color(0x1F0F2A3A),
            FooterBorder = Color(0x1F0F2A3A),
            ExpenseBg = Color(0xFFF7E8E9), ExpenseBorder = Color(0xFFE2B4BA), ExpenseIcon = Color(0xFFB23A4B), ExpenseText = Color(0xFF813041),
            IconButton = Color(0xFF475569), TrashBg = Color(0xFFF7E8E9), TrashIcon = Color(0xFFB23A4B),
            EmptyIconBg = Color(0xFFD5E0E6), EmptyTitle = Color(0xFF475569), EmptyBody = Color(0xFF3F4A5A),
            EmptyButtonBg = Color(0xFF5C90AC), EmptyButtonBorder = Color(0xFF4F829D),
            levels = mapOf(
                BudgetStatusLevel.SAFE to LevelColors(Color(0xFFE3F1EB), Color(0xFF9BCFBA), Color(0xFF14574A), Color(0xFF2B8A73), Color(0xFF065337)),
                BudgetStatusLevel.MANAGE to LevelColors(Color(0xFFF5EFE0), Color(0xFFD9C28C), Color(0xFF614C1D), Color(0xFFB48A35), Color(0xFF5A471E)),
                BudgetStatusLevel.NEAR_LIMIT to LevelColors(Color(0xFFF7E8E9), Color(0xFFE2B4BA), Color(0xFF813041), Color(0xFFC75C6C), Color(0xFF911B32)),
                BudgetStatusLevel.OVER to LevelColors(Color(0x33FB2C36), Color(0x66FB2C36), Color(0xFF57414E), Color(0xFFFB2C36), Color(0xFF6F3642)),
            ),
            DailyWeight = FontWeight.Medium,
        )

        /** قاعدهٔ تم همهٔ صفحه‌ها: فقط `"light"` روشن است. */
        fun forTheme(raw: String?): BudgetsPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark
    }
}
