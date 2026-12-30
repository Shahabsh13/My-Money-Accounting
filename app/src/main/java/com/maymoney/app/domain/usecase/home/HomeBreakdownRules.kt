package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.HomeBreakdownChip
import com.maymoney.app.domain.model.HomeBreakdownEntry
import com.maymoney.app.domain.model.LedgerLeg
import com.maymoney.app.domain.model.LegacyId
import java.util.Locale

/**
 * قواعد پنجرهٔ «هزینه‌ها و درآمدها» خانه (4b، ۲۰۲۶-۱۲-۳۰): کامپوننت `D9` در 067 و اسکریپت نمایش
 * `152-hesabno-period-transaction-presentation` (متن‌ها با 179 دست نمی‌خورند؛ 179 فقط «تفکیک سرفصل‌ها» گزارش را عوض می‌کند).
 */
object HomeBreakdownRules {
    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private val months = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")
    private val relativePrefix = Regex("^(امروز|دیروز|پریروز)\\s*،?\\s*")
    private val numeric = Regex("(\\d{4})/(\\d{1,2})/(\\d{1,2})")
    private val yearOnly = Regex("(?:^|\\s)(\\d{4})(?:\\s|$)")
    private val dayOnly = Regex("(?:^|[^0-9])(\\d{1,2})(?=[^0-9]|$)")

    /** `normalize` اسکریپت 152: `clean` و حروف کوچک. */
    fun normalize(value: String?): String = TodayTransactionRules.clean(value).lowercase(Locale.ROOT)

    /** `fa` ارقام لاتین ⇒ فارسی. */
    fun faDigits(value: String): String = buildString { value.forEach { c -> append(if (c in '0'..'9') PERSIAN_DIGITS[c - '0'] else c) } }

    /** `D9`: `St(date || "").replace(/-/g, "/")` (بی پر کردن صفر). */
    fun normalizedDate(date: String?): String = TodayTransactionRules.st(date.orEmpty()).replace('-', '/')

    /** نام سرفصل جایگزین `D9`: `category || (هزینه ? "هزینه عمومی" : "درآمد عمومی")`. */
    fun categoryLabel(category: String?, expense: Boolean): String =
        category?.takeIf { it.isNotEmpty() } ?: if (expense) "هزینه عمومی" else "درآمد عمومی"

    /** `iconFor` 152: `picture` سرفصل گروه [group] با نام برابر (پس از `normalize`). */
    fun pictureFor(label: String, group: String, accounts: List<Account>): String? {
        val key = normalize(label)
        return accounts.firstOrNull { it.group == group && normalize(it.name) == key }?.picture?.takeIf { it.isNotEmpty() }
    }

    /** `manualDescriptionFor` 152. */
    fun manualDescription(hasManualDescription: Boolean?, notes: String?, description: String?): String {
        if (hasManualDescription == false) return ""
        val source = if (hasManualDescription == true) notes.orNullIfEmpty() ?: description.orNullIfEmpty()
        else description.orNullIfEmpty() ?: notes.orNullIfEmpty()
        return TodayTransactionRules.clean(source)
    }

    /** `compoundAccountNames` 152 (زبانهٔ درآمد `compoundDestinations`، هزینه `compoundSources`). */
    fun compoundAccounts(legs: List<LedgerLeg>, fallback: String?): List<String> {
        val names = ArrayList<String>()
        for (leg in legs) {
            val name = TodayTransactionRules.clean(leg.account)
            // `Number(leg.amount) === 0`؛ مبلغ نامعتبر (null) در JS NaN است و نگه داشته می‌شود.
            if (name.isEmpty() || leg.amount == 0L || names.any { normalize(it) == normalize(name) }) continue
            names += name
        }
        if (names.isEmpty()) TodayTransactionRules.clean(fallback).takeIf { it.isNotEmpty() }?.let { names += it }
        return names
    }

