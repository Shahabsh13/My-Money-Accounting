package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.RecurringPageMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.RecurringWriteMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.PickerBankLogo
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.ShortcutRecord
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.RecurringPageRepository
import com.maymoney.app.domain.repository.RecurringWriteRepository
import com.maymoney.app.domain.repository.ShortcutEditRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.usecase.recurring.EditRecurringUseCase
import com.maymoney.app.domain.usecase.recurring.EditShortcutsUseCase
import com.maymoney.app.domain.usecase.recurring.GetRecurringPageUseCase
import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * انبار درون‌حافظه‌ای صفحهٔ دوره‌ای برای آزمون‌های کنش C-7: fixture ساختگی `recurring/recurring-actions.json` (همان seed مرجع‌های
 * `recurring-*`/`shortcut-*`)؛ خواندن صفحه و نوشتن کنش‌ها روی همان آرایه‌ها با همان ادغام JSON مخزن‌های Room ([RecurringWriteMapper]).
 */
class RecurringActionsTestStore : RecurringPageRepository, RecurringWriteRepository, TransactionListRepository {
    var rules: MutableList<RecurringRule> = fixture["rules"]!!.jsonArray.mapIndexed { i, o -> RecurringRuleJsonMapper.fromJson(o.jsonObject, i) }.toMutableList()
    var shortcutList: MutableList<Shortcut> = fixture["shortcuts"]!!.jsonArray.mapIndexed { i, o -> ShortcutJsonMapper.fromJson(o.jsonObject, i) }.toMutableList()
    val documents: MutableList<Transaction> = mutableListOf()
    var writes = 0

    private fun reindexRules() { rules = rules.mapIndexed { i, r -> r.copy(position = i) }.toMutableList() }
    private fun reindexShortcuts() { shortcutList = shortcutList.mapIndexed { i, s -> s.copy(position = i) }.toMutableList() }

    override suspend fun getRules(): List<RecurringRuleRecord> = rules.map(RecurringPageMapper::rule)
    override suspend fun getShortcuts(): List<ShortcutRecord> = shortcutList.map(RecurringPageMapper::shortcut)

    override suspend fun rules(): List<RecurringRule> = rules.toList()
    override suspend fun insertFirst(rule: RecurringRule) { writes++; rules.add(0, RecurringWriteMapper.newRule(rule, 0)); reindexRules() }
    override suspend fun replaceAt(position: Int, rule: RecurringRule, carried: Set<String>): Boolean {
        val current = rules.getOrNull(position) ?: return false
        writes++
        rules[position] = RecurringWriteMapper.editRule(rule, current, RecurringWriteRules.FORM_KEYS, carried, position)
        return true
    }
    override suspend fun updateAt(position: Int, rule: RecurringRule): Boolean {
        if (position !in rules.indices) return false
        writes++
        rules[position] = RecurringWriteMapper.updateRule(rule, position)
        return true
    }
    override suspend fun deleteAt(position: Int): Boolean {
        if (position in rules.indices) { writes++; rules.removeAt(position); reindexRules(); return true }
        return false
    }
    override suspend fun register(position: Int, rule: RecurringRule, document: Transaction): Boolean {
        if (position !in rules.indices) return false
        documents.add(0, document)
        return updateAt(position, rule)
    }

    /** «مدیریت میانبرها» (امضای `deleteAt` با مخزن قاعده‌ها یکی است، پس شیء جدا). */
    val shortcutRepo = object : ShortcutEditRepository {
        override suspend fun shortcuts(): List<Shortcut> = shortcutList.map(RecurringWriteMapper::shortcutForForm)
        override suspend fun append(shortcut: Shortcut) { writes++; shortcutList.add(shortcut.copy(position = shortcutList.size)) }
        override suspend fun replaceAt(position: Int, shortcut: Shortcut): Boolean {
            val current = shortcutList.getOrNull(position) ?: return false
            writes++
            shortcutList[position] = RecurringWriteMapper.editShortcut(shortcut, current, position)
            return true
        }
        override suspend fun toggleAt(position: Int): Boolean {
            val current = shortcutList.getOrNull(position) ?: return false
            writes++
            shortcutList[position] = RecurringWriteMapper.toggleShortcut(current, position)
            return true
        }
        override suspend fun move(position: Int, delta: Int): Boolean {
            val target = position + delta
            if (position !in shortcutList.indices || target !in shortcutList.indices || delta == 0) return false
            writes++
            val a = shortcutList[position]
            shortcutList[position] = shortcutList[target]
            shortcutList[target] = a
            reindexShortcuts()
            return true
        }
        override suspend fun deleteAt(position: Int): Boolean {
            if (position !in shortcutList.indices) return false
            writes++
            shortcutList.removeAt(position)
            reindexShortcuts()
            return true
        }
    }

    override suspend fun getListKeys(): List<TransactionListKey> = documents.mapIndexed { i, t ->
        TransactionListKey(i, t.id, t.documentNumber, t.date, t.time, t.type, t.amount, null, null, null, false, null, null)
    }
    override suspend fun searchPositions(raw: String, ascii: String, num: String): Set<Int> = emptySet()

    companion object {
        val fixture: JsonObject by lazy {
            LegacyJson.parseToJsonElement(
                RecurringActionsTestStore::class.java.getResourceAsStream("/recurring/recurring-actions.json")!!.bufferedReader(Charsets.UTF_8).readText(),
            ).jsonObject
        }
        val today: String get() = fixture["today"]!!.jsonPrimitive.content

        /** حساب‌های انتخابگر از fixture؛ بانک‌ها با لوگوی رسمی (اگر اسکریپت 069 در دسترس است). */
        val accounts: List<PickerAccount> by lazy {
            fixture["accounts"]!!.jsonArray.mapIndexed { i, o ->
                val a = AccountJsonMapper.fromJson(o.jsonObject, i)
                val logo = if (a.group == "bank") runBlocking { RecurringTestData.logos.logo(a.name.orEmpty().removePrefix("بانک ").trim()) } else null
                PickerAccount(a, explicitRoot = true, description = null, bankLogo = if (a.group == "bank") PickerBankLogo(0xFFD9EEF7, logo) else null)
            }
        }

        class Fixture(val vm: RecurringViewModel, val store: RecurringActionsTestStore)

        fun viewModel(theme: String? = null, fiscalEnd: String = "", store: RecurringActionsTestStore = RecurringActionsTestStore()): Fixture {
            val values = mutableMapOf("hesabno:currency" to "rial")
            if (theme != null) values["hesabno:theme"] = theme
            val edit = EditRecurringUseCase(store, store, { accounts.map { it.account } }, { 1_796_977_805_000L }, { "10:15:00" }, { fiscalEnd })
            val shortcuts = EditShortcutsUseCase(store.shortcutRepo, { 1_796_977_805_000L })
            val vm = RecurringViewModel(
                GetRecurringPageUseCase(store, RecurringTestData.logos), RecurringTestData.Stored(values),
                editRecurring = edit, editShortcuts = shortcuts, pickerAccounts = { accounts },
            ) { today }
            return Fixture(vm, store)
        }
    }
}
