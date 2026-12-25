package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.SmsPattern
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** نگاشت بی‌اتلاف آرایهٔ `hesabno:payambank:custom_patterns` ⇄ [SmsPattern] (کلیدهای ناشناخته در `extraJson`). */
object SmsPatternJsonMapper {
    /** `JSON.parse` + `Array.isArray`؛ فقط شیءها (قلم falsy یا غیرشیء الگو نیست، `T1` آن را رد می‌کند). */
    fun fromJson(raw: String?): List<SmsPattern> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() as? JsonArray ?: return emptyList()
        return array.mapNotNull { it as? JsonObject }.map(::fromJson)
    }

    fun fromJson(o: JsonObject): SmsPattern {
        val r = JsObjectReader(o)
        return SmsPattern(
            id = r.string("id"),
            bankName = r.string("bankName"),
            bankKeyword = r.string("bankKeyword"),
            typeRule = r.string("typeRule"),
            incomeKeywords = r.string("incomeKeywords"),
            expenseKeywords = r.string("expenseKeywords"),
            amountPrefix = r.string("amountPrefix"),
            sampleSms = r.string("sampleSms"),
            createdAt = r.string("createdAt"),
            extraJson = r.remainingJson(),
        )
    }

    fun toJson(p: SmsPattern): JsonObject = JsObjectWriter()
        .string("id", p.id)
        .string("bankName", p.bankName)
        .string("bankKeyword", p.bankKeyword)
        .string("typeRule", p.typeRule)
        .string("incomeKeywords", p.incomeKeywords)
        .string("expenseKeywords", p.expenseKeywords)
        .string("amountPrefix", p.amountPrefix)
        .string("sampleSms", p.sampleSms)
        .string("createdAt", p.createdAt)
        .extra(p.extraJson)
        .build()

    fun toJson(patterns: List<SmsPattern>): String = JsonArray(patterns.map(::toJson)).toString()
}
