package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.RecentKind
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListDay
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules

/**
 * قواعد صفحهٔ «دفتر تراکنش‌ها و اسناد» در `067-inline.js` (فیلتر `ke`، گروه‌بندی `ge`، نشانهٔ `Ee`، عنوان کارت)
 * و اسکریپت 101 (اصلاح جمع روز برای چک‌های برگشتی/مسترد).
 */
object TransactionListRules {
    const val NO_DATE = "بدون تاریخ"

    /** زبانه‌ها: `p==="check"&&method!=="check"`، `p==="reversal"&&!isReversal`، و برابری `type` برای بقیه. */
    fun matches(key: TransactionListKey, filter: TransactionListFilter): Boolean = when (filter) {
        TransactionListFilter.All -> true
        TransactionListFilter.Check -> key.method == "check"
        TransactionListFilter.Reversal -> key.isReversal == true
        TransactionListFilter.Income -> key.type == "income"
        TransactionListFilter.Expense -> key.type == "expense"
        TransactionListFilter.Transfer -> key.type == "transfer"
    }

    /** پارامترهای جست‌وجوی سراسری (`qRaw`، `qAsc`، `qNum`)؛ null یعنی جست‌وجو فعال نیست (`!f`). */
    fun searchTerms(query: String): Triple<String, String, String>? {
        if (query.isEmpty()) return null
        val trimmed = TodayTransactionRules.jsTrim(query)
        val raw = trimmed.lowercase()
        val ascii = TodayTransactionRules.digits(trimmed).lowercase()
        val num = ascii.replace(Regex("[,/٬\\s]"), "")
        return Triple(raw, ascii, num)
    }

    /** کلید روز: `(date || "بدون تاریخ").trim()`. */
    fun dayKey(date: String?): String = (date?.takeIf { it.isNotEmpty() } ?: NO_DATE).trim()

    /** اثر سند بر خالص روز در کامپوننت (`netTotal`). */
    fun netEffect(key: TransactionListKey): Long {
        val amount = key.amount ?: 0
        val fee = key.feeAmount ?: 0
        return when (key.type) {
            "income" -> amount - fee
            "expense" -> -(amount + fee)
            "transfer" -> -fee
            else -> 0
        }
    }

    /** اصلاح اسکریپت 101: چک لغوشده/برگشتی/مسترد اثر اصل مبلغ را برمی‌گرداند. */
    fun canceledCheckCorrection(key: TransactionListKey): Long {
        if (!key.hasCheck) return 0
        val status = key.checkStatus.orEmpty().trim().lowercase()
        val excluded = key.checkDebtCanceled == true || status in EXCLUDED_STATUSES || excludedPattern.containsMatchIn(status)
        if (!excluded) return 0
        val amount = key.amount ?: 0
        return when (key.type) {
            "expense" -> amount
            "income" -> -amount
            else -> 0
        }
    }

    /**
     * ردیف‌های تخت به ترتیب WebView: گروه‌ها با تاریخ نرمال‌شده نزولی (پایدار)، اسناد هر روز با `Qr` نزولی.
     */
    fun entries(keys: List<TransactionListKey>): List<TransactionListEntry> {
        val groups = LinkedHashMap<String, MutableList<TransactionListKey>>()
        for (key in keys) groups.getOrPut(dayKey(key.date)) { ArrayList() }.add(key)
        val ordered = groups.entries.sortedWith { a, b -> normalizedGroupDate(b.key).compareTo(normalizedGroupDate(a.key)) }
        val out = ArrayList<TransactionListEntry>(keys.size + ordered.size)
        for ((date, items) in ordered) {
            val sorted = JsArraySort.sorted(items) { t, s -> TodayTransactionRules.compareKeysDesc(sortKey(t), sortKey(s)) }
            val net = items.sumOf { netEffect(it) } + items.sumOf { canceledCheckCorrection(it) }
            out += TransactionListEntry.Header(TransactionListDay(date, items.size, net))
            sorted.forEach { out += TransactionListEntry.Item(it.position) }
        }
        return out
    }

    private fun sortKey(key: TransactionListKey) = TransactionSortKey(key.position, key.id, key.documentNumber, key.date, key.time)

    private fun normalizedGroupDate(date: String) = TodayTransactionRules.st(date).replace('-', '/')

    /** عنوان کارت: `title || category || "تراکنش"` بدون پیشوندهای «پرداخت به»، «انتقال به»… */
    fun title(transaction: Transaction): String {
        val base = transaction.title?.takeIf { it.isNotEmpty() } ?: transaction.category?.takeIf { it.isNotEmpty() } ?: "تراکنش"
        var text = base
        for (prefix in TITLE_PREFIXES) text = text.replaceFirst(prefix, "")
        text = text.trim()
        return text.ifEmpty { transaction.category?.takeIf { it.isNotEmpty() } ?: base }
    }

    /** رنگ و علامت `Ee`. */
    fun kind(transaction: Transaction): RecentKind = when {
        transaction.isReversal == true -> RecentKind.Reversal
        transaction.isCompound == true -> if (transaction.type == "income") RecentKind.Income else RecentKind.Expense
        transaction.type == "transfer" -> RecentKind.Transfer
        transaction.type == "income" -> RecentKind.Income
        else -> RecentKind.Expense
    }

