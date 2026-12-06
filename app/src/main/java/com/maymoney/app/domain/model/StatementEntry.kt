package com.maymoney.app.domain.model

/** یک ردیف صورت‌حساب حساب با مانده‌ی روان (همان ردیف `reporting.statement` در JS). */
data class StatementEntry(
    /** ترتیب سند در آرایهٔ اصلی. */
    val index: Int,
    val id: LegacyId?,
    val date: String?,
    val type: String?,
    val description: String,
    val amount: Long?,
    val deltaBalance: Long,
    val debits: Long,
    val credits: Long,
    val balance: Long,
)
