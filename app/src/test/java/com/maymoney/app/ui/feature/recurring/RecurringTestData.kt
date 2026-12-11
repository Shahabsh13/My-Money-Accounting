package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.data.mapper.RecurringPageMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.model.ShortcutRecord
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.RecurringPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.recurring.GetRecurringPageUseCase
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** دادهٔ مرجع بند ۳ (`recurring/recurring-reference.json`) با مخزن‌های جعلی فقط-خواندنی که هر نوشتن را می‌شمارند. */
object RecurringTestData {
    val fixture: JsonObject by lazy {
        LegacyJson.parseToJsonElement(
            RecurringTestData::class.java.getResourceAsStream("/recurring/recurring-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
        ).jsonObject
    }

    val today: String get() = fixture["today"]!!.jsonPrimitive.content

    /** [empty] صفحهٔ بی‌قاعده و بی‌میانبر. */
    class Repo(private val empty: Boolean) : RecurringPageRepository {
        var ruleReads = 0
        var shortcutReads = 0
        override suspend fun getRules(): List<RecurringRuleRecord> {
            ruleReads++
            if (empty) return emptyList()
            return fixture["rules"]!!.jsonArray.mapIndexed { i, o -> RecurringPageMapper.rule(RecurringRuleJsonMapper.fromJson(o.jsonObject, i)) }
        }
        override suspend fun getShortcuts(): List<ShortcutRecord> {
            shortcutReads++
            if (empty) return emptyList()
            return fixture["shortcuts"]!!.jsonArray.mapIndexed { i, o -> RecurringPageMapper.shortcut(ShortcutJsonMapper.fromJson(o.jsonObject, i)) }
        }
    }

    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    /** لوگوهای رسمی از همان اسکریپت WebView اگر در مسیر کاری آزمون باشد. */
    val logos = object : BankLogoRepository {
        private val map: Map<String, String> by lazy {
            listOf("src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}", "app/src/main/assets/${BankLogoRepositoryImpl.ASSET_PATH}")
                .map { File(it) }.firstOrNull { it.exists() }?.let { BankLogoRepositoryImpl.parse(it.readText()) } ?: emptyMap()
        }
        override suspend fun logo(shortName: String): ByteArray? = map[shortName]?.let(BankLogoRepositoryImpl::decode)
    }

    data class Fixture(val vm: RecurringViewModel, val repo: Repo, val stored: Stored)

    fun viewModel(theme: String? = null, empty: Boolean = false, currency: String = "rial"): Fixture {
        val values = mutableMapOf("hesabno:currency" to currency)
        if (theme != null) values["hesabno:theme"] = theme
        val stored = Stored(values)
        val repo = Repo(empty)
        val vm = RecurringViewModel(GetRecurringPageUseCase(repo, logos), stored) { today }
        return Fixture(vm, repo, stored)
    }
}
