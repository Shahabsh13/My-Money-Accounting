package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Cheque
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:checks`) ⇄ [Cheque].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object ChequeJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): Cheque {
        val r = JsObjectReader(o)
        return Cheque(
            position = position,
            id = r.key("id"),
            type = r.string("type"),
            sayadNumber = r.string("sayadNumber"),
            checkNumber = r.string("checkNumber"),
            person = r.string("person"),
            issuer = r.string("issuer"),
            bank = r.string("bank"),
            amount = r.long("amount"),
            dueDate = r.string("dueDate"),
            status = r.string("status"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Cheque): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("type", item.type)
        .string("sayadNumber", item.sayadNumber)
        .string("checkNumber", item.checkNumber)
        .string("person", item.person)
        .string("issuer", item.issuer)
        .string("bank", item.bank)
        .long("amount", item.amount)
        .string("dueDate", item.dueDate)
        .string("status", item.status)
        .extra(item.extraJson)
        .build()
}
