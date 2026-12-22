package com.maymoney.app.domain.model

/**
 * گزینه‌های «انتخاب پروژه» و «انتخاب اعضا» نمای پیشرفتهٔ فیلتر (`useMemo` در `F9`): پروژه‌ها و اعضای ناخالی همهٔ اسناد، یکتا و به
 * ترتیب نخستین دیدن (ترتیب آرایهٔ اسناد).
 */
data class TransactionFilterOptions(
    val projects: List<String>,
    val members: List<String>,
)
