package com.maymoney.app.domain.model

/**
 * نتیجهٔ ذخیره/حذف الگوی پیامک (`ge`/`Ae`): الگوهای تازه (null = نامعتبر، چیزی نوشته نمی‌شود)، صندوق تازه وقتی پیامک نمونهٔ الگو
 * شناخته و افزوده شد (null = بی‌تغییر) و پیام کوتاه.
 */
data class SmsPatternWrite(val patterns: List<SmsPattern>?, val inbox: List<BankSms>?, val toast: String)
