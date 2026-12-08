package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.Account
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * فیلدهایی از سرفصل که در مدل دامنه ستون ندارند و در `extraJson` نگه داشته می‌شوند.
 */
object AccountExtraFields {
    private val json = Json { ignoreUnknownKeys = true }

    /** معادل `account.type === "cash"` در JS (مقایسهٔ دقیق رشته). extraJson خراب یعنی false. */
    fun isCashType(account: Account): Boolean {
        val raw = account.extraJson ?: return false
        if (!raw.contains("\"type\"")) return false
        return try {
            val value = (json.parseToJsonElement(raw) as? JsonObject)?.get("type") as? JsonPrimitive
            value != null && value.isString && value.content == "cash"
        } catch (error: Exception) {
            false
        }
    }

    /**
     * معادل `account.parentId === null` در JS: کلید `parentId` با null صریح (که در `extraJson` نگه داشته می‌شود).
     * نبودن کلید (`undefined`) در JS والد ریشه شمرده نمی‌شود.
     */
    fun isExplicitRoot(account: Account): Boolean {
        if (account.parentId != null) return false
        val raw = account.extraJson ?: return false
        if (!raw.contains("\"parentId\"")) return false
        return try {
            (json.parseToJsonElement(raw) as? JsonObject)?.get("parentId") is JsonNull
        } catch (error: Exception) {
            false
        }
    }

    /** مقدار رشته‌ای کلید [key] از `extraJson` (مثل `description` یا `bankName`)؛ غیررشته یا خالی = null. */
    fun text(account: Account, key: String): String? {
        val raw = account.extraJson ?: return null
        if (!raw.contains("\"$key\"")) return null
        return try {
            val value = (json.parseToJsonElement(raw) as? JsonObject)?.get(key) as? JsonPrimitive
            value?.takeIf { it.isString }?.content?.takeIf { it.isNotEmpty() }
        } catch (error: Exception) {
            null
        }
    }

    /** `account.description` (رشته). */
    fun description(account: Account): String? = text(account, "description")

    /** `account.bankName` (رشته). */
    fun bankName(account: Account): String? = text(account, "bankName")
}
