package com.maymoney.app.ui.feature.home

/**
 * تنظیمات نمایشی خانه که WebView از localStorage می‌خواند (مقدار خام همان رشتهٔ ذخیره‌شده است).
 *
 * - `hesabno:currency` دیگر خوانده نمی‌شود: تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱) — Native کاملاً ریالی است ([KEY_CURRENCY] فقط برای
 *   سند و مهاجرت؛ مقدار ذخیره‌شده پاک نمی‌شود).
 * - [numberFormatRaw]: `hesabno:numFormat` یا در نبودش `hesabno:number_format` (هم‌رفتار با `uk`).
 * - [includeCashRaw]: `hesabno:includeCashInDashboard`؛ نبودش یعنی true.
 * - [dashboardPeriodRaw]: `hesabno:dashboardPeriod`؛ فقط "today" حالت امروز است.
 * - [themeRaw]: `hesabno:theme`؛ مثل `pg` در WebView فقط "light" تم روشن است و بقیه (و نبودش) تیره.
 */
data class HomeSettings(
    val numberFormatRaw: String? = null,
    val includeCashRaw: String? = null,
    val dashboardPeriodRaw: String? = null,
    val themeRaw: String? = null,
) {
    val includeCash: Boolean get() = includeCashRaw == null || includeCashRaw == "true"
    val isTodayPeriod: Boolean get() = dashboardPeriodRaw == "today"
    val isLightTheme: Boolean get() = themeRaw == "light"

    companion object {
        const val KEY_CURRENCY = "hesabno:currency"
        const val KEY_NUM_FORMAT = "hesabno:numFormat"
        const val KEY_NUMBER_FORMAT = "hesabno:number_format"
        const val KEY_INCLUDE_CASH = "hesabno:includeCashInDashboard"
        const val KEY_DASHBOARD_PERIOD = "hesabno:dashboardPeriod"
        const val KEY_THEME = "hesabno:theme"
    }
}
