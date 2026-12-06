package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.Account
import kotlinx.serialization.json.Json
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
}
