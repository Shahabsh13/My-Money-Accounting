package com.maymoney.app.domain.model

/**
 * پیامک «نامفهوم» (B179، ۲۰۲۶-۱۲-۳۰؛ رفتار تازه): از فرستنده/بانکی که کاربر حسابش را دارد آمد ولی پردازشگر مبلغ یا نوعش را پیدا نکرد
 * (شاید قالب پیامک بانک عوض شده). تا وقتی کاربر نمونه را تأیید یا رد کند در تنظیم‌های همین دستگاه می‌ماند (حداکثر چند تا).
 */
data class SuspiciousSms(
    val id: String,
    val sender: String,
    val body: String,
    val timestamp: Long,
    /** نام بانک (کتابخانهٔ پیامک یا الگوی سفارشی) که پیامک به آن نسبت داده شد. */
    val bankName: String,
)
