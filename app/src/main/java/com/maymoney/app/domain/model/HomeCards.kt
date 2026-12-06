package com.maymoney.app.domain.model

/**
 * داده‌های کارت‌های ثابت و نوار «طلب و بدهی اشخاص» خانه که به مانده‌ی حساب‌ها نیاز ندارند.
 *
 * مقدار null یعنی در JS نتیجه `NaN` می‌شد (مثلاً چک یا قسطی بدون `amount`) و WebView آن را «۰» نشان می‌دهد.
 */
data class HomeCards(
    val cheques: ChequeCounts,
    val sms: SmsCounts,
    /** جمع مبلغ چک‌های درآمدی در جریان (بخش چکی `totalReceivables` در `gk`). */
    val checkReceivables: Long?,
    /** جمع مبلغ چک‌های هزینه‌ای در جریان (بخش چکی `totalPayables` در `gk`). */
    val checkPayables: Long?,
    /** `totalRemainingInstallments`: جمع اقساط pending/overdue. */
    val remainingInstallments: Long?,
)
