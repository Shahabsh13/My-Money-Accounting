package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.RecurringRuleEntity
import com.maymoney.app.data.local.entity.ShortcutEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.RecurringRuleRecord
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.ShortcutRecord
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * نگاشت فقط-خواندنی قاعدهٔ دوره‌ای و میانبر به رکوردهای صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳). نگاشت بی‌اتلاف مرحلهٔ ۲
 * مقدارهای نامنتظره (مبلغ اعشاری یا رشته‌ای، `dayOfMonth`/`totalExecutions` غیرعددی، `enabled` غیربولی، `amount` عددی میانبر)
 * را در `extraJson` نگه می‌دارد؛ این‌جا همان‌جا خوانده می‌شوند تا `String(…)`، truthy و `Ze(amount)` مثل JS باشند.
 */
object RecurringPageMapper {
    fun rule(entity: RecurringRuleEntity): RecurringRuleRecord = rule(entity.toDomain())

    fun rule(r: RecurringRule): RecurringRuleRecord {
        val extra = extra(r.extraJson)
        val day = r.dayOfMonth?.let { JsonPrimitive(it) } ?: extra?.get("dayOfMonth")
        val total = r.totalExecutions?.toString() ?: extra?.get("totalExecutions")?.let(::jsString)
        val max = r.maxExecutions?.let { JsonPrimitive(it) } ?: extra?.get("maxExecutions")
        return RecurringRuleRecord(
            position = r.position,
            key = r.id?.text.orEmpty(),
            title = r.title,
            type = r.type,
            amount = r.amount?.toDouble() ?: extra?.get("amount")?.let(::jsNumber),
            category = r.category,
            fromAccount = r.fromAccount,
            toAccount = r.toAccount,
            frequency = r.frequency,
            dayOfMonthText = day?.takeIf(::truthy)?.let(::jsString),
            nextDueDate = r.nextDueDate,
            totalExecutionsText = total.orEmpty(),
            maxExecutionsText = max?.takeIf(::truthy)?.let(::jsString),
            status = r.status,
        )
    }

    fun shortcut(entity: ShortcutEntity): ShortcutRecord = shortcut(entity.toDomain())

    fun shortcut(s: Shortcut): ShortcutRecord {
        val extra = extra(s.extraJson)
        val amount = s.amount?.let { JsonPrimitive(it) } ?: extra?.get("amount")
        return ShortcutRecord(
            position = s.position,
            key = s.id?.text.orEmpty(),
            name = s.name,
            type = s.type,
            amountText = amount?.takeIf(::truthy)?.let(::jsString),
            toAccount = s.toAccount?.takeIf { it.isNotEmpty() },
            fromAccount = s.fromAccount?.takeIf { it.isNotEmpty() },
            enabled = s.enabled ?: extra?.get("enabled")?.let(::truthy) ?: false,
        )
    }

    private fun extra(json: String?): JsonObject? = json?.takeIf { it.isNotBlank() }
        ?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() as? JsonObject }

    /** `String(value)` در JS برای مقدارهای ساده (عدد به همان متن JSON). */
    private fun jsString(e: JsonElement): String = when (e) {
        is JsonNull -> "null"
        is JsonPrimitive -> e.content
        else -> e.toString()
    }

    /** `Number(value)` برای مبلغ: عدد، رشتهٔ عددی (خالی = ۰)؛ بقیه null (`NaN`، که `F0` آن را «۰» نشان می‌دهد). */
    private fun jsNumber(e: JsonElement): Double? = when {
        e is JsonPrimitive && e.isString -> e.content.trim().let { if (it.isEmpty()) 0.0 else it.toDoubleOrNull() }
        e is JsonPrimitive && e !is JsonNull && e.booleanOrNull == null -> e.doubleOrNull
        else -> null
    }

    private fun truthy(e: JsonElement): Boolean = when (e) {
        is JsonNull -> false
        is JsonPrimitive -> when {
            e.isString -> e.content.isNotEmpty()
            e.booleanOrNull != null -> e.booleanOrNull == true
            else -> e.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: true
        }
        else -> true
    }
}
