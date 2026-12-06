package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.HomeSummary
import com.maymoney.app.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

/** متن‌های خانه باید دقیقاً همان خروجی WebView باشند (مقادیر از اجرای واقعی صفحه در Chromium). */
class HomeFormatterTest {
    private fun profile(first: String?, full: String?) = UserProfile(
        fullName = full, firstName = first, lastName = null, mobile = null, email = null, accountType = null,
        businessName = null, nationalId = null, businessPhone = null, jobTitle = null, avatarColor = null,
        avatarEmoji = null, joinDate = null, userCode = null, plan = null, bio = null, syncStatus = null,
        lastBackupDate = null, extraJson = null,
    )

    @Test
    fun greetingNameFollowsTheDashboardRule() {
        assertEquals("کاربر", HomeFormatter.greetingName(null))
        assertEquals("شهاب", HomeFormatter.greetingName(profile(" شهاب ", "x y")))
        assertEquals("علی", HomeFormatter.greetingName(profile("  ", " علی رضایی")))
        assertEquals("کاربر", HomeFormatter.greetingName(profile(null, "")))
    }

    @Test
    fun dateLabelMatchesTheWebView() {
        // WebView در ۱۵ آذر ۱۴۰۵ (یکشنبه ۶ دسامبر ۲۰۲۶) «یکشنبه ۱۵ آذر ۱۴۰۵» نشان داد.
        assertEquals("یکشنبه ۱۵ آذر ۱۴۰۵", HomeFormatter.dateLabel(JalaliDate(1405, 9, 15)))
        assertEquals("شنبه ۱ فروردین ۱۴۰۵", HomeFormatter.dateLabel(JalaliDate(1405, 1, 1)))
    }

    @Test
    fun heroUsesRialByDefaultAndTomanMultipliesByTen() {
        val summary = HomeSummary(25_000_000, 2_050_000, 0, 1_200_000, 700, 300)
        val rial = HomeFormatter.hero(summary, HomeSettings(currencyRaw = "rial"), hidden = false)
        assertEquals("۲۵،۰۰۰،۰۰۰", rial.incomeText)
        assertEquals("۲،۰۵۰،۰۰۰", rial.expenseText)
        assertEquals("۱،۰۰۰", rial.balanceText)
        assertEquals("ریال", rial.currencyLabel)
        assertEquals("(بانک و صندوق)", rial.balanceKind)
        assertEquals("درآمد این ماه", rial.incomeLabel)

        val toman = HomeFormatter.hero(summary, HomeSettings(currencyRaw = "toman", numberFormatRaw = "standard"), hidden = false)
        assertEquals("250,000,000", toman.incomeText.replace(Regex("[۰-۹]")) { (it.value[0] - '۰').toString() })
        assertEquals("تومان", toman.currencyLabel)

        val other = HomeFormatter.hero(summary, HomeSettings(currencyRaw = "usd"), hidden = false)
        assertEquals("ریال", other.currencyLabel)
    }

    @Test
    fun todayPeriodBanksOnlyAndHiddenMode() {
        val summary = HomeSummary(10, 20, 3, 4, 700, 300)
        val ui = HomeFormatter.hero(summary, HomeSettings(includeCashRaw = "false", dashboardPeriodRaw = "today"), hidden = true)
        assertEquals("درآمد امروز", ui.incomeLabel)
        assertEquals("هزینه امروز", ui.expenseLabel)
        assertEquals(HomeFormatter.HIDDEN_SHORT, ui.incomeText)
        assertEquals(HomeFormatter.HIDDEN_BALANCE, ui.balanceText)
        assertEquals("(فقط بانک‌ها)", ui.balanceKind)
        val shown = HomeFormatter.hero(summary, HomeSettings(includeCashRaw = "false", dashboardPeriodRaw = "today"), hidden = false)
        assertEquals("۷۰۰", shown.balanceText)
        assertEquals("۳", shown.incomeText)
    }

    @Test
    fun balanceFontSizeFollowsTheLengthBuckets() {
        assertEquals(18.75f, HomeFormatter.balanceFontSize("۰", 393f), 0.001f)
        assertEquals(12.969f, HomeFormatter.balanceFontSize("۲۵،۰۰۰،۰۰۰", 393f), 0.01f) // ۱۰ نویسه
        assertEquals(8.7f, HomeFormatter.balanceFontSize("۱".repeat(19), 393f), 0.001f)
    }
}
