package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CompoundBalance
import com.maymoney.app.domain.model.CompoundLegDraft
import com.maymoney.app.domain.model.CompoundLegRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionDraftError

/**
 * فرم سند مرکب «پرداخت مرکب/دریافت مرکب» (شاخهٔ `fe` فرم `Vq` در `067-inline.js`، فاز C برش C-2): گروه‌های مجاز ردیف‌ها و عنوان
 * انتخابگر (`it`)، جمع‌ها و جعبهٔ «تراز حسابداری سند» (`ve`/`je`/`Me`/`Be`)، خطاهای `nt` و رکورد `Bt`.
 *
 * **اصلاح‌های فقط Native:**
 * - **B60 (تصمیم مالک ۲۰۲۶-۱۲-۲۳):** پیام ناترازی WebView «… برای تراز شدن خودکار، روی دکمه «تراز خودکار» بزنید.» به دکمه‌ای اشاره
 *   می‌کند که وجود ندارد؛ Native آن جمله را حذف می‌کند (دکمه‌ای هم ساخته نمی‌شود).
 * - **B65:** `nt` شاخهٔ مرکب سرفصل کلی (درآمد/هزینهٔ بی‌والد با زیرمجموعه) را در ردیف‌ها بررسی نمی‌کند، پس سند مرکب روی سرفصل کلی
 *   ذخیره می‌شود در حالی که جعبهٔ تراز «ناتراز» است؛ Native مثل فرم ساده (`Ne`) خطای «سرفصل کلی» می‌دهد و جعبهٔ تراز همان قاعده را
 *   برای همهٔ ردیف‌ها به کار می‌برد.
 */
object CompoundDocumentRules {
    private val bankCash = listOf("bank", "cash")

    /** گروه‌های مجاز ردیف‌های مبدأ (`compoundSources`). */
    fun sourceGroups(type: String): List<String> = when (type) {
        "income" -> listOf("income", "person", "liability", "equity", "asset")
        else -> bankCash
    }

    /** گروه‌های مجاز ردیف‌های مقصد (`compoundDestinations`). */
    fun destinationGroups(type: String): List<String> = when (type) {
        "expense" -> listOf("expense", "person", "asset", "liability", "equity")
        else -> bankCash
    }

    /** عنوان انتخابگر ردیف [index] (از صفر) سمت مبدأ ([source]) یا مقصد. */
    fun pickerTitle(type: String, source: Boolean, index: Int): String {
        val row = JalaliCalendar.toPersianDigits((index + 1).toString())
        return when (type) {
            "expense" -> if (source) "انتخاب حساب پرداخت / از حساب (ردیف $row)" else "انتخاب سرفصل هزینه / به حساب (ردیف $row)"
            "income" -> if (source) "انتخاب منبع دریافت / از حساب (ردیف $row)" else "انتخاب حساب واریز / به حساب (ردیف $row)"
            else -> if (source) "انتخاب حساب مبدأ / از حساب (ردیف $row)" else "انتخاب حساب مقصد / به حساب (ردیف $row)"
        }
    }

    /** جمع مبلغ ردیف‌ها (`reduce`؛ مبلغ خالی ۰). */
    fun total(legs: List<CompoundLegDraft>): Long = legs.sumOf { it.amount.coerceAtLeast(0) }

    /** جعبهٔ «تراز حسابداری سند»؛ B65: هر ردیف با [AddTransactionRules.isDetailed]. */
    fun balance(draft: TransactionDraft, accounts: List<Account>): CompoundBalance {
        val source = total(draft.sources)
        val destination = total(draft.destinations)
        val difference = source - destination
        fun ok(leg: CompoundLegDraft) = leg.account != null && AddTransactionRules.isDetailed(leg.account, accounts) && leg.amount > 0
        val balanced = source > 0 && destination > 0 && difference == 0L && draft.sources.all(::ok) && draft.destinations.all(::ok)
        return CompoundBalance(source, destination, difference, balanced)
    }

