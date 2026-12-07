package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.EmbeddedCheck
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * فیلدهایی که کارت‌های خانه از JSON اضافهٔ اقلام می‌خوانند (مدل دامنه ستونی برایشان ندارد).
 * extraJson خراب همیشه مثل نبودن کلید رفتار می‌کند.
 */
object HomeExtraFields {
    private val json = Json { ignoreUnknownKeys = true }

    /** `check.date` (فقط رشته؛ مقدار عددی در regex تاریخ اسکریپت هرگز جور نمی‌شود). */
    fun checkDateFallback(check: EmbeddedCheck): String? {
        val value = extra(check.extraJson, "date") as? JsonPrimitive ?: return null
        return if (value.isString) value.content else null
    }

    /** truthy بودن `item.isRegistered` در JS؛ مقدار غیربولی در extraJson نگه داشته شده است. */
    fun isSmsRegistered(sms: BankSms): Boolean {
        sms.isRegistered?.let { return it }
        return jsTruthy(extra(sms.extraJson, "isRegistered"))
    }

    /** `check.returnedWithCorrection === true` (اسکریپت 208)؛ فقط بولی true. */
    fun checkReturnedWithCorrection(check: EmbeddedCheck): Boolean {
        val value = extra(check.extraJson, "returnedWithCorrection") as? JsonPrimitive ?: return false
        return !value.isString && value.booleanOrNull == true
    }

    private fun extra(raw: String?, key: String): JsonElement? {
        if (raw == null || !raw.contains("\"$key\"")) return null
        return try {
            (json.parseToJsonElement(raw) as? JsonObject)?.get(key)
        } catch (error: Exception) {
            null
        }
    }

    private fun jsTruthy(value: JsonElement?): Boolean = when (value) {
        null, JsonNull -> false
        is JsonObject, is JsonArray -> true
        is JsonPrimitive -> when {
            value.isString -> value.content.isNotEmpty()
            value.booleanOrNull != null -> value.booleanOrNull == true
            else -> value.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: false
        }
    }
}
