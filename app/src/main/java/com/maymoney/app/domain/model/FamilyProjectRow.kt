package com.maymoney.app.domain.model

/**
 * ردیف «جزئیات «X»» (109): تاریخ خام سند، عنوان (`title || category || "سند"`)، علامت (`+` دریافت، `−` هزینه، `⇄` بی اثر در
 * دریافت/هزینه)، مبلغ نشان‌داده‌شده (≥ ۰) و پرچم مبلغ نامعتبر (تصمیم ۷).
 */
data class FamilyProjectRow(
    val position: Int,
    val date: String,
    val title: String,
    val sign: String,
    val amount: Long,
    val invalidAmount: Boolean,
)
