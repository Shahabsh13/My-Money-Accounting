package com.maymoney.app.domain.model

/** N31: آخرین پیامک یک بانک: فرستنده (null = نامعلوم)، زمان (null ⇒ [receivedAt] «تاریخ دریافت» صندوق) و متن. */
data class SmsLatest(val sender: String?, val timestamp: Long?, val receivedAt: String?, val body: String)
