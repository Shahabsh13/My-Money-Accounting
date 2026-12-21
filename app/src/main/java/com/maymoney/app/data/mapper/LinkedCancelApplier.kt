package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LinkedCancelParentChange
import com.maymoney.app.domain.model.LinkedCancelRefund
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * اعمال [LinkedCancelParentChange] (لغو سند وابسته، فاز C برش C-1b) روی سند اصلی مثل جهش‌های `cancelLinkedDocument` اسکریپت 201:
 * `reversedByDocNumber` نهایی، `refundAmount`/`refundStatus` در `extraJson` (کلید موجود سر جای خود، کلید تازه در انتها) و بازگرداندن
 * چک: `status = "in_progress"`، حذف `debtCanceled`، `debtCanceledDate`، `debtCanceledDescription`، `returnedWithCorrection`،
 * `correctionDate`، `correctionDescription` و `account` حساب سیستمی. بقیهٔ سند دست نمی‌خورد.
 */
object LinkedCancelApplier {
    private val restoredCheckKeys = listOf(
        "debtCanceled", "debtCanceledDate", "debtCanceledDescription", "returnedWithCorrection", "correctionDate", "correctionDescription",
    )

    fun apply(parent: Transaction, change: LinkedCancelParentChange): Transaction {
        var out = parent.copy(reversedByDocNumber = change.reversedByDocNumber)
        when (val refund = change.refund) {
            is LinkedCancelRefund.Set -> out = out.copy(
                extraJson = patch(out.extraJson, mapOf("refundAmount" to JsonPrimitive(refund.amount), "refundStatus" to JsonPrimitive(refund.status)), emptyList()),
            )
            LinkedCancelRefund.Remove -> out = out.copy(extraJson = patch(out.extraJson, emptyMap(), listOf("refundAmount", "refundStatus")))
            null -> Unit
        }
        val account = change.restoredCheckAccount
        val check = out.check
        if (account != null && check != null) {
            out = out.copy(
                account = account,
                check = check.copy(status = "in_progress", debtCanceled = null, extraJson = patch(check.extraJson, emptyMap(), restoredCheckKeys)),
            )
        }
        return out
    }

    /** کلیدهای [set] را (موجود ⇒ همان جا، تازه ⇒ انتها) می‌گذارد و [remove] را برمی‌دارد؛ شیء خالی ⇒ null. JSON خراب دست نمی‌خورد. */
    internal fun patch(extraJson: String?, set: Map<String, JsonElement>, remove: List<String>): String? {
        val current: JsonObject = if (extraJson == null) {
            JsonObject(emptyMap())
        } else {
            (runCatching { LegacyJson.parseToJsonElement(extraJson) }.getOrNull() as? JsonObject) ?: return extraJson
        }
        val next = LinkedHashMap<String, JsonElement>()
        for ((key, value) in current) {
            if (key in remove) continue
            next[key] = set[key] ?: value
        }
        for ((key, value) in set) if (key !in next) next[key] = value
        return if (next.isEmpty()) null else JsonObject(next).toString()
    }
}
