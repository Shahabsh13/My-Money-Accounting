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

        // JS: `N += amount` با amount نبودن NaN می‌شود؛ اینجا null.
        var receivables: Long? = 0L
        var payables: Long? = 0L
        checks.filter(HomeCardRules::isInProgressCheckDocument).forEach { tx ->
            when (tx.type) {
                "income" -> receivables = receivables?.let { sum -> tx.amount?.let { sum + it } }
                "expense" -> payables = payables?.let { sum -> tx.amount?.let { sum + it } }
            }
        }

        var remaining: Long? = 0L
        installments.getAll().filter { it.status == "pending" || it.status == "overdue" }.forEach { item ->
            remaining = remaining?.let { sum -> item.amount?.let { sum + it } }
        }

        val inbox = bankSms.getAll()
        val registered = inbox.count(isSmsRegistered)
        return HomeCards(
            cheques = cheques,
            sms = SmsCounts(inbox = inbox.size, pending = inbox.size - registered, registered = registered),
            checkReceivables = receivables,
            checkPayables = payables,
            remainingInstallments = remaining,
        )
    }

    private companion object {
        const val NEAR_DAYS = 4
    }
}
