package com.maymoney.app.data.mapper

import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionExtras
import com.maymoney.app.domain.model.TransactionReferenceFields
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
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

    /**
     * فیلدهای پیوند قفل اسناد مرتبط 201 ([TransactionReferenceFields]): مقدارهای کلیدهای مرجع `extraJson` (`refKey`)، `isCheckReplacementPayment`،
     * `refundOfDocNumber != null` و `check.resolutionAccount`. extraJson خراب یعنی هیچ‌کدام.
     */
    fun references(t: Transaction): TransactionReferenceFields {
        val obj = t.extraJson?.let(::parse)
        val checkObj = t.check?.extraJson?.takeIf { it.contains("\"resolutionAccount\"") || it.contains("\"returnedWithCorrection\"") }?.let(::parse)
        val resolution = checkObj?.get("resolutionAccount")
        val returned = (checkObj?.get("returnedWithCorrection") as? JsonPrimitive)?.takeIf { !it.isString }?.booleanOrNull == true
        if (obj == null && resolution == null && !returned) return TransactionReferenceFields.NONE
        val refs = ArrayList<String?>()
        obj?.forEach { (key, value) -> if (LinkedDocumentRules.isReferenceKey(key)) refs += referenceValues(value) }
        return TransactionReferenceFields(
            references = refs,
            isCheckReplacementPayment = truthy(obj?.get("isCheckReplacementPayment")),
            hasRefundOfDocNumber = present(obj?.get("refundOfDocNumber")),
            resolutionAccount = resolution?.takeIf(::truthy)?.let { (it as? JsonPrimitive)?.content ?: it.toString() },
            hasRefundState = present(obj?.get("refundAmount")) || present(obj?.get("refundStatus")),
            checkReturnedWithCorrection = returned,
            refundOfDocNumber = obj?.get("refundOfDocNumber")?.let(::scalarText),
            categoryAccountId = obj?.get("categoryAccountId")?.takeIf(::present)?.let { (it as? JsonPrimitive)?.let { p -> if (p.isString) p.content else jsNumberText(p) } ?: it.toString() },
        )
    }

    /**
     * فاز C (C-1c): متن‌های آرایهٔ `tags` سند (فیلتر «رویداد» `ke`: `ie.tags.some(...)`)؛ بدون `tags`، غیرآرایه یا extraJson خراب ⇒ خالی.
     */
    fun tags(extraJson: String?): List<String> {
        if (extraJson == null || !extraJson.contains("\"tags\"")) return emptyList()
        val array = parse(extraJson)?.get("tags") as? JsonArray ?: return emptyList()
        return array.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
    }

    private fun parse(raw: String): JsonObject? = try {
        json.parseToJsonElement(raw) as? JsonObject
    } catch (error: Exception) {
        null
    }

    /** `values(value)` اسکریپت 201 به متن `String(v || "")` (falsy ⇒ null). */
    private fun referenceValues(value: JsonElement): List<String?> = when (value) {
        JsonNull -> emptyList()
        is JsonArray -> value.flatMap(::referenceValues)
        is JsonObject -> listOf("id", "documentNumber", "docNumber").mapNotNull { k -> value[k]?.takeIf(::present) }.map(::scalarText)
        is JsonPrimitive -> listOf(scalarText(value))
    }

    private fun scalarText(value: JsonElement): String? {
        if (!truthy(value)) return null
        return when (value) {
            is JsonPrimitive -> if (value.isString) value.content else jsNumberText(value)
            is JsonArray -> value.joinToString(",") { (if (truthy(it)) scalarText(it) else null) ?: "" }
            else -> "[object Object]"
        }
    }

    /** `String(number)`/`String(true)` در JS برای عدد صحیح و بولی. */
    private fun jsNumberText(value: JsonPrimitive): String {
        value.booleanOrNull?.let { return it.toString() }
        val d = value.doubleOrNull ?: return value.content
        return if (d == Math.floor(d) && !d.isInfinite() && kotlin.math.abs(d) < 1e21) d.toLong().toString() else value.content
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
