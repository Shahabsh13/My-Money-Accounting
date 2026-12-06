package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Budget
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:budgets`) ⇄ [Budget].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object BudgetJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): Budget {
        val r = JsObjectReader(o)
        return Budget(
            position = position,
            id = r.key("id"),
            title = r.string("title"),
            category = r.string("category"),
            period = r.string("period"),
            periodYear = r.long("periodYear"),
            periodMonth = r.long("periodMonth"),
            periodLabel = r.string("periodLabel"),
            limitAmount = r.long("limitAmount"),
            alertThresholdPercent = r.long("alertThresholdPercent"),
            rollover = r.bool("rollover"),
            notes = r.string("notes"),
            status = r.string("status"),
            createdAt = r.string("createdAt"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Budget): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("title", item.title)
        .string("category", item.category)
        .string("period", item.period)
        .long("periodYear", item.periodYear)
        .long("periodMonth", item.periodMonth)
        .string("periodLabel", item.periodLabel)
        .long("limitAmount", item.limitAmount)
        .long("alertThresholdPercent", item.alertThresholdPercent)
        .bool("rollover", item.rollover)
        .string("notes", item.notes)
        .string("status", item.status)
        .string("createdAt", item.createdAt)
        .extra(item.extraJson)
        .build()
}
