package com.maymoney.app.domain.model

/**
 * قالب پیش‌پر فرم ثبت سند از یک میانبر (`J(type, shortcut)` ← `initialShortcut` در `Vq`): نوع، مبلغ رشته‌ای،
 * نام حساب ردیف اول (`to`) و دوم (`from`)، شرح و نام میانبر.
 */
data class TransactionTemplate(
    val type: String,
    val amount: String?,
    val to: String?,
    val from: String?,
    val description: String?,
    val name: String?,
    /** فاز C (C-2): پروژه و عضو خانوادهٔ میانبر (`n.project`/`n.familyMember`). */
    val project: String? = null,
    val familyMember: String? = null,
)
