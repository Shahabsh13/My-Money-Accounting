package com.maymoney.app.ui.feature.reports

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.GetSimpleReportUseCase
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/** دادهٔ مرجع ۵h (`/reports/simple-reports-reference.json`) و مخزن‌های جعلی فقط-خواندنی برای آزمون‌های رابط. */
object ReportsTestData {
    private val fixture by lazy {
        val text = javaClass.getResourceAsStream("/reports/simple-reports-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    val transactions: List<Transaction> by lazy {
        fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }
    val accounts: List<Account> by lazy {
        fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    }

    class Transactions(private val items: List<Transaction>) : TransactionRepository {
        var reads = 0
        override suspend fun getAll(): List<Transaction> = error("reports must never load every document")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction> {
            reads++
            return items.filter { (it.date ?: "") >= fromDate && (it.date ?: "") <= toDate }
        }
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>): List<Transaction> = error("not used")
    }

    class Accounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }


    /** فقط `refundSourceCategory` (همان `LedgerSql.REFUND_SOURCE_CATEGORY`: اولین سند هزینهٔ غیربرگشتی با آن شماره). */
    class RefundLedger(private val items: List<Transaction>) : com.maymoney.app.domain.repository.LedgerRepository {
        val asked = mutableListOf<String>()
        override suspend fun balanceAggregates(): com.maymoney.app.domain.model.LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): com.maymoney.app.domain.model.LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<com.maymoney.app.domain.model.LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? {
            asked += documentNumber
            return items.firstOrNull { it.isReversal != true && it.type == "expense" && (it.documentNumber?.text ?: it.id?.text) == documentNumber }?.category
        }
    }

    fun useCase(repo: Transactions, stored: Stored) =
        GetSimpleReportUseCase(repo, LedgerAccountsSource(Accounts(accounts)), stored, LedgerDocumentMapper::fromTransaction, RefundLedger(transactions))
}
