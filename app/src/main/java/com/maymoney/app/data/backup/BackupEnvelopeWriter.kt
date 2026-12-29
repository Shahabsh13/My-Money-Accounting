package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.JsJsonPrettyPrinter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.usecase.backup.BackupStorageKeys
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * پاکت‌های پشتیبان My Money از نگاشت «کلید ← رشتهٔ خام» ([LegacyStorageEncoder]) دقیقاً به شکل WebView:
 * - [manual] = `ge()` پنجرهٔ `vq` در 067 + `JSON.stringify(_, null, 2)` در `Q$` («دانلود فایل پشتیبان (JSON)»، درایو)؛
 * - [snapshotData] = پاکت کوچک نقطهٔ بازگشت محلی `Pe` (`JSON.stringify` فشرده)؛
 * - [beforeReset] = `downloadBackup` اسکریپت 108 («پشتیبان‌گیری و ریست برنامه»).
 * تنها تفاوت‌های عمدی (Native کاملاً ریالی): `currency` همیشه `"rial"` (WebView `__safeGet("hesabno:currency") || "rial"`، که روی دادهٔ
 * بی کلید ارز همین است) و `settingsData["hesabno:currency"]` همیشه null؛ `attachments` همیشه `{}` چون پیوست Native درون سند است
 * (WebView هنگام بازیابی آن را دوباره برون‌سپاری می‌کند).
 */
object BackupEnvelopeWriter {
    val SETTINGS_KEYS: List<String> = listOf(
        "hesabno:reminder", "hesabno:reminderTime", "hesabno:checkAlertDays", "hesabno:currency", "hesabno:theme", "hesabno:calendar",
        "hesabno:numFormat", "hesabno:dashboardPeriod", "hesabno:includeCashInDashboard", "hesabno:always_show_more_tx_options",
    )
    private const val CURRENCY_KEY = "hesabno:currency"

    /** `_e(key)`: `JSON.parse` مقدار خام یا null (نبود، رشتهٔ خالی یا JSON نامعتبر). */
    fun parsed(storage: Map<String, String>, key: String): JsonElement? {
        val raw = storage[key]
        if (raw.isNullOrEmpty()) return null
        return runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull()?.takeIf { it !is JsonNull }
    }

    private fun orEmpty(e: JsonElement?): JsonElement = e ?: JsonArray(emptyList())
    private fun raw(storage: Map<String, String>, key: String): JsonElement = storage[key]?.let { JsonPrimitive(it) } ?: JsonNull
    private fun truthy(storage: Map<String, String>, key: String): String? = storage[key]?.takeIf { it.isNotEmpty() }

    private fun numberFormat(storage: Map<String, String>) = truthy(storage, "hesabno:numFormat") ?: truthy(storage, "hesabno:number_format") ?: "comma"

    /** `a.length > 0 ? a : _e(key) || []` (state همان مقدار ذخیره‌شده است). */
    private fun stateList(storage: Map<String, String>, key: String): JsonElement = orEmpty(parsed(storage, key))

    /** `__hesabnoCaptureResetData()` (۲۴ کلید به ترتیب 108)؛ [blankArchives] = `pe["hesabno:local_snapshots"] = pe["hesabno:exported_files"] = null`. */
    fun capture(storage: Map<String, String>, blankArchives: Boolean): JsonObject = JsonObject(
        BackupStorageKeys.CURRENT.associateWith { key ->
            if (blankArchives && (key == "hesabno:local_snapshots" || key == "hesabno:exported_files")) JsonNull
            else if (key == CURRENCY_KEY) JsonNull else raw(storage, key)
        },
    )

    private fun manualObject(storage: Map<String, String>, stamp: BackupStamp): JsonObject = JsonObject(
        linkedMapOf(
            "version" to JsonPrimitive("5.1"),
            "exportDate" to JsonPrimitive(stamp.createdAt),
            "shamsiDate" to JsonPrimitive(stamp.shamsiDate),
            "timestamp" to JsonPrimitive(stamp.timestamp),
            "currency" to JsonPrimitive("rial"),
            "numberFormat" to JsonPrimitive(numberFormat(storage)),
            "accounts" to stateList(storage, "hesabno:accounts_v5"),
            "transactions" to stateList(storage, "hesabno:transactions"),
            "checks" to orEmpty(parsed(storage, "hesabno:checks")),
            "loans" to stateList(storage, "hesabno:loans"),
            "installments" to stateList(storage, "hesabno:installments"),
            "budgets" to stateList(storage, "hesabno:budgets"),
            "fiscalYears" to orEmpty(parsed(storage, "hesabno:fiscal_years")),
            "activeFiscalYearId" to raw(storage, "hesabno:active_fiscal_year_id"),
            "shortcuts" to orEmpty(parsed(storage, "hesabno:shortcuts")),
            "familyMembers" to orEmpty(parsed(storage, "hesabno:family_members")),
            "projects" to orEmpty(parsed(storage, "hesabno:projects")),
            "storageData" to capture(storage, blankArchives = true),
            "settingsData" to JsonObject(SETTINGS_KEYS.associateWith { if (it == CURRENCY_KEY) JsonNull else raw(storage, it) }),
            "attachments" to JsonObject(emptyMap()),
        ),
    )

