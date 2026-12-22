package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CompoundLegRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LinkedCancelParentChange
import com.maymoney.app.domain.model.LinkedCancelRefund
import com.maymoney.app.domain.model.RefundContext
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionReferenceFields

/**
 * سند اصلاحی «اصلاحی» و برگشت وجه (فاز C برش C-2):
 * - [template]: قالب سند اصلاحی `Te` در `App` (`067-inline.js`): پرداخت ⇒ دریافت با همان سرفصل/حساب، دریافت ⇒ پرداخت، انتقال با
 *   حساب‌های جابه‌جا، سند مرکب با ردیف‌های جابه‌جا؛ `feeAmount`، `isReversal`، `reversalOfDocNumber`، پروژه، امروز و `lh()`.
 * - رسید برگشت وجه اسکریپت‌های 132/133: [refundEntries]، [relatedCorrection]، [refundedTotal]، [ensureIncomeAccount] («برگشت وجه»
 *   با کد = بیشینهٔ کد درآمد ریشه (≥ ۴۰۰) + ۱)، [receipt]، [editedReceipt] و تغییر سند اصلی ([originalChange]).
 *
 * **اصلاح‌های فقط Native:**
 * - **B61:** 133 زبانهٔ «برگشت وجه» را برای هر سند اصلاحی (حتی دریافت یا انتقال) نشان می‌دهد و ثبت با «سند پرداختی اصلی پیدا نشد.»
 *   شکست می‌خورد؛ Native زبانه را فقط برای پرداخت غیرچکی فعال می‌کند ([refundable]).
 * - **B62:** دکمهٔ کارت همیشه حالت «اصلاح سند» را باز می‌کند حتی وقتی رسید برگشت وجه دارد (132 فقط در پنجرهٔ خودش اصلاح را قفل
 *   می‌کند)؛ اصلاح کامل آن سند مبلغ تکراری می‌سازد. Native «اصلاح سند» را قفل و فرم را در حالت «برگشت وجه» باز می‌کند ([context]).
 * - **B63:** 133 شمارهٔ رسید را `max(documentNumber || id) + 1` می‌گیرد و شناسهٔ زمانی (`Date.now()`) اسناد بی‌شماره شمارهٔ رسید را
 *   به ۱۳ رقم می‌برد؛ Native مثل 132 شناسه‌های ≥ ۱e9 را نادیده می‌گیرد ([nextDocumentNumber]).
 * - **B64:** 133 تاریخ رسید را با ارقام فارسی و زمان را با `fa-IR` ذخیره می‌کند (فیلتر/مرتب‌سازی رشته‌ای اسناد دیگر لاتین‌اند)؛ Native
 *   تاریخ لاتین `yyyy/MM/dd` فرم و زمان `lh()` (`HH:mm:ss`) را ذخیره می‌کند.
 */
object CorrectionDocumentRules {
    const val REFUND_ACCOUNT = "برگشت وجه"
    const val CORRECTION_CATEGORY = "سند اصلاحی"

    private fun clean(value: String?): String = LinkedDocumentRules.clean(value)

    /** `String(documentNumber(item))`. */
    fun docText(t: Transaction): String = LinkedDocumentRules.documentNumber(t)?.text ?: "undefined"

    /** `te(x)`: ارقام فارسی. */
    private fun te(value: String): String = JalaliCalendar.toPersianDigits(value)

    private fun jsOr(vararg values: String?): String = values.firstOrNull { !it.isNullOrEmpty() } ?: "undefined"

