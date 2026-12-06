package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.Transaction
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:transactions`) ⇄ [Transaction].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object TransactionJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): Transaction {
        val r = JsObjectReader(o)
        return Transaction(
            position = position,
            id = r.key("id"),
            documentNumber = r.key("documentNumber"),
            title = r.string("title"),
            category = r.string("category"),
            amount = r.long("amount"),
            date = r.string("date"),
            time = r.string("time"),
            type = r.string("type"),
            method = r.string("method"),
            account = r.string("account"),
            destinationAccount = r.string("destinationAccount"),
            project = r.string("project"),
            familyMember = r.string("familyMember"),
            notes = r.string("notes"),
            description = r.string("description"),
            hasManualDescription = r.bool("hasManualDescription"),
            attachment = r.string("attachment"),
            isCompound = r.bool("isCompound"),
            compoundSourcesJson = r.nested("compoundSources"),
            compoundDestinationsJson = r.nested("compoundDestinations"),
            isReversal = r.bool("isReversal"),
            reversalOfDocNumber = r.key("reversalOfDocNumber"),
            reversedByDocNumber = r.key("reversedByDocNumber"),
            feeAmount = r.long("feeAmount"),
            feeAccount = r.string("feeAccount"),
            isRefundReceipt = r.bool("isRefundReceipt"),
            refundCategoryGroup = r.string("refundCategoryGroup"),
            check = r.obj("check")?.let(::readCheck),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Transaction): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .key("documentNumber", item.documentNumber)
        .string("title", item.title)
        .string("category", item.category)
        .long("amount", item.amount)
        .string("date", item.date)
        .string("time", item.time)
        .string("type", item.type)
        .string("method", item.method)
        .string("account", item.account)
        .string("destinationAccount", item.destinationAccount)
        .string("project", item.project)
        .string("familyMember", item.familyMember)
        .string("notes", item.notes)
        .string("description", item.description)
        .bool("hasManualDescription", item.hasManualDescription)
        .string("attachment", item.attachment)
        .bool("isCompound", item.isCompound)
        .nested("compoundSources", item.compoundSourcesJson)
        .nested("compoundDestinations", item.compoundDestinationsJson)
        .bool("isReversal", item.isReversal)
        .key("reversalOfDocNumber", item.reversalOfDocNumber)
        .key("reversedByDocNumber", item.reversedByDocNumber)
        .long("feeAmount", item.feeAmount)
        .string("feeAccount", item.feeAccount)
        .bool("isRefundReceipt", item.isRefundReceipt)
        .string("refundCategoryGroup", item.refundCategoryGroup)
        .obj("check", item.check?.let(::writeCheck))
        .extra(item.extraJson)
        .build()

    private fun readCheck(o: JsonObject): EmbeddedCheck {
        val c = JsObjectReader(o)
        return EmbeddedCheck(
            number = c.string("number"),
            sayadiId = c.string("sayadiId"),
            dueDate = c.string("dueDate"),
            bank = c.string("bank"),
            linkedBank = c.string("linkedBank"),
            status = c.string("status"),
            debtCanceled = c.bool("debtCanceled"),
            extraJson = c.remainingJson(),
        )
    }

    private fun writeCheck(check: EmbeddedCheck): JsonObject = JsObjectWriter()
        .string("number", check.number)
        .string("sayadiId", check.sayadiId)
        .string("dueDate", check.dueDate)
        .string("bank", check.bank)
        .string("linkedBank", check.linkedBank)
        .string("status", check.status)
        .bool("debtCanceled", check.debtCanceled)
        .extra(check.extraJson)
        .build()
}
