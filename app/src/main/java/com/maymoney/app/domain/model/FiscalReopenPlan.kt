package com.maymoney.app.domain.model

/**
 * طرح نوشتن «بازگشایی سال مالی» (فاز C، C-9 بخش ۲، B129/B130) در یک تراکنش Room: [periods] جایگزین کامل `fiscal_years` (سال بعد خودساخته
 * حذف)، [activeId] سال بازگشایی‌شده، [accounts] سرفصل‌ها با `initialBalance` بایگانی، [transactions] اسناد بایگانی بی سند اختتامیه که
 * جایگزین اسناد زنده (فقط سند افتتاحیهٔ قدیمی WebView) می‌شوند.
 */
data class FiscalReopenPlan(
    val periods: List<FiscalYearWrite>,
    val activeId: String,
    val accounts: List<Account>,
    val transactions: List<Transaction>,
    val toast: String,
)
