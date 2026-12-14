package com.maymoney.app.data.backup

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.BackupAccountFacts
import com.maymoney.app.domain.model.BackupDocumentFacts
import com.maymoney.app.domain.model.BackupField
import com.maymoney.app.domain.model.BackupFieldKind
import com.maymoney.app.domain.model.BackupFile
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.settings.SettingsPageRules
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * تبدیل خالص متن یک فایل پشتیبان به [BackupFile] (بند ۷): نوع‌ها و `String()`/`Number()` جاوااسکریپت هر فیلد، قلم‌های حساب و
 * سند، و کلیدهای `storageData` با JSON نامعتبر. فقط می‌خواند؛ هیچ فایلی باز یا نوشته نمی‌شود.
 */
object BackupFileParser {
    private val TOP_FIELDS = listOf(
        "format", "version", "currency", "exportDate", "shamsiDate", "timestamp", "numberFormat", "activeFiscalYearId",
        "accounts", "transactions", "checks", "loans", "installments", "budgets", "fiscalYears", "shortcuts", "projects",
        "familyMembers", "storageData", "settingsData", "attachments", "entries", "meta",
    )

    fun parse(text: String): BackupFile {
        val root = runCatching { LegacyJson.parseToJsonElement(text) }.getOrNull()
            ?: return BackupFile(false, BackupFieldKind.ABSENT, emptyMap(), null, null, null, emptySet(), false)
        val obj = root as? JsonObject
        val fields = LinkedHashMap<String, BackupField>()
        if (obj != null) {
            for (name in TOP_FIELDS) obj[name]?.let { fields[name] = field(it) }
        }
        val accounts = (obj?.get("accounts") as? JsonArray)?.map { item ->
            val o = item as? JsonObject
            BackupAccountFacts(o != null, o?.get("name")?.let(::field) ?: BackupField.ABSENT, o?.get("group")?.let(::field) ?: BackupField.ABSENT)
        }
        val transactions = (obj?.get("transactions") as? JsonArray)?.map { item ->
            val o = item as? JsonObject
            BackupDocumentFacts(o != null, o?.get("amount")?.let(::field) ?: BackupField.ABSENT, o?.get("date")?.let(::field) ?: BackupField.ABSENT)
        }
        val storageObject = obj?.get("storageData") as? JsonObject
        val storage = storageObject?.let { s -> LinkedHashMap<String, BackupField>().apply { s.forEach { (k, v) -> put(k, field(v)) } } }
        val invalid = storageObject?.filter { (_, v) ->
            val p = v as? JsonPrimitive
            p != null && p.isString && JsText.trim(p.content).isNotEmpty() && runCatching { LegacyJson.parseToJsonElement(p.content) }.isFailure
        }?.keys.orEmpty()
        return BackupFile(true, kind(root), fields, accounts, transactions, storage, invalid, obj != null && parmisLike(obj))
    }

    /** تشخیص JSON پارمیس در `U4`. */
    private fun parmisLike(o: JsonObject): Boolean {
        val meta = o["meta"]
        if (meta != null && field(meta).truthy) {
            val source = (meta as? JsonObject)?.get("source")
            val text = if (source == null || !field(source).truthy) "" else field(source).jsString
            if (text.lowercase().contains("parmis")) return true
        }
        val firstAccount = (o["accounts"] as? JsonArray)?.firstOrNull()
        if (firstAccount != null && field(firstAccount).truthy) {
            val a = firstAccount as? JsonObject
            val title = a?.get("title")?.let(::field)?.truthy == true
            val name = a?.get("name")?.let(::field)?.truthy == true
            if (title && !name) return true
        }
        val firstDocument = (o["transactions"] as? JsonArray)?.firstOrNull()
        if (firstDocument != null && field(firstDocument).truthy) {
            val d = firstDocument as? JsonObject
            if (d != null && (d.containsKey("fromAccountId") || d.containsKey("toAccountId"))) return true
        }
        return false
    }

    fun kind(e: JsonElement): BackupFieldKind = when {
        e is JsonNull -> BackupFieldKind.NULL
        e is JsonObject -> BackupFieldKind.OBJECT
        e is JsonArray -> BackupFieldKind.ARRAY
        (e as JsonPrimitive).isString -> BackupFieldKind.STRING
        e.content == "true" || e.content == "false" -> BackupFieldKind.BOOLEAN
        else -> BackupFieldKind.NUMBER
    }

    /** مقدار JSON با `String(v)` و `Number(v)` جاوااسکریپت. */
    fun field(e: JsonElement): BackupField {
        val k = kind(e)
        return when (k) {
            BackupFieldKind.NULL -> BackupField(k, null, "null", 0.0)
            BackupFieldKind.STRING -> (e as JsonPrimitive).content.let { BackupField(k, it, it, TodayTransactionRules.jsNumber(it)) }
            BackupFieldKind.BOOLEAN -> (e as JsonPrimitive).content.let { BackupField(k, null, it, if (it == "true") 1.0 else 0.0) }
            BackupFieldKind.NUMBER -> {
                val n = (e as JsonPrimitive).content.toDoubleOrNull() ?: Double.NaN
                BackupField(k, null, SettingsPageRules.jsNumberText(n), n)
            }
            BackupFieldKind.ARRAY -> jsString(e).let { s -> BackupField(k, null, s, TodayTransactionRules.jsNumber(s)) }
            else -> BackupField(k, null, "[object Object]", Double.NaN)
        }
    }

    /** `String(v)`؛ آرایه با `join(",")` و null داخل آرایه رشتهٔ خالی. */
    private fun jsString(e: JsonElement): String = when (e) {
        is JsonNull -> "null"
        is JsonObject -> "[object Object]"
        is JsonArray -> e.joinToString(",") { if (it is JsonNull) "" else jsString(it) }
        else -> field(e).jsString
    }
}
