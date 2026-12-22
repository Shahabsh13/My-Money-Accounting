package com.maymoney.app.domain.model

/** کارت یک سرفصل بودجه در فهرست «سرفصل‌های بودجه‌بندی‌شده» (`P.map` در `Mq`). مبالغ Long به واحد ذخیره‌شده. */
data class BudgetCard(
    val id: LegacyId?,
    val title: String,
    /** متن «سرفصل: …» (برای `ALL_EXPENSES` «کل هزینه‌ها»). */
    val categoryLabel: String,
    /** دستهٔ پیش‌پر «ثبت هزینه در این سرفصل» (null برای کل هزینه‌ها)؛ فاز C (C-6) قالب فرم ثبت هزینه. */
    val expenseCategory: String?,
    val rollover: Boolean,
    val limit: Long,
    val spent: Long,
    val remaining: Long,
    /** `Math.round(spent / limit * 100)` (صفر وقتی سقف صفر است)؛ عرض نوار = `min(100, percent)`. */
    val percent: Long,
    val level: BudgetStatusLevel,
    /** فاز C (C-6): جای قلم در آرایهٔ `hesabno:budgets` (ویرایش و حذف همان قلم، B52)؛ ۱- یعنی نامعلوم. */
    val position: Int = -1,
)
