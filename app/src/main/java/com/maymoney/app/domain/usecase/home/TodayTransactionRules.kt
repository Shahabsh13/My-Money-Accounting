package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import java.util.Locale

/**
 * قواعد فهرست‌های امروز خانه، یک‌به‌یک از JS: مرتب‌سازی `Qr(…, "desc")` و `tN`/`St` هسته، تصویر سرفصل
 * اسکریپت `150-hesabno-today-transactions-presentation` و پنهان‌سازی اسکریپت `208-hesabno-home-canceled-check-filter`.
 */
object TodayTransactionRules {
    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private const val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"
    private val canceledStatuses = setOf("bounced", "refunded", "returned", "returned_check", "dishonored")
    private val canceledPattern = Regex("برگشت|مسترد|returned|refund|bounc|dishonor", RegexOption.IGNORE_CASE)
    private val decimal = Regex("""^[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?$""")
    private val infinity = Regex("""^[+-]?Infinity$""")

    /** `\s` جاوااسکریپت (شامل فاصله‌های یونیکد و BOM). */
    fun isJsWhitespace(c: Char): Boolean = c == ' ' || c in '\t'..'\r' || c == '\u00A0' || c == '\u1680' ||
        c in '\u2000'..'\u200A' || c == '\u2028' || c == '\u2029' || c == '\u202F' || c == '\u205F' || c == '\u3000' ||
        c == '\uFEFF'

    /** `String.prototype.trim`. */
    fun jsTrim(value: String): String = value.trim(::isJsWhitespace)

    /** `clean` اسکریپت‌های 150/208: trim و جمع کردن فاصله‌ها. */
    fun clean(value: String?): String {
        val builder = StringBuilder()
        var space = false
        for (c in jsTrim(value.orEmpty())) {
            if (isJsWhitespace(c)) { space = true; continue }
            if (space) { builder.append(' '); space = false }
            builder.append(c)
        }
        return builder.toString()
    }

    /** `St` هسته: ارقام فارسی به لاتین و حذف `٬` و `,`. */
    fun st(value: String): String = buildString {
        for (c in value) {
            val persian = PERSIAN_DIGITS.indexOf(c)
            when {
                persian >= 0 -> append(('0' + persian))
                c == '٬' || c == ',' -> Unit
                else -> append(c)
            }
        }
    }

    /** `digits` اسکریپت 208: ارقام فارسی و عربی به لاتین. */
    fun digits(value: String): String = buildString {
        for (c in value) {
            val persian = PERSIAN_DIGITS.indexOf(c)
            val arabic = ARABIC_DIGITS.indexOf(c)
            append(if (persian >= 0) '0' + persian else if (arabic >= 0) '0' + arabic else c)
        }
    }

    /** `Number(string)` جاوااسکریپت (NaN برای متن نامعتبر). */
    fun jsNumber(value: String): Double {
        val text = jsTrim(value)
        if (text.isEmpty()) return 0.0
        if (decimal.matches(text)) return text.toDouble()
        if (infinity.matches(text)) return if (text.startsWith('-')) Double.NEGATIVE_INFINITY else Double.POSITIVE_INFINITY
        if (text.length > 2 && text[0] == '0') {
            val radix = when (text[1]) { 'x', 'X' -> 16; 'o', 'O' -> 8; 'b', 'B' -> 2; else -> 0 }
            if (radix != 0) return text.substring(2).toBigIntegerOrNull(radix)?.toDouble() ?: Double.NaN
        }
        return Double.NaN
    }

    /** truthy بودن شناسهٔ JS (عدد صفر و رشتهٔ خالی false). */
    fun isTruthy(id: LegacyId?): Boolean = when {
        id == null -> false
        id.isNumber -> id.text.toDoubleOrNull()?.let { it != 0.0 && !it.isNaN() } ?: true
        else -> id.text.isNotEmpty()
    }

