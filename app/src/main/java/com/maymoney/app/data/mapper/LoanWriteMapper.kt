package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanDocumentDraft
import com.maymoney.app.domain.model.LoanDocumentRef
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * سند ⇄ مدل‌های نوشتن صفحهٔ وام‌ها (فاز C، C-5): کلیدهای پیوند `loanId`/`installmentId` از `extraJson` خوانده و برای سند تازه در
 * `extraJson` نوشته می‌شوند (`isLoanTransaction: true`)؛ بی تغییر شِما.
 */
object LoanWriteMapper {
    private fun idOf(value: JsonElement?): LegacyId? {
        val p = value as? JsonPrimitive ?: return null
        if (p is kotlinx.serialization.json.JsonNull) return null
        if (!p.isString && p.booleanOrNull != null) return null
        return LegacyId(p.content, !p.isString)
    }

    fun ref(t: Transaction): LoanDocumentRef {
        val raw = t.extraJson
        val obj = if (raw != null && (raw.contains("\"loanId\"") || raw.contains("\"installmentId\""))) {
            runCatching { LegacyJson.parseToJsonElement(raw) as? JsonObject }.getOrNull()
        } else {
            null
        }
        return LoanDocumentRef(t.position, t.id, t.documentNumber, t.type, idOf(obj?.get("loanId")), idOf(obj?.get("installmentId")))
    }

    private fun json(id: LegacyId): JsonElement = if (id.isNumber) LegacyJson.parseToJsonElement(id.text) else JsonPrimitive(id.text)

    /** سند تازه در جایگاه [position] (پیش از جابه‌جایی بقیه). */
    fun transaction(d: LoanDocumentDraft, position: Int): Transaction {
        val extra = LinkedHashMap<String, JsonElement>()
        extra["isLoanTransaction"] = JsonPrimitive(true)
        d.loanId?.let { extra["loanId"] = json(it) }
        d.installmentId?.let { extra["installmentId"] = json(it) }
        return Transaction(
            position = position, id = d.id, documentNumber = d.documentNumber, title = d.description, category = d.category,
            amount = d.amount, date = d.date, time = null, type = d.type, method = null, account = d.account, destinationAccount = null,
            project = null, familyMember = null, notes = d.notes, description = d.description,
            hasManualDescription = if (d.notes != null) true else null, attachment = d.attachment, isCompound = null,
            compoundSourcesJson = null, compoundDestinationsJson = null, isReversal = null, reversalOfDocNumber = null,
            reversedByDocNumber = null, feeAmount = null, feeAccount = null, isRefundReceipt = null, refundCategoryGroup = null,
            check = null, extraJson = JsonObject(extra).toString(),
        )
    }
}