    /** متن فایل «دانلود فایل پشتیبان (JSON)» (`Q$`: `JSON.stringify(ge(), null, 2)`). */
    fun manual(storage: Map<String, String>, stamp: BackupStamp): String = JsJsonPrettyPrinter.print(manualObject(storage, stamp))

    /** تعداد حساب‌ها/اسناد پاکت (`Array.isArray(t.accounts) ? t.accounts.length : 0`). */
    fun counts(storage: Map<String, String>): Pair<Int, Int> {
        val a = stateList(storage, "hesabno:accounts_v5") as? JsonArray
        val t = stateList(storage, "hesabno:transactions") as? JsonArray
        return (a?.size ?: 0) to (t?.size ?: 0)
    }

    /** `data` قلم نقطهٔ بازگشت `Pe`: `{version, exportDate, shamsiDate, timestamp, currency, numberFormat, activeFiscalYearId, storageData}`. */
    fun snapshotData(storage: Map<String, String>, stamp: BackupStamp): String {
        val full = manualObject(storage, stamp)
        val keys = listOf("version", "exportDate", "shamsiDate", "timestamp", "currency", "numberFormat", "activeFiscalYearId", "storageData")
        return JsJsonPrettyPrinter.compact(JsonObject(keys.associateWith { full.getValue(it) }))
    }

    /** `readJson(key, fallback)` 108: مقدار خام ناخالی ⇒ `JSON.parse` (خطا ⇒ fallback)، وگرنه fallback. */
    private fun readJson(storage: Map<String, String>, key: String, fallback: () -> JsonElement): JsonElement {
        val raw = storage[key]
        if (raw.isNullOrEmpty()) return fallback()
        return runCatching { LegacyJson.parseToJsonElement(raw) }.getOrElse { fallback() }
    }

    /** متن `downloadBackup` اسکریپت 108 با [isoDate] = `new Date().toISOString()`. */
    fun beforeReset(storage: Map<String, String>, timestamp: Long, isoDate: String): String {
        val empty = { JsonArray(emptyList()) as JsonElement }
        val o = JsonObject(
            linkedMapOf(
                "version" to JsonPrimitive("5.1"),
                "exportDate" to JsonPrimitive(isoDate),
                "timestamp" to JsonPrimitive(timestamp),
                "currency" to JsonPrimitive("rial"),
                "numberFormat" to JsonPrimitive(numberFormat(storage)),
                "accounts" to readJson(storage, "hesabno:accounts_v5") { readJson(storage, "hesabno:accounts", empty) },
                "transactions" to readJson(storage, "hesabno:transactions", empty),
                "checks" to readJson(storage, "hesabno:checks", empty),
                "loans" to readJson(storage, "hesabno:loans", empty),
                "installments" to readJson(storage, "hesabno:installments", empty),
                "budgets" to readJson(storage, "hesabno:budgets", empty),
                "fiscalYears" to readJson(storage, "hesabno:fiscal_years", empty),
                "activeFiscalYearId" to raw(storage, "hesabno:active_fiscal_year_id"),
                "shortcuts" to readJson(storage, "hesabno:shortcuts", empty),
                "familyMembers" to readJson(storage, "hesabno:familyMembers") { readJson(storage, "hesabno:family_members", empty) },
                "projects" to readJson(storage, "hesabno:projects", empty),
                "storageData" to capture(storage, blankArchives = false),
                "attachments" to JsonObject(emptyMap()),
            ),
        )
        return JsJsonPrettyPrinter.print(o)
    }

    /** نام فایل 108: `"hesabno-backup-before-reset-" + iso.replace(/[:.]/g, "-") + ".json"`. */
    fun beforeResetName(isoDate: String): String = "hesabno-backup-before-reset-" + isoDate.replace(':', '-').replace('.', '-') + ".json"
}
