package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.Loan
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:loans`) ⇄ [Loan].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object LoanJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): Loan {
        val r = JsObjectReader(o)
        return Loan(
            position = position,
            id = r.key("id"),
            type = r.string("type"),
            name = r.string("name"),
            amount = r.long("amount"),
            receiveDate = r.string("receiveDate"),
            icon = r.string("icon"),
            alreadySpent = r.bool("alreadySpent"),
            destinationAccount = r.string("destinationAccount"),
            hasDownPayment = r.bool("hasDownPayment"),
            downPaymentAmount = r.long("downPaymentAmount"),
            downPaymentAccount = r.string("downPaymentAccount"),
            downPaymentDate = r.string("downPaymentDate"),
            sellerOrProvider = r.string("sellerOrProvider"),
            isLotteryReceived = r.bool("isLotteryReceived"),
            lotteryReceivedDate = r.string("lotteryReceivedDate"),
            lotteryReceivedAccount = r.string("lotteryReceivedAccount"),
            lotteryRoundNote = r.string("lotteryRoundNote"),
            hasUpfrontFee = r.bool("hasUpfrontFee"),
            upfrontFeeAmount = r.long("upfrontFeeAmount"),
            upfrontFeeAccount = r.string("upfrontFeeAccount"),
            totalRepaymentAmount = r.long("totalRepaymentAmount"),
            installmentsCount = r.long("installmentsCount"),
            installmentAmount = r.long("installmentAmount"),
            firstDueDate = r.string("firstDueDate"),
            periodInterval = r.long("periodInterval"),
            description = r.string("description"),
            reminder = r.bool("reminder"),
            reminderDaysBefore = r.long("reminderDaysBefore"),
            status = r.string("status"),
            createdAt = r.string("createdAt"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: Loan): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("type", item.type)
        .string("name", item.name)
        .long("amount", item.amount)
        .string("receiveDate", item.receiveDate)
        .string("icon", item.icon)
        .bool("alreadySpent", item.alreadySpent)
        .string("destinationAccount", item.destinationAccount)
        .bool("hasDownPayment", item.hasDownPayment)
        .long("downPaymentAmount", item.downPaymentAmount)
        .string("downPaymentAccount", item.downPaymentAccount)
        .string("downPaymentDate", item.downPaymentDate)
        .string("sellerOrProvider", item.sellerOrProvider)
        .bool("isLotteryReceived", item.isLotteryReceived)
        .string("lotteryReceivedDate", item.lotteryReceivedDate)
        .string("lotteryReceivedAccount", item.lotteryReceivedAccount)
        .string("lotteryRoundNote", item.lotteryRoundNote)
        .bool("hasUpfrontFee", item.hasUpfrontFee)
        .long("upfrontFeeAmount", item.upfrontFeeAmount)
        .string("upfrontFeeAccount", item.upfrontFeeAccount)
        .long("totalRepaymentAmount", item.totalRepaymentAmount)
        .long("installmentsCount", item.installmentsCount)
        .long("installmentAmount", item.installmentAmount)
        .string("firstDueDate", item.firstDueDate)
        .long("periodInterval", item.periodInterval)
        .string("description", item.description)
        .bool("reminder", item.reminder)
        .long("reminderDaysBefore", item.reminderDaysBefore)
        .string("status", item.status)
        .string("createdAt", item.createdAt)
        .extra(item.extraJson)
        .build()
}
