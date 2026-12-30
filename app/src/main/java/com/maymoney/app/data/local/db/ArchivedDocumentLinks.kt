package com.maymoney.app.data.local.db

import com.maymoney.app.data.local.query.AccountLinkSql
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.AccountLinkCounts
import com.maymoney.app.domain.model.DocumentAccountLinks
import com.maymoney.app.domain.model.DocumentAccountRefs
import com.maymoney.app.domain.model.LegAccountRef
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.AccountLinkResolver
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * B156 — پیوند «سند ⇒ سرفصل با شناسه» برای اسناد بایگانی سال‌های بسته (`fiscal_years.archivedTransactionsJson`، JSON قالب WebView که
 * دست نمی‌خورد مگر با تغییر نام سرفصل). شناسه‌ها در ستون جدای `archivedAccountLinksJson` هم‌ردیف آرایهٔ اسناد نگه داشته می‌شوند (JSON
 * داخلی Native؛ هرگز در پشتیبان). هر عضو یا null است یا شیئی با کلیدهای [DocumentAccountLinks] (فقط مقدارهای غیر null؛ `sources` و
 * `destinations` هم‌ردیف اقلام شیء `compoundSources`/`compoundDestinations`).
 *
 * - [fromTransactions]: هنگام بستن سال، شناسه‌های همان سطرهای زنده (دقیقاً همان پیوندها، بی بازسازی از نام).
 * - [link]: پرکردن/بازسنجی با [AccountLinkResolver] (پیوند معتبر موجود نگه داشته می‌شود) — مهاجرت ۲ ⇒ ۳ و پس از هر نوشتن `fiscal_years`.
 * - [rename]: تغییر نام سرفصل فقط روی فیلدهایی که **شناسهٔ** همان سرفصل را دارند، به‌اضافهٔ برچسب خودکار «الف + ب» سند مرکب و عنوان
 *   خودکار سند (همان قاعدهٔ [AccountLinker.rename]).
 */
object ArchivedDocumentLinks {
    private const val ACCOUNT_ID = "accountId"
    private const val DESTINATION_ID = "destinationAccountId"
    private const val CATEGORY_ID = "categoryId"
    private const val FEE_ID = "feeAccountId"
    private const val CHECK_BANK_ID = "checkLinkedBankId"
    private const val SOURCES = "sources"
    private const val DESTINATIONS = "destinations"
    private const val LEG_STRIDE = 1_000_000L

    /** شناسه‌های اسناد [transactions] (همان ترتیب آرایهٔ بایگانی)؛ بی هیچ شناسه ⇒ null. */
    fun fromTransactions(transactions: List<Transaction>): String? = encode(transactions.map { it.accountLinks })

    /** خواندن ستون شناسه‌ها؛ JSON نامعتبر ⇒ فهرست خالی. */
    fun parse(linksJson: String?): List<DocumentAccountLinks?> {
        val array = linksJson?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() } as? JsonArray ?: return emptyList()
        return array.map { element ->
            val o = element as? JsonObject ?: return@map null
            fun text(key: String) = (o[key] as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content
            fun list(key: String) = (o[key] as? JsonArray)?.map { (it as? JsonPrimitive)?.takeIf { p -> p !is JsonNull && p.isString }?.content }.orEmpty()
            DocumentAccountLinks(text(ACCOUNT_ID), text(DESTINATION_ID), text(CATEGORY_ID), text(FEE_ID), text(CHECK_BANK_ID), list(SOURCES), list(DESTINATIONS))
        }
    }

    /** نوشتن ستون شناسه‌ها؛ بی هیچ شناسه ⇒ null. */
    fun encode(links: List<DocumentAccountLinks?>): String? {
        if (links.none { it != null && it.hasAny() }) return null
        return JsonArray(
            links.map { l ->
                if (l == null || !l.hasAny()) return@map JsonNull
                val map = LinkedHashMap<String, JsonElement>()
                l.accountId?.let { map[ACCOUNT_ID] = JsonPrimitive(it) }
                l.destinationAccountId?.let { map[DESTINATION_ID] = JsonPrimitive(it) }
                l.categoryId?.let { map[CATEGORY_ID] = JsonPrimitive(it) }
                l.feeAccountId?.let { map[FEE_ID] = JsonPrimitive(it) }
                l.checkLinkedBankId?.let { map[CHECK_BANK_ID] = JsonPrimitive(it) }
                if (l.sourceLegIds.any { it != null }) map[SOURCES] = JsonArray(l.sourceLegIds.map { it?.let(::JsonPrimitive) ?: JsonNull })
                if (l.destinationLegIds.any { it != null }) map[DESTINATIONS] = JsonArray(l.destinationLegIds.map { it?.let(::JsonPrimitive) ?: JsonNull })
                JsonObject(map)
            },
        ).toString()
    }

