package com.maymoney.app.domain.model

/**
 * حساب یا سرفصلی که «خلاصه گزارش مالی» برای آن ساخته می‌شود (`o` در `U9`). [groupId] گروه حساب (`expense`، `income`،
 * `bank`، …)، [name] نام نمایش («کل هزینه‌ها» برای سرگروه)، [accountId] شناسهٔ سرفصل برای معین/تفصیلی.
 */
data class FinancialSummarySelection(
    val kind: FinancialSummarySelectionKind,
    val groupId: String,
    val name: String,
    val accountId: LegacyId? = null,
)
