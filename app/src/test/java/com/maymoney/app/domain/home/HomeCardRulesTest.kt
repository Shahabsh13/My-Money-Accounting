package com.maymoney.app.domain.home

import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.home.HomeCardRules
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد کارت «چک‌ها» باید با اسکریپت 090 برابر باشند. جدول تاریخ‌ها با اجرای خود توابع
 * `normalizeDigits`/`jalaliToGregorian`/`checkDueDate` همان فایل در Node تولید شده است (شامل سرریز ماه/روز،
 * سال میلادی، ارقام فارسی و عربی، فاصلهٔ اضافه و ورودی خراب).
 */
class HomeCardRulesTest {
    private val jsTable: Map<String, String?> = mapOf(
        "1405/09/16" to "2026-12-07",
        "1403/12/30" to "2025-03-20",
        "1404/01/01" to "2025-03-21",
        "1399/12/30" to "2021-03-20",
        "1405/12/30" to "2027-03-21",
        "1405/12/31" to "2027-03-22",
        "1405/7/1" to "2026-09-23",
        "1405/06/31" to "2026-09-22",
        "1402/13/01" to "2024-03-21",
        "1400/00/10" to "2021-02-27",
        "1405/09/00" to "2026-11-21",
        "۱۴۰۵/۰۹/۲۰" to "2026-12-11",
        "1405-09-18" to "2026-12-09",
        "2026/12/07" to "2026-12-07",
        "2026/02/30" to "2026-03-02",
        "2026/13/01" to "2027-01-01",
        "1405/9/5" to "2026-11-26",
        " 1405/09/16" to null,
        "1405/09/16 " to null,
        "٠١٤٠٥/09/16" to null,
        "abc" to null,
        "" to null,
        "1350/01/01" to "1971-03-21",
        "1700/01/01" to "2321-03-21",
        "1701/01/01" to "1701-01-01",
        "0999/05/05" to "1620-07-26",
        "1388/11/11" to "2010-01-31",
        "1409/12/30" to "2031-03-21",
        "1408/12/30" to "2030-03-20",
        "1410/06/31" to "2031-09-22"
    )

    @Test
    fun dueDateMatchesTheScriptForEveryRecordedInput() {
        for ((input, expected) in jsTable) {
            assertEquals("dueDate($input)", expected, HomeCardRules.dueDate(input)?.toString())
        }
        assertNull(HomeCardRules.dueDate(null))
    }

    @Test
    fun daysUntilCountsCalendarDaysIncludingThePast() {
        val today = LocalDate.of(2026, 12, 7)
        assertEquals(0L, HomeCardRules.daysUntil("1405/09/16", today))
        assertEquals(4L, HomeCardRules.daysUntil("1405/09/20", today))
        assertEquals(5L, HomeCardRules.daysUntil("1405/09/21", today))
        assertEquals(-16L, HomeCardRules.daysUntil("1405/08/30", today))
        assertNull(HomeCardRules.daysUntil("bad", today))
    }

    @Test
    fun dueDateFallsBackToCheckDateOnlyWhenDueDateIsEmpty() {
        assertEquals("1405/01/01", HomeCardRules.rawDueDate("1405/01/01", "1406/01/01"))
        assertEquals("1406/01/01", HomeCardRules.rawDueDate("", "1406/01/01"))
        assertEquals("1406/01/01", HomeCardRules.rawDueDate(null, "1406/01/01"))
        assertNull(HomeCardRules.rawDueDate(null, null))
    }

    @Test
    fun openReceivedAndInProgressFollowTheScriptStatuses() {
        fun tx(type: String?, status: String?, method: String? = "check", hasCheck: Boolean = true) =
            transaction(type, method, if (hasCheck) check(status) else null)
        assertTrue(HomeCardRules.isOpen(tx("expense", null)))
        assertTrue(HomeCardRules.isOpen(tx("expense", "issued")))
        for (closed in listOf("cleared", "bounced", "refunded")) assertFalse(HomeCardRules.isOpen(tx("expense", closed)))
        assertFalse(HomeCardRules.isOpen(tx("expense", "issued", hasCheck = false)))

        assertTrue(HomeCardRules.isReceived(tx("income", "issued")))
        assertTrue(HomeCardRules.isReceived(tx("transfer", "received")))
        assertTrue(HomeCardRules.isReceived(tx(null, "received")))
        assertFalse(HomeCardRules.isReceived(tx("expense", "received")))
        assertFalse(HomeCardRules.isReceived(tx("income", "cleared")))

        for (status in listOf("in_progress", "received", "issued", "in_bank")) {
            assertTrue(HomeCardRules.isInProgressCheckDocument(tx("income", status)))
        }
        assertFalse(HomeCardRules.isInProgressCheckDocument(tx("income", null)))
        assertFalse(HomeCardRules.isInProgressCheckDocument(tx("income", "issued", method = "cash")))
    }

    /** تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۱): قاعدهٔ `Cs` همه‌جا؛ چک برگشتی/لغوشده هرگز «باز» یا «در جریان» نیست. */
    @Test
    fun ownerDecision1CanceledChecksAreNeverOpen() {
        fun tx(type: String?, status: String?, debtCanceled: Boolean? = null) = transaction(
            type, "check", check(status).copy(debtCanceled = debtCanceled),
        )
        for (status in listOf("returned", "returned_check", "dishonored", "مسترد", "برگشتی", "Bounced")) {
            assertTrue(HomeCardRules.webViewIsOpen(tx("expense", status))) // اسکریپت 090 (سند)
            assertFalse(HomeCardRules.isOpen(tx("expense", status)))
            assertFalse(HomeCardRules.isReceived(tx("income", status)))
        }
        assertTrue(HomeCardRules.webViewIsOpen(tx("expense", "issued", debtCanceled = true)))
        assertFalse(HomeCardRules.isOpen(tx("expense", "issued", debtCanceled = true)))
        assertFalse(HomeCardRules.isInProgressCheckDocument(tx("income", "received", debtCanceled = true)))
        assertTrue(HomeCardRules.isInProgressCheckDocument(tx("income", "received", debtCanceled = false)))
        assertTrue(HomeCardRules.isOpen(tx("expense", "issued", debtCanceled = false)))
    }

    companion object {
        fun check(status: String?, dueDate: String? = null, extraJson: String? = null) = EmbeddedCheck(
            number = null, sayadiId = null, dueDate = dueDate, bank = null, linkedBank = null, status = status,
            debtCanceled = null, extraJson = extraJson,
        )

        fun transaction(type: String?, method: String?, check: EmbeddedCheck?, amount: Long? = 1000, position: Int = 0) = Transaction(
            position = position, id = LegacyId(position.toString(), true), documentNumber = null, title = null, category = null,
            amount = amount, date = "1405/09/16", time = null, type = type, method = method, account = null,
            destinationAccount = null, project = null, familyMember = null, notes = null, description = null,
            hasManualDescription = null, attachment = null, isCompound = null, compoundSourcesJson = null,
            compoundDestinationsJson = null, isReversal = null, reversalOfDocNumber = null, reversedByDocNumber = null,
            feeAmount = null, feeAccount = null, isRefundReceipt = null, refundCategoryGroup = null, check = check, extraJson = null,
        )
    }
}
