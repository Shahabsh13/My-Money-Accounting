package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.db.ArchivedDocumentLinks
import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.FiscalCarriedBalance
import com.maymoney.app.domain.model.FiscalCloseLine
import com.maymoney.app.domain.model.FiscalCloseSummary
import com.maymoney.app.domain.model.FiscalOpeningDocument
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.FiscalYearArchive
import com.maymoney.app.domain.model.FiscalYearWrite
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * سطر `fiscal_years` بستن/بازگشایی سال مالی (فاز C، C-9 بخش ۲) ⇄ مدل‌های دامنه. ستون‌ها از [FiscalYearWrite.year]؛ `summary` و
 * `archivedTransactions` در ستون‌های خودشان (شکل WebView: `TransactionJsonMapper.toJson`)؛ `closedAt`، `openingDocNumber`، `closingNotes`،
 * `nextFiscalYearId`، `archivedAccounts` (`AccountJsonMapper.toJson`)، `nativeCarriedBalances` (B129) و `openingDocument` (B128) در
 * `extraJson`. بقیهٔ کلیدهای ناشناختهٔ سطر بی‌تغییر می‌مانند.
 */
object FiscalCloseMapper {
    const val KEY_CARRIED = "nativeCarriedBalances"
    const val KEY_OPENING = "openingDocument"
    /** یادداشت دوره پیش از بستن (همان کلید `closingNotes` که «ثبت دوره مالی» می‌نویسد) تا بازگشایی دقیقاً برش گرداند (B130). */
    const val KEY_NOTES_BEFORE = "nativeClosingNotesBeforeClose"
    private val CLOSING_KEYS = listOf(
        "closedAt", "closedBy", "closingDocNumber", "openingDocNumber", "nextFiscalYearId", "summary", "archivedTransactions", "archivedAccounts", KEY_CARRIED,
    )

    fun entity(write: FiscalYearWrite): FiscalYearEntity {
        val year = write.year
        val extra = LinkedHashMap<String, JsonElement>()
        (year.extraJson?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() } as? JsonObject)?.let { extra.putAll(it) }
        // ستونی که نوشته می‌شود نسخهٔ غیرعادی قدیمی‌اش را در extraJson جایگزین می‌کند (مثل `{...s, isClosed, status}`).
        if (year.status != null) extra.remove("status")
        if (year.isClosed != null) extra.remove("isClosed")
        if (year.closedBy != null) extra.remove("closedBy")
        if (year.closingDocNumber != null) extra.remove("closingDocNumber")
        if (write.clearClosing) {
            CLOSING_KEYS.forEach { extra.remove(it) }
            val before = extra.remove(KEY_NOTES_BEFORE)
            if (before != null) extra["closingNotes"] = before else extra.remove("closingNotes")
        }
        if (write.closedAt != null) extra["closingNotes"]?.let { if (!extra.containsKey(KEY_NOTES_BEFORE)) extra[KEY_NOTES_BEFORE] = it }
        write.closedAt?.let { extra["closedAt"] = JsonPrimitive(it) }
        write.openingDocNumber?.let { extra["openingDocNumber"] = JsonPrimitive(it) }
        write.closingNotes?.let { extra["closingNotes"] = JsonPrimitive(it) }
        write.nextFiscalYearId?.let { extra["nextFiscalYearId"] = JsonPrimitive(it) }
        write.archivedAccounts?.let { list -> extra["archivedAccounts"] = JsonArray(list.map(AccountJsonMapper::toJson)) }
        write.carriedBalances?.let { list ->
            extra[KEY_CARRIED] = JsonArray(list.map { JsObjectWriter().key("accountId", it.accountId).long("initialBalance", it.initialBalance).build() })
        }
        write.openingDocument?.let { extra[KEY_OPENING] = opening(it) }
        val summaryJson = when {
            write.summary != null -> summary(write.summary).toString()
            write.clearClosing -> null
            else -> year.summaryJson
        }
        val archivedJson = when {
            write.archivedTransactions != null -> JsonArray(write.archivedTransactions.map(TransactionJsonMapper::toJson)).toString()
            write.clearClosing -> null
            else -> year.archivedTransactionsJson
        }
        return year.copy(
            summaryJson = summaryJson,
            archivedTransactionsJson = archivedJson,
            extraJson = if (extra.isEmpty()) null else JsonObject(extra).toString(),
        ).toEntity().copy(
            // B156: شناسه‌های سرفصل اسناد بایگانی همان سطرهای زنده (سند بستن تازه بی پیوند؛ `LinkingFiscalYearDao` بقیه را می‌سنجد).
            archivedAccountLinksJson = write.archivedTransactions?.let(ArchivedDocumentLinks::fromTransactions),
        )
    }

    /** بایگانی سال بسته از سطر [year] (کلید نبود ⇒ null همان بخش). */
    fun archive(year: FiscalYear): FiscalYearArchive {
        val extra = parse(year.extraJson) as? JsonObject
        val transactions = (parse(year.archivedTransactionsJson) as? JsonArray)
            ?.mapIndexedNotNull { i, e -> (e as? JsonObject)?.let { TransactionJsonMapper.fromJson(it, i) } }
        val accounts = (extra?.get("archivedAccounts") as? JsonArray)
            ?.mapIndexedNotNull { i, e -> (e as? JsonObject)?.let { AccountJsonMapper.fromJson(it, i) } }
        val next = extra?.let { JsObjectReader(it).key("nextFiscalYearId") }
        val carried = (extra?.get(KEY_CARRIED) as? JsonArray)?.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val r = JsObjectReader(o)
            FiscalCarriedBalance(r.key("accountId"), r.long("initialBalance"))
        }
        return FiscalYearArchive(transactions, accounts, next, carried)
    }

    private fun summary(s: FiscalCloseSummary): JsonObject {
        val base = JsObjectWriter()
            .long("totalIncome", s.totalIncome)
            .long("totalExpense", s.totalExpense)
            .long("netProfitLoss", s.netProfitLoss)
            .string("profitDestinationAccount", s.profitDestinationAccount)
            .long("totalPermanentTransferred", s.totalPermanentTransferred)
            .build()
        return JsonObject(
            base + mapOf(
                "permanentAccounts" to JsonArray(s.permanentAccounts.map(::line)),
                "temporaryAccounts" to JsonArray(s.temporaryAccounts.map(::line)),
                "closingDate" to JsonPrimitive(s.closingDate),
            ),
        )
    }

    private fun line(l: FiscalCloseLine): JsonObject = JsObjectWriter()
        .key("accountId", l.accountId)
        .string("accountName", l.accountName)
        .string("accountCode", l.accountCode)
        .string("group", l.group)
        .long("endingBalance", l.endingBalance)
        .long("closedAmount", l.closedAmount)
        .long("openingBalance", l.openingBalance)
        .string("nature", l.nature)
        .build()

    private fun opening(d: FiscalOpeningDocument): JsonObject = JsObjectWriter()
        .key("id", d.id)
        .long("documentNumber", d.documentNumber)
        .string("title", d.title)
        .string("category", d.category)
        .string("account", d.account)
        .string("destinationAccount", d.destinationAccount)
        .long("amount", d.amount)
        .string("type", d.type)
        .string("date", d.date)
        .string("time", d.time)
        .string("notes", d.notes)
        .build()
        .let { JsonObject(it + ("lines" to JsonArray(d.lines.map(::line)))) }

    private fun parse(raw: String?): JsonElement? {
        if (raw == null) return null
        return try {
            LegacyJson.parseToJsonElement(raw).takeIf { it !is JsonNull }
        } catch (error: Exception) {
            null
        }
    }
}
