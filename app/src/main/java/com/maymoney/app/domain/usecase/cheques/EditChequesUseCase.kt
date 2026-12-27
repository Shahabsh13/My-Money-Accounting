package com.maymoney.app.domain.usecase.cheques

import com.maymoney.app.domain.model.ChequeConfirmTarget
import com.maymoney.app.domain.model.ChequePaymentForm
import com.maymoney.app.domain.model.ChequeReturnDialog
import com.maymoney.app.domain.model.ChequeWriteItem
import com.maymoney.app.domain.model.ChequeWriteOutcome
import com.maymoney.app.domain.repository.ChequeWriteRepository
import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * کنش‌های نوشتن «مدیریت چک‌ها» و دکمه‌های چک کارت بازشدهٔ تراکنش (فاز C، برش C-4) با [ChequeWriteRules]؛ فقط پایگاه دادهٔ
 * پیش‌نمایش Native از طریق [repository]. سند با **ترتیبش** ([position]) شناخته می‌شود، نه `id` (WebView نخستین سند هم‌شناسه را
 * می‌گرفت؛ همان قاعدهٔ B52/B71). قفل 143 ([lock]) پیش از هر دکمهٔ وضعیت بررسی می‌شود، مثل شنوندهٔ کلیک 143 که پیش از `De` و 144
 * اجرا می‌شود. [clock] شناسهٔ زمانی سند پرداخت (`Date.now()`)، [timeOfDay] ساعت «HH:mm:ss»؛ [attachments] تصویر فیش پرداخت را مثل
 * `__hesabnoSaveAttachment` در انبار Native می‌نویسد (`attref:`).
 */
