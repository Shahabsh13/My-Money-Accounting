package com.maymoney.app.domain.usecase.loans

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.LoanDocumentDraft
import com.maymoney.app.domain.model.LoanDocumentRef
import com.maymoney.app.domain.model.LoanWriteOutcome
import com.maymoney.app.domain.model.LoanWritePlan
import com.maymoney.app.domain.model.LoanWriteSnapshot

/**
 * قواعد خالص دکمه‌های نوشتن صفحهٔ «وام‌ها و تسهیلات» / «خرید و اقساط» (فاز C، برش C-5)، پورت کد واقعی `067-inline.js`:
 * کنش‌های `Sq` (`Xt` «تایید و ثبت پرداخت قسط»، `Lt` «تایید لغو پرداخت»، `zt` «تایید دریافت و واریز به حساب»، `Et` «حذف کامل»)،
 * `onAddTransaction` لایهٔ `wrapPaymentJsx` (شمارهٔ سند `max + 1` بی شمارهٔ برچسب‌زمانی، عنوان = شرح، «شرح / توضیحات» و پیوست
 * پرداخت) و `hasLinkedTransactions` اسکریپت 194. مقایسه‌های `===` با برابری [LegacyId] و `String(x) === String(y)` با [js].
 *
 * اصلاح‌های فقط Native: **B90** سند با تاریخ بعد از پایان سال مالی فعال (`Fe` آن را رد می‌کند) ⇒ کل کنش رد می‌شود (WebView قسط را
 * پرداخت‌شده یا وجه قرعه را دریافت‌شده علامت می‌زند و فقط سند را نمی‌سازد)؛ **B92** قفل 194 روی همان کارت لمس‌شده (WebView وام را با
 * متن کارت پیدا می‌کند و با نام تکراری یا نام درون نام دیگر قفل را جا می‌اندازد).
 */
object LoanWriteRules {
    const val EDIT_LOCKED =
        "این وام یا خرید اقساطی تراکنش ثبت‌شده دارد و تا زمانی که تراکنش‌های مرتبط وجود دارند، قابل ویرایش نیست. ابتدا تراکنش‌های مرتبط را از بخش تراکنش‌ها حذف کنید."
    const val DELETE_LOCKED =
        "این وام یا خرید اقساطی تراکنش ثبت‌شده دارد و قابل حذف نیست. ابتدا تراکنش‌های مرتبط را از بخش تراکنش‌ها حذف کنید."

    /** `String(x)` جاوااسکریپت (کلید نبود ⇒ "undefined"). */
    fun js(id: LegacyId?): String = id?.text ?: "undefined"

    /** `te`: ارقام لاتین ⇒ فارسی؛ null ⇒ "". */
    fun te(value: String?): String = value?.map { if (it in '0'..'9') "۰۱۲۳۴۵۶۷۸۹"[it - '0'] else it }?.joinToString("") ?: ""

    private val NUMBER = Regex("^[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?$")

