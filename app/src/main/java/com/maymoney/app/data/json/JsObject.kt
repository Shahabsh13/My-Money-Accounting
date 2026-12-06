package com.maymoney.app.data.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * شناسه یا مرجعی که در JS گاهی عدد است و گاهی رشته (مثلاً id حساب‌های پیش‌فرض عددی‌اند ولی
 * id برخی حساب‌های پشتیبان «acc-gd» است). متن عیناً همان محتوای JSON است و [isNumber] نوع اصلی را
 * نگه می‌دارد تا بازنویسی به JSON بیت‌به‌بیت همان نوع را برگرداند.
 */
data class JsKey(val text: String, val isNumber: Boolean)

/** JSON مشترک لایهٔ داده؛ فقط JsonElement است و به پلاگین serialization نیازی ندارد. */
val DataJson: Json = Json { ignoreUnknownKeys = true }

/**
 * خوانندهٔ بی‌اتلاف یک شیء JSON که JS ذخیره کرده است.
 *
 * هر `take*` فقط وقتی مقدار را برمی‌دارد که نوعش دقیقاً با ستون Room بخواند؛ در غیر این صورت
 * (مقدار null، نوع متفاوت، عدد اعشاری برای ستون Long و ...) مقدار دست‌نخورده در [remainingJson]
 * می‌ماند. بنابراین «ستون‌های تایپ‌دار + extraJson» همیشه کل شیء اصلی را بازسازی می‌کند.
 */
class JsObjectReader(source: JsonObject) {
    private val rest: LinkedHashMap<String, JsonElement> = LinkedHashMap(source)

    private fun primitive(key: String): JsonPrimitive? {
        val value = rest[key]
        return if (value is JsonPrimitive && value !is JsonNull) value else null
    }

    fun string(key: String): String? {
        val value = primitive(key) ?: return null
        if (!value.isString) return null
        rest.remove(key)
        return value.content
    }

    /** فقط عدد صحیح JSON (بدون اعشار/توان) که در Long جا شود؛ مبالغ ریالی JS همین شکل‌اند. */
    fun long(key: String): Long? {
        val value = primitive(key) ?: return null
        if (value.isString || !isIntegralLiteral(value.content)) return null
        val parsed = value.longOrNull ?: return null
        rest.remove(key)
        return parsed
    }

    fun bool(key: String): Boolean? {
        val value = primitive(key) ?: return null
        if (value.isString) return null
        val parsed = value.booleanOrNull ?: return null
        rest.remove(key)
        return parsed
    }

    /** عدد یا رشته (شناسه/شماره سند). */
    fun key(key: String): JsKey? {
        val value = primitive(key) ?: return null
        if (value.booleanOrNull != null && !value.isString) return null
        rest.remove(key)
        return JsKey(value.content, !value.isString)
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

    /** باقی کلیدها (ناشناخته، قدیمی، null صریح یا نوع غیرمنتظره) به‌صورت JSON؛ اگر چیزی نماند null. */
    fun remainingJson(): String? = if (rest.isEmpty()) null else JsonObject(rest).toString()

    companion object {
        private val INTEGRAL = Regex("-?(0|[1-9][0-9]*)")
        fun isIntegralLiteral(content: String): Boolean = INTEGRAL.matches(content)
    }
}

/** سازندهٔ شیء JSON از ستون‌ها؛ مقدار null یعنی «کلید وجود نداشت» و نوشته نمی‌شود. */
class JsObjectWriter {
    private val out = LinkedHashMap<String, JsonElement>()

    fun string(key: String, value: String?) = apply { if (value != null) out[key] = JsonPrimitive(value) }
    fun long(key: String, value: Long?) = apply { if (value != null) out[key] = JsonPrimitive(value) }
    fun bool(key: String, value: Boolean?) = apply { if (value != null) out[key] = JsonPrimitive(value) }

    fun key(key: String, text: String?, isNumber: Boolean?) = apply {
        if (text != null) out[key] = if (isNumber == true) DataJson.parseToJsonElement(text) else JsonPrimitive(text)
    }

    fun key(key: String, value: JsKey?) = key(key, value?.text, value?.isNumber)

    fun nested(key: String, json: String?) = apply { if (json != null) out[key] = DataJson.parseToJsonElement(json) }

    fun obj(key: String, value: JsonObject?) = apply { if (value != null) out[key] = value }

    /** کلیدهای extraJson در انتها اضافه می‌شوند؛ با ستون‌ها هم‌پوشانی ندارند چون reader آن‌ها را برداشته است. */
    fun extra(json: String?) = apply {
        if (json.isNullOrBlank()) return@apply
        val parsed = DataJson.parseToJsonElement(json)
        if (parsed is JsonObject) parsed.forEach { (k, v) -> if (!out.containsKey(k)) out[k] = v }
    }

    fun build(): JsonObject = JsonObject(out)
}
