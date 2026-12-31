package com.maymoney.app.ui.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight

/**
 * رنگ‌ها (و چند وزن قلم) صفحهٔ خانه در دو تم WebView، از computed style صفحهٔ واقعی در Chromium
 * (۳۹۳×۸۷۳، seed ثابت؛ oklch/oklab تیلویند به sRGB تبدیل شده‌اند).
 *
 * تم با همان تنظیم WebView انتخاب می‌شود: `hesabno:theme` برابر "light" یعنی روشن، هر مقدار دیگر یا نبودش تیره.
 * مقادیر تم روشن، رنگ نهایی پس از اسکریپت 901 (اصلاح کنتراست متن) هستند؛ به همین دلیل یک کلاس Tailwind در
 * دو جای مختلف گاهی دو رنگ کمی متفاوت دارد (مثلاً `text-stone-400` روی کارت و روی زمینهٔ تیره‌تر).
 * تم روشن در WebView چند وزن قلم را هم عوض می‌کند (مثلاً عنوان کارت‌های ثابت ۹۰۰ → ۵۰۰ و متن‌های بدون کلاس ۵۰۰).
 */
class HomePalette private constructor(val isLight: Boolean) {
    private fun pick(dark: Long, light: Long) = Color(if (isLight) light else dark)
    private fun pick(dark: Color, light: Color) = if (isLight) light else dark
    private fun weight(dark: FontWeight, light: FontWeight) = if (isLight) light else dark

    // پایه.
    val ShellBackground = pick(0xFF181B20, 0xFFEDF2F5)
    val HeaderBackground = pick(0xFF181B20, 0xFFEEF3F6)
    val HeaderBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val MainBackground = pick(0xFF0B111A, 0xFFDFE8EE)
    val Chip = pick(0xFF252A32, 0xFFE1E8ED)
    val Border = pick(0xFF39414D, 0xFFC8D5DE)
    val TextPrimary = pick(0xFFF8FAFC, 0xFF26343E)
    val TextSecondary = pick(0xFFCBD5E1, 0xFF475569)
    val TextMuted = pick(0xFF94A3B8, 0xFF475569)
    val TextFaint = pick(0xFF64748B, 0xFF8796A3)
    val White = Color(0xFFFFFFFF)
    val IconOnSolid = pick(0xFF0C0A09, 0xFFFFFFFF)
    val Emerald600 = Color(0xFF009966)
    val Teal500 = Color(0xFF00BBA7)

    /** وزن متن‌هایی که کلاس وزن ندارند (span/p بی‌کلاس): در تم روشن WebView ۵۰۰ می‌شوند. */
    val InheritedWeight = weight(FontWeight.Normal, FontWeight.Medium)

    // سربرگ.
    val AvatarBadgeBg = pick(0xFF00BC7D, 0xFF2B8A73)
    val AvatarBadgeCheck = pick(0xFF1C1917, 0xFFFFFFFF)
    val AppSubtitle = pick(0xFF94A3B8, 0xFF435060)
    val HeaderButtonBg = pick(0xFF252A32, 0xFFF1F5F9)
    val HeaderButtonIcon = pick(0xFF94A3B8, 0xFF667684)
    val ThemeIcon = pick(0xFFFFB900, 0xFF986F14)

    // خوشامد و تاریخ.
    val GreetingText = pick(0xFF94A3B8, 0xFF3F4C60)
    val DateText = pick(0xFFF2D18A, 0xFF244B59)
    val DateToday = pick(0xFF94A3B8, 0xFF3F4C60)

