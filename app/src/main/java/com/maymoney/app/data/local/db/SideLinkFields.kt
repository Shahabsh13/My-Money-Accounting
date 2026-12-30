package com.maymoney.app.data.local.db

import com.maymoney.app.data.local.dao.AccountLinkDao
import com.maymoney.app.data.local.query.AccountLinkSql
import com.maymoney.app.data.local.query.SideLinkRow
import com.maymoney.app.domain.model.AccountLinkField
import com.maymoney.app.domain.model.LinkFieldRef

/**
 * B156 — نگاشت ستون‌های نام سرفصل بیرون از اسناد ([AccountLinkSql.SIDE_LINKS]) به قاعدهٔ ترجیح گروه همان فیلدی که سندِ ساخته‌شده از سطر
 * دارد (مهاجرت ۲ ⇒ ۳ و [AccountLinker] هر دو همین را به کار می‌برند):
 *
 * - بودجه `category` ⇒ دستهٔ سند هزینه؛
 * - دوره‌ای: `category` ⇒ دستهٔ سند با نوع قاعده، `fromAccount` ⇒ `account`، `toAccount` ⇒ `destinationAccount` (`RecurringWriteRules.document`)؛
 * - میانبر: `fromAccount` ⇒ کیف پول (`account`)، `toAccount` ⇒ طرف حساب: دستهٔ سند هزینه/درآمد، مقصد انتقال؛
 * - وام (`destinationAccount`، `downPaymentAccount`، `lotteryReceivedAccount`، `upfrontFeeAccount`) و قسط (`paidFromAccount`) ⇒ کیف پول.
 */
object SideLinkFields {
    fun field(slot: String, type: String?): AccountLinkField = when (slot) {
        AccountLinkSql.SLOT_BUDGET_CATEGORY, AccountLinkSql.SLOT_RECURRING_CATEGORY -> AccountLinkField.CATEGORY
        AccountLinkSql.SLOT_RECURRING_TO -> AccountLinkField.DESTINATION
        AccountLinkSql.SLOT_SHORTCUT_TO -> if (type == "expense" || type == "income") AccountLinkField.CATEGORY else AccountLinkField.DESTINATION
        else -> AccountLinkField.ACCOUNT
    }

    fun refs(rows: List<SideLinkRow>): List<LinkFieldRef> =
        rows.map { LinkFieldRef(it.rowId, it.slot, field(it.slot, it.type), it.type, it.name, it.id) }

    /** نوشتن شناسهٔ یک مرجع با DAO. */
    suspend fun write(dao: AccountLinkDao, ref: LinkFieldRef) {
        val rowId = ref.rowId
        val id = ref.id
        when (ref.slot) {
            AccountLinkSql.SLOT_BUDGET_CATEGORY -> dao.setBudgetCategory(rowId, id)
            AccountLinkSql.SLOT_RECURRING_CATEGORY -> dao.setRecurringCategory(rowId, id)
            AccountLinkSql.SLOT_RECURRING_FROM -> dao.setRecurringFrom(rowId, id)
            AccountLinkSql.SLOT_RECURRING_TO -> dao.setRecurringTo(rowId, id)
            AccountLinkSql.SLOT_SHORTCUT_FROM -> dao.setShortcutFrom(rowId, id)
            AccountLinkSql.SLOT_SHORTCUT_TO -> dao.setShortcutTo(rowId, id)
            AccountLinkSql.SLOT_LOAN_DESTINATION -> dao.setLoanDestination(rowId, id)
            AccountLinkSql.SLOT_LOAN_DOWN_PAYMENT -> dao.setLoanDownPayment(rowId, id)
            AccountLinkSql.SLOT_LOAN_LOTTERY -> dao.setLoanLottery(rowId, id)
            AccountLinkSql.SLOT_LOAN_UPFRONT_FEE -> dao.setLoanUpfrontFee(rowId, id)
            AccountLinkSql.SLOT_INSTALLMENT_PAID_FROM -> dao.setInstallmentPaidFrom(rowId, id)
            else -> error("unknown link slot: ${ref.slot}")
        }
    }
}
