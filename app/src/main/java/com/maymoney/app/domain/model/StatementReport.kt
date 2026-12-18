package com.maymoney.app.domain.model

/**
 * «صورتحساب و گردش» یک انتخاب در یک بازه: [headerBalance] «مانده کل فعلی» (همهٔ اسناد)، مانده ابتدای دوره و پایان، جمع گردش
 * بدهکار/بستانکار ردیف‌های دیده‌شده، [rows] به ترتیب قدیم به جدید (پیش از جست‌وجو و چیدمان) و [invalidAmount] (تصمیم ۴).
 */
data class StatementReport(
    val selection: StatementSelection,
    val headerBalance: Long,
    val opening: Long,
    val closing: Long,
    val totalDebits: Long,
    val totalCredits: Long,
    val rows: List<StatementRow>,
    val invalidAmount: Boolean,
)
