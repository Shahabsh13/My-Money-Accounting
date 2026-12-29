package com.maymoney.app.domain.model

/**
 * طرح نوشتن «بستن سال مالی» (فاز C، C-9 بخش ۲) که مخزن در یک تراکنش Room اجرا می‌کند: [periods] جایگزین کامل `fiscal_years` به همین
 * ترتیب (`[C, ee, ...re]`)، [activeId] سال تازه، [accounts] همهٔ سرفصل‌های `hesabno:accounts_v5` با `initialBalance` تازه (B128)، و پاک شدن
 * همهٔ اسناد زنده (بایگانی‌شده در سال بسته). [newYearTitle] عنوان سال تازه برای پیام [toast].
 */
data class FiscalClosePlan(
    val periods: List<FiscalYearWrite>,
    val activeId: String,
    val accounts: List<Account>,
    val newYearTitle: String,
    val toast: String,
)
