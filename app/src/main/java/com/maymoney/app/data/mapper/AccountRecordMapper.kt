package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.model.LegacyId
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.longOrNull

/**
 * نگاشت [Account] (بی‌اتلاف، ستون‌ها + `extraJson`) ⇄ [AccountRecord] دکمه‌های نوشتن (فاز C، C-3) از راه همان شیء JSON نسخهٔ
 * WebView ([AccountJsonMapper]). ذخیره مثل `{...he, ...K}`: کلیدهای [FORM_KEYS] از رکورد (null = حذف کلید، مثل `undefined`) و
 * بقیهٔ کلیدهای قلم قبلی دست‌نخورده.
 */
object AccountRecordMapper {
    /** کلیدهایی که رکورد می‌شناسد. */
    val FORM_KEYS: List<String> = listOf(
        "id", "group", "code", "name", "picture", "parentId", "active", "pinned", "system", "locked", "description", "customTitle",
        "bankName", "branch", "accountNumber", "cardNumber", "sheba", "initialBalance",
    )

    private val INTEGRAL = Regex("-?(0|[1-9][0-9]*)")

    fun record(account: Account): AccountRecord {
        val o = AccountJsonMapper.toJson(account)
        fun primitive(key: String): JsonPrimitive? = (o[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }
        fun string(key: String): String? = primitive(key)?.takeIf { it.isString }?.content
        fun bool(key: String): Boolean? = primitive(key)?.takeIf { !it.isString }?.booleanOrNull
        fun id(key: String): LegacyId? = primitive(key)?.takeIf { it.isString || it.booleanOrNull == null }?.let { LegacyId(it.content, !it.isString) }
        val balance = primitive("initialBalance")?.takeIf { !it.isString && INTEGRAL.matches(it.content) }?.longOrNull
        return AccountRecord(
            position = account.position,
            id = id("id"),
            group = string("group"),
            parentId = id("parentId"),
            parentIdNull = o["parentId"] is JsonNull,
            code = string("code"),
            name = string("name"),
            picture = string("picture"),
            active = bool("active"),
            pinned = bool("pinned"),
            system = bool("system"),
            locked = bool("locked"),
            description = string("description"),
            customTitle = string("customTitle"),
            bankName = string("bankName"),
            branch = string("branch"),
            accountNumber = string("accountNumber"),
            cardNumber = string("cardNumber"),
            sheba = string("sheba"),
            initialBalance = balance,
        )
    }

    /**
     * [record] در [position] کلید [sourceKey]؛ [base] قلم قبلی که کلیدهای ناشناخته‌اش و کلیدهای بیرون از [keys] می‌مانند. مانده‌ای که
     * رکورد نمی‌تواند نگه دارد (عدد اعشاری/رشتهٔ قدیمی) در فرم غیربانکی مثل `x.initialBalance` دست‌نخورده می‌ماند.
     */
    fun account(record: AccountRecord, position: Int, sourceKey: String, base: Account? = null, keys: Collection<String> = FORM_KEYS): Account {
        val form = JsObjectWriter()
            .key("id", record.id)
            .string("group", record.group)
            .string("code", record.code)
            .string("name", record.name)
            .string("picture", record.picture)
            .bool("active", record.active)
            .bool("pinned", record.pinned)
            .bool("system", record.system)
            .bool("locked", record.locked)
            .string("description", record.description)
            .string("customTitle", record.customTitle)
            .string("bankName", record.bankName)
            .string("branch", record.branch)
            .string("accountNumber", record.accountNumber)
            .string("cardNumber", record.cardNumber)
            .string("sheba", record.sheba)
            .long("initialBalance", record.initialBalance)
            .build()
        val out = LinkedHashMap<String, JsonElement>()
        if (base != null) {
            for ((key, value) in AccountJsonMapper.toJson(base)) {
                val keepBalance = key == "initialBalance" && record.initialBalance == null && !isPlainLong(value) && !record.isBank()
                if (key !in keys || keepBalance) out[key] = value
            }
        }
        for ((key, value) in form) if (key in keys) out[key] = value
        if ("parentId" in keys) {
            when {
                record.parentIdNull -> out["parentId"] = JsonNull
                record.parentId != null -> out["parentId"] = JsObjectWriter().key("parentId", record.parentId).build().getValue("parentId")
                else -> out.remove("parentId")
            }
        }
        return AccountJsonMapper.fromJson(JsonObject(out), position, sourceKey)
    }

    private fun AccountRecord.isBank(): Boolean = group == "bank"

    private fun isPlainLong(value: JsonElement): Boolean =
        value is JsonPrimitive && !value.isString && INTEGRAL.matches(value.content) && value.longOrNull != null
}