    /** شکلک `Ee`: `picture` اولین سرفصل منطبق، وگرنه قاعده‌های متنی؛ برای اصلاحی/مرکب/انتقال null. */
    fun emoji(transaction: Transaction, accounts: List<Account>): String? {
        if (transaction.isReversal == true || transaction.isCompound == true || transaction.type == "transfer") return null
        val candidates = listOf(transaction.category, transaction.title, transaction.destinationAccount, transaction.account)
            .map { it.orEmpty().trim() }.filter { it.isNotEmpty() }
        for (candidate in candidates) {
            val match = accounts.firstOrNull { a ->
                val name = a.name.orEmpty()
                name == candidate || (candidate.length > 2 && name.contains(candidate)) || (name.length > 2 && candidate.contains(name))
            }
            val picture = match?.picture
            if (!picture.isNullOrEmpty()) return picture
        }
        val fields = listOf(transaction.category, transaction.title, transaction.destinationAccount, transaction.account).map { it.orEmpty().trim() }
        val text = fields.joinToString(" ") + " " + candidates.joinToString(" ")
        return EMOJI_RULES.firstOrNull { it.first.containsMatchIn(text) }?.second
    }

    /**
     * آیکون نهایی کارت در WebView (اسکریپت 129 `final-transaction-card-guard`، روی 104): برای هر سند غیروامی، نخستین نامزد
     * (`category`، `title`، `destinationAccount`، `account`) که با نام سرفصلی غیر بانک/صندوق برابر است (یا یکی دیگری را با نام
     * بلندتر از ۲ حرف در بر دارد) سرفصل طرف حساب است؛ آیکون `picture` آن، وگرنه 📉 برای پرداخت و 📈 برای هر نوع دیگر (دریافت،
     * انتقال، اصلاحیه). این آیکون جای لوگوی بانک و نشانهٔ `Ee` را می‌گیرد (`.hesabno-counterparty-icon` در 235 فرزندان را پنهان
     * می‌کند). اسناد وام/قسط (`isLoanTransaction`، `loanId`، `installmentId`) دست نمی‌خورند ⇒ null.
     */
    fun counterpartyIcon(transaction: Transaction, accounts: List<Account>): String? {
        if (isLoanTransaction(transaction.extraJson)) return null
        val clean = { v: String? -> v.orEmpty().replace(Regex("\\s+"), " ").trim() }
        val nonBank = accounts.filter { it.group != "bank" && it.group != "cash" }
        val candidates = listOf(transaction.category, transaction.title, transaction.destinationAccount, transaction.account)
            .map(clean).filter { it.isNotEmpty() }
        var match: Account? = null
        for (candidate in candidates) {
            match = nonBank.firstOrNull { clean(it.name) == candidate } ?: nonBank.firstOrNull {
                val name = clean(it.name)
                name.length > 2 && (candidate.contains(name) || name.contains(candidate))
            }
            if (match != null) break
        }
        val picture = match?.picture
        return if (!picture.isNullOrEmpty()) picture else if (transaction.type == "expense") "📉" else "📈"
    }

    private val LOAN_TRUTHY = Regex("\"isLoanTransaction\"\\s*:\\s*(?!false\\b|null\\b|0[,}\\s]|\"\")")
    private val LOAN_ID = Regex("\"(loanId|installmentId)\"\\s*:\\s*(?!null\\b)")

    /** `isLoanTransaction` truthy یا `loanId`/`installmentId` غیر null در کلیدهای نگه‌داشتهٔ `extraJson`. */
    internal fun isLoanTransaction(extraJson: String?): Boolean =
        extraJson != null && (LOAN_TRUTHY.containsMatchIn(extraJson) || LOAN_ID.containsMatchIn(extraJson))

    /** برچسب وضعیت چک کارت (`oe` در کامپوننت). */
    fun checkStatusLabel(transaction: Transaction): String = when (transaction.check?.status) {
        "cleared" -> if (transaction.type == "income") "چک وصول‌شده" else "چک پاس‌شده"
        "bounced" -> "چک برگشتی"
        "in_bank" -> "خوابیده در بانک"
        "refunded" -> "چک مسترد"
        else -> "چک در جریان"
    }

    private val TITLE_PREFIXES = listOf(
        Regex("^پرداخت\\s+چک\\s+به\\s+"), Regex("^دریافت\\s+چک\\s+از\\s+"), Regex("^پرداخت\\s+به\\s+"),
        Regex("^دریافت\\s+از\\s+"), Regex("^انتقال\\s+به\\s+"), Regex("^پرداخت\\s+"), Regex("^دریافت\\s+"),
    )
    private val EXCLUDED_STATUSES = setOf("bounced", "refunded", "returned", "returned_check", "dishonored")
    private val excludedPattern = Regex("برگشت|مسترد|returned|refund|bounc|dishonor", RegexOption.IGNORE_CASE)
    private val EMOJI_RULES = listOf(
        Regex("اجاره|مسکن|رهن|شارژ\\s*ساختمان") to "🏡",
        Regex("سوپرمارکت|خرید\\s*روزانه|هایپر") to "🛒",
        Regex("میوه|سبزی") to "🍏",
        Regex("گوشت|مرغ|پروتئین") to "🥩",
        Regex("نان|شیرینی|کیک") to "🥐",
        Regex("رستوران|فست‌فود|غذا|شام|ناهار") to "🍕",
        Regex("کافه|قهوه|نوشیدنی") to "☕",
        Regex("پوشاک|لباس|مانتو|شلوار") to "👗",
        Regex("کفش|کتونی") to "👟",
        Regex("خودرو|ماشین|بنزین|سوخت") to "🚗",
        Regex("تعمیر|مکانیکی") to "🔧",
        Regex("تاکسی|اسنپ|تپسی") to "🚕",
        Regex("قبض|آب|برق|گاز") to "💡",
        Regex("اینترنت|شارژ\\s*موبایل|بسته") to "📱",
        Regex("پزشک|دکتر|دارو|درمان") to "🩺",
        Regex("دندان") to "🦷",
        Regex("حقوق|دستمزد|پاداش") to "💵",
        Regex("سود|سهام|بورس|ارز") to "📈",
        Regex("هدیه|کادو") to "🎁",
    )
}
