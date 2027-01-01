package com.maymoney.app.domain.model

/**
 * محتوای صفحهٔ «سرفصل حساب‌ها» (`I9`) برای گروه فعال: همهٔ زبانه‌های `sl`، گروه فعال (`_`)، درختی بودن (`z`)،
 * تعداد همهٔ سرفصل‌های گروه با غیرفعال‌ها (`T.length`)، سنجاق‌شده‌ها (`re`؛ با جست‌وجو هم دیده می‌شوند)،
 * سرگروه‌های دیدنی (`E`) یا فهرست ساده.
 */
data class AccountsPageView(
    val groups: List<AccountPickerGroup>,
    val group: AccountPickerGroup,
    val hierarchical: Boolean,
    val total: Int,
    val pinned: List<PickerAccount>,
    val parents: List<AccountsPageParent>,
    val flat: List<PickerAccount>,
    /** B235: سرفصل‌های منطبق با جست‌وجو برای برجسته‌سازی (فقط با `autoExpand` و جست‌وجوی ناخالی؛ وگرنه خالی). */
    val highlighted: Set<PickerAccount> = emptySet(),
)
