package com.maymoney.app.domain.model

/**
 * یک ردیف «تراز آزمایشی» پیش‌نمایش بستن سال (`yS`): حساب موقت (درآمد/هزینه، مانده‌ی مطلق) یا دائم (مانده‌ی علامت‌دار).
 *
 * @property code کد سرفصل؛ فقط برای جست‌وجو (کد هرگز نشان داده نمی‌شود، لایهٔ 099).
 * @property isSubsidiary سرفصل `parentId` ناتهی دارد.
 * @property debitNature ماهیت انتقال (`nature`): true «بدهکار»، false «بستانکار».
 * @property invalidAmount سندی با مبلغ غیرعددی این حساب را لمس کرد (تصمیم ۴: صفر شمرده و پرچم‌دار).
 */
data class FiscalAccountLine(
    val accountId: LegacyId?,
    val name: String?,
    val code: String?,
    val group: String?,
    val isSubsidiary: Boolean,
    val endingBalance: Long,
    val debitNature: Boolean,
    val invalidAmount: Boolean,
)
