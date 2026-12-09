package com.maymoney.app.domain.model

/**
 * نمای فقط-خواندنی صفحهٔ «مدیریت چک‌ها» برای یک انتخاب زبانه/فیلتر/جست‌وجو.
 *
 * @property pendingCount شمارندهٔ «در جریان وصول (N)» روی همهٔ چک‌ها (بدون فیلتر).
 * @property cards کارت‌ها به ترتیب `B9` (سررسید نزولی، سپس شمارهٔ سند نزولی)؛ خالی یعنی جعبهٔ «چکی با این مشخصات یافت نشد».
 */
data class ChequesPageView(
    val type: ChequeTypeFilter,
    val status: ChequeStatusFilter,
    val query: String,
    val pendingCount: Int,
    val cards: List<ChequeCard>,
)
