package com.maymoney.app.domain.model

/**
 * جمع مبالغ ردیف‌های سند مرکب به تفکیک نام خام حساب، طرف (`source`/`destination`) و برگشتی بودن سند.
 *
 * @property amount جمع مبالغ غیر null (۰ اگر همه null بودند).
 * @property missingAmountCount تعداد ردیف‌های بدون مبلغ عددی.
 * @property date تاریخ خام سند (فقط در جمع‌های ماهانه/دوره پر می‌شود؛ برای مانده null).
 */
data class CompoundLegSum(
    val account: String?,
    val isSource: Boolean,
    val isReversal: Boolean,
    val amount: Long,
    val missingAmountCount: Long,
    val date: String?,
    val hasCheck: Boolean,
    val checkStatus: String?,
    val checkDebtCanceled: Boolean?,
    /** شناسهٔ سرفصل پیوندخوردهٔ ردیف‌ها (B156)؛ null = تطبیق با [account]. */
    val accountId: String? = null,
)