    /**
     * قالب سند اصلاحی `Te` برای [original] با شناسهٔ [id]، شمارهٔ [documentNumber] (`ie`)، تاریخ [today] (`Rt()`) و زمان [time]
     * (`lh()`). شناسهٔ ردیف‌های مرکب `src-<now>-<n>`/`dst-<now>-<n>` ([now] به‌جای `Date.now()-Math.random()`).
     */
    fun template(
        original: Transaction,
        id: Long,
        documentNumber: Long,
        today: String,
        time: String,
        now: Long,
        sources: List<CompoundLegRecord> = emptyList(),
        destinations: List<CompoundLegRecord> = emptyList(),
    ): Transaction {
        val key = LinkedDocumentRules.documentNumber(original)
        val keyText = te(key?.text ?: "undefined")
        val title = original.title ?: "undefined"
        val base = original.copy(
            position = 0,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            amount = original.amount,
            date = today,
            time = time,
            method = "normal",
            project = original.project,
            familyMember = null,
            notes = null,
            description = null,
            hasManualDescription = false,
            attachment = null,
            isCompound = null,
            compoundSourcesJson = null,
            compoundDestinationsJson = null,
            feeAmount = original.feeAmount?.takeIf { it != 0L } ?: 0L,
            feeAccount = jsOr(original.feeAccount, original.account).takeIf { it != "undefined" } ?: "",
            isReversal = true,
            reversalOfDocNumber = key,
            reversedByDocNumber = null,
            isRefundReceipt = null,
            refundCategoryGroup = null,
            check = null,
            extraJson = null,
        )
        if (original.isCompound == true) {
            return base.copy(
                title = "برگشت سند مرکب #$keyText: $title",
                category = CORRECTION_CATEGORY,
                type = original.type,
                account = original.destinationAccount ?: "",
                destinationAccount = original.account,
                isCompound = true,
                compoundSourcesJson = CompoundDocumentRules.legsJson(
                    destinations.mapIndexed { i, leg ->
                        CompoundLegRecord(LegacyId("src-$now-${i + 1}", false), leg.account, leg.amount, "برگشت وجه از ${leg.account ?: "undefined"}")
                    },
                ),
                compoundDestinationsJson = CompoundDocumentRules.legsJson(
                    sources.mapIndexed { i, leg ->
                        CompoundLegRecord(LegacyId("dst-$now-${i + 1}", false), leg.account, leg.amount, "برگشت به ${leg.account ?: "undefined"}")
                    },
                ),
            )
        }
        return when (original.type) {
            "expense" -> base.copy(title = "برگشت وجه از سند #$keyText: $title", category = original.category, type = "income",
                account = original.account, destinationAccount = null)
            "income" -> base.copy(title = "برگشت وجه از سند #$keyText: $title", category = original.category, type = "expense",
                account = original.account, destinationAccount = null)
            else -> base.copy(title = "برگشت انتقال از سند #$keyText: $title", category = "انتقال", type = "transfer",
                account = original.destinationAccount?.takeIf { it.isNotEmpty() } ?: original.account, destinationAccount = original.account)
        }
    }

    /** `refundEntries`: رسیدهایی که `String(refundOfDocNumber || reversalOfDocNumber)` برابر شمارهٔ [original] است (ترتیب آرایه). */
    fun refundEntries(items: List<Transaction>, original: Transaction, fields: (Transaction) -> TransactionReferenceFields): List<Transaction> {
        val doc = docText(original)
        return items.filter { it.isRefundReceipt == true && refundOf(it, fields(it)) == doc }
    }

    /** `String(item.refundOfDocNumber || item.reversalOfDocNumber)`. */
    fun refundOf(t: Transaction, f: TransactionReferenceFields): String =
        f.refundOfDocNumber ?: LinkedDocumentRules.truthyText(t.reversalOfDocNumber) ?: (t.reversalOfDocNumber?.text ?: "undefined")

    /** `relatedCorrection`: سند اصلاحی (نه رسید) با `reversalOfDocNumber` برابر شمارهٔ [original]. */
    fun relatedCorrection(items: List<Transaction>, original: Transaction): Boolean {
        val doc = docText(original)
        return items.any { it.isReversal == true && it.isRefundReceipt != true && (it.reversalOfDocNumber?.text ?: "undefined") == doc }
    }

    /** جمع مبلغ رسیدها، جز رسید [exceptPosition]. */
    fun refundedTotal(
        items: List<Transaction>,
        original: Transaction,
        fields: (Transaction) -> TransactionReferenceFields,
        exceptPosition: Int? = null,
    ): Long = refundEntries(items, original, fields).filter { it.position != exceptPosition }.sumOf { it.amount ?: 0 }

    /** B61: برگشت وجه فقط برای پرداخت غیرچکی. */
    fun refundable(original: Transaction): Boolean = original.type == "expense" && original.method != "check" && original.check == null

    /** وضعیت زبانه‌ها و پنل برگشت وجه برای [original] (B61/B62)؛ [receipt] رسیدی که ویرایش می‌شود. */
    fun context(
        original: Transaction,
        items: List<Transaction>,
        fields: (Transaction) -> TransactionReferenceFields,
        receipt: Transaction? = null,
    ): RefundContext {
        val receipts = refundEntries(items, original, fields)
        val correctionExists = relatedCorrection(items, original)
        val remaining = ((original.amount ?: 0) - refundedTotal(items, original, fields, receipt?.position)).coerceAtLeast(0)
        val canCorrect = !correctionExists && receipts.isEmpty() && receipt == null
        val refundEnabled = refundable(original)
        return RefundContext(
            original = original,
            documentKey = LinkedDocumentRules.documentNumber(original),
            accountName = clean(original.account),
            remaining = remaining,
            refundEnabled = refundEnabled,
            correctionEnabled = canCorrect,
            startInRefund = refundEnabled && !canCorrect,
            receiptCount = receipts.size,
        )
    }

