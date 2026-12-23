package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.CheckPatch
import com.maymoney.app.domain.model.ChequeReplacementDraft
import com.maymoney.app.domain.model.ChequeWriteItem
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * نگاشت کنش‌های نوشتن «مدیریت چک‌ها» (فاز C، برش C-4): سند دامنه → [ChequeWriteItem] (فیلدهای 201، کارت چک، پرداخت جایگزین و
 * کلیدهای `resolutionOriginal…`/`settlementDate` شیء چک) و اعمال [CheckPatch]/[ChequeReplacementDraft] روی JSON اضافهٔ سند.
 */
object ChequeWriteMapper {
    fun item(t: Transaction): ChequeWriteItem {
        val check = t.check?.extraJson?.let { raw -> runCatching { LegacyJson.parseToJsonElement(raw) as? JsonObject }.getOrNull() }
        val originalAccount = (check?.get("resolutionOriginalAccount") as? JsonPrimitive)?.takeIf { it.isString }?.content
        val originalStatus = (check?.get("resolutionOriginalStatus") as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotEmpty() }?.content
        val settlement = (check?.get("settlementDate") as? JsonPrimitive)?.takeIf { it.isString }?.content
        return ChequeWriteItem(
            transaction = t,
            fields = TransactionExtraFields.references(t),
            record = ChequeRecordMapper.record(t),
            replacement = ChequeRecordMapper.replacement(t),
            resolutionOriginalAccount = originalAccount,
            resolutionOriginalStatus = originalStatus,
            settlementDate = settlement,
        )
    }

    /** سند پس از [patch] روی `check.extraJson` (کلید موجود سر جای خود، تازه در انتها). */
    fun applyPatch(t: Transaction, patch: CheckPatch): Transaction {
        val check = t.check ?: return t
        if (patch.set.isEmpty() && patch.remove.isEmpty()) return t
        val set = patch.set.mapValues { (_, v) -> primitive(v) }
        return t.copy(check = check.copy(extraJson = LinkedCancelApplier.patch(check.extraJson, set, patch.remove)))
    }

    /** سند پرداخت جایگزین با کلیدهای پیوند در `extraJson` به همان ترتیب شیء اسکریپت 134. */
    fun payment(draft: ChequeReplacementDraft, position: Int): Transaction {
        val extra = LinkedHashMap<String, JsonElement>()
        draft.attachmentName?.let { extra["attachmentName"] = JsonPrimitive(it) }
        draft.relatedCheckDocNumber?.let { extra["relatedCheckDocNumber"] = idJson(it) }
        draft.relatedCheckId?.let { extra["relatedCheckId"] = idJson(it) }
        extra["isCheckReplacementPayment"] = JsonPrimitive(true)
        return draft.transaction.copy(position = position, extraJson = JsonObject(extra).toString())
    }

    private fun primitive(value: Any): JsonPrimitive = when (value) {
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        else -> JsonPrimitive(value.toString())
    }

    private fun idJson(id: LegacyId): JsonElement =
        if (id.isNumber) (runCatching { LegacyJson.parseToJsonElement(id.text) as? JsonPrimitive }.getOrNull() ?: JsonPrimitive(id.text)) else JsonPrimitive(id.text)
}
