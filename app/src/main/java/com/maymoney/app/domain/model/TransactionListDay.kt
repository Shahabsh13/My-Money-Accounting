package com.maymoney.app.domain.model

/**
 * سرتیتر یک روز: [date] کلید گروه (`(date || "بدون تاریخ").trim()`)، [count] تعداد سند و [netTotal] گردش خالص روز
 * (درآمد − کارمزد، −(هزینه + کارمزد)، −کارمزد انتقال) پس از اصلاح چک‌های برگشتی/مسترد (اسکریپت 101).
 */
data class TransactionListDay(
    val date: String,
    val count: Int,
    val netTotal: Long,
)
