package com.maymoney.app.domain.model

/**
 * دادهٔ خام صفحهٔ «بودجه‌بندی هوشمند»: بودجه‌ها به ترتیب اصلی، اسناد ماه جاری (کلید تاریخ با پیشوند `yyyy/MM`)،
 * سرفصل‌های `accounts_v5` و امروز تهران (`Rt`، `yyyy/MM/dd`).
 */
data class BudgetPageSource(
    val budgets: List<BudgetRecord>,
    val documents: List<LedgerDocument>,
    val accounts: List<Account>,
    val today: String,
)
