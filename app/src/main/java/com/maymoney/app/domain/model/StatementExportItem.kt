package com.maymoney.app.domain.model

/**
 * یک قلم ورودی خروجی‌های «گزارش صورتحساب» (`G$`/`W$`/`__hesabnoShareOrExportStatement` در `067-inline.js`) با همان نام فیلدهایی که
 * آن کد می‌خواند: [documentNumber] یا [id]، [date]، [title] یا [description]، [category]/[to]/[from] (طرف حساب)، [type] و [isDebit]/
 * [isCredit] (ستون بدهکار/بستانکار WebView)، [amount] (مبلغ ستون‌ها و خلاصه)، [runningBalance] و [notes]. null یعنی `undefined`.
 * [debit]/[credit] گردش واقعی همان قلم برای انتخاب است (`$e` در `mS` همین دو را دارد، نه `amount`)؛ ستون‌های Native از این دو
 * ساخته می‌شوند (B145).
 */
data class StatementExportItem(
    val id: String? = null,
    val documentNumber: String? = null,
    val date: String? = null,
    val title: String? = null,
    val description: String? = null,
    val category: String? = null,
    val to: String? = null,
    val from: String? = null,
    val type: String? = null,
    val isDebit: Boolean = false,
    val isCredit: Boolean = false,
    val amount: Long? = null,
    val debit: Long = 0L,
    val credit: Long = 0L,
    val runningBalance: Long? = null,
    val notes: String? = null,
)
