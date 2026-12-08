package com.maymoney.app.domain.model

/**
 * محتوای انتخابگر درختی حساب برای گروه فعال: زبانه‌ها (`T`)، گروه فعال (`re`)، درختی بودن (`K`)، تعداد سرفصل‌های
 * گروه (`Q.length`)، سنجاق‌شده‌های دیدنی (`ne`، فقط بدون جست‌وجو)، سرگروه‌ها (`ae`) یا فهرست ساده (`Z`).
 */
data class AccountPickerView(
    val groups: List<AccountPickerGroup>,
    val group: AccountPickerGroup,
    val hierarchical: Boolean,
    val total: Int,
    val pinned: List<PickerAccount>,
    val parents: List<AccountPickerParent>,
    val flat: List<PickerAccount>,
)
