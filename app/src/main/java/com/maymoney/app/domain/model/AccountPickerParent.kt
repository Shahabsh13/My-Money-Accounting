package com.maymoney.app.domain.model

/**
 * سرگروه درختی (هزینه/درآمد) در انتخابگر: [childCount] همهٔ زیرمجموعه‌های فعال (`Ce`)، [children] زیرمجموعه‌های
 * دیدنی پس از جست‌وجو (`ge`) و [expanded] باز بودن (`B.includes(id) || !!V`).
 */
data class AccountPickerParent(
    val item: PickerAccount,
    val childCount: Int,
    val expanded: Boolean,
    val children: List<PickerAccount>,
)