    // hero (در تم روشن زمینهٔ سبز یکدست).
    val HeroGradient: List<Color> = if (isLight) {
        listOf(Color(0xFF2B806B), Color(0xFF2B806B), Color(0xFF2B806B))
    } else {
        listOf(Color(0xFF072126), Color(0xFF092D34), Color(0xFF072428))
    }
    val HeroBorder = pick(Teal500.copy(alpha = 0.35f), Color(0xFF6AB39B))
    val HeroLabel = pick(0xFFCBD5E1, 0xFFECFDF5)
    val HeroIncomeValue = pick(0xFFF8FAFC, 0xFFFFFFFF)
    val HeroIncomeCurrency = pick(0xFF94A3B8, 0xFFC5D4CE)
    val HeroIncomeCircle = pick(Color(0xFF00BC7D).copy(alpha = 0.2f), Color(0x38FFFFFF))
    val HeroIncomeCircleBorder = pick(Color(0xFF00BC7D).copy(alpha = 0.35f), Color(0x73FFFFFF))
    val HeroIncomeIcon = pick(0xFF00D492, 0xFFFFFFFF)
    val HeroExpenseValue = pick(0xFFFF637E, 0xFFFFF1F2)
    val HeroExpenseCurrency = pick(0xCCFFA1AD, 0xFFFFE4E6)
    val HeroExpenseCircle = pick(Color(0xFFFF2056).copy(alpha = 0.2f), Color(0xFFF4D8DC))
    val HeroExpenseCircleBorder = pick(Color(0xFFFF2056).copy(alpha = 0.35f), Color(0xFFD99AA4))
    val HeroExpenseIcon = pick(0xFFFF637E, 0xFFC84F61)
    val HeroDivider = pick(Teal500.copy(alpha = 0.35f), Color(0x66FFFFFF))
    val HeroBalanceCurrency = pick(0xCC5EE9B5, 0xFFA7D6C4)
    val HeroBalanceValue = White
    val HeroBalanceKind = pick(0xFF9AC8B6, 0xFFB9D9CB)

    // سه دکمهٔ ثبت.
    val ActionIncome = if (isLight) {
        HomeActionStyle(Color(0xFFE3F1EB), Color(0xFF9BCFBA), Color(0xFF10B981), Color(0xFF059669), Color.White, Color(0xFF167257))
    } else {
        HomeActionStyle(Color(0xFF00BC7D).copy(alpha = 0.1f), Color(0xFF00BC7D).copy(alpha = 0.25f), Color(0xFF00BC7D), Color(0xFF00BC7D), IconOnSolid, Color(0xFF00D492))
    }
    val ActionExpense = if (isLight) {
        HomeActionStyle(Color(0xFFF7E8E9), Color(0xFFE2B4BA), Color(0xFFF43F5E), Color(0xFFE11D48), Color.White, Color(0xFFB23A4B))
    } else {
        HomeActionStyle(Color(0xFFFF2056).copy(alpha = 0.1f), Color(0xFFFF2056).copy(alpha = 0.25f), Color(0xFFFF2056), Color(0xFFFF2056), IconOnSolid, Color(0xFFFF637E))
    }
    val ActionTransfer = if (isLight) {
        HomeActionStyle(Color(0xFFE8F1F6), Color(0xFFB6CCD9), Color(0xFF0EA5E9), Color(0xFF0284C7), Color.White, Color(0xFF2E6786))
    } else {
        HomeActionStyle(Color(0xFF00A6F4).copy(alpha = 0.1f), Color(0xFF00A6F4).copy(alpha = 0.25f), Color(0xFF00A6F4), Color(0xFF00A6F4), IconOnSolid, Color(0xFF00BCFF))
    }

