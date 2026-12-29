package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BankSmsJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.CatalogJsonMapper
import com.maymoney.app.data.mapper.ChequeJsonMapper
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.InstallmentJsonMapper
import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.data.mapper.LoanJsonMapper
import com.maymoney.app.data.mapper.RecurringRuleJsonMapper
import com.maymoney.app.data.mapper.ShortcutJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.UserProfileJsonMapper
import com.maymoney.app.data.migration.LegacySnapshot
import com.maymoney.app.data.migration.LegacyStorageKeys
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * وارون [com.maymoney.app.data.migration.LegacySnapshotParser]: کل پایگاه Native (به شکل [LegacySnapshot]) ⇒ نگاشت «کلید ← رشتهٔ خام» به
 * همان شکل localStorage نسخهٔ WebView (`JSON.stringify` فشرده). برش پشتیبان‌گیری نسخهٔ نصبی همهٔ نوشتن‌های پشتیبان/بازیابی/ریست را روی
 * همین نگاشت انجام می‌دهد (درست مثل WebView روی localStorage) و نتیجه را دوباره با پارسر در یک تراکنش Room می‌نویسد.
 *
 * - قلم‌ها به ترتیب `position`؛ هر قلم با `*JsonMapper.toJson` (بی‌اتلاف از نظر محتوا؛ ترتیب کلیدهای شیء ممکن است با متن اصلی فرق کند).
 * - نسخهٔ خام `native:legacy_raw:<کلید>` (آرایه‌ای با قلم غیرشیء) جای همان کلید می‌نشیند و خودش نوشته نمی‌شود.
 * - جدول فهرستی خالی [EMPTY_AS_ARRAY] = `"[]"` (Native میان «کلید نبود» و «آرایهٔ خالی» فرق نمی‌گذارد؛ WebView در نصب تازه همین `[]`
 *   را دارد)؛ بقیه (حساب‌های قدیمی، اعضا/پروژه‌ها، متاها، پروفایل) وقتی ردیفی ندارند نوشته نمی‌شوند.
 * - `hesabno:currency` هرگز نوشته نمی‌شود (Native کاملاً ریالی؛ پایگاه آن را ندارد).
 */
object LegacyStorageEncoder {
    val EMPTY_AS_ARRAY: List<String> = listOf(
        LegacyStorageKeys.ACCOUNTS_V5, LegacyStorageKeys.TRANSACTIONS, LegacyStorageKeys.CHECKS, LegacyStorageKeys.LOANS,
        LegacyStorageKeys.INSTALLMENTS, LegacyStorageKeys.BUDGETS, LegacyStorageKeys.FISCAL_YEARS, LegacyStorageKeys.SHORTCUTS,
        LegacyStorageKeys.RECURRING_RULES, LegacyStorageKeys.BANK_SMS_INBOX,
    )

    /** شکل مقایسه‌پذیر نگاشت: هر مقدار JSON با کلیدهای مرتب و عدد مثل JS (ترتیب کلید شیء/قالب عدد اهمیت ندارد). */
    fun canonical(storage: Map<String, String>): Map<String, String> = storage.mapValues { (_, raw) ->
        runCatching { JsJsonPrettyPrinter.compact(sortKeys(com.maymoney.app.data.mapper.json.LegacyJson.parseToJsonElement(raw))) }.getOrDefault(raw)
    }

    private fun sortKeys(e: kotlinx.serialization.json.JsonElement): kotlinx.serialization.json.JsonElement = when (e) {
        is JsonObject -> JsonObject(e.toSortedMap().mapValues { sortKeys(it.value) })
        is JsonArray -> JsonArray(e.map(::sortKeys))
        else -> e
    }

    fun encode(snapshot: LegacySnapshot): LinkedHashMap<String, String> {
        val out = LinkedHashMap<String, String>()
        fun array(items: List<JsonObject>) = JsJsonPrettyPrinter.compact(JsonArray(items))
        fun put(key: String, items: List<JsonObject>) {
            if (items.isNotEmpty() || key in EMPTY_AS_ARRAY) out[key] = array(items)
        }
        snapshot.accounts.groupBy { it.sourceKey }.forEach { (key, list) -> put(key, list.sortedBy { it.position }.map(AccountJsonMapper::toJson)) }
        if (LegacyStorageKeys.ACCOUNTS_V5 !in out) put(LegacyStorageKeys.ACCOUNTS_V5, emptyList())
        put(LegacyStorageKeys.TRANSACTIONS, snapshot.transactions.sortedBy { it.position }.map(TransactionJsonMapper::toJson))
        put(LegacyStorageKeys.CHECKS, snapshot.cheques.sortedBy { it.position }.map(ChequeJsonMapper::toJson))
        put(LegacyStorageKeys.LOANS, snapshot.loans.sortedBy { it.position }.map(LoanJsonMapper::toJson))
        put(LegacyStorageKeys.INSTALLMENTS, snapshot.installments.sortedBy { it.position }.map(InstallmentJsonMapper::toJson))
        put(LegacyStorageKeys.BUDGETS, snapshot.budgets.sortedBy { it.position }.map(BudgetJsonMapper::toJson))
        put(LegacyStorageKeys.FISCAL_YEARS, snapshot.fiscalYears.sortedBy { it.position }.map(FiscalYearJsonMapper::toJson))
        put(LegacyStorageKeys.SHORTCUTS, snapshot.shortcuts.sortedBy { it.position }.map(ShortcutJsonMapper::toJson))
        put(LegacyStorageKeys.RECURRING_RULES, snapshot.recurringRules.sortedBy { it.position }.map(RecurringRuleJsonMapper::toJson))
        put(LegacyStorageKeys.BANK_SMS_INBOX, snapshot.bankSms.sortedBy { it.position }.map(BankSmsJsonMapper::toJson))
        snapshot.userProfile?.let { out[LegacyStorageKeys.USER_PROFILE] = JsJsonPrettyPrinter.compact(UserProfileJsonMapper.toJson(it)) }
        snapshot.catalogItems.groupBy { it.sourceKey }.forEach { (key, list) -> out[key] = CatalogJsonMapper.itemsToJson(list.sortedBy { it.position }) }
        snapshot.catalogMeta.groupBy { it.sourceKey }.forEach { (key, list) -> out[key] = CatalogJsonMapper.metaToJson(list.sortedBy { it.position }) }
        val raw = snapshot.storedValues.filter { it.storageKey.startsWith(LegacyStorageKeys.RAW_COPY_PREFIX) }
        snapshot.storedValues.forEach { v ->
            if (!v.storageKey.startsWith(LegacyStorageKeys.RAW_COPY_PREFIX) && v.storageKey != LegacyStorageKeys.CURRENCY) out[v.storageKey] = v.rawValue
        }
        raw.forEach { out[it.storageKey.removePrefix(LegacyStorageKeys.RAW_COPY_PREFIX)] = it.rawValue }
        return out
    }
}
