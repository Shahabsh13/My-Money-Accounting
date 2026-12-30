package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BankSmsPageMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.payambank.GetBankSmsPageUseCase
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** دادهٔ مرجع ۵l (`payambank/payambank-reference.json`) با مخزن‌های جعلی فقط-خواندنی که هر نوشتن را می‌شمارند. */
object PayambankTestData {
    val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            PayambankTestData::class.java.getResourceAsStream("/payambank/payambank-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    val today: String get() = fixture["today"]!!.jsonPrimitive.content

    /** [view] یکی از `sms` (۵ پیامک) یا `sms-empty` (صندوق خالی). */
    class Repo(private val view: String) : BankSmsPageRepository {
        var messageReads = 0
        var accountReads = 0
        override suspend fun getMessages(): List<BankSmsRecord> {
            messageReads++
            return fixture[view]!!.jsonObject["inbox"]!!.jsonArray
                .mapIndexed { i, o -> BankSmsPageMapper.record(BankSmsJsonMapper.fromJson(o.jsonObject, i)) }
        }
        override suspend fun getAccounts(): List<BankSmsBankAccount> {
            accountReads++
            return fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> BankSmsPageMapper.account(AccountJsonMapper.fromJson(o.jsonObject, i)) }
        }
    }

    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    data class Fixture(val vm: PayambankViewModel, val repo: Repo, val stored: Stored)

    fun viewModel(theme: String? = null, view: String = "sms", currency: String = "rial"): Fixture {
        val values = mutableMapOf("hesabno:currency" to currency)
        if (theme != null) values["hesabno:theme"] = theme
        val stored = Stored(values)
        val repo = Repo(view)
        val vm = PayambankViewModel(GetBankSmsPageUseCase(repo), stored, today = { today })
        return Fixture(vm, repo, stored)
    }
}
