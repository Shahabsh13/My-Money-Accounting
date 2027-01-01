package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsCard
import com.maymoney.app.domain.model.BankSmsFilter
import com.maymoney.app.domain.model.BankSmsPageSource
import com.maymoney.app.domain.model.BankSmsPageView
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.SmsAccountMatch
import com.maymoney.app.domain.usecase.loans.LoanPageRules
import java.util.Locale

/**
 * قواعد خالص صندوق «پیامبانک هوشمند» (زبانهٔ `inbox` کامپوننت `zq` در `067-inline.js`) و لایه‌های DOM آن: 105 (برچسب
 * تاریخ `receivedAt` تمام‌تاریخ). خط‌به‌خط همان WebView است جز اصلاح‌های پایین:
 * - شمار آماده ثبت `ie` = پیامک‌های با `isRegistered` نادرست؛
 * - فیلتر: «آماده ثبت» ثبت‌شده‌ها را حذف می‌کند، «برداشت»/«واریز» فقط `type` برابر `expense`/`income`؛
 * - جست‌وجو (`f.trim()` ناتهی): `toLowerCase` بانک/شرح/متن خام یا `String(amount)` شامل متن (بدون trim)؛
 * - مبلغ `(income ? "+" : "-") + Ot(String(amount))` و مانده «مانده: » + `Ot(String(balance))` وقتی `balance !== undefined`؛
 * - حساب منطبق `_0`: تنها سرفصل `bank` با `bankName` یا نام برابر پس از نرمال‌سازی (ی/ک، بدون فاصله/نیم‌فاصله و «بانک»)،
 *   هرگز برای «شتاب».
 *
 * اصلاح‌های Native اشکال‌های WebView (گذر ناسازگاری‌ها، ۱۴۰۵/۰۹/۲۰؛ WebView دست نخورده): (۱) جست‌وجو با پیامک بی‌`bankName`
 * یا بی‌`description` در JS `toLowerCase` of undefined می‌دهد و کل صفحه می‌شکند؛ Native آن‌ها را خالی می‌گیرد. (۲) مبلغ
 * گم‌شده در جست‌وجو متن `"undefined"` است (جست‌وجوی «und» آن را پیدا می‌کند)؛ Native خالی. (۳) نوع نه درآمد نه هزینه
 * (مثلاً `transfer`) در WebView قرمز با «-» است؛ Native کارت خنثی بی‌علامت. (۴) `Ot` نقطهٔ اعشار را حذف می‌کند
 * (`1450000.5` ← «۱۴،۵۰۰،۰۰۵»، ده برابر) و مبلغ منفی را خالی؛ Native [amountDigits]: گرد نیم‌به‌بالا و قدرمطلق (علامت از
 * نوع). (۵) `balance: null` یا بی‌رقم در WebView «مانده:» خالی است؛ Native سطر مانده را نشان نمی‌دهد، و ماندهٔ منفی با «-».
 * [ot] خود رفتار WebView است و برای میانبرها و آزمون مرجع می‌ماند.
 *
 * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۱۰): وقتی چند سرفصل بانکی به نام بانک پیامک می‌خورند، سرفصلی که `bankName` آن
 * برابر است ترجیح دارد؛ اگر باز هم بیش از یکی بود، هیچ ([matchAccount]). WebView `_0` با هر تکرار هیچ نشان نمی‌داد
 * ([webViewMatchAccount]).
 */
object BankSmsPageRules {
    private const val NO_DATE = "پیامک بانکی"
    private val datePattern = Regex("^([0-9]{4})[/-]([0-9]{1,2})[/-]([0-9]{1,2})$")

