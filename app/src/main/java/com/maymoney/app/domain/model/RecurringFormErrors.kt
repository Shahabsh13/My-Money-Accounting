package com.maymoney.app.domain.model

/**
 * خطاهای «ثبت» فرم `Eq` (`!(u || "").trim() || le <= 0`). [toAccount] اصلاح B107 است: انتقال بی حساب مقصد یا با مقصد برابر
 * مبدأ (WebView ذخیره می‌کند و «ثبت نوبت» سند انتقال نادرست می‌سازد).
 */
data class RecurringFormErrors(val title: Boolean, val amount: Boolean, val toAccount: Boolean = false) {
    val any: Boolean get() = title || amount || toAccount
}