    /**
     * خطاهای `nt` شاخهٔ مرکب به همان ترتیب WebView (خطای بازهٔ سال مالی جدا بررسی می‌شود)، با B65 پس از خطاهای حساب و B60 در پیام
     * ناترازی. [money] قالب مبلغ `Ze` (مثلاً «۱۲٬۰۰۰ ریال»).
     */
    fun validate(draft: TransactionDraft, accounts: List<Account>, money: (Long) -> String): List<TransactionDraftError> {
        val errors = ArrayList<TransactionDraftError>()
        val type = draft.type
        if (draft.sources.any { it.account == null }) {
            errors += TransactionDraftError(
                "compoundSourceAccount",
                when (type) {
                    "expense" -> "حساب پرداخت (بانک یا صندوق) در یک یا چند ردیف مشخص نشده است."
                    "income" -> "سرفصل درآمد/طرف‌حساب در یک یا چند ردیف مبدأ مشخص نشده است."
                    else -> "حساب مبدأ در یک یا چند ردیف مشخص نشده است."
                },
            )
        }
        if (draft.destinations.any { it.account == null }) {
            errors += TransactionDraftError(
                "compoundDestAccount",
                when (type) {
                    "expense" -> "سرفصل هزینه/طرف‌حساب در یک یا چند ردیف مقصد مشخص نشده است."
                    "income" -> "حساب واریز (بانک یا صندوق) در یک یا چند ردیف مشخص نشده است."
                    else -> "حساب مقصد در یک یا چند ردیف مشخص نشده است."
                },
            )
        }
        detailedError("compoundSourceDetailed", draft.sources, accounts)?.let(errors::add)
        detailedError("compoundDestDetailed", draft.destinations, accounts)?.let(errors::add)
        if (draft.sources.any { it.amount <= 0 }) {
            errors += TransactionDraftError("compoundSourceAmountZero", "مبلغ تمامی ردیف‌های بخش اول باید مشخص و بزرگتر از صفر باشد.")
        }
        if (draft.destinations.any { it.amount <= 0 }) {
            errors += TransactionDraftError("compoundDestAmountZero", "مبلغ تمامی ردیف‌های بخش دوم باید مشخص و بزرگتر از صفر باشد.")
        }
        val source = total(draft.sources)
        val destination = total(draft.destinations)
        if (source <= 0 || destination <= 0) {
            errors += TransactionDraftError("compoundAmountZero", "مجموع مبالغ سند مرکب نمی‌تواند صفر باشد.")
        } else if (source != destination) {
            errors += TransactionDraftError("compoundBalance", unbalancedMessage(kotlin.math.abs(source - destination), money))
        }
        return errors
    }

    /** پیام ناترازی Native (B60): بدون جملهٔ «تراز خودکار». */
    fun unbalancedMessage(difference: Long, money: (Long) -> String): String = "سند مرکب تراز نیست (اختلاف: ${money(difference)})."

    /** پیام ناترازی WebView (فقط برای مستند و آزمون تفاضلی B60). */
    fun webViewUnbalancedMessage(difference: Long, money: (Long) -> String): String =
        "سند مرکب تراز نیست (اختلاف: ${money(difference)}). برای تراز شدن خودکار، روی دکمه «تراز خودکار» بزنید."

    private fun detailedError(field: String, legs: List<CompoundLegDraft>, accounts: List<Account>): TransactionDraftError? {
        val general = legs.firstOrNull { it.account != null && !AddTransactionRules.isDetailed(it.account, accounts) }?.account ?: return null
        return TransactionDraftError(field, "سرفصل «${general.name.orEmpty()}» سرفصل کلی است؛ لطفاً یکی از زیرمجموعه‌های دقیق آن را انتخاب کنید.")
    }

    /** نام‌های حساب ردیف‌ها با « + » (`Es`/`At`). */
    fun joinedNames(legs: List<CompoundLegDraft>): String = legs.joinToString(" + ") { it.account?.name.orEmpty() }

