package com.maymoney.app.ui.feature.accounts

/** سرگروه هزینه/درآمد: سطر سرگروه، باز بودن و زیرمجموعه‌های دیدنی (فقط وقتی باز است). */
class AccountsParentUi(
    val item: AccountRowUi,
    val expanded: Boolean,
    val children: List<AccountRowUi>,
)
