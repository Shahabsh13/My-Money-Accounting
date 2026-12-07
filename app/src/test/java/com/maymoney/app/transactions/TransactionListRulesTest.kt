package com.maymoney.app.transactions

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.usecase.transactions.TransactionListRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** قواعد خالص فهرست تراکنش‌ها: زبانه‌ها، کلید روز، گردش روز و اصلاح چک برگشتی/مسترد اسکریپت 101. */
class TransactionListRulesTest {
    private fun key(
        position: Int, type: String?, amount: Long?, date: String? = "1405/09/16", fee: Long? = null, method: String? = null,
        reversal: Boolean? = null, hasCheck: Boolean = false, status: String? = null, debtCanceled: Boolean? = null,
    ) = TransactionListKey(
        position, LegacyId(position.toString(), true), LegacyId(position.toString(), true), date, null, type, amount, fee, method,
        reversal, hasCheck, status, debtCanceled,
    )

    @Test
    fun tabsFollowTheWebViewPredicate() {
        val check = key(1, "expense", 10, method = "check")
        val reversal = key(2, "income", 10, reversal = true)
        val transfer = key(3, "transfer", 10)
        assertTrue(TransactionListRules.matches(check, TransactionListFilter.Check))
        assertFalse(TransactionListRules.matches(transfer, TransactionListFilter.Check))
        assertTrue(TransactionListRules.matches(reversal, TransactionListFilter.Reversal))
        assertTrue(TransactionListRules.matches(reversal, TransactionListFilter.Income))
        assertFalse(TransactionListRules.matches(check, TransactionListFilter.Income))
        assertTrue(TransactionListRules.matches(transfer, TransactionListFilter.Transfer))
        assertTrue(listOf(check, reversal, transfer).all { TransactionListRules.matches(it, TransactionListFilter.All) })
    }

    @Test
    fun dayKeyAndSearchTerms() {
        assertEquals("بدون تاریخ", TransactionListRules.dayKey(null))
        assertEquals("بدون تاریخ", TransactionListRules.dayKey(""))
        assertEquals("1405/09/16", TransactionListRules.dayKey(" 1405/09/16 "))
        assertNull(TransactionListRules.searchTerms(""))
        assertEquals(Triple("abc ۱۲", "abc 12", "abc12"), TransactionListRules.searchTerms("  ABC ۱۲ "))
        assertEquals(Triple("۱,۲۰۰/۰", "1,200/0", "12000"), TransactionListRules.searchTerms("۱,۲۰۰/۰"))
    }

    @Test
    fun netEffectAddsFeesLikeTheComponent() {
        assertEquals(1_000L - 50, TransactionListRules.netEffect(key(1, "income", 1_000, fee = 50)))
        assertEquals(-(1_000L + 50), TransactionListRules.netEffect(key(1, "expense", 1_000, fee = 50)))
        assertEquals(-50L, TransactionListRules.netEffect(key(1, "transfer", 1_000, fee = 50)))
        assertEquals(0L, TransactionListRules.netEffect(key(1, null, 1_000)))
    }

    @Test
    fun bouncedAndRefundedChecksAreRemovedFromTheDayTotal() {
        val bouncedExpense = key(1, "expense", 3_000_000, method = "check", hasCheck = true, status = "bounced")
        val refundedIncome = key(2, "income", 500_000, method = "check", hasCheck = true, status = "refunded")
        val canceledDebt = key(3, "expense", 200_000, hasCheck = true, status = "issued", debtCanceled = true)
        val persian = key(4, "expense", 100_000, hasCheck = true, status = "چک برگشتی")
        val issued = key(5, "expense", 70_000, hasCheck = true, status = "issued")
        assertEquals(3_000_000L, TransactionListRules.canceledCheckCorrection(bouncedExpense))
        assertEquals(-500_000L, TransactionListRules.canceledCheckCorrection(refundedIncome))
        assertEquals(200_000L, TransactionListRules.canceledCheckCorrection(canceledDebt))
        assertEquals(100_000L, TransactionListRules.canceledCheckCorrection(persian))
        assertEquals(0L, TransactionListRules.canceledCheckCorrection(issued))
        val header = TransactionListRules.entries(listOf(bouncedExpense, refundedIncome, issued)).first() as TransactionListEntry.Header
        assertEquals(3, header.day.count)
        // فقط چک صادرشده (در جریان) در گردش روز می‌ماند.
        assertEquals(-70_000L, header.day.netTotal)
    }

    @Test
    fun groupsAreOrderedByNormalizedDateDescendingAndItemsByDocumentNumber() {
        val entries = TransactionListRules.entries(
            listOf(key(1, "expense", 1, "1405-09-15"), key(2, "expense", 1, "1405/09/16"), key(3, "expense", 1, "1405/09/16"), key(4, "expense", 1, null)),
        )
        val shape = entries.map { if (it is TransactionListEntry.Header) "D:" + it.day.date else "T:" + (it as TransactionListEntry.Item).position }
        // مثل `localeCompare` نزولی: «بدون تاریخ» (حروف پس از ارقام) اول می‌آید.
        assertEquals(listOf("D:بدون تاریخ", "T:4", "D:1405/09/16", "T:3", "T:2", "D:1405-09-15", "T:1"), shape)
    }
}