    /** `dateLabel` 152: «YYYY/MM/DD» با ارقام فارسی، وگرنه "" (تاریخ پنهان). */
    fun dateLabel(value: String?): String {
        val text = TodayTransactionRules.clean(value).replace(relativePrefix, "")
        val normalized = TodayTransactionRules.digits(text).replace('-', '/')
        val match = numeric.find(normalized)
        val (y, m, d) = if (match != null) Triple(match.groupValues[1], match.groupValues[2], match.groupValues[3]) else {
            val year = yearOnly.find(normalized)?.groupValues?.get(1)
            val month = months.indexOfFirst { text.contains(it) } + 1
            val day = dayOnly.find(normalized)?.groupValues?.get(1)?.toIntOrNull()
            if (year == null || month == 0 || day == null || day == 0) return ""
            Triple(year, month.toString(), day.toString())
        }
        return faDigits(y + "/" + m.toInt().toString().padStart(2, '0') + "/" + d.toInt().toString().padStart(2, '0'))
    }

    /** برچسب‌های پانویس به ترتیب 152: مرکب، پروژه، اصلاحیه، عضو خانواده، چک، اصلاح‌شده. */
    fun chips(
        isCompound: Boolean,
        project: String?,
        isReversal: Boolean,
        reversalOf: LegacyId?,
        family: String?,
        check: EmbeddedCheck?,
        reversedBy: LegacyId?,
    ): List<HomeBreakdownChip> {
        val out = ArrayList<HomeBreakdownChip>()
        if (isCompound) out += HomeBreakdownChip("compound", "سند مرکب")
        TodayTransactionRules.clean(project).takeIf { it.isNotEmpty() }?.let { out += HomeBreakdownChip("project", it) }
        if (isReversal) {
            val of = reversalOf?.takeIf(TodayTransactionRules::isTruthy)?.let { " · عطف به #" + faDigits(TodayTransactionRules.digits(it.text)) }.orEmpty()
            out += HomeBreakdownChip("reversal", "اصلاحیه$of")
        }
        TodayTransactionRules.clean(family).takeIf { it.isNotEmpty() }?.let { out += HomeBreakdownChip("family", "عضو خانواده: $it") }
        if (check != null) {
            val number = TodayTransactionRules.clean(check.number)
            out += HomeBreakdownChip("check", "چک" + if (number.isNotEmpty()) ": " + faDigits(TodayTransactionRules.digits(number)) else "")
        }
        if (TodayTransactionRules.isTruthy(reversedBy)) out += HomeBreakdownChip("reversed", "اصلاح‌شده")
        return out
    }

    /**
     * عنوان ردیف (152): سند مرکب «سند مرکب»؛ عنوانی که همان توضیح دستی است ⇒ نام سرفصل (اگر با توضیح فرق کند)؛ وگرنه
     * `V.title || re`.
     */
    fun title(e: HomeBreakdownEntry, expense: Boolean): String {
        if (e.isCompound) return "سند مرکب"
        val category = categoryLabel(e.category, expense)
        val original = e.title.ifEmpty { category }
        val manual = e.manualDescription
        val categoryName = TodayTransactionRules.clean(e.category?.takeIf { it.isNotEmpty() } ?: category)
        return if (manual.isNotEmpty() && normalize(original) == normalize(manual) && categoryName.isNotEmpty() && normalize(categoryName) != normalize(manual)) {
            categoryName
        } else original
    }

    /** متن حساب ردیف (152 فقط `K`/نام‌های مرکب را نگه می‌دارد)؛ null ⇒ پنهان (سند مرکب بی هیچ نام). */
    fun accountText(e: HomeBreakdownEntry, expense: Boolean): String? = if (e.isCompound) {
        (if (expense) e.expenseAccounts else e.incomeAccounts).takeIf { it.isNotEmpty() }?.joinToString("، ")
    } else e.account?.takeIf { it.isNotEmpty() } ?: "حساب پیش‌فرض"

    /** `resolveBank` اسکریپت 069: نام کوتاه بانکی که متن [label] دقیقاً «بانک X» آن است. */
    fun bankShortName(label: String?): String? {
        val text = label.orEmpty().replace(Regex("\\s+"), " ").trim().replace(Regex("^•\\s*"), "").replace(Regex("^از\\s+"), "")
        return BankCatalog.banks.sortedByDescending { it.shortName.length }.firstOrNull { text == "بانک " + it.shortName }?.shortName
    }

    private fun String?.orNullIfEmpty(): String? = this?.takeIf { it.isNotEmpty() }
}
