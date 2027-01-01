package com.maymoney.app.domain.home

import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.RecurringRuleRepository
import com.maymoney.app.domain.repository.ShortcutRepository
import com.maymoney.app.domain.usecase.home.GetHomeQuickListsUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class GetHomeQuickListsUseCaseTest {
    private class Shortcuts(private val items: List<Shortcut>) : ShortcutRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Shortcut>) = error("read-only")
        override suspend fun count() = items.size
    }

    private class Rules(private val items: List<RecurringRule>) : RecurringRuleRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<RecurringRule>) = error("read-only")
        override suspend fun count() = items.size
    }

    private fun shortcut(position: Int, name: String, enabled: Boolean?) =
        Shortcut(position, null, name, "expense", null, null, null, null, null, null, enabled, null)

    private fun rule(position: Int, title: String, status: String?) = RecurringRule(
        position, null, title, null, 1, null, null, null, null, "monthly", null, null, null, null, "1405/10/01",
        null, null, null, null, null, status, null, null, null,
    )

    /**
     * `Te = u.filter(status === "active" || !status)` با ترتیب اصلی. میانبرها: B237 (۲۰۲۷-۰۱-۰۲) کلید فعال/غیرفعال را برداشت، پس
     * `enabled` نادیده است و همهٔ میانبرها (غیرفعال و بی‌مقدار پیشین هم) به ترتیب دیده می‌شوند (WebView: `oe = a.filter(enabled)`).
     */
    @Test
    fun filtersLikeDashboard() = runBlocking {
        val lists = GetHomeQuickListsUseCase(
            Shortcuts(listOf(shortcut(0, "a", true), shortcut(1, "b", false), shortcut(2, "c", null), shortcut(3, "d", true))),
            Rules(listOf(rule(0, "x", "active"), rule(1, "y", null), rule(2, "z", "paused"), rule(3, "w", ""), rule(4, "v", "completed"))),
        )()
        assertEquals(listOf("a", "b", "c", "d"), lists.shortcuts.map { it.name })
        // فیلد `enabled` خود میانبر دست نمی‌خورد (قالب پشتیبان سازگار).
        assertEquals(listOf(true, false, null, true), lists.shortcuts.map { it.enabled })
        assertEquals(listOf("x", "y", "w"), lists.recurring.map { it.title })
    }

    private class Loans(private val items: List<Loan>) : LoanRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Loan>) = error("read-only")
        override suspend fun count() = items.size
    }

    /** `De = l.filter(status === "active" || !status)`. */
    @Test
    fun countsActiveLoans() = runBlocking {
        val template = Loan(position = 0, id = null, type = null, name = null, amount = null, receiveDate = null, icon = null, alreadySpent = null, destinationAccount = null, hasDownPayment = null, downPaymentAmount = null, downPaymentAccount = null, downPaymentDate = null, sellerOrProvider = null, isLotteryReceived = null, lotteryReceivedDate = null, lotteryReceivedAccount = null, lotteryRoundNote = null, hasUpfrontFee = null, upfrontFeeAmount = null, upfrontFeeAccount = null, totalRepaymentAmount = null, installmentsCount = null, installmentAmount = null, firstDueDate = null, periodInterval = null, description = null, reminder = null, reminderDaysBefore = null, status = null, createdAt = null, extraJson = null)
        val loans = listOf("active", null, "", "completed", "paused").map { template.copy(status = it) }
        val lists = GetHomeQuickListsUseCase(Shortcuts(emptyList()), Rules(emptyList()), Loans(loans))()
        assertEquals(3, lists.activeLoans)
        assertEquals(0, GetHomeQuickListsUseCase(Shortcuts(emptyList()), Rules(emptyList()))().activeLoans)
    }
}
