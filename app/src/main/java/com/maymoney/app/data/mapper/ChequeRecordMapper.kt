package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * سند دامنه → [ChequeRecord]/[ChequeReplacementPayment] برای صفحهٔ «مدیریت چک‌ها» (۵i). کلیدهای اضافهٔ چک
 * (`check.extraJson`) و سند (`extraJson`) با همان تبدیل‌های اسکریپت‌های 140/143 خوانده می‌شوند. JSON خراب = هیچ‌کدام.
 */
object ChequeRecordMapper {
    private val json = Json { ignoreUnknownKeys = true }

    /** null وقتی سند شیء `check` ندارد. */
    fun record(t: Transaction): ChequeRecord? {
        val check = t.check ?: return null
        val extra = parse(check.extraJson)
        return ChequeRecord(
            position = t.position,
            id = t.id,
            documentNumber = t.documentNumber,
            title = t.title,
            type = t.type,
            method = t.method,
            amount = t.amount,
            date = t.date,
            account = t.account,
            reversedByDocNumber = t.reversedByDocNumber,
            check = check,
            resolutionAccount = cleanText(extra?.get("resolutionAccount")),
            returnedWithCorrection = (extra?.get("returnedWithCorrection") as? JsonPrimitive)?.let { !it.isString && it.booleanOrNull == true } ?: false,
            debtCanceledDate = cleanText(extra?.get("debtCanceledDate")),
            correctionDate = cleanText(extra?.get("correctionDate")),
            debtCanceledDescription = cleanText(extra?.get("debtCanceledDescription")),
            correctionDescription = cleanText(extra?.get("correctionDescription")),
        )
    }

    /** null وقتی `isCheckReplacementPayment !== true`. */
    fun replacement(t: Transaction): ChequeReplacementPayment? {
        val extra = parse(t.extraJson) ?: return null
        val flag = extra["isCheckReplacementPayment"] as? JsonPrimitive ?: return null
        if (flag.isString || flag.booleanOrNull != true) return null
        return ChequeReplacementPayment(
            relatedCheckDocNumber = text(extra["relatedCheckDocNumber"]),
            relatedCheckId = text(extra["relatedCheckId"]),
            amount = t.amount?.toDouble() ?: 0.0,
        )
    }

    private fun parse(raw: String?): JsonObject? {
        if (raw.isNullOrEmpty()) return null
        return try {
            json.parseToJsonElement(raw) as? JsonObject
        } catch (error: Exception) {
            null
        }
    }

    /** `String(v)` برای مقدار غیر null؛ null/نبود = null. */
    private fun text(value: JsonElement?): String? = when (value) {
        null, JsonNull -> null
        is JsonPrimitive -> value.content
        is JsonArray, is JsonObject -> value.toString()
    }

    /** `clean(String(v || ""))`؛ مقدار falsy یا رشتهٔ خالی‌پس‌از-trim = null. */
    private fun cleanText(value: JsonElement?): String? {
        val primitive = value as? JsonPrimitive ?: return if (value is JsonArray || value is JsonObject) value.toString() else null
        if (primitive == JsonNull) return null
        val raw = when {
            primitive.isString -> primitive.content
            primitive.booleanOrNull != null -> if (primitive.booleanOrNull == true) "true" else ""
            else -> primitive.doubleOrNull?.takeIf { it != 0.0 && !it.isNaN() }?.let { primitive.content } ?: ""
        }
        return raw.replace(Regex("\\s+"), " ").trim().takeIf(String::isNotEmpty)
    }
}
