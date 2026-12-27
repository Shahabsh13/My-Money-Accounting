package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelDialog
import com.maymoney.app.domain.model.LinkedCancelParentChange
import com.maymoney.app.domain.model.LinkedCancelPlan
import com.maymoney.app.domain.model.LinkedCancelRefund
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

    // ---- C-1b: لغو سند وابسته (`cancelLabel`، `showCancelDialog`، `cancelLinkedDocument`) ----

    /** رسید برگشت وجه: `isRefundReceipt || refundOfDocNumber != null`. */
    fun isRefund(t: Transaction, f: TransactionReferenceFields): Boolean = t.isRefundReceipt == true || f.hasRefundOfDocNumber

    /** سند اصلاحی: `isReversal || reversalOfDocNumber != null`. */
    private fun isCorrection(t: Transaction): Boolean = t.isReversal == true || t.reversalOfDocNumber != null

    /** `cancelLabel(item)`: برچسب دکمهٔ «حذف» سند وابسته. */
    fun cancelLabel(t: Transaction, f: TransactionReferenceFields): String = when {
        isRefund(t, f) -> "لغو برگشت وجه"
        isCorrection(t) -> "لغو اصلاحی"
        else -> "لغو سند پیوست"
    }

    /** `Number(x) || 0` برای مبلغ ستونی. */
    private fun amountOf(t: Transaction): Long = t.amount ?: 0

    /** متن مقایسهٔ `documentNumber(item)`؛ null برای falsy. */
    private fun docText(t: Transaction): String? = truthyText(documentNumber(t))

    /** شرط بازگرداندن چک سند اصلی (`canRestoreCheck`/`restoresCheck`) پیش از بررسی `linkedDocuments(parent, remaining)`. */
    private fun checkRestorable(parent: Transaction, f: TransactionReferenceFields): Boolean {
        val check = parent.check ?: return false
        if (f.resolutionAccount != null) return false
        val status = (check.status ?: "").lowercase()
        return status == "bounced" || status == "refunded" || check.debtCanceled == true || f.checkReturnedWithCorrection
    }

    /** اسناد باقی‌مانده پس از برداشتن [child] (Native فقط همان ترتیب را برمی‌دارد؛ B42). */
    private fun remainingAfter(child: Transaction, items: List<Transaction>): List<Transaction> = items.filter { it.position != child.position }

    /**
     * متن‌های `showCancelDialog(child, parents)`: عنوان «{برچسب}؟»، شرح (با جملهٔ بازگشت چک اصلی وقتی چکی بازمی‌گردد)، ردیف
     * «سند #N · مبلغ {fa-IR} ریال · پیوست به #M، #K» و «تأیید {برچسب}».
     */
    fun cancelDialog(
        child: Transaction,
        parents: List<Transaction>,
        items: List<Transaction>,
        fields: (Transaction) -> TransactionReferenceFields,
        separator: String = FA_SEPARATOR,
    ): LinkedCancelDialog {
        val f = fields(child)
        val label = cancelLabel(child, f)
        val remaining = remainingAfter(child, items)
        val restoresCheck = parents.any { p -> checkRestorable(p, fields(p)) && linkedDocuments(p, remaining, fields).isEmpty() }
        val base = when {
            isRefund(child, f) -> "این رسید برگشت وجه از سوابق مالی برداشته می‌شود و جمع مبالغ برگشتی دوباره محاسبه خواهد شد."
            isCorrection(child) -> "اثر مالی سند اصلاحی برداشته می‌شود و سند اصلی دوباره به وضعیت قابل ویرایش و حذف برمی‌گردد."
            else -> "این سند پیوست از سوابق مالی برداشته می‌شود و ارتباط آن با سند اصلی پایان می‌یابد."
        }
        val description = if (restoresCheck) {
            "$base وضعیت چک اصلی هم به «در جریان» برمی‌گردد و مبلغ آن دوباره در جمع هزینه‌ها محاسبه می‌شود."
        } else {
            base
        }
        val reference = "سند #" + (docText(child) ?: "—") + " · مبلغ " + faLocale(amountOf(child), separator) + " ریال · پیوست به " +
            parents.joinToString("، ") { "#" + (docText(it) ?: "—") }
        return LinkedCancelDialog("$label؟", description, reference, "تأیید $label")
    }

    /**
     * برنامهٔ `cancelLinkedDocument(id)`: null وقتی [child] وابسته نیست یا خودش سند پیوست دارد (لغو انجام نمی‌شود). برای هر سند
     * اصلی: `reversedByDocNumber` برابر سند لغوشده پاک، برگشت وجه با رسیدهای باقی‌مانده بازمحاسبه (`refunded` ⇒ شمارهٔ آخرین رسید)
     * و چک برگشتی/مسترد/لغوشده بی پیوند دیگر به «در جریان» و حساب سیستمی برمی‌گردد. [items] باید همهٔ اسناد دارای کلید مرجع و
     * اسناد اصلی [child] را داشته باشد.
     */
    fun cancelPlan(child: Transaction, items: List<Transaction>, fields: (Transaction) -> TransactionReferenceFields): LinkedCancelPlan? {
        val parents = parentsFor(child, items, fields)
        if (parents.isEmpty() || linkedDocuments(child, items, fields).isNotEmpty()) return null
        val childF = fields(child)
        val childDoc = docText(child)
        val remaining = remainingAfter(child, items)
        val changes = parents.map { parent ->
            val pf = fields(parent)
            var reversedBy: LegacyId? = parent.reversedByDocNumber
            if (sameReference(truthyText(reversedBy), childDoc)) reversedBy = null
            var refund: LinkedCancelRefund? = null
            if (isRefund(child, childF)) {
                val hadRefundState = pf.hasRefundState
                val receipts = remaining.filter { item ->
                    isRefund(item, fields(item)) && parentsFor(item, remaining, fields).any { it.position == parent.position }
                }
                val refunded = receipts.sumOf { amountOf(it) }
                if (refunded > 0) {
                    val status = if (refunded >= amountOf(parent)) "refunded" else "partial"
                    refund = LinkedCancelRefund.Set(refunded, status)
                    if (status == "refunded") {
                        val latest = receipts.drop(1).fold(receipts[0]) { current, receipt ->
                            if (docDigits(receipt) > docDigits(current)) receipt else current
                        }
                        reversedBy = documentNumber(latest)
                    } else if (hadRefundState || receipts.any { sameReference(truthyText(reversedBy), docText(it)) }) {
                        reversedBy = null
                    }
                } else {
                    refund = LinkedCancelRefund.Remove
                    if (hadRefundState || sameReference(truthyText(reversedBy), childDoc)) reversedBy = null
                }
            }
            val restore = checkRestorable(parent, pf) && linkedDocuments(parent, remaining, fields).isEmpty()
            LinkedCancelParentChange(
                position = parent.position,
                reversedByDocNumber = reversedBy,
                refund = refund,
                restoredCheckAccount = if (restore) (if (parent.type == "income") "اسناد دریافتنی" else "اسناد پرداختنی") else null,
            )
        }
        return LinkedCancelPlan(child.position, changes)
    }

    /**
     * `Number(latin(documentNumber(x)).replace(/[^0-9]/g, ""))` برای انتخاب آخرین رسید؛ رشتهٔ بی‌رقم ⇒ ۰ (`Number("")`)،
     * و مقایسهٔ `>` سخت (برابری ⇒ رسید فعلی می‌ماند).
     */
    private fun docDigits(t: Transaction): Double {
        val digits = latin(docText(t)).filter { it in '0'..'9' }
        return if (digits.isEmpty()) 0.0 else digits.toDouble()
    }

    /** جداکنندهٔ `toLocaleString("fa-IR")`. */
    const val FA_SEPARATOR = "٬"

    /**
     * `n.toLocaleString("fa-IR")` برای عدد صحیح: ارقام فارسی با جداکنندهٔ «٬». فاز C (C-8b2، B122): [separator] تنظیم «جداسازی
     * ارقام» وقتی ذخیره شده (لایهٔ رابط می‌دهد)، پیش‌فرض «٬».
     */
    fun faLocale(value: Long, separator: String = FA_SEPARATOR): String {
        val negative = value < 0
        val grouped = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString(separator).reversed()
        val digits = grouped.map { c -> if (c in '0'..'9') '۰' + (c - '0') else c }.joinToString("")
        return if (negative) "-$digits" else digits
    }
}
