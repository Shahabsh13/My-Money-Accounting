package com.maymoney.app.domain.model

/**
 * یک پروژه یا عضو خانواده در «اعضای خانواده و پروژه‌ها» (اسکریپت 109، بند 9-6): [documents] اسنادی که فیلد صریح `project` /
 * `familyMember` آن‌ها همین نام است (به ترتیب اصلی)، دریافت و هزینه با قاعدهٔ همهٔ گزارش‌ها (تصمیم ۴) و پرچم مبلغ نامعتبر.
 */
data class FamilyProjectEntry(
    val name: String,
    val documents: List<StatementDocument>,
    val income: Long,
    val expense: Long,
    val invalidAmount: Boolean,
) {
    val net: Long get() = income - expense
}
