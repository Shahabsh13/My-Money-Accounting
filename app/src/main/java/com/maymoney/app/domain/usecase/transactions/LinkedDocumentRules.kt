package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionReferenceFields

/**
 * قفل اسناد مرتبط اسکریپت `201-hesabno-linked-document-lock.js`: `linkedDocuments` (اسنادی که با یک کلید مرجع به این سند
 * اشاره می‌کنند)، `parentsFor` (اسنادی که این سند به آن‌ها اشاره می‌کند)، `sameReference` (ارقام فارسی/عربی ← لاتین، trim) و
 * متن‌های `showNotice`/`linkedLabel`. کلیدهای مرجع مدل دامنه فقط `reversalOfDocNumber` است (هیچ ستون دیگری با `refKey`
 * نمی‌خورد)؛ کلیدهای `extraJson` با [TransactionReferenceFields.references] از لایهٔ داده می‌آیند.
 */
object LinkedDocumentRules {
    /** `refKey` اسکریپت 201 (بی‌لنگر، بی‌حساسیت به حروف). */
    val REF_KEY = Regex(
        "(?:reversal|refund|parent|source|related|linked|original|reference|attached|attachment|child|dependent).*(?:doc|document|transaction|number|id)" +
            "|(?:doc|document|transaction).*(?:reversal|refund|parent|source|related|linked|original|reference|attached|attachment|child|dependent)",
        RegexOption.IGNORE_CASE,
    )

    /** آیا کلید [key] کلید مرجع است (`refKey.test(key)` و نه `documentNumber`/`id`). */
    fun isReferenceKey(key: String): Boolean = key != "documentNumber" && key != "id" && REF_KEY.containsMatchIn(key)

    /** `latin`: `String(value || "")` با ارقام فارسی و عربی به لاتین؛ null یعنی مقدار falsy. */
    fun latin(value: String?): String = (value ?: "").map { c ->
        when (c) {
            in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
            in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
            else -> c
        }
    }.joinToString("")

    /** `sameReference(left, right)`. */
    fun sameReference(left: String?, right: String?): Boolean = latin(left).trim() == latin(right).trim()

    /** متن JS شناسه یا null برای falsy (`0`، `""`). */
    fun truthyText(id: LegacyId?): String? {
        id ?: return null
        if (id.isNumber) return id.text.takeUnless { it.toDoubleOrNull() == 0.0 }
        return id.text.ifEmpty { null }
    }

    /** `documentNumber(item)` = `item.documentNumber || item.id`. */
    fun documentNumber(t: Transaction): LegacyId? = if (truthyText(t.documentNumber) != null) t.documentNumber else t.id

    /** `String(item.id)` (بی‌شناسه ⇒ `"undefined"`). */
    private fun idString(t: Transaction): String = t.id?.text ?: "undefined"

    /** کلیدهای مقایسه: `[documentNumber(x), x.id].filter(v => v != null)`. */
    private fun keysOf(t: Transaction): List<String?> = listOfNotNull(documentNumber(t), t.id).map { truthyText(it) }

    /** مقدارهای همهٔ کلیدهای مرجع سند: `reversalOfDocNumber` و کلیدهای مرجع `extraJson`. */
    fun references(t: Transaction, fields: TransactionReferenceFields): List<String?> {
        val out = ArrayList<String?>()
        t.reversalOfDocNumber?.let { out += truthyText(it) }
        out += fields.references
        return out
    }

    private fun points(child: Transaction, childFields: TransactionReferenceFields, parentKeys: List<String?>): Boolean =
        references(child, childFields).any { value -> parentKeys.any { key -> sameReference(value, key) } }

    private fun distinct(a: Transaction, b: Transaction): Boolean = a.position != b.position && idString(a) != idString(b)

    /** `linkedDocuments(source, items)`: اسنادی (به ترتیب [items]) که به [source] اشاره می‌کنند. */
    fun linkedDocuments(source: Transaction, items: List<Transaction>, fields: (Transaction) -> TransactionReferenceFields): List<Transaction> {
        val keys = keysOf(source)
        if (keys.isEmpty()) return emptyList()
        return items.filter { candidate -> distinct(candidate, source) && points(candidate, fields(candidate), keys) }
    }

    /** `parentsFor(child, items)`: اسنادی (به ترتیب [items]) که [child] به آن‌ها اشاره می‌کند. */
    fun parentsFor(child: Transaction, items: List<Transaction>, fields: (Transaction) -> TransactionReferenceFields): List<Transaction> {
        val childFields = fields(child)
        return items.filter { parent -> distinct(parent, child) && points(child, childFields, keysOf(parent)) }
    }

    /** `linkedLabel(item)`. */
    fun linkedLabel(t: Transaction, f: TransactionReferenceFields): String = when {
        f.isCheckReplacementPayment -> "پرداخت جایگزین"
        t.isRefundReceipt == true || f.hasRefundOfDocNumber -> "برگشت وجه"
        t.isReversal == true || t.reversalOfDocNumber != null -> "سند اصلاحی"
        else -> "سند مرتبط"
    }

    /** `clean`: فاصله‌های پیاپی ← یک فاصله، trim. */
    fun clean(value: String?): String = (value ?: "").replace(Regex("\\s+"), " ").trim()

    /** متن‌های `showNotice(source, linked, resolutionAccount)`. */
    fun notice(linked: List<Transaction>, resolutionAccount: String?, fields: (Transaction) -> TransactionReferenceFields): LinkedDocumentNotice {
        val resolution = resolutionAccount?.takeIf { it.isNotEmpty() }
        return LinkedDocumentNotice(
            title = if (resolution != null) "این سند پرداخت جایگزین دارد" else "این سند، سند پیوست دارد",
            message = if (resolution != null) {
                "تا وقتی تسویه با حساب جایگزین برقرار است، ویرایش یا حذف سند اصلی ممکن نیست. ابتدا پیوند حساب جایگزین را لغو کنید."
            } else {
                "تا وقتی سندهای مرتبط به سند اصلی پیوست هستند، ویرایش یا حذف سند اصلی ممکن نیست. ابتدا سندهای پیوست را لغو کنید."
            },
            lines = linked.take(5).map { linkedLabel(it, fields(it)) + " #" + (truthyText(documentNumber(it)) ?: "—") },
            resolutionLine = resolution?.let { "تسویه از حساب «" + clean(it) + "»" },
            moreCount = (linked.size - 5).coerceAtLeast(0),
        )
    }

    /** قفل 201 برای ویرایش/حذف [source]: پنجره اگر سند پیوست یا `check.resolutionAccount` دارد، وگرنه null. */
    fun lock(source: Transaction, items: List<Transaction>, fields: (Transaction) -> TransactionReferenceFields): LinkedDocumentNotice? {
        val linked = linkedDocuments(source, items, fields)
        val resolution = fields(source).resolutionAccount?.takeIf { it.isNotEmpty() }
        if (linked.isEmpty() && resolution == null) return null
        return notice(linked, resolution, fields)
    }
}
