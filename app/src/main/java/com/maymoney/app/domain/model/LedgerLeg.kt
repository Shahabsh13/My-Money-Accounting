package com.maymoney.app.domain.model

/**
 * یک ردیف سند مرکب (قلم `compoundSources` یا `compoundDestinations`) به شکلی که قواعد مانده می‌خوانند.
 *
 * @property account نام حساب همان‌طور که JS نوشته (null یعنی کلید نبود یا رشته نبود).
 * @property accountId شناسهٔ سرفصل پیوندخورده (B155/B156)؛ null = تطبیق با نام.
 * @property amount مبلغ؛ null یعنی در JS عدد صحیح نبود (گم‌شده/رشته‌ای) و استفاده از آن در JS عدد نامعتبر می‌سازد.
 */
data class LedgerLeg(
    val account: String?,
    val amount: Long?,
    val accountId: String? = null,
)
