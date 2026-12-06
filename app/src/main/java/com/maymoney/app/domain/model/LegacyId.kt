package com.maymoney.app.domain.model

/**
 * شناسه یا مرجعی که در دادهٔ نسخهٔ WebView گاهی عدد است و گاهی رشته (مثلاً id سرفصل‌های پیش‌فرض
 * عددی‌اند ولی id برخی حساب‌های پشتیبان «acc-gd» است).
 *
 * @property text متن دقیق مقدار (برای عدد، همان نمایش JSON آن).
 * @property isNumber true اگر در JSON اصلی عدد بوده است.
 */
data class LegacyId(val text: String, val isNumber: Boolean)
