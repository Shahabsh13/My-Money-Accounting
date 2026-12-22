package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.CompoundLegRecord
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/**
 * تفکیک ردیف‌های سند مرکب (`compoundSources`/`compoundDestinations`) از JSON خام به سطرهای
 * [TransactionLegEntity] و بازسازی بی‌اتلاف آن.
 *
 * فقط آرایه‌ای تفکیک می‌شود که همهٔ اقلامش شیء باشند؛ هر شکل دیگر (شیء، آرایهٔ دارای null/عدد) دست‌نخورده
 * در ستون JSON سند می‌ماند. هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object TransactionLegMapper {
    /** اقلام آرایهٔ قابل تفکیک یا null اگر [json] تفکیک‌پذیر نباشد. */
    fun parse(json: String?): List<JsonObject>? {
        if (json == null) return null
        val parsed = runCatching { LegacyJson.parseToJsonElement(json) }.getOrNull() as? JsonArray ?: return null
        if (parsed.any { it !is JsonObject }) return null
        return parsed.map { it as JsonObject }
    }

    /**
     * قلم‌های [json] برای فرم سند مرکب (فاز C، C-2): `id` با نوع JS، نام حساب، مبلغ و شرح؛ JSON نامعتبر ⇒ خالی.
     */
    fun records(json: String?): List<CompoundLegRecord> = parse(json).orEmpty().map { o ->
        val r = JsObjectReader(o)
        CompoundLegRecord(id = r.key("id"), account = r.string("account"), amount = r.long("amount"), description = r.string("description"))
    }

    /** تعداد ردیف تفکیک‌پذیر [json] یا null. */
    fun countOf(json: String?): Int? = parse(json)?.size

    /** سطرهای ردیف برای یک طرف سند. */
    fun toEntities(json: String?, side: String, transactionRowId: Long): List<TransactionLegEntity> =
        parse(json).orEmpty().mapIndexed { index, o ->
            val r = JsObjectReader(o)
            val id = r.key("id")
            TransactionLegEntity(
                transactionId = transactionRowId,
                side = side,
                position = index,
                jsId = id?.text,
                jsIdIsNumber = id?.isNumber,
                account = r.string("account"),
                amount = r.long("amount"),
                description = r.string("description"),
                extraJson = r.remainingJson(),
            )
        }

    /** بازسازی آرایهٔ JSON یک طرف سند از سطرهایش (به ترتیب `position`). */
    fun toJson(legs: List<TransactionLegEntity>): String = JsonArray(
        legs.sortedBy { it.position }.map { leg ->
            JsObjectWriter()
                .key("id", legacyIdOf(leg.jsId, leg.jsIdIsNumber))
                .string("account", leg.account)
                .long("amount", leg.amount)
                .string("description", leg.description)
                .extra(leg.extraJson)
                .build()
        },
    ).toString()
}
