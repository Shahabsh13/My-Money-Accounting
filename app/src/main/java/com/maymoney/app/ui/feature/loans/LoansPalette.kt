package com.maymoney.app.ui.feature.loans

import androidx.compose.ui.graphics.Color
import com.maymoney.app.domain.model.LoanTypeBadge

/**
 * رنگ‌های صفحهٔ «وام‌ها و تسهیلات» (۵j) در دو تم، از computed style تیره/روشن DOM WebView (Chromium ۳۹۳px؛ روشن با
 * `hesabno:theme = "light"` و اسکریپت 901؛ رنگ‌های oklch/oklab تیلویند به sRGB). مقدارهایی که در مرجع اندازه‌گیری
 * نشدند (نشان سازمانی/تسویه‌شده/خرید در روشن، ردیف معوق روشن) تخمینی‌اند و در ممیزی ثبت شده‌اند.
 */
class LoansPalette(
    val dark: Boolean,
    val Page: Color,
    val Title: Color,
    val BackBg: Color,
    val BackBorder: Color,
    val BackIcon: Color,
    val BarBg: Color,
    val BarBorder: Color,
    val TabText: Color,
    val LoanTabBg: Color,
    val LoanTabBorder: Color?,
    val PurchaseTabBg: Color,
    val PurchaseTabBorder: Color?,
    val SectionBg: Color?,
    val SectionBorder: Color,
    val LoanAccent: Color,
    val LoanAccentText: Color,
    val PurchaseAccent: Color,
    val PurchaseAccentText: Color,
    val StatBg: Color,
    val StatBorder: Color,
    val Muted: Color,
    val Value1: Color,
    val Value2: Color,
    val Emerald: Color,
    val Rose: Color,
    val Purple: Color,
    val LoanPercent: Color,
    val PurchasePercent: Color,
    val Track: Color,
    val StatusOffBg: Color,
    val StatusOffText: Color,
    val StatusOffBorder: Color,
    val LoanStatusBg: Color,
    val LoanStatusText: Color,
    val LoanStatusBorder: Color,
    val PurchaseStatusBg: Color,
    val PurchaseStatusText: Color,
    val PurchaseStatusBorder: Color,
    val CardBg: Color,
    val CardBorder: Color,
    val IconBoxBg: Color,
    val IconBoxBorder: Color,
    val Name: Color,
    val Detail: Color,
    val DetailDate: Color,
    val DetailCount: Color,
    val ActionBg: Color,
    val ActionBg2: Color,
    val ActionIcon: Color,
    val GridBg: Color,
    val GridBorder: Color,
    val GridValue: Color,
    val AmberBg: Color,
    val AmberBorder: Color,
    val AmberIcon: Color,
    val AmberText: Color,
    val AmberNote: Color,
    val LotteryButtonBg: Color,
    val LotteryButtonText: Color,
    val ProgressText: Color,
    val LoanBarPercent: Color,
    val PurchaseBarPercent: Color,
    val LoanLink: Color,
    val PurchaseLink: Color,
    val Note: Color,
    val SellerBg: Color,
    val SellerText: Color,
    val SellerBorder: Color,
    val DoneBg: Color,
    val DoneText: Color,
    val DoneBorder: Color,
    val OverdueBg: Color,
    val OverdueText: Color,
    val OverdueBorder: Color,
    val EmptyBg: Color,
    val EmptyBorder: Color,
    val EmptyIconBg: Color,
    val EmptyIconBorder: Color,
    val EmptyIcon: Color,
    val EmptyTitle: Color,
    val ScheduleBackBg: Color,
    val ScheduleBackBorder: Color,
    val ScheduleBackText: Color,
    val BannerBg: Color,
    val BannerBorder: Color,
    val BannerText: Color,
    val BannerIcon: Color,
    val ChipOffBg: Color,
    val ChipOffText: Color,
    val ChipOffBorder: Color,
    val SelectBg: Color,
    val SelectBorder: Color,
    val SelectText: Color,
    val RowBg: Color,
    val RowBorder: Color,
    val RowOverdueBg: Color,
    val RowOverdueBorder: Color,
    val RowLabel: Color,
    val RowDue: Color,
    val RowPaidMarker: Color,
    val RowOverdueMarker: Color,
    val RowAmount: Color,
    val RowPaidAmount: Color,
    val RowCurrency: Color,
    val PayBg: Color,
    val PaidBoxBg: Color,
    val PaidBoxBorder: Color,
) {
    /** رنگ نشان نوع (`Kt`): پس‌زمینه، متن، حاشیه و آیکون. */
    fun badge(type: LoanTypeBadge): List<Color> = when (type) {
        LoanTypeBadge.BANK_LOAN -> if (dark) listOf(c(0x00A6F4, .1f), c(0x00BCFF), c(0x00A6F4, .2f), c(0x00BCFF))
        else listOf(c(0xE8F1F6), c(0x26536F), c(0xB6CCD9), c(0x2E6786))
        LoanTypeBadge.ORG_LOAN -> if (dark) listOf(c(0x00BBA7, .1f), c(0x00D5BE), c(0x00BBA7, .2f), c(0x00D5BE))
        else listOf(c(0xE3F1EE), c(0x14574A), c(0x9BCFC4), c(0x167265))
        LoanTypeBadge.PERSONAL, LoanTypeBadge.OTHER_INSTALLMENT ->
            if (dark) listOf(c(0x00BC7D, .1f), c(0x00D492), c(0x00BC7D, .2f), c(0x00D492))
            else listOf(c(0xE3F1EB), c(0x14574A), c(0x9BCFBA), c(0x167257))
        LoanTypeBadge.PURCHASE -> if (dark) listOf(c(0xAD46FF, .1f), c(0xC27AFF), c(0xAD46FF, .2f), c(0xC27AFF))
        else listOf(c(0xEEEAF4), c(0x574573), c(0xC9BADB), c(0x695085))
        LoanTypeBadge.LOTTERY -> if (dark) listOf(c(0xFE9A00, .1f), c(0xFFB900), c(0xFE9A00, .2f), c(0xFFB900))
        else listOf(c(0xF5EFE0), c(0x986F14), c(0xD9C28C), c(0x986F14))
    }

    /** UI-M5: تم روشن (سطح کارت‌ها با `softCard`). */

    val isLight: Boolean get() = this === Light


    companion object {
        private fun c(rgb: Int, alpha: Float = 1f): Color = Color(0xFF000000.toInt() or rgb).copy(alpha = alpha)

        /** قاعدهٔ `pg`: فقط مقدار دقیق «light» تم روشن است. */
        fun forTheme(raw: String?): LoansPalette = if (raw?.trim()?.trim('"') == "light") Light else Dark

        val Dark = LoansPalette(
            dark = true,
            Page = c(0x0B111A), Title = c(0xFFFFFF), BackBg = c(0x2C323B), BackBorder = c(0xFFFFFF, 0.09f), BackIcon = c(0xCBD5E1),
            BarBg = c(0x252A32), BarBorder = c(0xFFFFFF, 0.09f), TabText = c(0x94A3B8),
            LoanTabBg = c(0x00A6F4), LoanTabBorder = null, PurchaseTabBg = c(0xAD46FF), PurchaseTabBorder = null,
            SectionBg = null, SectionBorder = c(0xFFFFFF, 0.09f),
            LoanAccent = c(0x00BCFF), LoanAccentText = c(0x00BCFF), PurchaseAccent = c(0xC27AFF), PurchaseAccentText = c(0xC27AFF),
            StatBg = c(0x181B20), StatBorder = c(0xFFFFFF, 0.09f), Muted = c(0x94A3B8), Value1 = c(0xF8FAFC), Value2 = c(0xE5E7EB),
            Emerald = c(0x00D492), Rose = c(0xFF637E), Purple = c(0xC27AFF), LoanPercent = c(0x74D4FF), PurchasePercent = c(0xDAB2FF),
            Track = c(0x252A32),
            StatusOffBg = c(0x252A32), StatusOffText = c(0x94A3B8), StatusOffBorder = c(0xFFFFFF, 0.09f),
            LoanStatusBg = c(0x00A6F4, .2f), LoanStatusText = c(0x74D4FF), LoanStatusBorder = c(0x00A6F4, .4f),
            PurchaseStatusBg = c(0xAD46FF, .2f), PurchaseStatusText = c(0xDAB2FF), PurchaseStatusBorder = c(0xAD46FF, .4f),
            CardBg = c(0x20242B), CardBorder = c(0xFFFFFF, 0.09f), IconBoxBg = c(0x252A32), IconBoxBorder = c(0xFFFFFF, 0.09f),
            Name = c(0xFFFFFF), Detail = c(0x94A3B8), DetailDate = c(0xB9CBD4), DetailCount = c(0x94A3B8),
            ActionBg = c(0x2C323B), ActionBg2 = c(0x252A32), ActionIcon = c(0x94A3B8),
            GridBg = c(0x181B20), GridBorder = c(0xFFFFFF, 0.09f), GridValue = c(0xE5E7EB),
            AmberBg = c(0xFE9A00, .1f), AmberBorder = c(0xFE9A00, .2f), AmberIcon = c(0xFFD230), AmberText = c(0xFFD230),
            AmberNote = c(0xFFB900, .8f), LotteryButtonBg = c(0xFE9A00), LotteryButtonText = c(0x0C0A09),
            ProgressText = c(0x94A3B8), LoanBarPercent = c(0x00BCFF), PurchaseBarPercent = c(0xC27AFF),
            LoanLink = c(0x00BCFF), PurchaseLink = c(0xC27AFF), Note = c(0x64748B),
            SellerBg = c(0x252A32), SellerText = c(0xCBD5E1), SellerBorder = c(0xFFFFFF, 0.09f),
            DoneBg = c(0x00BC7D, .2f), DoneText = c(0x5EE9B5), DoneBorder = c(0x00BC7D, .4f),
            OverdueBg = c(0xFF2056, .2f), OverdueText = c(0xFFA1AD), OverdueBorder = c(0xFF2056, .4f),
            EmptyBg = c(0x20242B), EmptyBorder = c(0xFFFFFF, 0.09f), EmptyIconBg = c(0x252A32), EmptyIconBorder = c(0xFFFFFF, 0.09f),
            EmptyIcon = c(0x64748B), EmptyTitle = c(0xE5E7EB),
            ScheduleBackBg = c(0xAD46FF, .1f), ScheduleBackBorder = c(0xAD46FF, .25f), ScheduleBackText = c(0xF8FAFC),
            BannerBg = c(0xFF2056, .15f), BannerBorder = c(0xFF2056, .3f), BannerText = c(0xFFA1AD), BannerIcon = c(0xFF637E),
            ChipOffBg = c(0x252A32), ChipOffText = c(0x94A3B8), ChipOffBorder = c(0xFFFFFF, 0.09f),
            SelectBg = c(0x252A32), SelectBorder = c(0xFFFFFF, 0.09f), SelectText = c(0xE5E7EB),
            RowBg = c(0x20242B), RowBorder = c(0xFFFFFF, 0.09f), RowOverdueBg = c(0x4D0218, .2f), RowOverdueBorder = c(0xA50036, .4f),
            RowLabel = c(0x94A3B8), RowDue = c(0x94A3B8), RowPaidMarker = c(0x00D492), RowOverdueMarker = c(0xFF637E),
            RowAmount = c(0x00D492), RowPaidAmount = c(0x94A3B8), RowCurrency = c(0x64748B), PayBg = c(0x00BC7D),
            PaidBoxBg = c(0xFFFFFF), PaidBoxBorder = c(0x94A3B8, .45f),
        )

        val Light = LoansPalette(
            dark = false,
            Page = c(0xDFE8EE), Title = c(0x2D3B45), BackBg = c(0xE1E8ED), BackBorder = c(0x0F2A3A, 0.12f), BackIcon = c(0x475569),
            BarBg = c(0xE1E8ED), BarBorder = c(0x0F2A3A, 0.12f), TabText = c(0x475569),
            LoanTabBg = c(0x5C90AC), LoanTabBorder = c(0x4F829D), PurchaseTabBg = c(0x79618F), PurchaseTabBorder = c(0x6C5482),
            SectionBg = c(0xFFFFFF), SectionBorder = c(0x0F2A3A, 0.12f),
            LoanAccent = c(0x2E6786), LoanAccentText = c(0x295B78), PurchaseAccent = c(0x695085), PurchaseAccentText = c(0x695085),
            StatBg = c(0xEEF3F6), StatBorder = c(0x0F2A3A, 0.12f), Muted = c(0x475569), Value1 = c(0x26343E), Value2 = c(0x475569),
            Emerald = c(0x055D39), Rose = c(0x9B1B33), Purple = c(0x5C4777), LoanPercent = c(0x295B78), PurchasePercent = c(0x654D80),
            Track = c(0xE1E8ED),
            StatusOffBg = c(0xE1E8ED), StatusOffText = c(0x475569), StatusOffBorder = c(0x0F2A3A, 0.12f),
            LoanStatusBg = c(0xE8F1F6), LoanStatusText = c(0x26536F), LoanStatusBorder = c(0xB6CCD9),
            PurchaseStatusBg = c(0xEEEAF4), PurchaseStatusText = c(0x574573), PurchaseStatusBorder = c(0xC9BADB),
            CardBg = c(0xE6EDF1), CardBorder = c(0x0F2A3A, 0.12f), IconBoxBg = c(0xE1E8ED), IconBoxBorder = c(0x0F2A3A, 0.12f),
            Name = c(0x1C1917), Detail = c(0x475569), DetailDate = c(0x526875), DetailCount = c(0x414F63),
            ActionBg = c(0xF1F5F9), ActionBg2 = c(0xF1F5F9), ActionIcon = c(0x475569),
            GridBg = c(0xEEF3F6), GridBorder = c(0x0F2A3A, 0.12f), GridValue = c(0x475569),
            AmberBg = c(0xF5EFE0), AmberBorder = c(0xD9C28C), AmberIcon = c(0x986F14), AmberText = c(0x614C1D),
            AmberNote = c(0x57481D), LotteryButtonBg = c(0xB48A35), LotteryButtonText = c(0xFFFFFF),
            ProgressText = c(0x414F63), LoanBarPercent = c(0x254F6A), PurchaseBarPercent = c(0x574573),
            LoanLink = c(0x254F6A), PurchaseLink = c(0x695085), Note = c(0x3F4A5A),
            SellerBg = c(0xE1E8ED), SellerText = c(0x475569), SellerBorder = c(0x0F2A3A, 0.12f),
            DoneBg = c(0xE3F1EB), DoneText = c(0x14574A), DoneBorder = c(0x9BCFBA),
            OverdueBg = c(0xF7E8E9), OverdueText = c(0x813041), OverdueBorder = c(0xE2B4BA),
            EmptyBg = c(0xE6EDF1), EmptyBorder = c(0x0F2A3A, 0.12f), EmptyIconBg = c(0xE1E8ED), EmptyIconBorder = c(0x0F2A3A, 0.12f),
            EmptyIcon = c(0x64748B), EmptyTitle = c(0x475569),
            ScheduleBackBg = c(0xEEEAF4), ScheduleBackBorder = c(0xC9BADB), ScheduleBackText = c(0x574573),
            BannerBg = c(0xF7E8E9), BannerBorder = c(0xE2B4BA), BannerText = c(0x813041), BannerIcon = c(0xB23A4B),
            ChipOffBg = c(0xF1F5F9), ChipOffText = c(0x475569), ChipOffBorder = c(0x0F2A3A, 0.12f),
            SelectBg = c(0xE1E8ED), SelectBorder = c(0x0F2A3A, 0.12f), SelectText = c(0x475569),
            RowBg = c(0xE6EDF1), RowBorder = c(0x0F2A3A, 0.12f), RowOverdueBg = c(0xF7E8E9), RowOverdueBorder = c(0xE2B4BA),
            RowLabel = c(0x475569), RowDue = c(0x414F63), RowPaidMarker = c(0x055838), RowOverdueMarker = c(0x9B1B33),
            RowAmount = c(0x055D39), RowPaidAmount = c(0x475569), RowCurrency = c(0x3F4A5A), PayBg = c(0xDC2626),
            PaidBoxBg = c(0xE3F1EB), PaidBoxBorder = c(0x9BCFBA),
        )
    }
}
