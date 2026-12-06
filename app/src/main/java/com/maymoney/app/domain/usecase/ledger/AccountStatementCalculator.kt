package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountStatement
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.StatementEntry

/**
 * صورت‌حساب یک حساب — معادل `reporting.statement` در JS:
 * - حساب هدف: اولین حسابی که شناسه‌اش برابر [ref] است یا `nameKey(name) == nameKey(ref)`؛
 * - مانده‌ی روان با همان گام سند ([LedgerStep.apply]) به ترتیب ثبت اسناد (نه تاریخ)؛
 * - برش بازه با مقایسهٔ **رشته‌ای** `String(date || "")` (همان رفتار JS، حتی برای تاریخ بی‌صفر)؛
 * - مانده‌ی ابتدای بازه = اولیه + جمع تغییرهای پیش از [from]؛ مانده پایانی = ابتدای بازه + جمع تغییرهای بازه.
 *
 * [documents] می‌تواند فقط زیرمجموعهٔ اسنادی باشد که ممکن است حساب را لمس کنند (به ترتیب اصلی)؛ سندی
 * که حساب را لمس نکند هیچ اثری ندارد. شمارهٔ ردیف از [LedgerDocument.position] می‌آید.
 */
object AccountStatementCalculator {
    /** اندیس حساب هدف یا -1. */
    fun findTarget(accounts: List<Account>, ref: LegacyId): Int {
        val key = JsText.nameKey(ref.text)
        return accounts.indexOfFirst { it.id == ref || JsText.nameKey(it.name) == key }
    }

    fun statement(accounts: List<Account>, documents: List<LedgerDocument>, ref: LegacyId, from: String?, to: String?): AccountStatement? {
        val target = findTarget(accounts, ref)
        if (target == -1) return null
        val context = AccountContext.buildAll(accounts)[target]
        val state = LedgerState(balance = context.initialBalance)
        val entries = ArrayList<StatementEntry>()
        for (t in documents) {
            val beforeBalance = state.balance
            val beforeDebits = state.debits
            val beforeCredits = state.credits
            if (LedgerStep.apply(state, context, t)) {
                entries.add(
                    StatementEntry(
                        index = t.position,
                        id = t.id,
                        date = t.date,
                        type = t.type,
                        description = listOf(t.title, t.description, t.category, t.account).firstOrNull { !it.isNullOrEmpty() } ?: "",
                        amount = t.amount,
                        deltaBalance = state.balance - beforeBalance,
                        debits = state.debits - beforeDebits,
                        credits = state.credits - beforeCredits,
                        balance = state.balance,
                    ),
                )
            }
        }
        val fromKey = from?.takeIf { it.isNotEmpty() }
        val toKey = to?.takeIf { it.isNotEmpty() }
        var deltaBeforeFrom = 0L
        var deltaVisible = 0L
        val visible = ArrayList<StatementEntry>()
        for (entry in entries) {
            val date = entry.date ?: ""
            val inRange = (fromKey == null || date >= fromKey) && (toKey == null || date <= toKey)
            if (inRange) visible.add(entry)
            if (fromKey != null && date < fromKey) deltaBeforeFrom += entry.deltaBalance
            else if (inRange) deltaVisible += entry.deltaBalance
        }
        val opening = context.initialBalance + deltaBeforeFrom
        return AccountStatement(
            accountId = context.account.id,
            name = context.account.name,
            group = context.account.group,
            openingBalance = opening,
            entries = visible,
            closingBalance = opening + deltaVisible,
            initialBalance = context.initialBalance,
            finalBalance = state.balance,
            totalDebits = state.debits,
            totalCredits = state.credits,
            invalidAmount = state.invalid,
        )
    }
}
