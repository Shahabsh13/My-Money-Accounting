package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.RecurringRule
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:recurring_rules`) ⇄ [RecurringRule].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object RecurringRuleJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): RecurringRule {
        val r = JsObjectReader(o)
        return RecurringRule(
            position = position,
            id = r.key("id"),
            title = r.string("title"),
            type = r.string("type"),
            amount = r.long("amount"),
            category = r.string("category"),
            fromAccount = r.string("fromAccount"),
            toAccount = r.string("toAccount"),
            project = r.string("project"),
            frequency = r.string("frequency"),
            intervalValue = r.long("intervalValue"),
            dayOfMonth = r.long("dayOfMonth"),
            startDate = r.string("startDate"),
            endDate = r.string("endDate"),
            nextDueDate = r.string("nextDueDate"),
            lastExecutionDate = r.string("lastExecutionDate"),
            totalExecutions = r.long("totalExecutions"),
            maxExecutions = r.long("maxExecutions"),
            autoCreate = r.bool("autoCreate"),
            remindDaysBefore = r.long("remindDaysBefore"),
            status = r.string("status"),
            description = r.string("description"),
            createdAt = r.string("createdAt"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: RecurringRule): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("title", item.title)
        .string("type", item.type)
        .long("amount", item.amount)
        .string("category", item.category)
        .string("fromAccount", item.fromAccount)
        .string("toAccount", item.toAccount)
        .string("project", item.project)
        .string("frequency", item.frequency)
        .long("intervalValue", item.intervalValue)
        .long("dayOfMonth", item.dayOfMonth)
        .string("startDate", item.startDate)
        .string("endDate", item.endDate)
        .string("nextDueDate", item.nextDueDate)
        .string("lastExecutionDate", item.lastExecutionDate)
        .long("totalExecutions", item.totalExecutions)
        .long("maxExecutions", item.maxExecutions)
        .bool("autoCreate", item.autoCreate)
        .long("remindDaysBefore", item.remindDaysBefore)
        .string("status", item.status)
        .string("description", item.description)
        .string("createdAt", item.createdAt)
        .extra(item.extraJson)
        .build()
}
