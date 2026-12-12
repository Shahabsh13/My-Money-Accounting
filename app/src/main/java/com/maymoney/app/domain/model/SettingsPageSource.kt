package com.maymoney.app.domain.model

/**
 * مقدارهای خام (همان رشتهٔ localStorage) که صفحهٔ «تنظیمات پایه» (بند ۵، `Rq` در 067) از `stored_values` می‌خواند.
 * `hesabno:currency` عمداً این‌جا نیست: تصمیم الزام‌آور صاحب پروژه (۱۴۰۵/۰۹/۲۱) — Native کاملاً ریالی است و آن را نه می‌خواند،
 * نه می‌نویسد و نه پاک می‌کند. [pinRaw] فقط برای قاعدهٔ «قفل با PIN چهاررقمی» خوانده می‌شود و هرگز نمایش داده نمی‌شود.
 *
 * @property lockRaw `hesabno:lock`.
 * @property pinRaw `hesabno:pin`.
 * @property reminderRaw `hesabno:reminder`.
 * @property reminderTimeRaw `hesabno:reminderTime`.
 * @property checkAlertDaysRaw `hesabno:checkAlertDays`.
 * @property numFormatRaw `hesabno:numFormat`.
 * @property numberFormatRaw `hesabno:number_format` (کلید قدیمی).
 */
data class SettingsPageSource(
    val lockRaw: String? = null,
    val pinRaw: String? = null,
    val reminderRaw: String? = null,
    val reminderTimeRaw: String? = null,
    val checkAlertDaysRaw: String? = null,
    val numFormatRaw: String? = null,
    val numberFormatRaw: String? = null,
)
