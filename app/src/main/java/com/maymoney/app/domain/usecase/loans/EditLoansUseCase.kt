package com.maymoney.app.domain.usecase.loans

import com.maymoney.app.domain.model.LoanFormDraft
import com.maymoney.app.domain.model.LoanFormResult
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.LoanWriteSnapshot
import com.maymoney.app.domain.repository.LoanWriteRepository
import com.maymoney.app.domain.usecase.transactions.TransactionDateLimitRules

/**
 * کنش‌های نوشتن «وام‌ها و تسهیلات» / «خرید و اقساط» (فاز C، برش C-5) با [LoanWriteRules]؛ فقط پایگاه پیش‌نمایش Native از راه
 * [repository]. وام و قسط با **ترتیبشان** شناخته می‌شوند (کارت/ردیف لمس‌شده). [fiscalEnd] کلید پایان سال مالی فعال
 * (`__hesabnoActiveFiscalEndDate`، "" = بی سقف) و [clock] شناسهٔ سند تازه (`__hesabnoNextId` = `Date.now()` یکنوا).
 */
class EditLoansUseCase(
    private val repository: LoanWriteRepository,
    private val fiscalEnd: suspend () -> String,
    private val clock: () -> Long,
) {
    private var lastId = 0L

    private fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    suspend fun snapshot(): LoanWriteSnapshot = repository.load()

    /** پیام قفل 194 دکمهٔ ویرایش یا null. */
    suspend fun editLock(loanPosition: Int): String? = LoanWriteRules.editLock(repository.load(), loanPosition)

    suspend fun pay(installmentPosition: Int, date: String, account: String, notes: String, attachment: String? = null): LoanWriteOutcome =
        write(
            LoanWriteRules.pay(
                repository.load(), installmentPosition, date, account, notes, attachment, nextId(),
                TransactionDateLimitRules.fiscalDateKey(date), fiscalEnd(),
            ),
        )

    suspend fun cancelPayment(installmentPosition: Int): LoanWriteOutcome =
        write(LoanWriteRules.cancelPayment(repository.load(), installmentPosition))

    suspend fun lotteryReceived(loanPosition: Int, date: String, account: String): LoanWriteOutcome =
        write(
            LoanWriteRules.lotteryReceived(
                repository.load(), loanPosition, date, account, nextId(), TransactionDateLimitRules.fiscalDateKey(date), fiscalEnd(),
            ),
        )

    suspend fun delete(loanPosition: Int): LoanWriteOutcome = write(LoanWriteRules.delete(repository.load(), loanPosition))

    // ── فاز C (C-5b): فرم افزودن/ویرایش ([LoanFormRules]) ──

    /** فرم ویرایش وام در [loanPosition] اگر آزاد است (قفل 194 را [editLock] می‌سنجد)؛ null اگر وام نیست یا قفل است. */
    suspend fun openEditForm(loanPosition: Int, firstAccount: String, today: String): LoanFormDraft? {
        val snapshot = repository.load()
        val loan = snapshot.loans.getOrNull(loanPosition) ?: return null
        if (LoanWriteRules.editLock(snapshot, loanPosition) != null) return null
        return LoanFormRules.openEdit(loan, loanPosition, firstAccount, today)
    }

    /**
     * ارسال فرم ([LoanFormRules.submit]): خطا ⇒ فرم با پیام؛ وگرنه وام/اقساط/اسناد در یک تراکنش. [alertDaysRaw] مقدار خام
     * `hesabno:checkAlertDays` (فقط خواندنی).
     */
    suspend fun submitForm(draft: LoanFormDraft, today: String, alertDaysRaw: String?): LoanFormResult {
        val result = LoanFormRules.submit(
            draft, repository.load(), nextId(), ::nextId, today, LoanFormRules.alertDays(alertDaysRaw),
            TransactionDateLimitRules::fiscalDateKey, fiscalEnd(),
        )
        if (result is LoanFormResult.Written) write(result.outcome)
        return result
    }

    private suspend fun write(outcome: LoanWriteOutcome): LoanWriteOutcome {
        if (outcome is LoanWriteOutcome.Saved) repository.apply(outcome.plan)
        return outcome
    }
}