    /** نمای صندوق با [filter] و متن جست‌وجوی [query]؛ [separator] جداکنندهٔ هزارگان `uk()` (پیش‌فرض «،»). */
    fun view(
        source: BankSmsPageSource,
        filter: BankSmsFilter = BankSmsFilter.ALL,
        query: String = "",
        separator: String = "،",
    ): BankSmsPageView {
        // N29: پیامک بانک/پسوند نادیده در صندوق دیده و شمرده نمی‌شود.
        val all = source.messages.filter { source.matches[it.key] != SmsAccountMatch.Ignored }
        val shown = all.filter { matches(it, filter, query) }
        return BankSmsPageView(
            pendingCount = all.count { !it.registered },
            totalCount = all.size,
            filter = filter,
            query = query,
            cards = shown.map { card(it, source, separator) },
        )
    }

    /**
     * B222: شمار سه ردیف کارت «پیام‌بانک» خانه با همان تعریف [view]: صندوق = پیامک‌های دیده‌شده (بی نادیده‌گرفته‌های N29)،
     * نیازمند ثبت = همان «N پیامک آماده ثبت» صفحه، ثبت‌شده = بقیه.
     */
    fun counts(source: BankSmsPageSource): com.maymoney.app.domain.model.SmsCounts {
        val v = view(source)
        return com.maymoney.app.domain.model.SmsCounts(inbox = v.totalCount, pending = v.pendingCount, registered = v.totalCount - v.pendingCount)
    }

    /** فیلتر و جست‌وجوی `H` در `zq`. */
    fun matches(r: BankSmsRecord, filter: BankSmsFilter, query: String): Boolean {
        when (filter) {
            BankSmsFilter.UNREGISTERED -> if (r.registered) return false
            BankSmsFilter.INCOME -> if (r.type != "income") return false
            BankSmsFilter.EXPENSE -> if (r.type != "expense") return false
            BankSmsFilter.ALL -> Unit
        }
        if (query.trim().isEmpty()) return true
        val q = query.lowercase(Locale.ROOT)
        // اصلاح ۱: فیلد گم‌شده خالی (WebView خطا می‌دهد)؛ اصلاح ۲: مبلغ گم‌شده خالی، نه «undefined».
        return r.bankName.orEmpty().lowercase(Locale.ROOT).contains(q) ||
            r.description.orEmpty().lowercase(Locale.ROOT).contains(q) ||
            r.rawText.orEmpty().lowercase(Locale.ROOT).contains(q) ||
            r.amountText.orEmpty().contains(q)
    }

    private fun card(r: BankSmsRecord, source: BankSmsPageSource, separator: String): BankSmsCard {
        val income = r.type == "income"
        val expense = r.type == "expense"
        val balance = if (r.hasBalance) amountDigits(r.balanceText, separator, signed = true) else ""
        return BankSmsCard(
            key = r.key,
            bankName = r.bankName.orEmpty(),
            receivedLabel = receivedLabel(r.receivedAt, source.today),
            isIncome = income,
            neutral = !income && !expense,
            incomeSelected = income,
            expenseSelected = expense,
            amountText = (if (income) "+" else if (expense) "-" else "") + amountDigits(r.amountText, separator, signed = false),
            balanceText = if (balance.isNotEmpty()) "مانده: $balance" else null,
            rawText = r.rawText.orEmpty(),
            registered = r.registered,
            accountName = when (val m = source.matches[r.key]) {
                null -> matchAccount(r.bankName, source.accounts)?.name
                is SmsAccountMatch.Resolved -> m.account.name
                else -> null
            },
            position = r.position,
            accountChip = (source.matches[r.key] as? SmsAccountMatch.Ambiguous)?.let { SmsAccountLearning.chipLabel(it.suffix) },
            accountLearned = (source.matches[r.key] as? SmsAccountMatch.Resolved)?.learned == true,
        )
    }

    /** `receivedAt || "پیامک بانکی"`؛ اگر کل متن تاریخ شمسی معتبر باشد، برچسب اسکریپت 105 («امروز، …»، «روز هفته، …»). */
    fun receivedLabel(receivedAt: String?, today: String): String {
        val raw = receivedAt?.takeIf { it.isNotEmpty() } ?: return NO_DATE
        val clean = raw.replace(Regex("\\s+"), " ").trim()
        val m = datePattern.find(latin(clean)) ?: return raw
        val (y, mo, d) = m.destructured.toList().map { it.toInt() }
        if (y == 0 || mo !in 1..12 || d !in 1..31) return raw
        return LoanPageRules.dateLabel(clean, today)
    }

