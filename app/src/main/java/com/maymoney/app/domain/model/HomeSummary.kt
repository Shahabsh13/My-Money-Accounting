package com.maymoney.app.domain.model

/**
 * اعداد کارت بالای خانه (hero) به همان واحد ذخیره‌شده (پیش از ضریب نمایش ارز).
 *
 * معادل `monthlyIncome/monthlyExpense`، `todayIncome/todayExpense`، `_e` (جمع مانده‌ی بانک‌های فعال) و
 * `$e` (جمع مانده‌ی صندوق‌های فعال) در کامپوننت داشبورد WebView، به‌علاوهٔ بخش اشخاصِ `gk`.
 */
data class HomeSummary(
    val monthIncome: Long,
    val monthExpense: Long,
    val todayIncome: Long,
    val todayExpense: Long,
    val bankBalance: Long,
    val cashBalance: Long,
    /** جمع مانده‌های مثبت سرفصل‌های `group == "person"` با `active` درست (بخش مانده‌ای `totalReceivables`). */
    val personReceivables: Long = 0,
    /** جمع قدرمطلق مانده‌های منفی همان سرفصل‌ها (بخش مانده‌ای `totalPayables`). */
    val personPayables: Long = 0,
    /** سرفصل‌های بانکی فعال با مانده، به ترتیب (`ze`). */
    val banks: List<BankBalance> = emptyList(),
    /** صندوق‌های فعال با مانده، به ترتیب (`Oe` داشبورد: `group === "cash" || type === "cash"`، `active !== false`). */
    val cashBoxes: List<BankBalance> = emptyList(),
)
