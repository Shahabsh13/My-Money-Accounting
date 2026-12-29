package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.model.FiscalYearPageSource
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import java.io.File
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * دادهٔ مرجع بند ۶ (`fiscal/fiscal-reference.json`، همان دادهٔ عکس‌های مرجع `work/ref-item6`) برای آزمون‌های رابط ۶-۲. منبع صفحه
 * مثل `FiscalYearPageRulesTest` ساخته می‌شود (مانده‌ها با `LedgerBalanceCalculator.balancesForAll`، همان نتیجهٔ سطل‌های SQL)
 * و لوگوهای بانک از فایل واقعی 069. [Stored] هر نوشتن و هر خواندن کلید را می‌شمارد.
 */
object FiscalYearsTestData {
    private val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            FiscalYearsTestData::class.java.getResourceAsStream("/fiscal/fiscal-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    private val logos: Map<String, String> by lazy {
        listOf("src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}", "app/src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}")
            .map { File(it) }.firstOrNull { it.exists() }?.let { BankLogoRepositoryImpl.parse(it.readText()) } ?: emptyMap()
    }

    fun today(name: String = "main"): String = fixture["scenarios"]!!.jsonObject[name]!!.jsonObject["today"]!!.jsonPrimitive.content

    fun source(name: String = "main"): FiscalYearPageSource {
        val s = fixture["scenarios"]!!.jsonObject[name]!!.jsonObject
        val accounts = s["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
        val transactions = s["transactions"]!!.jsonArray
        val documents = transactions.mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
        val years = (s["fiscalYears"] as? JsonArray).orEmpty()
            .mapIndexed { i, o -> FiscalYearPageMapper.record(FiscalYearJsonMapper.fromJson(o.jsonObject, i)) }
        fun opt(key: String) = s[key]?.takeIf { it !is JsonNull }?.jsonPrimitive?.content
        val keys = accounts.mapNotNull { it.name?.let(ChequePageRules::bankLogoKey) }.toSet()
        return FiscalYearPageSource(
            periods = years,
            activeIdRaw = opt("activeId"),
            accounts = accounts,
            balances = LedgerBalanceCalculator.balancesForAll(accounts, documents),
            explicitRootPositions = accounts.indices.filter { AccountExtraFields.isExplicitRoot(accounts[it]) }.toSet(),
            documentCount = transactions.size,
            today = s["today"]!!.jsonPrimitive.content,
            // B154: مخزن صفحه همیشه «standard» می‌دهد (قالب ذخیره‌شدهٔ fixture `opt("numFormat")` دیگر خوانده نمی‌شود).
            numberFormat = com.maymoney.app.core.format.NumberFormatPreference.STANDARD,
            bankLogos = keys.mapNotNull { k -> logos[k]?.let(BankLogoRepositoryImpl::decode)?.let { k to it } }.toMap(),
        )
    }

    class Stored(private val values: Map<String, String>) : StoredValueRepository {
        var writes = 0
        val reads = mutableListOf<String>()
        override suspend fun get(storageKey: String): StoredValue? {
            reads += storageKey
            return values[storageKey]?.let { StoredValue(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValue> = error("not used")
        override suspend fun save(value: StoredValue) { writes++ }
    }

    data class Fixture(val vm: FiscalYearsViewModel, val stored: Stored, val loads: () -> Int)

    /** ViewModel روی سناریوی [name] با تم [theme]؛ `hesabno:currency = toman` هم هست تا ثابت شود خوانده نمی‌شود. */
    fun viewModel(theme: String? = null, name: String = "main"): Fixture {
        val values = mutableMapOf("hesabno:currency" to "toman")
        if (theme != null) values["hesabno:theme"] = theme
        val stored = Stored(values)
        var loads = 0
        val source = source(name)
        val vm = FiscalYearsViewModel(
            getFiscalYearPage = { day ->
                loads++
                check(day == today(name))
                source
            },
            storedValues = stored,
            today = { today(name) },
        )
        return Fixture(vm, stored) { loads }
    }
}
