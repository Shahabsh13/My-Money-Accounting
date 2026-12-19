package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionExtras
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/** فیلدهای اضافهٔ سند برای نشانهٔ «آخرین تراکنش‌ها» (اسکریپت‌های 069 و 189). extraJson خراب یعنی هیچ‌کدام. */
object TransactionExtraFields {
    private val json = Json { ignoreUnknownKeys = true }
    private val keys = listOf("isLoanTransaction", "loanId", "installmentId", "loanType", "loanName", "picture", "icon")

    fun extras(t: Transaction): TransactionExtras {
        val raw = t.extraJson ?: return TransactionExtras.NONE
        if (keys.none { raw.contains("\"$it\"") }) return TransactionExtras.NONE
        val obj = try {
            json.parseToJsonElement(raw) as? JsonObject
        } catch (error: Exception) {
            null
        } ?: return TransactionExtras.NONE
        val loanId = obj["loanId"]
        val installmentId = obj["installmentId"]
        return TransactionExtras(
            loanLinked = truthy(obj["isLoanTransaction"]) || present(loanId) || present(installmentId),
            loanId = loanId?.takeIf(::present)?.let { (it as? JsonPrimitive)?.content ?: it.toString() },
            loanType = text(obj["loanType"]),
            loanName = text(obj["loanName"]),
            picture = text(obj["picture"]),
            icon = text(obj["icon"]),
        )
    }

    /** `t.loanId != null || t.installmentId != null` (ترازنامه آزمایشی `tq`، بند 9-6؛ `isLoanTransaction` به حساب نمی‌آید). */
    fun hasLoanOrInstallmentId(t: Transaction): Boolean {
        val raw = t.extraJson ?: return false
        if (!raw.contains("\"loanId\"") && !raw.contains("\"installmentId\"")) return false
        val obj = try {
            json.parseToJsonElement(raw) as? JsonObject
        } catch (error: Exception) {
            null
        } ?: return false
        return present(obj["loanId"]) || present(obj["installmentId"])
    }

    /** `value != null` در JS. */
    private fun present(value: JsonElement?): Boolean = value != null && value != JsonNull

    private fun text(value: JsonElement?): String? = (value as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun truthy(value: JsonElement?): Boolean = when (value) {
        null, JsonNull -> false
        is JsonObject, is JsonArray -> true
        is JsonPrimitive -> when {
            value.isString -> value.content.isNotEmpty()
            value.booleanOrNull != null -> value.booleanOrNull == true
            else -> value.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: false
        }
    }
}
