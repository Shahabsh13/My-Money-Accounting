package com.maymoney.app.domain.model

/**
 * دادهٔ خام صفحهٔ «بودجه‌بندی هوشمند»: بودجه‌ها به ترتیب اصلی، اسناد ماه جاری (کلید تاریخ با پیشوند `yyyy/MM`)،
 * سرفصل‌های `accounts_v5` و امروز تهران (`Rt`، `yyyy/MM/dd`).
 *
 * @property refundCategories دستهٔ سند اصلی رسیدهای برگشت وجه بی‌`refundCategoryGroup` با شمارهٔ متنی سند اصلی (تصمیم صاحب
 * پروژه ۱۴۰۵/۰۹/۲۰، سؤال ۲؛ WebView `Mq` جست‌وجو نمی‌کرد).
 */
data class BudgetPageSource(
    val budgets: List<BudgetRecord>,
    val documents: List<LedgerDocument>,
    val accounts: List<Account>,
    val today: String,
    val refundCategories: Map<String, String?> = emptyMap(),
)
