package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.BankSmsEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * نگاشت فقط-خواندنی پیامک به [BankSmsRecord] صفحهٔ «پیامبانک هوشمند» (۵l). نگاشت بی‌اتلاف مرحلهٔ ۲ مقدارهای نامنتظره
 * (مبلغ اعشاری/رشته‌ای، `balance: null`، `isRegistered` غیربولی) را در `extraJson` نگه می‌دارد؛ این‌جا همان‌جا خوانده
 * می‌شوند تا `String(amount)`، `balance !== undefined` و درستی `isRegistered` مثل JS باشد.
 */
object BankSmsPageMapper {
    fun record(entity: BankSmsEntity): BankSmsRecord = record(entity.toDomain())

    fun record(sms: BankSms): BankSmsRecord {
        val extra = sms.extraJson?.takeIf { it.isNotBlank() }
            ?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() as? JsonObject }
        val id = sms.id?.takeIf { it.text.isNotEmpty() && !(it.isNumber && it.text.toDoubleOrNull() == 0.0) }?.text
        return BankSmsRecord(
            position = sms.position,
            key = id ?: sms.rawText.orEmpty(),
            bankName = sms.bankName,
            rawText = sms.rawText,
            type = sms.type,
            amountText = sms.amount?.toString() ?: extra?.get("amount")?.let(::jsString),
            hasBalance = sms.balance != null || extra?.containsKey("balance") == true,
            balanceText = sms.balance?.toString() ?: extra?.get("balance")?.let(::jsString),
            description = sms.description,
            receivedAt = sms.receivedAt,
            registered = sms.isRegistered ?: extra?.get("isRegistered")?.let(::truthy) ?: false,
        )
    }

    /** سرفصل با `bankName` رشته‌ای از `extraJson`. */
    fun account(account: Account): BankSmsBankAccount =
        BankSmsBankAccount(
            name = account.name, group = account.group, bankName = AccountExtraFields.bankName(account),
            // B175–B180: حساب پیامک رسیده با برنامهٔ بسته (شناسه، فعال بودن، کارت/حساب برای چهار رقم آخر).
            id = account.id?.text?.takeIf { it.isNotEmpty() }, active = account.active,
            cardNumber = AccountExtraFields.text(account, "cardNumber"), accountNumber = AccountExtraFields.text(account, "accountNumber"),
        )

    /** `String(value)` در JS برای مقدارهای ساده (عدد به همان متن JSON؛ ممکن است برای توان‌دار با JS فرق کند). */
    private fun jsString(e: JsonElement): String = when (e) {
        is JsonNull -> "null"
        is JsonPrimitive -> e.content
        else -> e.toString()
    }

    private fun truthy(e: JsonElement): Boolean = when (e) {
        is JsonNull -> false
        is JsonPrimitive -> when {
            e.isString -> e.content.isNotEmpty()
            e.booleanOrNull != null -> e.booleanOrNull == true
            else -> e.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: true
        }
        else -> true
    }
}
