package com.maymoney.app.domain.model

/** شمارش سه ردیف کارت ثابت «چک‌ها» در خانه (اسکریپت `090-hesabno-fixed-dashboard`، تابع `getCheckCounts`). */
data class ChequeCounts(
    /** چک باز با سررسید ≤ ۴ روز (شامل گذشته). */
    val near: Int,
    /** چک باز از نوع هزینه. */
    val outgoing: Int,
    /** چک دریافتنی باز. */
    val received: Int,
)
