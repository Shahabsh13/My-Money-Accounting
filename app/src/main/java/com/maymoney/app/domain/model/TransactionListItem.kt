package com.maymoney.app.domain.model

/**
 * یک کارت فهرست تراکنش‌ها (حالت بسته). [amount] همان `O` کامپوننت است (مبلغ + کارمزد مثبت) و [kind] رنگ/علامت
 * (`Ee`: اصلاحی ↺، مرکب و دریافت/پرداخت +/−، انتقال ⇄). [correctedBy] شمارهٔ سند اصلاحی وقتی این سند اصلاح شده
 * است (عنوان خط‌خورده). [checkStatus] فقط برای `method == "check"`.
 */
data class TransactionListItem(
    val position: Int,
    val title: String,
    val kind: RecentKind,
    val amount: Long?,
    val hasFee: Boolean,
    val isCompound: Boolean,
    val reversalOf: String?,
    val correctedBy: String?,
    val checkStatus: String?,
    val incomeCheck: Boolean,
    val icon: TransactionListIcon,
    /** B192 (N17): پروژه و عضو خانوادهٔ صریح سند (`A.project`/`A.familyMember`؛ خالی ⇒ null) برای چیپ‌های ردیف بسته. */
    val project: String? = null,
    val familyMember: String? = null,
)
