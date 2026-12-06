package com.maymoney.app.data.migration

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.CatalogJsonMapper
import com.maymoney.app.data.mapper.ChequeJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.json.mapLegacyArray
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.Budget
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.model.Cheque
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.UserProfile
import kotlinx.serialization.json.JsonObject

/**
 * تبدیل خالص و قطعی همهٔ کلیدهای `kv_store` به [LegacySnapshot] با نگاشت‌گرهای `*JsonMapper` موجود.
 *
 * هیچ داده‌ای دور ریخته نمی‌شود: کلید بی‌جدول عیناً در `stored_values` می‌رود؛ کلید شناخته‌شده‌ای که خوانده
 * نشد (JSON خراب یا شکل غیرمنتظره) هم عیناً با همان نام در `stored_values` می‌ماند؛ و اگر آرایه‌ای قلم غیرشیء
 * داشت، اقلام شیء در جدول و نسخهٔ خام کامل با پیشوند [LegacyStorageKeys.RAW_COPY_PREFIX] نگه داشته می‌شود.
 */
object LegacySnapshotParser {
    /** تجزیهٔ همهٔ کلیدها به ترتیب نام کلید. */
    fun parse(values: Map<String, String>): LegacySnapshot {
        val accounts = ArrayList<Account>()
        val transactions = ArrayList<Transaction>()
        val cheques = ArrayList<Cheque>()
        val loans = ArrayList<Loan>()
        val installments = ArrayList<Installment>()
        val budgets = ArrayList<Budget>()
        val fiscalYears = ArrayList<FiscalYear>()
        val shortcuts = ArrayList<Shortcut>()
        val recurringRules = ArrayList<RecurringRule>()
        val bankSms = ArrayList<BankSms>()
        var userProfile: UserProfile? = null
        val catalogItems = ArrayList<CatalogItem>()
        val catalogMeta = ArrayList<CatalogMeta>()
        val storedValues = ArrayList<StoredValue>()
        val fallbackKeys = ArrayList<String>()

        fun keepRaw(key: String, raw: String) {
            storedValues += StoredValue(key, raw)
            fallbackKeys += key
        }

        fun <T> list(key: String, raw: String, sink: MutableList<T>, map: (JsonObject, Int) -> T) {
            val mapped = runCatching { mapLegacyArray(raw, map) }.getOrNull() ?: return keepRaw(key, raw)
            sink += mapped.items
            if (mapped.skipped.isNotEmpty()) {
                storedValues += StoredValue(LegacyStorageKeys.RAW_COPY_PREFIX + key, raw)
                fallbackKeys += key
            }
        }

        fun <T> whole(key: String, raw: String, sink: MutableList<T>, map: () -> List<T>) {
            val mapped = runCatching(map).getOrNull() ?: return keepRaw(key, raw)
            sink += mapped
        }

        for ((key, raw) in values.toSortedMap()) {
            when (key) {
                LegacyStorageKeys.ACCOUNTS_V5, LegacyStorageKeys.ACCOUNTS_LEGACY ->
                    list(key, raw, accounts) { o, i -> AccountJsonMapper.fromJson(o, i, key) }
                LegacyStorageKeys.TRANSACTIONS -> list(key, raw, transactions, TransactionJsonMapper::fromJson)
                LegacyStorageKeys.CHECKS -> list(key, raw, cheques, ChequeJsonMapper::fromJson)
                LegacyStorageKeys.LOANS -> list(key, raw, loans, LoanJsonMapper::fromJson)
                LegacyStorageKeys.INSTALLMENTS -> list(key, raw, installments, InstallmentJsonMapper::fromJson)
                LegacyStorageKeys.BUDGETS -> list(key, raw, budgets, BudgetJsonMapper::fromJson)
                LegacyStorageKeys.FISCAL_YEARS -> list(key, raw, fiscalYears, FiscalYearJsonMapper::fromJson)
                LegacyStorageKeys.SHORTCUTS -> list(key, raw, shortcuts, ShortcutJsonMapper::fromJson)
                LegacyStorageKeys.RECURRING_RULES -> list(key, raw, recurringRules, RecurringRuleJsonMapper::fromJson)
                LegacyStorageKeys.BANK_SMS_INBOX -> list(key, raw, bankSms, BankSmsJsonMapper::fromJson)
                LegacyStorageKeys.PROJECTS, LegacyStorageKeys.FAMILY_MEMBERS, LegacyStorageKeys.FAMILY_MEMBERS_LEGACY ->
                    whole(key, raw, catalogItems) { CatalogJsonMapper.itemsFromJson(raw, key) }
                LegacyStorageKeys.PROJECT_META, LegacyStorageKeys.FAMILY_MEMBER_META ->
                    whole(key, raw, catalogMeta) { CatalogJsonMapper.metaFromJson(raw, key) }
                LegacyStorageKeys.USER_PROFILE -> {
                    val profile = runCatching { LegacyJson.parseToJsonElement(raw) as? JsonObject }.getOrNull()
                    if (profile != null) userProfile = UserProfileJsonMapper.fromJson(profile) else keepRaw(key, raw)
                }
                else -> storedValues += StoredValue(key, raw)
            }
        }

        return LegacySnapshot(
            accounts, transactions, cheques, loans, installments, budgets, fiscalYears, shortcuts, recurringRules,
            bankSms, userProfile, catalogItems, catalogMeta, storedValues, fallbackKeys,
        )
    }
}
