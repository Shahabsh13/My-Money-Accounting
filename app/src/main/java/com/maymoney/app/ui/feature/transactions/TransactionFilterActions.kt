package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.domain.model.ReportRangeStep

/**
 * لمس‌های «فیلتر تراکنش» (فاز C، C-1c): دکمهٔ سرصفحه ([onOpen])، بستن/حالت، کادرهای انتخاب ([onToggle] با کلیدهای [INCOME]…
 * [ATTACHMENT])، کادرهای متن ([onText] با [RECEIVED_FROM]…)، پروژه/عضو، کادرهای تاریخ ([onDates] انتخابگر بازه را باز می‌کند)،
 * «ریست»، «اعمال فیلتر»، «پاک کردن فیلترها» و دکمه‌های انتخابگر بازه.
 */
data class TransactionFilterActions(
    val onOpen: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onMode: (Boolean) -> Unit = {},
    val onToggle: (String) -> Unit = {},
    val onText: (String, String) -> Unit = { _, _ -> },
    val onProject: (String) -> Unit = {},
    val onMember: (String) -> Unit = {},
    val onDates: () -> Unit = {},
    val onReset: () -> Unit = {},
    val onApply: () -> Unit = {},
    val onClear: () -> Unit = {},
    val onRangeStep: (ReportRangeStep) -> Unit = {},
    val onRangePrevious: () -> Unit = {},
    val onRangeNext: () -> Unit = {},
    val onRangeDay: (Int) -> Unit = {},
    val onRangeToday: () -> Unit = {},
    val onRangeMonthStart: () -> Unit = {},
    val onRangeYearStart: () -> Unit = {},
    val onRangeConfirm: () -> Unit = {},
    val onRangeCancel: () -> Unit = {},
) {
    companion object {
        const val INCOME = "income"
        const val EXPENSE = "expense"
        const val TRANSFER = "transfer"
        const val CASH = "cash"
        const val BANK = "bank"
        const val CHECK = "check"
        const val ATTACHMENT = "attachment"
        const val RECEIVED_FROM = "receivedFrom"
        const val PAID_TO = "paidTo"
        const val MIN_AMOUNT = "minAmount"
        const val MAX_AMOUNT = "maxAmount"
        const val DESCRIPTION = "description"
    }
}
