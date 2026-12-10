package com.maymoney.app.domain.model

/** دورهٔ فعال صفحه از امروز (`Rt().split("/")` با پیش‌فرض‌های `Mq`). */
data class BudgetPeriod(val year: String, val month: String, val day: Int?) {
    /** پیشوند کلید تاریخ اسناد ماه (`${N}/${b}`). */
    val prefix: String get() = "$year/$month"
}
