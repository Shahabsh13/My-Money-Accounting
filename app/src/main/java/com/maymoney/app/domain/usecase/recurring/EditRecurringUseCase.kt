package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.RecurringFormDraft
import com.maymoney.app.domain.model.RecurringRegisterResult
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.RecurringSaveResult
import com.maymoney.app.domain.repository.RecurringWriteRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
import com.maymoney.app.domain.usecase.transactions.AddTransactionRules
import com.maymoney.app.domain.usecase.transactions.TransactionDateLimitRules

/**
 * دکمه‌های نوشتن «تراکنش‌های دوره‌ای» (فاز C، C-7): فرم `Eq` (ثبت/ویرایش)، توقف/فعال‌سازی، حذف و «ثبت نوبت جاری». فقط پایگاه
 * پیش‌نمایش Native از راه [repository] (و سند نوبت در `transactions`)؛ هرگز `kv_store`/WebView. هر کنش با **جای** قاعده
 * (B103؛ WebView با `id`، پس همهٔ هم‌شناسه‌ها). [clock] زمان میلی‌ثانیه‌ای شناسه (`__hesabnoNextId`)، [timeOfDay] ساعت `lh`،
 * [fiscalEnd] کلید پایان سال مالی فعال ("" = بی سقف؛ `__hesabnoTransactionDateAllowed` در `Fe`).
 */
class EditRecurringUseCase(
    private val repository: RecurringWriteRepository,
    private val documents: TransactionListRepository,
    private val accounts: suspend () -> List<Account>,
    private val clock: () -> Long,
    private val timeOfDay: () -> String,
    private val fiscalEnd: suspend () -> String,
) {
    private var lastId = 0L

    /** `__hesabnoNextId()`. */
    private fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    suspend fun accounts(): List<Account> = accounts.invoke()

    /** قاعدهٔ [position] (فرم ویرایش)؛ null اگر دیگر نیست. */
    suspend fun ruleAt(position: Int): RecurringRule? = repository.rules().firstOrNull { it.position == position }

    /** «ثبت و فعال‌سازی» ([editingPosition] null ⇒ ابتدای آرایه) یا «ذخیره تغییرات» (همان قلم، B103/B104). */
    suspend fun save(draft: RecurringFormDraft, editingPosition: Int?, today: String): RecurringSaveResult {
        val all = accounts.invoke()
        val errors = RecurringWriteRules.validate(draft, all)
        if (errors.any) return RecurringSaveResult.Invalid(errors)
        if (editingPosition == null) {
            val rule = RecurringWriteRules.record(draft, null, nextId(), today, all)
            repository.insertFirst(rule)
            return RecurringSaveResult.Saved(rule, edited = false)
        }
        val editing = ruleAt(editingPosition) ?: return RecurringSaveResult.Missing
        val rule = RecurringWriteRules.record(draft, editing, 0L, today, all)
        if (!repository.replaceAt(editingPosition, rule, RecurringWriteRules.CARRIED_KEYS)) return RecurringSaveResult.Missing
        return RecurringSaveResult.Saved(rule, edited = true)
    }

    /** توقف/فعال‌سازی (`P`)؛ متن پیام یا null اگر قاعده نبود. قاعدهٔ تکمیل‌شده دکمه ندارد (اصلاح ۷ صفحه). */
    suspend fun toggle(position: Int): String? {
        val rule = ruleAt(position) ?: return null
        if (rule.status == "completed") return null
        val next = RecurringWriteRules.toggled(rule)
        if (!repository.updateAt(position, next)) return null
        return RecurringWriteRules.toggleToast(rule, next.status)
    }

    /** سطل کارت (`I`، بی پنجرهٔ تأیید مثل WebView): فقط همان قلم. */
    suspend fun delete(position: Int): Boolean = repository.deleteAt(position)

    /** «ثبت نوبت جاری» (`U` + `Fe`): سند در ابتدای اسناد و قاعدهٔ بعدی در یک تراکنش؛ B98…B101. */
    suspend fun register(position: Int, today: String): RecurringRegisterResult {
        val rule = ruleAt(position) ?: return RecurringRegisterResult.Missing
        if (!RecurringWriteRules.canRegister(rule)) return RecurringRegisterResult.Missing
        val amount = rule.amount
        if (amount == null || amount <= 0L) return RecurringRegisterResult.Refused(RecurringWriteRules.invalidAmountMessage(rule))
        val end = fiscalEnd()
        if (LoanWriteRules.afterFiscalEnd(TransactionDateLimitRules.fiscalDateKey(today), end)) {
            return RecurringRegisterResult.Refused(LoanWriteRules.fiscalMessage(end))
        }
        val number = AddTransactionRules.nextDocumentNumber(documents.getListKeys())
        val document = RecurringWriteRules.document(rule, nextId(), number, today, timeOfDay())
        val next = RecurringWriteRules.afterRegister(rule, today)
        if (!repository.register(position, next, document)) return RecurringRegisterResult.Missing
        return RecurringRegisterResult.Registered(document, next, RecurringWriteRules.registerToast(rule))
    }
}