    /** خطای «ثبت برگشت وجه» فرم (133) یا null. */
    fun validateNew(original: Transaction?, items: List<Transaction>, fields: (Transaction) -> TransactionReferenceFields, value: Long): String? {
        if (original == null || original.type != "expense" || original.method == "check") return "سند پرداختی اصلی پیدا نشد."
        if (clean(original.account).isEmpty()) return "حساب پرداختی سند اصلی مشخص نیست."
        if (value <= 0) return "مبلغ برگشتی را وارد کنید."
        val left = ((original.amount ?: 0) - refundedTotal(items, original, fields)).coerceAtLeast(0)
        if (value > left) return "مبلغ از مانده قابل برگشت بیشتر است."
        if (relatedCorrection(items, original)) return "این سند قبلاً با سند اصلاحی بسته شده است."
        return null
    }

    /** خطای «ویرایش مبلغ برگشت وجه» (پنجرهٔ 132 با رسید موجود [receipt]) یا null. */
    fun validateEdit(
        original: Transaction?,
        receipt: Transaction,
        items: List<Transaction>,
        fields: (Transaction) -> TransactionReferenceFields,
        value: Long,
    ): String? {
        if (original == null || original.type != "expense" || original.method == "check") return "سند پرداختی اصلی پیدا نشد."
        if (clean(original.account).isEmpty()) return "حساب پرداختی سند اصلی مشخص نیست."
        if (value <= 0) return "مبلغ برگشتی را وارد کنید."
        val left = ((original.amount ?: 0) - refundedTotal(items, original, fields, receipt.position)).coerceAtLeast(0)
        if (value > left) return "مبلغ از ماندهٔ قابل برگشت بیشتر است."
        return null
    }

    /** `numberFor`: ارقام فارسی/عربی به لاتین، فقط رقم‌ها، `Number(...) || 0`. */
    fun numberFor(text: String?): Double {
        val digits = LinkedDocumentRules.latin(text).filter { it in '0'..'9' }
        return if (digits.isEmpty()) 0.0 else digits.toDouble()
    }

    /** B63: شمارهٔ رسید تازه = بیشینهٔ (`documentNumber`، وگرنه `id` کمتر از ۱e9) + ۱ (قاعدهٔ 132). */
    fun nextDocumentNumber(keys: List<TransactionListKey>): Long {
        var max = 0.0
        for (key in keys) {
            var value = numberFor(LinkedDocumentRules.truthyText(key.documentNumber))
            if (LinkedDocumentRules.truthyText(key.documentNumber) == null && numberFor(key.id?.text) < 1e9) value = numberFor(key.id?.text)
            if (value > max) max = value
        }
        return max.toLong() + 1
    }

    /** شمارهٔ رسید 133 در WebView (`max(numberFor(documentNumber || id)) + 1`؛ فقط برای آزمون تفاضلی B63). */
    fun webViewFormDocumentNumber(keys: List<TransactionListKey>): Double =
        keys.maxOfOrNull { numberFor(LinkedDocumentRules.truthyText(it.documentNumber) ?: LinkedDocumentRules.truthyText(it.id)) }?.let { it + 1 } ?: 1.0

    /**
     * `ensureIncomeAccount`: سرفصل درآمد «برگشت وجه» موجود، یا سرفصل تازه (دومی true) با کد = بیشینهٔ کد درآمدهای ریشه (حداقل ۴۰۰) + ۱
     * که کد هیچ درآمدی نیست، `picture` «↩️» و شناسهٔ [id].
     */
    fun ensureIncomeAccount(accounts: List<Account>, id: Long): Pair<Account, Boolean> {
        accounts.firstOrNull { it.group == "income" && clean(it.name) == REFUND_ACCOUNT }?.let { return it to false }
        val taken = HashSet<String>()
        var maxCode = 400.0
        for (a in accounts) {
            if (a.group != "income") continue
            taken += a.code ?: "undefined"
            if (a.parentId == null) maxCode = maxOf(maxCode, numberFor(a.code))
        }
        var code = maxCode.toLong() + 1
        while (code.toString() in taken) code++
        val account = Account(
            sourceKey = LEDGER_ACCOUNTS_KEY, position = accounts.size, id = LegacyId(id.toString(), true), group = "income",
            code = code.toString(), name = REFUND_ACCOUNT, picture = "\u21A9\uFE0F", parentId = null, active = true, pinned = false,
            system = false, locked = null, initialBalance = null, nature = null, extraJson = null,
        )
        return account to true
    }

