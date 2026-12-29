package com.maymoney.app.domain.model

/**
 * نتیجهٔ `validate()` گام «مشخصات شما» (217): متن خطای هر فیلد (خالی یعنی بی‌خطا، مثل `err.textContent`)، و مقدارهای پاک‌شده
 * (نام‌ها با فاصله‌های یکی‌شده، موبایل با ارقام لاتین بی فاصله و خط تیره).
 */
data class OnboardingProfileCheck(
    val firstError: String,
    val lastError: String,
    val mobileError: String,
    val first: String,
    val last: String,
    val mobile: String,
) {
    val valid: Boolean get() = firstError.isEmpty() && lastError.isEmpty() && mobileError.isEmpty()
}
