package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.FiscalArchivedDocument
import com.maymoney.app.domain.model.FiscalPeriodRecord
import com.maymoney.app.domain.model.FiscalSummaryAccount
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.FiscalYearSummary
import com.maymoney.app.domain.model.LegacyId
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * نگاشت فقط-خواندنی [FiscalYear] (سطر `fiscal_years`) به [FiscalPeriodRecord] صفحهٔ «سال مالی و دوره‌ها»: `isClosed`
 * truthy، `closedAt`/`openingDocNumber` از `extraJson`، `summary` و `archivedTransactions` تفکیک‌شده، و تشخیص سال نمونهٔ
 * اسکریپت 059. دادهٔ ذخیره‌شده دست نمی‌خورد. مبلغ غیرعددی null و پرچم‌دار است (تصمیم ۴).
 */
object FiscalYearPageMapper {
    private val INTEGRAL = Regex("^-?\\d+$")

    fun record(year: FiscalYear): FiscalPeriodRecord {
        val extra = parse(year.extraJson) as? JsonObject
        val summaryObject = parse(year.summaryJson) as? JsonObject
        val archived = parse(year.archivedTransactionsJson) as? JsonArray
        return FiscalPeriodRecord(
            year = year,
            isClosed = year.isClosed == true || truthy(extra?.get("isClosed")),
            closedAt = extra?.get("closedAt")?.let { text(it) }?.takeIf { it.isNotEmpty() },
            openingDocNumber = extra?.get("openingDocNumber")?.let { key(it) },
            summary = summaryObject?.let { summary(it) },
            archivedDocuments = archived?.mapIndexedNotNull { index, element -> (element as? JsonObject)?.let { document(it, index) } },
            isSample = isSample(year, summaryObject, archived),
        )
    }

    private fun summary(o: JsonObject): FiscalYearSummary {
        val income = amount(o["totalIncome"])
        val expense = amount(o["totalExpense"])
        val net = amount(o["netProfitLoss"])
        val accounts = (o["permanentAccounts"] as? JsonArray).orEmpty().mapNotNull { element ->
            val a = element as? JsonObject ?: return@mapNotNull null
            val balance = amount(a["endingBalance"])
            FiscalSummaryAccount(
                accountId = a["accountId"]?.let { key(it) },
                accountName = (a["accountName"] as? JsonPrimitive)?.takeIf { it.isString }?.content,
                endingBalance = balance.first,
                invalidAmount = balance.second,
            )
        }
        return FiscalYearSummary(
            totalIncome = income.first,
            totalExpense = expense.first,
            netProfitLoss = net.first,
            profitDestinationAccount = (o["profitDestinationAccount"] as? JsonPrimitive)?.takeIf { it.isString }?.content,
            permanentAccounts = accounts,
            invalidAmount = income.second || expense.second || net.second || accounts.any { it.invalidAmount },
        )
    }

    private fun document(o: JsonObject, position: Int): FiscalArchivedDocument {
        val raw = o["amount"]
        val value = amount(raw)
        return FiscalArchivedDocument(
            position = position,
            id = o["id"]?.let { key(it) },
            documentNumber = o["documentNumber"]?.let { key(it) },
            title = string(o["title"]),
            category = string(o["category"]),
            account = string(o["account"]),
            date = string(o["date"]),
            type = string(o["type"]),
            amount = value.first,
            invalidAmount = value.second || raw == null || raw is JsonNull,
        )
    }

    /** مبلغ: فقط عدد صحیح JSON؛ نبود/null ⇒ (null, false)؛ مقدار دیگر ⇒ (null, true). */
    private fun amount(element: JsonElement?): Pair<Long?, Boolean> {
        if (element == null || element is JsonNull) return null to false
        val p = element as? JsonPrimitive ?: return null to true
        if (p.isString || !INTEGRAL.matches(p.content)) return null to true
        val value = p.longOrNull ?: return null to true
        return value to false
    }

    private fun isSample(year: FiscalYear, summary: JsonObject?, archived: JsonArray?): Boolean {
        if (year.id != LegacyId("fy-1404", false) || year.title != "سال مالی 1404" || year.startDate != "1404/01/01" ||
            year.endDate != "1404/12/29" || year.closedBy != "auto" || year.closingDocNumber != LegacyId("142", true)
        ) return false
        if (summary == null || archived == null || archived.size != 3) return false
        if (number(summary["totalIncome"]) != 185000000.0 || number(summary["totalExpense"]) != 112000000.0 ||
            number(summary["netProfitLoss"]) != 73000000.0
        ) return false
        val ids = archived.map { number((it as? JsonObject)?.get("id")) }
        return ids == listOf(991.0, 992.0, 993.0)
    }

    private fun number(element: JsonElement?): Double? = (element as? JsonPrimitive)?.takeIf { !it.isString }?.doubleOrNull

    private fun string(element: JsonElement?): String? = (element as? JsonPrimitive)?.takeIf { it.isString }?.content

    private fun text(element: JsonElement): String? {
        val p = element as? JsonPrimitive ?: return null
        if (p is JsonNull) return null
        if (!p.isString && p.booleanOrNull == false) return null
        return p.content
    }

    private fun key(element: JsonElement): LegacyId? {
        val p = element as? JsonPrimitive ?: return null
        if (p is JsonNull || (!p.isString && p.booleanOrNull != null)) return null
        return LegacyId(p.content, !p.isString)
    }

    private fun truthy(element: JsonElement?): Boolean = when (element) {
        null, is JsonNull -> false
        is JsonPrimitive -> when {
            element.isString -> element.content.isNotEmpty()
            element.booleanOrNull != null -> element.booleanOrNull == true
            else -> element.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: false
        }
        else -> true
    }

    private fun parse(raw: String?): JsonElement? {
        if (raw == null) return null
        return try {
            LegacyJson.parseToJsonElement(raw)
        } catch (error: Exception) {
            null
        }
    }
}