    private const val LEDGER_ACCOUNTS_KEY = "hesabno:accounts_v5"

    /** گروه سرفصل سند اصلی (`categoryAccountId` یا نام `category`) برای `refundCategoryGroup`. */
    fun refundCategoryGroup(original: Transaction, f: TransactionReferenceFields, accounts: List<Account>): String? {
        val categoryId = f.categoryAccountId
        val category = clean(original.category)
        return accounts.firstOrNull { a ->
            (categoryId != null && (a.id?.text ?: "undefined") == categoryId) || (clean(a.name).isNotEmpty() && clean(a.name) == category)
        }?.group?.takeIf { it.isNotEmpty() }
    }

    /**
     * رسید تازهٔ «ثبت برگشت وجه» (133) با B63/B64: [date] تاریخ لاتین فرم (خالی ⇒ [today])، [time] `lh()`، شرح [description] (`clean`).
     */
    fun receipt(
        original: Transaction,
        id: Long,
        documentNumber: Long,
        income: Account,
        group: String?,
        value: Long,
        date: String?,
        today: String,
        time: String,
        description: String,
    ): Transaction {
        val related = docText(original)
        val text = clean(description)
        val label = clean(listOf(original.title, original.category).firstOrNull { !it.isNullOrEmpty() } ?: "پرداخت")
        return Transaction(
            position = 0,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            title = "برگشت وجه از سند #$related: $label",
            category = income.name,
            amount = value,
            date = date?.takeIf { it.isNotEmpty() } ?: today,
            time = time,
            type = "income",
            method = "normal",
            account = clean(original.account),
            destinationAccount = null,
            project = original.project?.takeIf { it.isNotEmpty() },
            familyMember = original.familyMember?.takeIf { it.isNotEmpty() },
            notes = null,
            description = text,
            hasManualDescription = text.isNotEmpty(),
            attachment = null,
            isCompound = null,
            compoundSourcesJson = null,
            compoundDestinationsJson = null,
            isReversal = true,
            reversalOfDocNumber = LinkedDocumentRules.documentNumber(original),
            reversedByDocNumber = null,
            feeAmount = null,
            feeAccount = null,
            isRefundReceipt = true,
            refundCategoryGroup = group,
            check = null,
            extraJson = null,
        )
    }

    /** رسید موجود پس از «ویرایش مبلغ برگشت وجه» (132): مبلغ، حساب، سرفصل «برگشت وجه» و `refundCategoryGroup`. */
    fun editedReceipt(receipt: Transaction, original: Transaction, income: Account, group: String?, value: Long): Transaction =
        receipt.copy(amount = value, account = clean(original.account), category = income.name, refundCategoryGroup = group)

    /**
     * تغییر سند اصلی پس از ثبت/ویرایش رسید: `refundAmount` = جمع [receipts] (همهٔ رسیدهای نهایی به ترتیب آرایه)، `refundStatus`
     * «refunded»/«partial» و در برگشت کامل `reversedByDocNumber` = شمارهٔ رسید با بزرگ‌ترین رقم‌ها (قاعدهٔ 132؛ برابری ⇒ قبلی)، وگرنه حذف.
     */
    fun originalChange(original: Transaction, receipts: List<Transaction>): LinkedCancelParentChange {
        val total = receipts.sumOf { it.amount ?: 0 }
        val amount = original.amount ?: 0
        val full = total >= amount
        var latest: Transaction? = null
        for (r in receipts) if (numberFor(LinkedDocumentRules.truthyText(LinkedDocumentRules.documentNumber(r))) >
            (latest?.let { numberFor(LinkedDocumentRules.truthyText(LinkedDocumentRules.documentNumber(it))) } ?: 0.0)
        ) latest = r
        return LinkedCancelParentChange(
            position = original.position,
            reversedByDocNumber = if (full) latest?.let(LinkedDocumentRules::documentNumber) else null,
            refund = LinkedCancelRefund.Set(total, if (full) "refunded" else "partial"),
            restoredCheckAccount = null,
        )
    }
}