    // کارت‌های ثابت «چک‌ها»/«پیامبانک» (استایل اسکریپت 090).
    val FixedCardStart = pick(0xFF14232B, 0xFFF5F9FB)
    val FixedCardEnd = pick(0xFF101A21, 0xFFE8EFF3)
    val FixedCardBorder = pick(0xFF2B414B, 0xFFBDCCD5)
    val FixedCardHeaderLine = pick(0x2994A3B8L, 0xFFCBD8E1)
    val FixedCardTitle = pick(0xFFE2EDF1, 0xFF263746)
    val FixedCardArrow = pick(0xFF91A8B3, 0xFF5B6E7C)
    val FixedCardLabel = pick(0xFFB8C8CF, 0xFF3E505F)
    val BadgeRoseBg = pick(0xFF7A3452, 0xFFF1DCE5)
    val BadgeRoseText = pick(0xFFFFD9E5, 0xFF71304F)
    val BadgeAmberBg = pick(0xFF8B571B, 0xFFF5E6C9)
    val BadgeAmberText = pick(0xFFFFE6B0, 0xFF60431F)
    val BadgeGreenBg = pick(0xFF176D59, 0xFFD6EEE6)
    val BadgeGreenText = pick(0xFFC4F7E4, 0xFF16534B)
    val FixedCardTitleWeight = weight(FontWeight.Black, FontWeight.Medium)
    val FixedCardLabelWeight = weight(FontWeight.Bold, FontWeight.Medium)

    // پوستهٔ ویجت‌ها (`Ji`).
    val WidgetSurface = pick(0xFF181B20, 0xFFEEF3F6)
    val WidgetMenuButton = pick(0xFF2C323B, 0xFFE2E8F0)
    val WidgetIconBorder = pick(0xFF46515F, 0xFFC8D5DE)
    /** فاز C (C-8b): «…» باز (`bg-stone-800 ring-1`؛ حلقهٔ ۱px به رنگ آیکون). */
    val WidgetMenuButtonOpen = pick(0xFF2C323B, 0xFFF1F5F9)

    // فاز C (C-8b): منوی «…» ویجت (`fc`). قاعدهٔ سراسری `[class*="bg-stone-800"]` کلاس `hover:bg-stone-800` «مدیریت» را هم می‌گیرد.
    val MenuBg = pick(0xFF181B20, 0xFFEEF3F6)
    val MenuBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val MenuDivider = pick(0xFF292524, 0xFFE2E8F0)
    val MenuManageBg = pick(0xFF252A32, 0xFFF8FBFD)
    val MenuManageText = pick(0xFFE5E7EB, 0xFF475569)
    val MenuManageIcon = pick(0xFFC27AFF, 0xFF695085)
    val MenuRemoveBg = pick(0x00000000, 0xFFF7E8E9)
    val MenuRemoveText = pick(0xFFFF637E, 0xFF813041)
    val MenuRemoveIcon = pick(0xFFFF637E, 0xFFC91C36)
    val MenuWeight = weight(FontWeight.Bold, FontWeight.Medium)

    // فاز C (C-8b): پیام کوتاه محلی خانه (`W`).
    val HomeToastBg = pick(0xFF181B20, 0xFFEEF3F6)
    val HomeToastBorder = pick(0xFF39414D, 0xFFC8D5DE)
    val HomeToastText = pick(0xFFE5E7EB, 0xFF445266)
    val HomeToastIcon = pick(0xFF00D492, 0xFF007B40)
    val HomeToastWeight = weight(FontWeight.Bold, FontWeight.Medium)
    val WidgetActionBg = pick(0xFF2C323B, 0xFFE1E8ED)
    val WidgetActionBorder = pick(0xFF596575, 0xFFC8D5DE)
    val WidgetActionWeight = weight(FontWeight.Bold, FontWeight.Medium)
    val BadgePlainBg = pick(0xFF181B20, 0xFFF1F5F9)
    val BadgeMutedBg = pick(Color(0x9944403B), Color(0xFFE2E8F0))
    /** آیکون زمردی روی مربع خاکستری عنوان (`text-emerald-400`). */
    val EmeraldStrong = pick(0xFF00D492, 0xFF007B40)

