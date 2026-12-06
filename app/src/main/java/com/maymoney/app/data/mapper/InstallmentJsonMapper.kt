package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Installment
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:installments`) ⇄ [Installment].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object InstallmentJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): Installment {
        val r = JsObjectReader(o)
        return Installment(
            position = position,
            id = r.key("id"),
            loanId = r.key("loanId"),
            loanName = r.string("loanName"),
            loanType = r.string("loanType"),
            installmentNumber = r.long("installmentNumber"),
            totalInstallments = r.long("totalInstallments"),
            amount = r.long("amount"),
            dueDate = r.string("dueDate"),
            status = r.string("status"),
            paidDate = r.string("paidDate"),
            paidFromAccount = r.string("paidFromAccount"),
            transactionId = r.key("transactionId"),
            notes = r.string("notes"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Installment): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .key("loanId", item.loanId)
        .string("loanName", item.loanName)
        .string("loanType", item.loanType)
        .long("installmentNumber", item.installmentNumber)
        .long("totalInstallments", item.totalInstallments)
        .long("amount", item.amount)
        .string("dueDate", item.dueDate)
        .string("status", item.status)
        .string("paidDate", item.paidDate)
        .string("paidFromAccount", item.paidFromAccount)
        .key("transactionId", item.transactionId)
        .string("notes", item.notes)
        .extra(item.extraJson)
        .build()
}
