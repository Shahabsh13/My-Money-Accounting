package com.maymoney.app.data.mapper.json

import com.maymoney.app.domain.model.LegacyId
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * خوانندهٔ بی‌اتلاف یک شیء JSON که JS ذخیره کرده است.
 *
 * هر متد فقط وقتی مقدار را برمی‌دارد که نوعش دقیقاً با فیلد مدل بخواند؛ در غیر این صورت (null صریح،
 * نوع متفاوت، عدد اعشاری برای فیلد Long و ...) مقدار دست‌نخورده در [remainingJson] می‌ماند.
 */
class JsObjectReader(source: JsonObject) {
    private val rest: LinkedHashMap<String, JsonElement> = LinkedHashMap(source)

    private fun primitive(key: String): JsonPrimitive? {
        val value = rest[key]
        return if (value is JsonPrimitive && value !is JsonNull) value else null
    }

    /** رشتهٔ JSON. */
    fun string(key: String): String? {
        val value = primitive(key) ?: return null
        if (!value.isString) return null
        rest.remove(key)
        return value.content
    }

    /** فقط عدد صحیح JSON (بدون اعشار/توان) که در Long جا شود؛ مبالغ ریالی JS همین شکل‌اند. */
    fun long(key: String): Long? {
        val value = primitive(key) ?: return null
        if (value.isString || !INTEGRAL.matches(value.content)) return null
        val parsed = value.longOrNull ?: return null
        rest.remove(key)
        return parsed
    }

    /** مقدار بولی JSON (نه رشتهٔ "true"). */
    fun bool(key: String): Boolean? {
        val value = primitive(key) ?: return null
        if (value.isString) return null
        val parsed = value.booleanOrNull ?: return null
        rest.remove(key)
        return parsed
    }

    /** شناسه/شماره‌ای که عدد یا رشته است. */
    fun key(key: String): LegacyId? {
        val value = primitive(key) ?: return null
        if (!value.isString && value.booleanOrNull != null) return null
        rest.remove(key)
        return LegacyId(value.content, !value.isString)
    }

    /** آرایه یا شیء تودرتو، به‌صورت متن JSON خام. */
    fun nested(key: String): String? {
        val value = rest[key] ?: return null
        if (value is JsonPrimitive) return null
        rest.remove(key)
        return value.toString()
    }

    /** شیء تودرتو برای تفکیک بیشتر (مثلاً `check` داخل سند). */
    fun obj(key: String): JsonObject? {
        val value = rest[key] as? JsonObject ?: return null
        rest.remove(key)
        return value
    }

    /** باقی کلیدها به‌صورت JSON؛ اگر چیزی نماند null. */
    fun remainingJson(): String? = if (rest.isEmpty()) null else JsonObject(rest).toString()

    private companion object {
        val INTEGRAL = Regex("-?(0|[1-9][0-9]*)")
    }
}