    // خانواده‌های رنگی.
    val Emerald = if (isLight) {
        HomeTone(Color(0xFF2B8A73), Color(0xFF167257), Color(0xFF14574A), Color(0xFF04623B), Color(0xFFE3F1EB), Color(0xFF9BCFBA))
    } else {
        HomeTone(Color(0xFF00BC7D), Color(0xFF00D492), Color(0xFF5EE9B5), Color(0xFF00D492))
    }
    val Rose = if (isLight) {
        HomeTone(Color(0xFFC75C6C), Color(0xFFB23A4B), Color(0xFF813041), Color(0xFFA41B34), Color(0xFFF7E8E9), Color(0xFFE2B4BA))
    } else {
        HomeTone(Color(0xFFFF2056), Color(0xFFFF637E), Color(0xFFFFA1AD), Color(0xFFFF637E))
    }
    val Sky = if (isLight) {
        HomeTone(Color(0xFF5C90AC), Color(0xFF2E6786), Color(0xFF26536F), Color(0xFF295B78), Color(0xFFE8F1F6), Color(0xFFB6CCD9))
    } else {
        HomeTone(Color(0xFF00A6F4), Color(0xFF00BCFF), Color(0xFF00BCFF), Color(0xFF00BCFF))
    }
    val Amber = if (isLight) {
        HomeTone(Color(0xFFB48A35), Color(0xFF986F14), Color(0xFF614C1D), Color(0xFF68501C), Color(0xFFF5EFE0), Color(0xFFD9C28C))
    } else {
        HomeTone(Color(0xFFFE9A00), Color(0xFFFFB900), Color(0xFFFFD230), Color(0xFFFFB900))
    }
    val Purple = if (isLight) {
        HomeTone(Color(0xFF79618F), Color(0xFF695085), Color(0xFF574573), Color(0xFF5C4777), Color(0xFFEEEAF4), Color(0xFFC9BADB))
    } else {
        HomeTone(Color(0xFFAD46FF), Color(0xFFC27AFF), Color(0xFFDAB2FF), Color(0xFFDAB2FF))
    }
    /** فیروزه‌ای (نمودار دایره‌ای): در تم روشن WebView هم تغییری نمی‌کند. */
    val Cyan = HomeTone(Color(0xFF00B8DB), Color(0xFF53EAFD), Color(0xFF53EAFD), Color(0xFF53EAFD))

    // نوار «طلب و بدهی اشخاص».
    val PeopleDivider = pick(0xFF2C323B, 0xFFD5E0E6)
    val PeopleReceivable = pick(0xFF5EE9B5, 0xFF055D39)
    val PeoplePayable = pick(0xFFFFA1AD, 0xFF9B1B33)
    /** فلش `group-hover` ردیف‌ها (اشخاص و بانک‌ها) که در تم روشن تیره‌تر از بقیهٔ فلش‌هاست. */
    val RowChevron = pick(0xFF64748B, 0xFF475569)

    // هزینه‌ها/درآمدهای امروز.
    val TodayEmptyText = pick(0xFF94A3B8, 0xFF3F4C60)
    val TodayRowBackground = pick(0xFF2C323B, 0xFFF8FBFD)
    /** `divide-stone-800/70` تیره؛ در تم روشن حاشیهٔ بالای ردیف بعدی. */
    val TodayDivider = pick(0xB3292524, 0xFFD5E0EA)

    // نمودارها.
    val BarsHeaderIcon = pick(0xFFFFD230, 0xFF986F14)
    val CategoryName = pick(0xFFE5E7EB, 0xFF475569)
    val TabActive = pick(0xFF9810FA, 0xFF79618F)
    val ModeTabInactiveText = pick(0xFF94A3B8, 0xFF445266)
    val ModeTabActiveWeight = weight(FontWeight.Black, FontWeight.Medium)
    val ModeTabInactiveWeight = weight(FontWeight.Bold, FontWeight.Medium)
    /** مسیر دایره (`stroke` ثابت SVG، در هر دو تم یکسان). */
    val DonutTrack = Color(0xFF292524)
    val DonutRow = pick(0xFF20242B, 0xFFF8FAFC)
    val DonutSelectedRow = pick(0xFF2C323B, 0xFFD5E0E6)
    val DonutCount = pick(0xFF64748B, 0xFF455060)
    val DonutSelectedPercent = pick(0xFFFFD230, 0xFF614C1D)

