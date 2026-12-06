package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.BankSms
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:payambank:inbox`) ⇄ [BankSms].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object BankSmsJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): BankSms {
        val r = JsObjectReader(o)
        return BankSms(
            position = position,
            id = r.key("id"),
            rawText = r.string("rawText"),
            type = r.string("type"),
            amount = r.long("amount"),
            bankName = r.string("bankName"),
            balance = r.long("balance"),
            accountNumber = r.string("accountNumber"),
            description = r.string("description"),
            receivedAt = r.string("receivedAt"),
            date = r.string("date"),
            isRegistered = r.bool("isRegistered"),
            registeredDocNumber = r.key("registeredDocNumber"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: BankSms): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("rawText", item.rawText)
        .string("type", item.type)
        .long("amount", item.amount)
        .string("bankName", item.bankName)
        .long("balance", item.balance)
        .string("accountNumber", item.accountNumber)
        .string("description", item.description)
        .string("receivedAt", item.receivedAt)
        .string("date", item.date)
        .bool("isRegistered", item.isRegistered)
        .key("registeredDocNumber", item.registeredDocNumber)
        .extra(item.extraJson)
        .build()
}
