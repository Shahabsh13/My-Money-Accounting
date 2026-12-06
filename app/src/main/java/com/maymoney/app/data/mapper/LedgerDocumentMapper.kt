package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.TransactionEntity
import com.maymoney.app.data.local.entity.TransactionLegEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerLeg
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * ساخت [LedgerDocument] از سند دامنه یا سطر Room. قاعده‌ای تفسیر نمی‌شود؛ فقط همان چیزی که JS می‌خواند:
 * ردیف‌های مرکب از آرایه (اقلام غیرشیء مثل null/عدد را JS نادیده می‌گیرد؛ مقدار غیرآرایه یعنی بدون ردیف)،
 * `account` فقط رشته و `amount` فقط عدد صحیح (وگرنه null).
 */
object LedgerDocumentMapper {
    /** ردیف‌های یک طرف سند از JSON خام. */
    fun legsFromJson(json: String?): List<LedgerLeg> {
        if (json == null) return emptyList()
        val array = runCatching { LegacyJson.parseToJsonElement(json) }.getOrNull() as? JsonArray ?: return emptyList()
        return array.filterIsInstance<JsonObject>().map { item ->
            val account = (item["account"] as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content
            val amount = (item["amount"] as? JsonPrimitive)?.takeIf { it !is JsonNull && !it.isString && INTEGRAL.matches(it.content) }?.longOrNull
            LedgerLeg(account, amount)
        }
    }

    private val INTEGRAL = Regex("-?\\d+")

    /** از سند دامنه (ردیف‌ها از JSON بازسازی‌شده). */
    fun fromTransaction(t: Transaction): LedgerDocument = LedgerDocument(
        position = t.position,
        id = t.id,
        documentNumber = t.documentNumber,
        date = t.date,
        type = t.type,
        method = t.method,
        title = t.title,
        description = t.description,
        category = t.category,
        account = t.account,
        destinationAccount = t.destinationAccount,
        feeAccount = t.feeAccount,
        amount = t.amount,
        feeAmount = t.feeAmount,
        isCompound = t.isCompound == true,
        isReversal = t.isReversal == true,
        isRefundReceipt = t.isRefundReceipt == true,
        refundCategoryGroup = t.refundCategoryGroup,
        reversalOfDocNumber = t.reversalOfDocNumber,
        hasCheck = t.check != null,
        checkStatus = t.check?.status,
        checkLinkedBank = t.check?.linkedBank,
        checkDebtCanceled = t.check?.debtCanceled,
        sources = legsFromJson(t.compoundSourcesJson),
        destinations = legsFromJson(t.compoundDestinationsJson),
    )

    /** از سطر Room و ردیف‌های تفکیک‌شده‌اش (یا JSON خام سند نامنظم). */
    fun fromEntity(e: TransactionEntity, legs: List<TransactionLegEntity>): LedgerDocument {
        fun side(json: String?, count: Int?, name: String): List<LedgerLeg> = when {
            json != null -> legsFromJson(json)
            count != null -> legs.filter { it.side == name }.sortedBy { it.position }.map { LedgerLeg(it.account, it.amount) }
            else -> emptyList()
        }
        return LedgerDocument(
            position = e.position,
            id = legacyIdOf(e.jsId, e.jsIdIsNumber),
            documentNumber = legacyIdOf(e.documentNumber, e.documentNumberIsNumber),
            date = e.date,
            type = e.type,
            method = e.method,
            title = e.title,
            description = e.description,
            category = e.category,
            account = e.account,
            destinationAccount = e.destinationAccount,
            feeAccount = e.feeAccount,
            amount = e.amount,
            feeAmount = e.feeAmount,
            isCompound = e.isCompound == true,
            isReversal = e.isReversal == true,
            isRefundReceipt = e.isRefundReceipt == true,
            refundCategoryGroup = e.refundCategoryGroup,
            reversalOfDocNumber = legacyIdOf(e.reversalOfDocNumber, e.reversalOfDocNumberIsNumber),
            hasCheck = e.hasCheck,
            checkStatus = e.checkStatus,
            checkLinkedBank = e.checkLinkedBank,
            checkDebtCanceled = e.checkDebtCanceled,
            sources = side(e.compoundSourcesJson, e.compoundSourcesLegCount, TransactionLegEntity.SIDE_SOURCE),
            destinations = side(e.compoundDestinationsJson, e.compoundDestinationsLegCount, TransactionLegEntity.SIDE_DESTINATION),
        )
    }
}
