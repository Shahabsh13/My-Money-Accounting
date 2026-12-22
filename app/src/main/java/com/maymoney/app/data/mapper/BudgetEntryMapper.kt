package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Budget
import com.maymoney.app.domain.model.BudgetEntry
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * نگاشت [Budget] (بی‌اتلاف، ستون‌ها + `extraJson`) ⇄ [BudgetEntry] رکورد فرم/مدل (فاز C، C-6) از راه همان شیء JSON نسخهٔ WebView
 * ([BudgetJsonMapper]): `periodYear`/`periodMonth` رشته‌ای فرم در `extraJson` می‌نشینند (ستون عددی است) درست مثل مهاجرت.
 */
object BudgetEntryMapper {
    /** کلیدهای رکورد فرم `Dq`/مدل `he` به ترتیب WebView. */
    val FORM_KEYS: List<String> = listOf(
        "id", "title", "category", "period", "periodYear", "periodMonth", "periodLabel", "limitAmount", "alertThresholdPercent",
        "rollover", "notes", "status", "createdAt",
    )

    fun entry(budget: Budget): BudgetEntry {
        val o = BudgetJsonMapper.toJson(budget)
        fun primitive(key: String): JsonPrimitive? = (o[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }
        fun string(key: String): String? = primitive(key)?.takeIf { it.isString }?.content
        fun text(key: String): String? = primitive(key)?.takeIf { it.isString || it.booleanOrNull == null }?.content
        fun long(key: String): Long? = primitive(key)?.takeIf { !it.isString }?.longOrNull
        return BudgetEntry(
            position = budget.position,
            id = budget.id,
            title = string("title"),
            category = string("category"),
            period = string("period"),
            periodYear = text("periodYear"),
            periodMonth = text("periodMonth"),
            periodLabel = string("periodLabel"),
            limitAmount = long("limitAmount"),
            alertThresholdPercent = long("alertThresholdPercent"),
            rollover = primitive("rollover")?.takeIf { !it.isString }?.booleanOrNull,
            notes = string("notes"),
            status = string("status"),
            createdAt = string("createdAt"),
        )
    }

    /**
     * [entry] به [Budget] در [position]. [base] (قلم ویرایشی) فقط کلیدهایی را می‌دهد که فرم نمی‌شناسد (B53: WebView همه را دور
     * می‌ریخت)؛ کلیدهای فرم همیشه از [entry] می‌آیند و null یعنی بی‌کلید (`undefined`).
     */
    fun budget(entry: BudgetEntry, position: Int, base: Budget? = null): Budget {
        val form = JsObjectWriter()
            .key("id", entry.id)
            .string("title", entry.title)
            .string("category", entry.category)
            .string("period", entry.period)
            .string("periodYear", entry.periodYear)
            .string("periodMonth", entry.periodMonth)
            .string("periodLabel", entry.periodLabel)
            .long("limitAmount", entry.limitAmount)
            .long("alertThresholdPercent", entry.alertThresholdPercent)
            .bool("rollover", entry.rollover)
            .string("notes", entry.notes)
            .string("status", entry.status)
            .string("createdAt", entry.createdAt)
            .build()
        val out = LinkedHashMap<String, JsonElement>(form)
        if (base != null) {
            for ((key, value) in BudgetJsonMapper.toJson(base)) if (key !in FORM_KEYS) out[key] = value
        }
        return BudgetJsonMapper.fromJson(JsonObject(out), position)
    }
}