    /** قلم‌های ذخیره‌شدهٔ یک طرف (`{id, account, amount, description?}`؛ شرح با `trim`، خالی ⇒ بی کلید). */
    fun records(legs: List<CompoundLegDraft>): List<CompoundLegRecord> = legs.map {
        CompoundLegRecord(
            id = LegacyId(it.id, false),
            account = it.account?.name,
            amount = it.amount,
            description = it.description.trim().ifEmpty { null },
        )
    }

    /** دسته‌بندی سند مرکب. */
    fun category(type: String): String = when (type) {
        "expense" -> "پرداخت مرکب"
        "income" -> "دریافت مرکب"
        else -> "سند مرکب"
    }

    /**
     * رکورد `Bt` (شاخهٔ `fe`) برای فرم معتبر: عنوان = شرح یا نام مقصدها (پرداخت)/مبدأها (دریافت)، مبلغ = جمع مبدأها، حساب = نام
     * مبدأها، حساب مقصد = نام مقصدها. [attachment] مرجع نهایی پیوست (`attref:` یا نام) یا null.
     */
    fun build(draft: TransactionDraft, id: Long, documentNumber: Long, time: String, today: String): Transaction {
        val description = draft.description.trim()
        val sources = joinedNames(draft.sources)
        val destinations = joinedNames(draft.destinations)
        val fallback = if (draft.type == "expense") destinations.ifEmpty { "سند پرداخت مرکب" } else sources.ifEmpty { "سند دریافت مرکب" }
        return Transaction(
            position = 0,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            title = description.ifEmpty { fallback },
            category = category(draft.type),
            amount = total(draft.sources),
            date = draft.date?.takeIf { it.contains('/') } ?: today,
            time = time,
            type = draft.type,
            method = "normal",
            account = sources,
            destinationAccount = destinations,
            project = draft.project?.takeIf { it.isNotEmpty() },
            familyMember = draft.familyMember?.takeIf { it.isNotEmpty() },
            notes = description.ifEmpty { null },
            description = null,
            hasManualDescription = description.isNotEmpty(),
            attachment = draft.attachment?.takeIf { it.isNotEmpty() },
            isCompound = true,
            compoundSourcesJson = legsJson(records(draft.sources)),
            compoundDestinationsJson = legsJson(records(draft.destinations)),
            isReversal = null,
            reversalOfDocNumber = null,
            reversedByDocNumber = null,
            feeAmount = null,
            feeAccount = null,
            isRefundReceipt = null,
            refundCategoryGroup = null,
            check = null,
            extraJson = null,
        )
    }

    /** آرایهٔ JSON قلم‌ها با ترتیب کلیدهای JS (`id`، `account`، `amount`، `description`)؛ null کلید را حذف می‌کند. */
    fun legsJson(legs: List<CompoundLegRecord>): String = legs.joinToString(",", "[", "]") { leg ->
        val parts = ArrayList<String>()
        leg.id?.let { parts += "\"id\":" + if (it.isNumber) it.text else quote(it.text) }
        leg.account?.let { parts += "\"account\":" + quote(it) }
        leg.amount?.let { parts += "\"amount\":$it" }
        leg.description?.let { parts += "\"description\":" + quote(it) }
        parts.joinToString(",", "{", "}")
    }

    /** رشتهٔ JSON (`JSON.stringify`). */
    fun quote(value: String): String = buildString(value.length + 2) {
        append('"')
        for (c in value) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
            }
        }
        append('"')
    }

    /** ردیف‌های فرم از قلم‌های ذخیره‌شده (اثر ویرایش: `a.find(name === account) || null`). خالی ⇒ یک ردیف خالی [emptyId]. */
    fun drafts(records: List<CompoundLegRecord>, accounts: List<Account>, emptyId: String): List<CompoundLegDraft> {
        if (records.isEmpty()) return listOf(CompoundLegDraft(emptyId, null, 0))
        return records.map { r ->
            CompoundLegDraft(
                id = r.id?.text ?: "undefined",
                account = r.account?.let { name -> accounts.firstOrNull { it.name == name } },
                amount = (r.amount ?: 0).coerceAtLeast(0),
                description = r.description.orEmpty(),
            )
        }
    }
}