    /** `Ot`: ارقام فارسی→لاتین و حذف «,»/«٬»؛ با علامت منفی خالی؛ فقط ارقام، گروه‌بندی سه‌تایی با [separator] و ارقام فارسی. */
    fun ot(text: String?, separator: String = "،"): String {
        if (text == null) return ""
        val r = latin(text).replace(",", "").replace("٬", "")
        if (r.contains('-') || r.contains('−')) return ""
        val digits = r.filter { it in '0'..'9' }
        if (digits.isEmpty()) return ""
        val grouped = StringBuilder()
        digits.forEachIndexed { i, c ->
            if (i > 0 && (digits.length - i) % 3 == 0) grouped.append(separator)
            grouped.append(c)
        }
        return LoanPageRules.te(grouped.toString())
    }

    /**
     * ارقام مبلغ کارت (اصلاح ۴): متن عددی (ارقام فارسی، «,»/«٬» و اعشار «.»/«٫» و توان) گرد نیم‌به‌بالا و با گروه‌بندی
     * [separator]؛ منفی با [signed] «-» پیش از ارقام وگرنه قدرمطلق؛ متن غیرعددی مثل [ot] (فقط ارقامش)؛ گم‌شده خالی.
     */
    fun amountDigits(text: String?, separator: String = "،", signed: Boolean = false): String {
        if (text == null) return ""
        val clean = latin(text).replace(",", "").replace("٬", "").replace('٫', '.').replace('−', '-').trim()
        val number = runCatching { java.math.BigDecimal(clean) }.getOrNull() ?: return ot(text, separator)
        val whole = number.abs().setScale(0, java.math.RoundingMode.HALF_UP).toPlainString()
        val digits = ot(whole, separator)
        return if (signed && number.signum() < 0 && whole != "0") "-$digits" else digits
    }

    /** حساب منطبق Native (تصمیم سؤال ۱۰): مثل `_0`، ولی با چند نامزد آن‌که `bankName` برابر دارد؛ تساوی دوباره ⇒ هیچ. */
    fun matchAccount(bankName: String?, accounts: List<BankSmsBankAccount>): BankSmsBankAccount? {
        val bank = candidateKey(bankName) ?: return null
        val candidates = candidates(bank, accounts)
        if (candidates.size <= 1) return candidates.singleOrNull()
        return candidates.filter { norm(it.bankName) == bank }.singleOrNull()
    }

    /** `_0(bankName, accounts)` خود WebView (فقط سند): فقط وقتی دقیقاً یک نامزد هست. */
    fun webViewMatchAccount(bankName: String?, accounts: List<BankSmsBankAccount>): BankSmsBankAccount? {
        val bank = candidateKey(bankName) ?: return null
        return candidates(bank, accounts).singleOrNull()
    }

    private fun candidateKey(bankName: String?): String? {
        if (bankName.isNullOrEmpty()) return null
        val bank = norm(bankName)
        return if (bank.isEmpty() || bank == "شتاب") null else bank
    }

    private fun candidates(bank: String, accounts: List<BankSmsBankAccount>): List<BankSmsBankAccount> =
        accounts.filter { it.group == "bank" && (norm(it.bankName) == bank || norm(it.name) == bank) }

    private fun norm(v: String?): String = (v ?: "").replace('\u064A', '\u06CC').replace('\u0643', '\u06A9')
        .replace(Regex("[\\s\u200C]+"), "").replace("بانک", "").lowercase(Locale.ROOT)

    private fun latin(v: String): String {
        val fa = "۰۱۲۳۴۵۶۷۸۹"
        return buildString { v.forEach { c -> val i = fa.indexOf(c); append(if (i >= 0) ('0' + i) else c) } }
    }
}
