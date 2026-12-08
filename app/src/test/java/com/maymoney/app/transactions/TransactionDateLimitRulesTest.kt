package com.maymoney.app.transactions

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.FiscalYearRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.GetTransactionDateLimitUseCase
import com.maymoney.app.domain.usecase.transactions.TransactionDateLimitRules
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** ۵ه-۳ب: `__hesabnoFiscalDateKey`، `Iq`، `__hesabnoActiveFiscalEndDate` و `__hesabnoTransactionDateLimit`. */
class TransactionDateLimitRulesTest {
    private fun year(position: Int, id: LegacyId?, end: String?, closed: Boolean? = false, status: String? = "active") = FiscalYear(
        position = position, id = id, title = null, startDate = null, endDate = end, isClosed = closed, status = status,
        previousFiscalYearId = null, closedBy = null, closingDocNumber = null, summaryJson = null, archivedTransactionsJson = null, extraJson = null,
    )

    private val today = JalaliDate(1405, 9, 18)

    @Test
    fun fiscalDateKeyMatchesTheWebView() {
        assertEquals("1405/09/18", TransactionDateLimitRules.fiscalDateKey(" ۱۴۰۵-۹-۱۸ "))
        assertEquals("1404/12/31", TransactionDateLimitRules.fiscalDateKey("1404/12/31"))
        assertEquals("0405/01/02", TransactionDateLimitRules.fiscalDateKey("405/1/2"))
        assertEquals("", TransactionDateLimitRules.fiscalDateKey("05/01/02"))
        assertEquals("", TransactionDateLimitRules.fiscalDateKey("1405/13/01"))
        assertEquals("", TransactionDateLimitRules.fiscalDateKey("1405/01/32"))
        assertEquals("", TransactionDateLimitRules.fiscalDateKey("1405/01"))
        assertEquals("", TransactionDateLimitRules.fiscalDateKey(null))
    }

    @Test
    fun activeYearAndLimitFollowIq() {
        val old = year(0, LegacyId("fy-1404", false), "1404/12/29")
        val current = year(1, LegacyId("fy-1405", false), "1405/12/29")
        // شناسهٔ ذخیره‌شده (رشته) سال باز را انتخاب می‌کند ⇒ حد = پایان ۱۴۰۴ (پیش از امروز).
        assertEquals("1404/12/29", TransactionDateLimitRules.activeFiscalEnd(listOf(old, current), "fy-1404", today))
        // بدون شناسه: اولین سال باز «active».
        assertEquals("1404/12/29", TransactionDateLimitRules.activeFiscalEnd(listOf(old, current), null, today))
        // شناسهٔ عددی با `===` رشته برابر نیست.
        val numeric = year(0, LegacyId("7", true), "1403/12/30", status = "archived")
        assertEquals("1405/12/29", TransactionDateLimitRules.activeFiscalEnd(listOf(numeric, current), "7", today))
        // سال بسته ⇒ بدون حد سال مالی.
        assertEquals("", TransactionDateLimitRules.activeFiscalEnd(listOf(year(0, null, "1404/12/29", closed = true, status = "closed")), null, today))
        // فهرست خالی ⇒ `H4` (پایان سال جاری).
        assertEquals("1405/12/29", TransactionDateLimitRules.activeFiscalEnd(emptyList(), null, today))
        assertEquals("1404/12/29", TransactionDateLimitRules.limitKey("1405/09/18", "1404/12/29"))
        assertEquals("1405/09/18", TransactionDateLimitRules.limitKey("1405/09/18", "1405/12/29"))
        assertEquals("1405/09/18", TransactionDateLimitRules.limitKey("1405/09/18", ""))
        // «1404/12/31» روز واقعی ندارد؛ آخرین روز اسفند ۱۴۰۴.
        assertEquals(JalaliDate(1404, 12, 29), TransactionDateLimitRules.lastDayNotAfter("1404/12/31"))
    }

    @Test
    fun useCaseReadsFiscalYearsAndTheActiveIdWithoutWriting() = runBlocking {
        val years = object : FiscalYearRepository {
            override suspend fun getAll() = listOf(year(0, LegacyId("fy-1404", false), "1404/12/29"), year(1, LegacyId("fy-1405", false), "1405/12/29"))
            override suspend fun replaceAll(items: List<FiscalYear>) = error("read-only")
            override suspend fun count() = 2
        }
        var writes = 0
        val stored = object : StoredValueRepository {
            var active: String? = "fy-1405"
            override suspend fun get(storageKey: String) =
                if (storageKey == "hesabno:active_fiscal_year_id") active?.let { StoredValue(storageKey, it) } else null
            override suspend fun getAll() = emptyList<StoredValue>()
            override suspend fun save(value: StoredValue) { writes++ }
        }
        val useCase = GetTransactionDateLimitUseCase(years, stored)
        assertEquals(today, useCase(today))
        stored.active = "fy-1404"
        assertEquals(JalaliDate(1404, 12, 29), useCase(today))
        assertEquals(0, writes)
    }
}