class EditChequesUseCase(
    private val repository: ChequeWriteRepository,
    private val accounts: LedgerAccountsSource,
    private val clock: () -> Long,
    private val timeOfDay: () -> String,
    private val attachments: TransactionAttachmentRepository? = null,
) {
    private var lastId = 0L

    private suspend fun target(position: Int): Pair<ChequeWriteItem, List<ChequeWriteItem>>? {
        val items = repository.load()
        val item = items.firstOrNull { it.transaction.position == position } ?: return null
        return item to items
    }

    /** پیام قفل 143 برای چک [position] یا null. */
    suspend fun lock(position: Int): String? {
        val (item, items) = target(position) ?: return null
        return ChequeWriteRules.lockMessage(item, items)
    }

    /** «تایید وصول/پاس»: قفل ⇒ [ChequeWriteOutcome.Blocked]؛ وگرنه داده‌های انتخابگر/پنجره (null بی چک). */
    suspend fun confirmTarget(position: Int, today: String): Result {
        val (item, items) = target(position) ?: return Result.None
        if (item.transaction.check == null) return Result.None
        ChequeWriteRules.lockMessage(item, items)?.let { return Result.Locked(it) }
        return Result.Confirm(ChequeWriteRules.confirmTarget(item.transaction, today))
    }

    /** `De(id, status, chosen)` با قفل 143 و تاریخ وصول 142؛ نتیجهٔ Saved نوشته شده است. */
    suspend fun changeStatus(position: Int, status: String, chosen: String?, settlementDate: String?): ChequeWriteOutcome {
        val (item, items) = target(position) ?: return ChequeWriteOutcome.Unchanged
        ChequeWriteRules.lockMessage(item, items)?.let { return ChequeWriteOutcome.Blocked(it, lock = true) }
        return write(ChequeWriteRules.changeStatus(item, status, chosen, settlementDate))
    }

    /** «در جریان» (پنجرهٔ وضعیت یا «برگشت به در جریان» کارت): چک لغو معامله‌شده ⇒ شاخهٔ 143، وگرنه `De(id, "in_progress")`. */
    suspend fun resume(position: Int): ChequeWriteOutcome {
        val (item, items) = target(position) ?: return ChequeWriteOutcome.Unchanged
        ChequeWriteRules.lockMessage(item, items)?.let { return ChequeWriteOutcome.Blocked(it, lock = true) }
        return if (ChequeWriteRules.debtCanceled(item.transaction)) write(ChequeWriteRules.resumeDebtCanceled(item))
        else write(ChequeWriteRules.changeStatus(item, "in_progress", null, null))
    }

    /** متن تأیید «در جریان» یا null بی تأیید (135/143؛ [fromStatusSheet] پنجرهٔ «وضعیت چک»، وگرنه دکمهٔ کارت تراکنش). */
    suspend fun resumeConfirm(position: Int, fromStatusSheet: Boolean): String? {
        val (item, _) = target(position) ?: return null
        val t = item.transaction
        return when {
            ChequeWriteRules.debtCanceled(t) -> if (fromStatusSheet) ChequeWriteRules.RESUME_DEBT_CONFIRM else null
            fromStatusSheet -> null
            t.check?.status?.trim()?.lowercase() in setOf("bounced", "refunded") -> ChequeWriteRules.RESUME_CONFIRM
            else -> null
        }
    }

    /**
     * «برگشت خورده»/«مسترد شده»/«برگشت زدن»: قفل ⇒ Locked؛ چک دریافتی (B82) ⇒ Direct؛ پرداختی ⇒ پنجرهٔ 144. «تسویه یا لغو مانده»
     * صفحهٔ چک‌ها ([statusChange] false، `data-hesabno-return-next` اسکریپت 140) همیشه پنجرهٔ 144 را باز می‌کند، دریافتی یا پرداختی.
     */
    suspend fun openReturn(position: Int, checkLock: Boolean = true, statusChange: Boolean = true, separator: String = ChequeWriteRules.FA_SEPARATOR): Result {
        val (item, items) = target(position) ?: return Result.None
        if (item.transaction.check == null) return Result.None
        if (checkLock) ChequeWriteRules.lockMessage(item, items)?.let { return Result.Locked(it) }
        if (statusChange && ChequeWriteRules.directReturn(item.transaction)) return Result.Direct
        return Result.Return(ChequeWriteRules.returnDialog(item.transaction, items, separator))
    }

    /** «معامله / ماندهٔ بدهی لغو شده». */
    suspend fun cancelDebt(position: Int, today: String): ChequeWriteOutcome {
        val (item, items) = target(position) ?: return ChequeWriteOutcome.Unchanged
        return write(ChequeWriteRules.cancelDebt(item, items, today))
    }

    /** فرم «ثبت پرداخت جایگزین». */
    suspend fun paymentForm(position: Int, separator: String = ChequeWriteRules.FA_SEPARATOR): ChequePaymentForm? {
        val (item, items) = target(position) ?: return null
        if (item.transaction.check == null) return null
        return ChequeWriteRules.paymentForm(item.transaction, items, accounts.accounts(), separator)
    }

    /** «ثبت پرداخت جایگزین». */
    suspend fun savePayment(
        position: Int,
        account: String,
        date: String,
        amountDigits: String,
        notes: String,
        attachment: String?,
        attachmentName: String?,
        today: String,
    ): ChequeWriteOutcome {
        val (item, items) = target(position) ?: return ChequeWriteOutcome.Unchanged
        val outcome = ChequeWriteRules.replacementPayment(
            item, items, account, date, amountDigits, notes, attachment, attachmentName, today, nextId(), timeOfDay(),
            ChequeWriteRules.nextDocumentNumber(repository.documentKeys()),
        )
        if (outcome !is ChequeWriteOutcome.Saved || attachment.isNullOrEmpty()) return write(outcome)
        val stored = AddTransactionUseCase.storeAttachment(attachment, attachments)
        val plan = outcome.plan
        val payment = plan.payment?.let { it.copy(transaction = it.transaction.copy(attachment = stored)) }
        return write(ChequeWriteOutcome.Saved(plan.copy(payment = payment)))
    }

    /** «لغو ثبت پرداخت با حساب دیگر» (پس از تأیید). */
    suspend fun cancelResolution(position: Int): ChequeWriteOutcome {
        val (item, _) = target(position) ?: return ChequeWriteOutcome.Unchanged
        return write(ChequeWriteRules.cancelResolution(item))
    }

    private suspend fun write(outcome: ChequeWriteOutcome): ChequeWriteOutcome {
        if (outcome is ChequeWriteOutcome.Saved) repository.apply(outcome.plan)
        return outcome
    }

    private fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    /** نتیجهٔ باز کردن یک پنجرهٔ چک. */
    sealed interface Result {
        data object None : Result
        data class Locked(val message: String) : Result
        data class Confirm(val target: ChequeConfirmTarget) : Result
        data object Direct : Result
        data class Return(val dialog: ChequeReturnDialog) : Result
    }
}
