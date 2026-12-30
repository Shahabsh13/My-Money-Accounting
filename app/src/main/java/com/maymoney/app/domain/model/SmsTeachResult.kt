package com.maymoney.app.domain.model

/** نتیجهٔ «ذخیره» در صفحهٔ «آموزش پیامک بانک» (B179): [ok] ذخیره شد (صفحه بسته می‌شود)، [message] پیام کوتاه، [added] پیامک افزوده به پیام‌بانک. */
data class SmsTeachResult(val ok: Boolean, val message: String, val added: Int = 0)