    private fun DocumentAccountLinks.hasAny(): Boolean =
        listOf(accountId, destinationAccountId, categoryId, feeAccountId, checkLinkedBankId).any { it != null } ||
            sourceLegIds.any { it != null } || destinationLegIds.any { it != null }

    private fun documents(transactionsJson: String?): List<JsonObject?>? {
        val array = transactionsJson?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() } as? JsonArray ?: return null
        return array.map { it as? JsonObject }
    }

    private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull && it.isString }?.content

    private fun JsonObject.legs(key: String): List<JsonObject?> = (this[key] as? JsonArray)?.map { it as? JsonObject }.orEmpty()

    /**
     * شناسه‌های [transactionsJson] با [resolver] (پیوند معتبر [linksJson] نگه داشته می‌شود). خروجی: ستون تازه (null اگر هیچ شناسه‌ای
     * نیست) و شمارش نام‌ها. بایگانی ناخوانا ⇒ همان [linksJson] و شمارش صفر.
     */
    fun link(transactionsJson: String?, linksJson: String?, resolver: AccountLinkResolver): Pair<String?, AccountLinkCounts> {
        val docs = documents(transactionsJson) ?: return linksJson to AccountLinkCounts(0, 0, 0, emptyList())
        val current = parse(linksJson)
        val refs = ArrayList<DocumentAccountRefs>()
        val legRefs = ArrayList<LegAccountRef>()
        docs.forEachIndexed { i, o ->
            if (o == null) return@forEachIndexed
            val c = current.getOrNull(i) ?: DocumentAccountLinks.NONE
            val type = o.text("type")
            val check = o["check"] as? JsonObject
            refs += DocumentAccountRefs(
                rowId = i.toLong(), type = type, hasCheck = check != null,
                account = o.text("account"), destinationAccount = o.text("destinationAccount"), category = o.text("category"),
                feeAccount = o.text("feeAccount"), checkLinkedBank = check?.text("linkedBank"),
                accountId = c.accountId, destinationAccountId = c.destinationAccountId, categoryId = c.categoryId, feeAccountId = c.feeAccountId,
                checkLinkedBankId = c.checkLinkedBankId,
            )
            if (o["isCompound"] == JsonPrimitive(true)) {
                o.legs("compoundSources").forEachIndexed { p, leg ->
                    legRefs += LegAccountRef(legRow(i, 0, p), "source", type, leg?.text("account"), c.sourceLegIds.getOrNull(p))
                }
                o.legs("compoundDestinations").forEachIndexed { p, leg ->
                    legRefs += LegAccountRef(legRow(i, 1, p), "destination", type, leg?.text("account"), c.destinationLegIds.getOrNull(p))
                }
            }
        }
        val plan = resolver.relink(refs, legRefs)
        val docById = refs.associateBy { it.rowId }.toMutableMap().apply { plan.documents.forEach { put(it.rowId, it) } }
        val legById = legRefs.associateBy { it.rowId }.toMutableMap().apply { plan.legs.forEach { put(it.rowId, it) } }
        val links = docs.mapIndexed { i, o ->
            if (o == null) return@mapIndexed null
            val d = docById[i.toLong()] ?: return@mapIndexed null
            val compound = o["isCompound"] == JsonPrimitive(true)
            DocumentAccountLinks(
                d.accountId, d.destinationAccountId, d.categoryId, d.feeAccountId, d.checkLinkedBankId,
                if (compound) o.legs("compoundSources").indices.map { p -> legById[legRow(i, 0, p)]?.accountId } else emptyList(),
                if (compound) o.legs("compoundDestinations").indices.map { p -> legById[legRow(i, 1, p)]?.accountId } else emptyList(),
            )
        }
        return encode(links) to plan.counts
    }

    private fun legRow(document: Int, side: Int, position: Int): Long = document * 2 * LEG_STRIDE + side * LEG_STRIDE + position

    /**
     * تغییر نام سرفصل [id] به [newName] در اسناد بایگانی. خروجی: JSON تازهٔ اسناد، یا null اگر هیچ فیلدی شناسهٔ [id] را نداشت. فقط
     * کلیدهای همان فیلدها بازنویسی می‌شوند (ترتیب کلیدها و بقیهٔ مقدارها دست نمی‌خورد).
     */
    fun rename(transactionsJson: String?, linksJson: String?, id: String, newName: String): String? {
        val docs = documents(transactionsJson) ?: return null
        val links = parse(linksJson)
        var changed = false
        val out = docs.mapIndexed { i, o ->
            val l = links.getOrNull(i)
            if (o == null || l == null) return@mapIndexed o ?: JsonNull
            val next = renameDocument(o, l, id, newName)
            if (next != o) changed = true
            next
        }
        return if (changed) JsonArray(out.map { it ?: JsonNull }).toString() else null
    }

    private fun renameDocument(o: JsonObject, l: DocumentAccountLinks, id: String, newName: String): JsonObject {
        val map = LinkedHashMap(o)
        val type = o.text("type")
        val compound = o["isCompound"] == JsonPrimitive(true)
        val auto = o["hasManualDescription"] == JsonPrimitive(false)
        fun put(key: String, linkId: String?) {
            if (linkId == id && o.text(key) != null) map[key] = JsonPrimitive(newName)
        }
        if (!compound && auto) {
            val title = o.text("title")
            if ((type == "income" || type == "expense") && l.categoryId == id && title != null && title == o.text("category")) {
                map["title"] = JsonPrimitive(newName)
            }
            val transferTitle = AccountLinkSql.TRANSFER_TITLE_PREFIX + o.text("destinationAccount").orEmpty()
            if (type == "transfer" && l.destinationAccountId == id && o.text("destinationAccount") != null && title == transferTitle) {
                map["title"] = JsonPrimitive(AccountLinkSql.TRANSFER_TITLE_PREFIX + newName)
            }
        }
        put("account", l.accountId)
        put("destinationAccount", l.destinationAccountId)
        put("category", l.categoryId)
        put("feeAccount", l.feeAccountId)
        (o["check"] as? JsonObject)?.let { check ->
            if (l.checkLinkedBankId == id && check.text("linkedBank") != null) {
                map["check"] = JsonObject(LinkedHashMap(check).apply { put("linkedBank", JsonPrimitive(newName)) })
            }
        }
        if (compound) {
            val oldSources = joined(o.legs("compoundSources"))
            val oldDestinations = joined(o.legs("compoundDestinations"))
            val sources = renameLegs(o["compoundSources"], l.sourceLegIds, id, newName)?.also { map["compoundSources"] = it }
            val destinations = renameLegs(o["compoundDestinations"], l.destinationLegIds, id, newName)?.also { map["compoundDestinations"] = it }
            val newSources = sources?.let { joined(it.map { e -> e as? JsonObject }) } ?: oldSources
            val newDestinations = destinations?.let { joined(it.map { e -> e as? JsonObject }) } ?: oldDestinations
            if (o.text("account") == oldSources && o.text("account") != null) map["account"] = JsonPrimitive(newSources)
            if (o.text("destinationAccount") == oldDestinations && o.text("destinationAccount") != null) map["destinationAccount"] = JsonPrimitive(newDestinations)
            if (auto) {
                val title = o.text("title")
                val (oldLabel, newLabel) = if (type == "expense") oldDestinations to newDestinations else oldSources to newSources
                if (title != null && oldLabel.isNotEmpty() && title == oldLabel && newLabel != oldLabel) map["title"] = JsonPrimitive(newLabel)
            }
        }
        return JsonObject(map)
    }

    private fun renameLegs(element: JsonElement?, ids: List<String?>, id: String, newName: String): JsonArray? {
        val array = element as? JsonArray ?: return null
        var changed = false
        val out = array.mapIndexed { p, e ->
            val leg = e as? JsonObject
            if (leg != null && ids.getOrNull(p) == id && leg.text("account") != null) {
                changed = true
                JsonObject(LinkedHashMap(leg).apply { put("account", JsonPrimitive(newName)) })
            } else {
                e
            }
        }
        return if (changed) JsonArray(out) else null
    }

    /** برچسب خودکار یک طرف سند مرکب: نام اقلام با « + » (`CompoundDocumentRules.joinedNames`). */
    private fun joined(legs: List<JsonObject?>): String = legs.joinToString(" + ") { it?.text("account").orEmpty() }
}