    // فهرست‌ها و جعبه‌های خالی.
    val EmptyStrongText = pick(0xFF94A3B8, 0xFF445266)
    val EmptySubText = pick(0xFF64748B, 0xFF455060)
    /** زمینهٔ ردیف بانک‌ها و آخرین تراکنش‌ها (`hover:bg-stone-850` با مقدار computed). */
    val ListRowBackground = pick(0xFF20242B, 0xFFF8FBFD)
    val ListDivider = pick(0xCC292524, 0xFFE2E8F0)
    val LoanIconBg = pick(0xFFFFFFFF, 0xFFEEEAF4)
    val LoanIconBorder = pick(0x7394A3B8L, 0xFFC9BADB)
    val RecentLogoBg = pick(0x1F94A3B8L, 0xFFFFFFFF)
    val RecentLogoBorder = pick(0x5294A3B8L, 0xFFCAD8DE)
    val BankMarkBg = pick(0xFFD9EEF7, 0xFFE1F5FE)
    val BankMarkBorder = pick(0x7394A3B8L, 0x5994A3B8L)
    val BankDefaultIcon = Color(0xFF0288D1)

    // دکمه‌های عنوان ویجت‌ها (متن پس از اصلاح کنتراست تیره‌تر از فلش است).
    val ShortcutsActionLabel = pick(0xFFFFB900, 0xFF5A471E)
    val RecurringActionLabel = pick(0xFFC27AFF, 0xFF53426E)
    val RecentActionLabel = pick(0xFF00D492, 0xFF065337)

    // نوار پایین. در تم روشن نوار و دکمه‌ها حاشیهٔ یک‌پیکسلی دارند (ارتفاع ۶۵ به‌جای ۶۲).
    val NavBackground = pick(0xFF181B20, 0xFFE7EFF5)
    val NavBorder = pick(0xFF39414D, 0xFFCBD8E2)
    val NavFramed = isLight
    val NavActiveBg = pick(Color(0xFF00BC7D).copy(alpha = 0.1f), Color(0xFFDCEFE7))
    val NavActiveBorder: Color? = if (isLight) Color(0xFF86BFA8) else null
    val NavActiveIcon = pick(0xFF00D492, 0xFF167257)
    val NavActiveLabel = pick(0xFF00D492, 0xFF14574A)
    val NavItemBg = pick(0xFF252A32, 0xFFF4F8FA)
    val NavItemBorder: Color? = if (isLight) Color(0xFFCBD8E1) else null
    val NavItemIcon = pick(0xFF94A3B8, 0xFF667684)
    val NavItemLabel = pick(0xFF94A3B8, 0xFF485565)

    // ── نمونهٔ طراحی ۲ (UI-M2، تأیید مالک ۲۰۲۶-۱۲-۳۰ ۲۲:۴۰؛ بیرون از هم‌ارزی WebView) ──
    /** D2: سطح کارت‌ها — سفید با سایهٔ بسیار نرم در روشن؛ در تیره یک پله روشن‌تر از صفحه با خط ۶٪ سفید (سایه در تیره دیده نمی‌شود). */
    // UI-M4 (بند ۱۱، گذر تم تیره): سطح کارت تیره یک پله روشن‌تر (#19202A به‌جای #161B22) تا روی زمینهٔ #0B111A بی حاشیهٔ سنگین جدا
    // دیده شود، خط ۹٪ سفید به‌جای ۶٪ و سایهٔ سیاه بسیار نرم (۲dp) که روی زمینه‌های روشن‌تر تیره (پوستهٔ #181B20/#20262D) هم لبه را نشان دهد.
    val CardSurface = pick(0xFF19202A, 0xFFFFFFFF)
    val CardStroke: Color? = if (isLight) null else Color(0x17FFFFFF)
    val CardShadow: Color = if (isLight) Color(0x2E0F2A3A) else Color(0x99000000)
    val CardElevationDp: Float = if (isLight) 5f else 2f
    /** جعبه‌های درون کارت (نوار اشخاص، حالت خالی). */
    val CardInset = pick(0xFF1E242D, 0xFFF3F6F9)

