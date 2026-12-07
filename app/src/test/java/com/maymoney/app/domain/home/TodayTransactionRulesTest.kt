package com.maymoney.app.domain.home

import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.check
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** قواعد فهرست امروز؛ ترتیب مرجع با اجرای خود `St`/`tN`/`Qr` هسته در Node (V8) ساخته شده است. */
class TodayTransactionRulesTest {
    private fun num(value: String) = LegacyId(value, true)
    private fun str(value: String) = LegacyId(value, false)

    private fun doc(id: LegacyId, number: LegacyId?, date: String = "1405/09/16", time: String? = null): Transaction =
        transaction("expense", null, null).copy(id = id, documentNumber = number, date = date, time = time)

    @Test
    fun sortMatchesV8OrderOfTheCoreComparator() {
        // node: [12,15,16,5,4,3,14,1,2,10,11,13,9,"7",6,"x8"]
        val items = listOf(
            doc(num("1"), num("5"), time = "12:30"),
            doc(num("2"), num("6"), time = "9:00"),
            doc(num("3"), num("7"), time = "13:00"),
            doc(num("4"), num("8")),
            doc(num("5"), str("۱۲")),
            doc(num("6"), str("")),
            doc(str("7"), null),
            doc(str("x8"), null),
            doc(num("9"), str("3a"), time = "  "),
            doc(num("10"), str(" 4 "), date = "1405-9-16", time = "۰۹:۰۰"),
            doc(num("11"), num("2.5")),
            doc(num("12"), str("1,000")),
            doc(num("13"), num("0")),
            doc(num("14"), num("6"), time = "12:30"),
            doc(num("15"), str("1e2")),
            doc(num("16"), str("0x10")),
        )
        val order = JsArraySort.sorted(items, TodayTransactionRules::compareDesc).map { it.id!!.text }
        assertEquals(listOf("12", "15", "16", "5", "4", "3", "14", "1", "2", "10", "11", "13", "9", "7", "6", "x8"), order)
    }

    @Test
    fun jsHelpers() {
        assertEquals(1000.0, TodayTransactionRules.jsNumber(TodayTransactionRules.st("۱,۰۰۰")), 0.0)
        assertEquals(16.0, TodayTransactionRules.jsNumber("0x10"), 0.0)
        assertEquals(0.0, TodayTransactionRules.jsNumber("  "), 0.0)
        assertTrue(TodayTransactionRules.jsNumber("12abc").isNaN())
        assertTrue(TodayTransactionRules.jsNumber("1d").isNaN())
        assertEquals("a b", TodayTransactionRules.clean("\u00A0 a \t\n b "))
        assertEquals("1234", TodayTransactionRules.digits("۱٢3۴"))
        assertEquals("09:05", TodayTransactionRules.normalizedTime(" 9:5 "))
        assertEquals("", TodayTransactionRules.normalizedTime("   "))
        assertFalse(TodayTransactionRules.isTruthy(num("0")))
        assertFalse(TodayTransactionRules.isTruthy(str("")))
        assertTrue(TodayTransactionRules.isTruthy(str("0")))
    }

    private fun account(group: String, name: String?, picture: String?, id: LegacyId? = null, code: String? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = 0, id = id, group = group, code = code, name = name, picture = picture,
        parentId = null, active = true, pinned = null, system = null, locked = null, initialBalance = null, nature = null, extraJson = null,
    )

    @Test
    fun pictureLookupFollowsScript150() {
        val accounts = listOf(
            account("income", "خوراک", "💰"),
            account("expense", "خوراک", "🍔"),
            account("expense", "خوراک", "🍕"),
            account("expense", "Taxi  Cab", "🚕"),
            account("expense", "x", "🏷", id = num("42")),
            account("expense", "y", "", code = "c1"),
        )
        assertEquals("🍔", TodayTransactionRules.pictureFor(" خوراک ", "expense", accounts))
        assertEquals("💰", TodayTransactionRules.pictureFor("خوراک", "income", accounts))
        assertEquals("🚕", TodayTransactionRules.pictureFor("taxi cab", "expense", accounts))
        assertEquals("🏷", TodayTransactionRules.pictureFor("42", "expense", accounts))
        assertNull(TodayTransactionRules.pictureFor("c1", "expense", accounts))
        assertNull(TodayTransactionRules.pictureFor("سرفصل هزینه", "expense", accounts))
    }

    @Test
    fun canceledExpenseChecksFollowScript208() {
        val never: (com.maymoney.app.domain.model.EmbeddedCheck) -> Boolean = { false }
        fun expense(status: String?) = transaction("expense", "check", check(status))
        assertTrue(TodayTransactionRules.isCanceledExpenseCheck(expense(" Bounced "), never))
        assertTrue(TodayTransactionRules.isCanceledExpenseCheck(expense("چک برگشتی"), never))
        assertTrue(TodayTransactionRules.isCanceledExpenseCheck(expense("partially_refunded"), never))
        assertFalse(TodayTransactionRules.isCanceledExpenseCheck(expense("cleared"), never))
        assertFalse(TodayTransactionRules.isCanceledExpenseCheck(transaction("income", "check", check("bounced")), never))
        assertTrue(TodayTransactionRules.isCanceledExpenseCheck(expense(null)) { true }.let { it })
        val debt = transaction("expense", "check", check(null).copy(debtCanceled = true))
        assertTrue(TodayTransactionRules.isCanceledExpenseCheck(debt, never))
    }
}