    /** متن `String(documentNumber || id)`؛ رشتهٔ خالی برای نبودن هر دو. */
    fun documentKey(transaction: Transaction): String = when {
        isTruthy(transaction.documentNumber) -> transaction.documentNumber!!.text
        else -> transaction.id?.text.orEmpty()
    }

    /** تاریخ نرمال‌شدهٔ `Qr`: `St`، `-` به `/` و هر بخش دو رقمی (C-1c: مقایسهٔ بازهٔ فیلتر هم همین را به کار می‌برد، B45). */
    fun normalizedDate(date: String?): String =
        st(date.orEmpty()).replace('-', '/').split('/').joinToString("/") { it.padStart(2, '0') }

    /** `tN`: زمان نرمال‌شده یا رشتهٔ خالی. */
    fun normalizedTime(time: String?): String {
        if (time == null || jsTrim(time).isEmpty()) return ""
        return st(jsTrim(time)).split(':').joinToString(":") { it.padStart(2, '0') }
    }

    private fun documentNumberValue(id: LegacyId?): Double {
        if (id != null && id.isNumber) return id.text.toDouble()
        val text = if (isTruthy(id)) id!!.text else ""
        return jsNumber(st(text)).let { if (it.isNaN()) 0.0 else it }
    }

    private fun idValue(id: LegacyId?): Double {
        if (id == null) return 0.0
        val value = if (id.isNumber) id.text.toDouble() else jsNumber(id.text)
        return if (value.isNaN()) 0.0 else value
    }

    /** `Qr(t, s, "desc")`: منفی یعنی [t] قبل از [s]. */
    fun compareDesc(t: Transaction, s: Transaction): Double = compareKeysDesc(key(t), key(s))

    private fun key(t: Transaction) = TransactionSortKey(t.position, t.id, t.documentNumber, t.date, t.time)

    /** همان `Qr(t, s, "desc")` روی کلیدهای مرتب‌سازی. */
    fun compareKeysDesc(t: TransactionSortKey, s: TransactionSortKey): Double {
        val l = normalizedDate(t.date)
        val c = normalizedDate(s.date)
        if (l != c) return sign(c.compareTo(l))
        val u = normalizedTime(t.time)
        val x = normalizedTime(s.time)
        if (u.isNotEmpty() && x.isNotEmpty() && u != x) return sign(x.compareTo(u))
        val f = documentNumberValue(t.documentNumber)
        val m = documentNumberValue(s.documentNumber)
        val fTruthy = f != 0.0
        val mTruthy = m != 0.0
        if (fTruthy && mTruthy && f != m) return m - f
        if (fTruthy && !mTruthy) return -1.0
        if (!fTruthy && mTruthy) return 1.0
        return idValue(s.id) - idValue(t.id)
    }

    private fun sign(value: Int): Double = value.coerceIn(-1, 1).toDouble()

    /** `normalize` اسکریپت 150. */
    private fun normalize(value: String?): String = clean(value).lowercase(Locale.ROOT)

    /**
     * `pictureFor`: اولین سرفصل [group] در `accounts_v5` که نام نرمال، `String(id)` یا `String(code || "")`
     * آن با [label] نرمال‌شده برابر است.
     */
    fun pictureFor(label: String, group: String, accounts: List<Account>): String? {
        val key = normalize(label)
        val match = accounts.firstOrNull { account ->
            account.group == group &&
                (normalize(account.name) == key || (account.id?.text ?: "undefined") == key || account.code.orEmpty() == key)
        }
        return match?.picture?.takeIf { it.isNotEmpty() }
    }

    /** `excluded` اسکریپت 208: سند هزینه با چک لغو/برگشت/اصلاح‌شده. */
    fun isCanceledExpenseCheck(transaction: Transaction, returnedWithCorrection: (EmbeddedCheck) -> Boolean): Boolean {
        val check = transaction.check ?: return false
        if (transaction.type != "expense") return false
        val status = jsTrim(check.status.orEmpty()).lowercase(Locale.ROOT)
        return check.debtCanceled == true || returnedWithCorrection(check) || status in canceledStatuses ||
            canceledPattern.containsMatchIn(status)
    }
}
