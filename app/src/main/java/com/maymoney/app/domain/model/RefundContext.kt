package com.maymoney.app.domain.model

/**
 * وضعیت «اصلاح سند / برگشت وجه» برای سند اصلی [original] (اسکریپت‌های 132/133، فاز C برش C-2).
 *
 * @property documentKey `documentNumber || id` سند اصلی (متن «مرتبط با سند پرداختی #…»).
 * @property accountName `clean(original.account)`؛ خالی یعنی «حساب پرداختی مشخص نشده».
 * @property remaining ماندهٔ قابل برگشت (`amount − جمع رسیدها`، حداقل ۰؛ رسید در حال ویرایش بیرون).
 * @property refundEnabled زبانهٔ «برگشت وجه» فعال است (**B61**: فقط پرداخت غیرچکی).
 * @property correctionEnabled زبانهٔ «اصلاح سند» فعال است (**B62**: نه وقتی رسید برگشت وجه یا سند اصلاحی دارد).
 * @property startInRefund فرم در حالت «برگشت وجه» باز می‌شود (**B62**).
 * @property receiptCount تعداد رسیدهای برگشت وجه موجود.
 */
data class RefundContext(
    val original: Transaction,
    val documentKey: LegacyId?,
    val accountName: String,
    val remaining: Long,
    val refundEnabled: Boolean,
    val correctionEnabled: Boolean,
    val startInRefund: Boolean,
    val receiptCount: Int,
)
