package com.maymoney.app.domain.model

/** N31: بخش‌های یک پیامک بانکی در فرم «ارسال الگوی جدید» (رنگ هر بخش در متن پیامک = رنگ نوار فیلدش). */
enum class SmsField { SENDER, ACCOUNT, AMOUNT, TYPE, DATE, BALANCE }

/** جای یک بخش در متن اصلی پیامک: نویسه‌های [start] تا پیش از [end]. */
data class SmsFieldSpan(val start: Int, val end: Int)

/**
 * N31: نتیجهٔ «تشخیص خودکار» یک پیامک چسبانده‌شده و مقدارهای (شاید اصلاح‌شدهٔ) کاربر. مقدارها متن‌اند (رقم لاتین یا فارسی) تا کاربر
 * بتواند هر کدام را اصلاح کند؛ [spans] جای هر بخش در [text] (برای رنگ‌آمیزی و ساخت الگو) و [found] بخش‌هایی که خودکار پیدا شدند.
 *
 * @property bankName نام بانک انتخاب‌شده (کتابخانهٔ بانک‌ها)، خالی = هنوز نه.
 * @property bankFromSender بانک از شمارهٔ فرستنده پیدا شد (پیش از متن).
 * @property senderFromInbox فرستنده از همان متن در صندوق پیامک گوشی پیدا شد.
 * @property type `income` / `expense` / null.
 */
data class SmsPatternFields(
    val text: String,
    val bankName: String = "",
    val bankFromSender: Boolean = false,
    val sender: String = "",
    val senderFromInbox: Boolean = false,
    val type: String? = null,
    val amount: String = "",
    val balance: String = "",
    val account: String = "",
    val date: String = "",
    val description: String = "",
    val spans: Map<SmsField, SmsFieldSpan> = emptyMap(),
    val found: Set<SmsField> = emptySet(),
)
