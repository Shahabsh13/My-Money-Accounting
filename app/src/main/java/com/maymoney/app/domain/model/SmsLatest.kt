package com.maymoney.app.domain.model

/**
 * N31: آخرین پیامک یک بانک: فرستنده (null = نامعلوم)، زمان (null ⇒ [receivedAt] «تاریخ دریافت» صندوق) و متن.
 * [recognized]: الگوهای کنونی (سفارشی + داخلی) این متن را با مبلغ ناصفر می‌خوانند (`SmsCaptureRules.recognized`) ⇒ «ساخت الگو از
 * این نمونه» نشان داده نمی‌شود (اصلاح تأییدشدهٔ مالک ۲۰۲۷-۰۱-۰۱).
 */
data class SmsLatest(val sender: String?, val timestamp: Long?, val receivedAt: String?, val body: String, val recognized: Boolean = false)
