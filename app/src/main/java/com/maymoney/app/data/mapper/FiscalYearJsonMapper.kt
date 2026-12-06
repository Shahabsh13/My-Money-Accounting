package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.domain.model.FiscalYear
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت بی‌اتلاف شیء JSON نسخهٔ WebView (`hesabno:fiscal_years`) ⇄ [FiscalYear].
 * `toJson(fromJson(o))` از نظر محتوا برابر `o` است؛ هیچ قاعدهٔ حسابداری تفسیر نمی‌شود.
 */
object FiscalYearJsonMapper {
    /** خواندن یک قلم از آرایهٔ JS. */
    fun fromJson(o: JsonObject, position: Int): FiscalYear {
        val r = JsObjectReader(o)
        return FiscalYear(
            position = position,
            id = r.key("id"),
            title = r.string("title"),
            startDate = r.string("startDate"),
            endDate = r.string("endDate"),
            isClosed = r.bool("isClosed"),
            status = r.string("status"),
            previousFiscalYearId = r.key("previousFiscalYearId"),
            closedBy = r.string("closedBy"),
            closingDocNumber = r.key("closingDocNumber"),
            summaryJson = r.nested("summary"),
            archivedTransactionsJson = r.nested("archivedTransactions"),
            extraJson = r.remainingJson(),
        )
    }

    /** بازسازی شیء JSON همان‌طور که JS ذخیره می‌کند. */
    fun toJson(item: FiscalYear): JsonObject = JsObjectWriter()
        .key("id", item.id)
        .string("title", item.title)
        .string("startDate", item.startDate)
        .string("endDate", item.endDate)
        .bool("isClosed", item.isClosed)
        .string("status", item.status)
        .key("previousFiscalYearId", item.previousFiscalYearId)
        .string("closedBy", item.closedBy)
        .key("closingDocNumber", item.closingDocNumber)
        .nested("summary", item.summaryJson)
        .nested("archivedTransactions", item.archivedTransactionsJson)
        .extra(item.extraJson)
        .build()
}