    /** UI-M4: جداکنندهٔ نازک و متن کم‌رنگ ردیف‌های «آخرین تراکنش‌ها» روی سطح کارت (دو تم). */
    val RecentDivider = pick(0x14FFFFFF, 0x140F2A3A)
    val RecentMuted = pick(0xFF8A97A8, 0xFF6B7886)

    /** D4/D5: مبلغ صفر کم‌رنگ؛ «ریال» کوچک‌تر و کم‌رنگ‌تر از عدد. */
    val AmountMuted = pick(0xFF5F6B7A, 0xFF9AA6B2)
    val EmptyIcon = pick(0xFF7A8796, 0xFF8C99A6)

    /** D6: چیپ آیکون عنوان ویجت‌ها — یک اندازه، یک شکل، زمینهٔ کم‌رنگ هم‌خانوادهٔ آیکون. */
    val IconChipAlpha: Float = if (isLight) 0.12f else 0.16f

    /** D7: اسکلت بارگذاری. */
    val SkeletonBase = pick(0xFF1C222A, 0xFFE7EDF2)
    val SkeletonHighlight = pick(0xFF29313B, 0xFFF7F9FB)

    /** D3: کارت «موجودی کل» حس کارت بانکی — گرادیان سبز ملایم مورب، طرح محو، سایهٔ سبز. */
    val HeroCardGradient: List<Color> = if (isLight) {
        listOf(Color(0xFF34957B), Color(0xFF27795F), Color(0xFF1C604E))
    } else {
        // UI-M4 (بند ۱۱): گرادیان تیره کمی زنده‌تر تا کارت «موجودی کل» روی زمینهٔ تیره کدر نباشد.
        listOf(Color(0xFF134A40), Color(0xFF0D3732), Color(0xFF0A272A))
    }
    val HeroPattern: Color = if (isLight) Color(0x1CFFFFFF) else Color(0x1A34D399)
    val HeroCardStroke: Color? = if (isLight) null else Color(0x4034D399)
    val HeroShadow: Color = if (isLight) Color(0x552B806B) else Color.Transparent
    val HeroMutedValue: Color = if (isLight) Color(0xB3FFFFFF) else Color(0x99CBD5E1)

    /** N7: نوار پایین تازه — سطح سفید/تیره با سایهٔ نرم بالا، قرص پررنگ‌تر، آیکون و برچسب رنگ اصلی در زبانهٔ فعال. */
    val NavSurface = pick(0xFF141920, 0xFFFFFFFF)
    val NavShadow: Color = if (isLight) Color(0x1A0F2A3A) else Color(0x66000000)
    val NavTopLine: Color = if (isLight) Color(0x0F0F2A3A) else Color(0x12FFFFFF)
    val NavPill = pick(Color(0x3300BC7D), Color(0xFFD3EFE4))
    val NavPillContent = pick(0xFF34D399, 0xFF047857)
    val NavIdle = pick(0xFF8D99A8, 0xFF6F7D8A)

    companion object {
        /** تم تیره (پیش‌فرض WebView). */
        val Dark = HomePalette(isLight = false)

        /** تم روشن (`hesabno:theme` = "light"). */
        val Light = HomePalette(isLight = true)

        /** همان قاعدهٔ `pg` در WebView: فقط "light" روشن است. */
        fun forTheme(themeRaw: String?): HomePalette = if (themeRaw == "light") Light else Dark
    }
}