    /** `Number(x)`: رشتهٔ خالی ⇒ ۰، متن غیرعددی ⇒ NaN (null)، نبود کلید ⇒ NaN. */
    fun jsNumber(id: LegacyId?): Double? {
        id ?: return null
        val text = id.text.trim()
        if (text.isEmpty()) return 0.0
        if (!NUMBER.matches(text)) return null
        return text.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    private fun numberText(value: Double): String =
        if (value == Math.floor(value) && Math.abs(value) < 1e21) value.toLong().toString() else value.toString()

    /**
     * `nextDocumentNumber` لایهٔ `wrapPaymentJsx`: بیشینهٔ `Number(documentNumber)` متناهی (شمارهٔ برابر شناسهٔ برچسب‌زمانی > 1e12 به
     * حساب نمی‌آید) + ۱.
     */
    fun nextDocumentNumber(documents: List<LoanDocumentRef>): LegacyId {
        var max = 0.0
        for (d in documents) {
            val value = jsNumber(d.documentNumber) ?: continue
            val id = jsNumber(d.id)
            if (id != null && id > 1e12 && value == id) continue
            max = maxOf(max, value)
        }
        return LegacyId(numberText(max + 1), true)
    }

    /** 194 `hasLinkedTransactions`: سندی با `loanId` همین وام یا `installmentId`/`transactionId` یکی از اقساط آن. */
    fun isLinked(loan: Loan, installments: List<Installment>, documents: List<LoanDocumentRef>): Boolean {
        val id = loan.id ?: return false
        val own = installments.filter { js(it.loanId) == id.text }
        return documents.any { d ->
            if (d.loanId != null && d.loanId.text == id.text) return@any true
            own.any { inst ->
                (d.installmentId != null && d.installmentId.text == js(inst.id)) ||
                    (inst.transactionId != null && inst.transactionId.text == js(d.id))
            }
        }
    }

    /** پیام قفل 194 دکمهٔ ویرایش (B92: وام همان کارت)؛ null یعنی آزاد. */
    fun editLock(snapshot: LoanWriteSnapshot, loanPosition: Int): String? {
        val loan = snapshot.loans.getOrNull(loanPosition) ?: return null
        return if (isLinked(loan, snapshot.installments, snapshot.documents)) EDIT_LOCKED else null
    }

    /** `Oe[0].name`: نخستین حساب بانک/صندوق (پیش‌فرض حساب پرداخت و واریز قرعه)؛ "" اگر نیست. */
    fun defaultAccount(accounts: List<Account>): String = accounts.firstOrNull { it.group == "bank" || it.group == "cash" }?.name.orEmpty()

    /** سرفصل سند پرداخت قسط (`Xt`). */
    fun installmentCategory(loanType: String?): String = when (loanType) {
        "lottery" -> "سهم قرعه‌کشی خانگی"
        "purchase", "other_installment" -> "قسط خرید کالا و خدمات"
        else -> "پرداخت قسط وام"
    }

    /** `__hesabnoTransactionDateAfterFiscalEnd`: [fiscalEnd] کلید پایان سال فعال ("" = بی سقف). */
    fun afterFiscalEnd(dateKey: String, fiscalEnd: String): Boolean = fiscalEnd.isNotEmpty() && dateKey.isNotEmpty() && dateKey > fiscalEnd

    /** `__hesabnoFiscalDateLimitMessage`. */
    fun fiscalMessage(fiscalEnd: String): String =
        if (fiscalEnd.isNotEmpty()) "تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (${te(fiscalEnd)}) باشد."
        else "تاریخ سند خارج از بازه مجاز دوره مالی فعال است."

    /** پیام `Fe` پس از ثبت سند. */
    fun savedToast(doc: LoanDocumentDraft): String = "سند شماره #${te(doc.documentNumber.text)} با موفقیت ثبت شد ✓"

    private fun reindexLoans(list: List<Loan>) = list.mapIndexed { i, l -> l.copy(position = i) }
    private fun reindexInstallments(list: List<Installment>) = list.mapIndexed { i, x -> x.copy(position = i) }

    /**
     * `Xt`. [date] تاریخ پرداخت (`B0` با سقف امروز)، [account] حساب پرداخت‌کننده (`ne`، شاید "")، [notes]/[attachment] پیش‌نویس
     * «شرح / توضیحات» و «تصویر فیش» (`paymentDraft`)، [newId] `__hesabnoNextId()`، [dateKey] کلید سال مالی تاریخ، [fiscalEnd] پایان سال فعال.
     */
    fun pay(
        snapshot: LoanWriteSnapshot,
        installmentPosition: Int,
        date: String,
        account: String,
        notes: String,
        attachment: String?,
        newId: Long,
        dateKey: String,
        fiscalEnd: String,
    ): LoanWriteOutcome {
        val target = snapshot.installments.getOrNull(installmentPosition) ?: return LoanWriteOutcome.Unchanged
        if (snapshot.installments.any { js(it.id) == js(target.id) && it.status == "paid" }) return LoanWriteOutcome.Unchanged
        if (snapshot.documents.any { js(it.loanId) == js(target.loanId) && js(it.installmentId) == js(target.id) && it.type == "expense" }) {
            return LoanWriteOutcome.Unchanged
        }
        val document = if (account.isNotEmpty()) {
            if (afterFiscalEnd(dateKey, fiscalEnd)) return LoanWriteOutcome.Refused(fiscalMessage(fiscalEnd))
            val loan = snapshot.loans.firstOrNull { it.id == target.loanId }
            val description = "پرداخت قسط ${te(target.installmentNumber?.toString())} از ${te(target.totalInstallments?.toString())} ${target.loanName ?: "undefined"}"
            val manual = notes.trim()
            LoanDocumentDraft(
                id = LegacyId(newId.toString(), true),
                documentNumber = nextDocumentNumber(snapshot.documents),
                amount = target.amount,
                type = "expense",
                account = account,
                category = installmentCategory(loan?.type),
                date = date,
                description = description,
                loanId = target.loanId,
                installmentId = target.id,
                notes = manual.takeIf { it.isNotEmpty() },
                attachment = attachment?.takeIf { it.isNotEmpty() },
            )
        } else {
            null
        }
        val installments = snapshot.installments.map { if (it.id == target.id) it.copy(status = "paid", paidDate = date, paidFromAccount = account) else it }
        val own = installments.filter { it.loanId == target.loanId }
        val completed = own.isNotEmpty() && own.all { it.status == "paid" }
        val loans = if (completed) snapshot.loans.map { if (it.id == target.loanId) it.copy(status = "completed") else it } else snapshot.loans
        return LoanWriteOutcome.Saved(
            LoanWritePlan(
                loans = reindexLoans(loans),
                installments = reindexInstallments(installments),
                newDocuments = listOfNotNull(document),
                toast = document?.let(::savedToast),
            ),
        )
    }

    /** `Lt`: حذف اسناد هزینهٔ پیوسته، قسط ⇒ «در انتظار پرداخت» بی کلیدهای پرداخت، وام ⇒ `active`. */
    fun cancelPayment(snapshot: LoanWriteSnapshot, installmentPosition: Int): LoanWriteOutcome {
        val target = snapshot.installments.getOrNull(installmentPosition) ?: return LoanWriteOutcome.Unchanged
        val remove = snapshot.documents
            .filter { js(it.loanId) == js(target.loanId) && js(it.installmentId) == js(target.id) && it.type == "expense" }
            .map { it.position }
        val installments = snapshot.installments.map {
            if (it.id == target.id) it.copy(status = "pending", paidDate = null, paidFromAccount = null, transactionId = null) else it
        }
        val loans = snapshot.loans.map { if (it.id == target.loanId) it.copy(status = "active") else it }
        return LoanWriteOutcome.Saved(LoanWritePlan(reindexLoans(loans), reindexInstallments(installments), removeDocuments = remove))
    }

    /** `zt`: وام ⇒ وجه قرعه دریافت‌شده با تاریخ و حساب؛ با حساب سند درآمد «دریافت سهم قرعه‌کشی خانگی». */
    fun lotteryReceived(
        snapshot: LoanWriteSnapshot,
        loanPosition: Int,
        date: String,
        account: String,
        newId: Long,
        dateKey: String,
        fiscalEnd: String,
    ): LoanWriteOutcome {
        val loan = snapshot.loans.getOrNull(loanPosition) ?: return LoanWriteOutcome.Unchanged
        val document = if (account.isNotEmpty()) {
            if (afterFiscalEnd(dateKey, fiscalEnd)) return LoanWriteOutcome.Refused(fiscalMessage(fiscalEnd))
            val description = "دریافت کل وجه قرعه‌کشی ${loan.name ?: "undefined"}"
            LoanDocumentDraft(
                id = LegacyId(newId.toString(), true),
                documentNumber = nextDocumentNumber(snapshot.documents),
                amount = loan.amount,
                type = "income",
                account = account,
                category = "دریافت سهم قرعه‌کشی خانگی",
                date = date,
                description = description,
                loanId = loan.id,
                installmentId = null,
            )
        } else {
            null
        }
        val loans = snapshot.loans.map {
            if (it.id == loan.id) it.copy(isLotteryReceived = true, lotteryReceivedDate = date, lotteryReceivedAccount = account) else it
        }
        return LoanWriteOutcome.Saved(
            LoanWritePlan(reindexLoans(loans), snapshot.installments, newDocuments = listOfNotNull(document), toast = document?.let(::savedToast)),
        )
    }

    /** دکمهٔ حذف: قفل 194 (B92)، وگرنه `Et` (وام‌ها با همان شناسه و اقساط آن). */
    fun delete(snapshot: LoanWriteSnapshot, loanPosition: Int): LoanWriteOutcome {
        val loan = snapshot.loans.getOrNull(loanPosition) ?: return LoanWriteOutcome.Unchanged
        if (isLinked(loan, snapshot.installments, snapshot.documents)) return LoanWriteOutcome.Locked(DELETE_LOCKED)
        return LoanWriteOutcome.Saved(
            LoanWritePlan(
                reindexLoans(snapshot.loans.filter { it.id != loan.id }),
                reindexInstallments(snapshot.installments.filter { it.loanId != loan.id }),
            ),
        )
    }
}
