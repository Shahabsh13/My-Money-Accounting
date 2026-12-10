package com.maymoney.app.domain.model

/** کارت «وضعیت کل بودجه ماه» (`V`، `X`، `B`، `ee`، `ce`، `re` در `Mq`). */
data class BudgetOverview(
    /** سقف ماهانه: سقف اولین بودجهٔ `ALL_EXPENSES` دوره، وگرنه جمع سقف بقیه. */
    val limit: Long,
    /** «مخارج واقعی انجام‌شده»: جمع هزینهٔ همهٔ اسناد ماه. */
    val spent: Long,
    /** «مانده مجاز تا پایان ماه». */
    val remaining: Long,
    val percent: Long,
    val level: BudgetStatusLevel,
    /** روزهای باقی‌ماندهٔ ماه شامل امروز (حداقل ۱). */
    val daysLeft: Int,
    /** «سقف هزینه روزانه» = `Math.round(remaining / daysLeft)`. */
    val dailyAllowance: Long,
)
