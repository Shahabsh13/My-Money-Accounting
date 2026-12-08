package com.maymoney.app.domain.model

/**
 * یک سرگروه (هزینه/درآمد) در صفحهٔ «سرفصل حساب‌ها» (`I9` در `067-inline.js`).
 *
 * @property item سرگروه (`parentId === null` صریح).
 * @property childCount تعداد همهٔ زیرمجموعه‌ها، فعال و غیرفعال (`Q.length` = «تفصیلی N»).
 * @property expanded باز بودن (فقط با لمس؛ جست‌وجو باز نمی‌کند: `u.includes(id)`).
 * @property children زیرمجموعه‌های دیدنی وقتی باز است، پس از فیلتر جست‌وجو؛ بسته = خالی.
 */
data class AccountsPageParent(
    val item: PickerAccount,
    val childCount: Int,
    val expanded: Boolean,
    val children: List<PickerAccount>,
)
