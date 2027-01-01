package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.ChequeCounts
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.HomeCards
import com.maymoney.app.domain.model.SmsCounts
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.TransactionRepository
import java.time.LocalDate

/**
 * داده‌های کارت‌های ثابت «چک‌ها» و «پیامبانک» و بخش چک/قسط نوار «طلب و بدهی اشخاص» خانه.
 *
 * فقط اسناد دارای شیء چک خوانده می‌شوند (نه کل اسناد). فیلدهایی که در مدل دامنه ستون ندارند (`check.date`
 * و مقدار غیربولی `isRegistered`) با تابع‌های تزریقی از لایهٔ data خوانده می‌شوند.
 */
class GetHomeCardsUseCase(
    private val transactions: TransactionRepository,
    private val bankSms: BankSmsRepository,
    private val installments: InstallmentRepository,
    private val checkDateFallback: (EmbeddedCheck) -> String?,
    private val isSmsRegistered: (BankSms) -> Boolean,
    /** B222: شمار پیامک‌ها با تعریف صفحهٔ پیامبانک ([com.maymoney.app.domain.usecase.payambank.GetBankSmsCountsUseCase]). */
    private val smsCounts: (suspend () -> SmsCounts)? = null,
) {
    /** [today] تاریخ میلادی محلی دستگاه (`new Date()` در اسکریپت). */
    suspend operator fun invoke(today: LocalDate): HomeCards {
        val checks = transactions.getWithEmbeddedCheck()
        val open = checks.filter(HomeCardRules::isOpen)
        val near = open.count { tx ->
            val check = tx.check ?: return@count false
            val days = HomeCardRules.daysUntil(HomeCardRules.rawDueDate(check.dueDate, checkDateFallback(check)), today)
            days != null && days <= NEAR_DAYS
        }
        val cheques = ChequeCounts(
            near = near,
            outgoing = open.count { it.type == "expense" },
            received = checks.count(HomeCardRules::isReceived),
        )

        // اصلاح Native (گذر ناسازگاری‌ها): در JS `N += amount` با یک مبلغ گم‌شده NaN می‌شود و کل «طلب/بدهی و اقساط» (و «مانده
        // اقساط» ویجت وام‌ها) «۰» نشان داده می‌شود؛ Native مبلغ گم‌شده را صفر می‌گیرد (مثل «قسط بی‌مبلغ = ۰» صفحهٔ وام‌ها، ۵j).
        var receivables = 0L
        var payables = 0L
        checks.filter(HomeCardRules::isInProgressCheckDocument).forEach { tx ->
            when (tx.type) {
                "income" -> receivables += tx.amount ?: 0L
                "expense" -> payables += tx.amount ?: 0L
            }
        }

        var remaining = 0L
        installments.getAll().filter { it.status == "pending" || it.status == "overdue" }.forEach { item ->
            remaining += item.amount ?: 0L
        }

        val sms = smsCounts?.let { f -> runCatching { f() }.getOrNull() } ?: run {
            val inbox = bankSms.getAll()
            val registered = inbox.count(isSmsRegistered)
            SmsCounts(inbox = inbox.size, pending = inbox.size - registered, registered = registered)
        }
        return HomeCards(
            cheques = cheques,
            sms = sms,
            checkReceivables = receivables,
            checkPayables = payables,
            remainingInstallments = remaining,
        )
    }

    private companion object {
        const val NEAR_DAYS = 4
    }
}
