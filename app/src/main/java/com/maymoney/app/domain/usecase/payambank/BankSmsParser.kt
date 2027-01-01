package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsBankProfile
import com.maymoney.app.domain.model.SmsPattern
import java.math.BigInteger

/**
 * پردازشگر آفلاین پیامک بانکی، خط‌به‌خط برابر `005c-bank-sms-library.js` (`normalize`، `identify`، `extract`، `parse`،
 * `parseCustom`) و `T1` در `067-inline.js` (الگوی سفارشی پیش از کتابخانه). مبلغ‌ها ریال صحیح‌اند؛ «تومان» بی «ریال» ×۱۰ می‌شود
 * (قاعدهٔ خود کتابخانه برای متن پیامک، نه تنظیم ارز برنامه). آزمون تفاضلی: `BankSmsParserTest` در برابر
 * `payambank/js-payambank-write-fixtures.json`.
 *
 * فاصله‌های `\s` و `trim` جاوااسکریپت (فاصله‌های یونیکد و `\uFEFF`) با [WS] و [jsTrim] بازسازی شده‌اند؛ پس‌نگری نامحدود
 * `(?<!مانده\s*)` که در Java مجاز نیست با بررسی دستی متن پیش از هر نامزد ([accountNumber]).
 */
object BankSmsParser {
    private const val WS = "[\\t\\n\\u000B\\f\\r \\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF]"
    private const val NUMBER = "([+-]?\\d+(?:\\.\\d+)?[+-]?)"
    private const val MAX_SAFE = 9007199254740991L
    private val otp = Regex("رمز|کد ورود|یکبار مصرف|یک بار مصرف|کد تایید|کد تائید|کد فعالسازی|کد فعال سازی|کد اعتبارسنجی")
    private val incomeWords = Regex("واریز|بستانکار|حقوق|نشست|سود")
    private val expenseWords = Regex("برداشت|خرید|بدهکار|کسر|پرید|پرداخت")
    private val mellatAccount = Regex("حساب$WS*[:：]?$WS*\\d{10}")
    private val mellatStamp = Regex("\\d{2}/\\d{2}/\\d{2}-\\d{2}:\\d{2}")
    private val pasargadShape = Regex("\\d{3}\\.\\d{3}\\.\\d{5,8}\\.\\d")
    private val resalatShape = Regex("(?:^|$WS)10\\.\\d{6,9}\\.\\d")
    private val accountRule = Regex("حساب$WS*[:：]?$WS*([\\d./-]+)")
    private val beforeAccount = Regex("مانده$WS*$")
    private val cardRule = Regex("کارت$WS*[:：]?$WS*([\\d*]+)")
    private val balanceRule = Regex("(?:مانده|موجودی)(?:$WS+(?:کارت|حساب))?$WS*[:：]?$WS*$NUMBER")
    private val wsAll = Regex("$WS")
    private val canonicalDrop = Regex("بانک|قرض الحسنه|کارگران|ایران|$WS")

    /** `String.prototype.trim` (فاصله‌ها و پایان خط‌های ECMAScript). */
    fun jsTrim(value: String): String {
        var start = 0
        var end = value.length
        while (start < end && isJsSpace(value[start])) start++
        while (end > start && isJsSpace(value[end - 1])) end--
        return value.substring(start, end)
    }

    private fun isJsSpace(c: Char): Boolean = c == '\t' || c == '\n' || c == '\u000B' || c == '\u000C' || c == '\r' || c == ' ' ||
        c == '\u00A0' || c == '\u1680' || c in '\u2000'..'\u200A' || c == '\u2028' || c == '\u2029' || c == '\u202F' ||
        c == '\u205F' || c == '\u3000' || c == '\uFEFF'

    /** `normalize`: ارقام فارسی/عربی ← لاتین، ی/ک، حذف نشانه‌های جهت و «٬،,»، نیم‌فاصله ← فاصله، `trim`. */
    fun normalize(value: String?): String {
        val sb = StringBuilder()
        for (c in value.orEmpty()) {
            when {
                c in '۰'..'۹' -> sb.append('0' + (c - '۰'))
                c in '٠'..'٩' -> sb.append('0' + (c - '٠'))
                c == 'ي' -> sb.append('ی')
                c == 'ك' -> sb.append('ک')
                c == '\u200E' || c == '\u200F' || c in '\u202A'..'\u202E' -> Unit
                c == '٬' || c == '،' || c == ',' -> Unit
                c == '\u200C' -> sb.append(' ')
                else -> sb.append(c)
            }
        }
        return jsTrim(sb.toString())
    }

    /** `identify(text, sender)`. */
    fun identify(text: String, sender: String?, banks: List<SmsBankProfile> = SmsBankCatalog.banks): SmsBankProfile? {
        val body = normalize(text)
        val address = sender.orEmpty().replace(wsAll, "").lowercase()
        val byName = banks.filter { b -> b.keywords.any { body.contains(normalize(it)) } }
        if (byName.size == 1) return byName[0]
        if (byName.size > 1) return byName.firstOrNull { it.id == "blu" }
        val bySender = banks.filter { b -> address.isNotEmpty() && b.senders.any { it.replace(wsAll, "").lowercase() == address } }
        if (bySender.size == 1) return bySender[0]
        if (mellatAccount.containsMatchIn(body) && mellatStamp.containsMatchIn(body)) return banks.firstOrNull { it.id == "mellat" }
        if (pasargadShape.containsMatchIn(body)) return banks.firstOrNull { it.id == "pasargad" }
        if (resalatShape.containsMatchIn(body)) return banks.firstOrNull { it.id == "resalat" }
        return null
    }

    private class Values(val type: String, val amount: Long, val balance: Long?, val accountNumber: String?, val cardNumber: String?)

    /** `readNumber`: عدد صحیح امن با علامت پیش یا پس (نه هر دو)؛ وگرنه null. */
    private fun readNumber(value: String): Long? {
        if (!Regex("^[+-]?\\d+[+-]?$").matches(value)) return null
        if ((value.startsWith("+") || value.startsWith("-")) && (value.endsWith("+") || value.endsWith("-"))) return null
        val n = BigInteger(value.replace("+", "").replace("-", ""))
        if (n > BigInteger.valueOf(MAX_SAFE)) return null
        val v = n.toLong()
        return if (value.startsWith("-") || value.endsWith("-")) -v else v
    }

    private fun escape(value: String): String = buildString {
        value.forEach { c -> if (c in ".*+?^\${}()|[]\\") append('\\'); append(c) }
    }

    private fun containsAny(words: String?, body: String): Boolean =
        words.orEmpty().split(',').map { normalize(it) }.filter { it.isNotEmpty() }.any { body.contains(it) }

    private fun extract(text: String, template: SmsPattern?): Values? {
        val body = normalize(text)
        if (otp.containsMatchIn(body)) return null
        val lines = body.split(Regex("\\r?\\n")).map { jsTrim(it) }
        val movement = lines.map { jsTrim(it.split(Regex("مانده|موجودی"))[0]) }.filter { it.isNotEmpty() }
        val prefix = normalize(template?.amountPrefix?.takeIf { it.isNotEmpty() } ?: "مبلغ")
        val rules = listOf(
            Regex(escape(prefix) + "$WS*[:：]?$WS*" + NUMBER),
            Regex(NUMBER + "$WS*(?:ریال|تومان)"),
            Regex("(?:واریز(?:$WS+(?:حقوق|مبلغ))?|برداشت(?:$WS+مبلغ)?|انتقال|پایا|خریداینترنتی)$WS*[:：]?$WS*$NUMBER"),
            Regex("^$NUMBER$"),
        )
        var value: String? = null
        var amountLine = ""
        outer@ for ((index, rule) in rules.withIndex()) {
            for (line in movement) {
                val match = rule.find(line) ?: continue
                val v = match.groupValues[1]
                if (index == 3 && !v.contains('+') && !v.contains('-')) continue
                value = v
                amountLine = line
                break@outer
            }
        }
        val raw = value ?: return null
        val signed = readNumber(raw) ?: return null
        if (signed == 0L) return null
        var direction: String? = when {
            raw.startsWith("-") || raw.endsWith("-") -> "expense"
            raw.startsWith("+") || raw.endsWith("+") -> "income"
            else -> null
        }
        if (template != null && (template.typeRule == "income" || template.typeRule == "expense")) direction = template.typeRule
        if (direction == null) {
            val lineInc = incomeWords.containsMatchIn(amountLine)
            val lineOut = expenseWords.containsMatchIn(amountLine)
            if (lineInc != lineOut) direction = if (lineInc) "income" else "expense"
        }
        if (direction == null) {
            val incoming: Boolean
            val outgoing: Boolean
            if (template != null && (!template.incomeKeywords.isNullOrEmpty() || !template.expenseKeywords.isNullOrEmpty())) {
                incoming = containsAny(template.incomeKeywords, body)
                outgoing = containsAny(template.expenseKeywords, body)
            } else {
                incoming = incomeWords.containsMatchIn(body)
                outgoing = expenseWords.containsMatchIn(body)
            }
            if (incoming == outgoing) return null
            direction = if (incoming) "income" else "expense"
        }
        var amount = kotlin.math.abs(signed)
        val balanceMatch = balanceRule.find(body)
        var balance: Long? = null
        if (balanceMatch != null) balance = readNumber(balanceMatch.groupValues[1]) ?: return null
        val unitText = if (Regex("ریال|تومان").containsMatchIn(amountLine)) amountLine else body
        if (unitText.contains("تومان") && !unitText.contains("ریال")) {
            amount *= 10
            if (balance != null) balance *= 10
        }
        if (amount > MAX_SAFE || (balance != null && kotlin.math.abs(balance) > MAX_SAFE)) return null
        val card = cardRule.find(body)?.groupValues?.get(1)
        return Values(direction, amount, balance, accountNumber(body), card)
    }

    /** `body.match(/(?<!مانده\s*)حساب\s*[:：]?\s*([\d./-]+)/)`: نخستین نامزدی که پیش از آن «مانده» (و فاصله) نیست. */
    private fun accountNumber(body: String): String? {
        var start = 0
        while (start <= body.length) {
            val m = accountRule.find(body, start) ?: return null
            if (!beforeAccount.containsMatchIn(body.substring(0, m.range.first))) return m.groupValues[1]
            start = m.range.first + 1
        }
        return null
    }

    private fun result(text: String, values: Values?, name: String, id: String?, custom: Boolean): ParsedSms? {
        if (values == null) return null
        return ParsedSms(
            rawText = text,
            bankName = name,
            type = values.type,
            amount = values.amount,
            balance = values.balance,
            accountNumber = values.accountNumber,
            cardNumber = values.cardNumber,
            description = name + " - " + (if (values.type == "income") "واریز" else "برداشت"),
            isCustomPattern = custom,
            matchedPatternId = id,
        )
    }

    /** `parse(text, sender)`: بانک شناخته‌شده یا «سایر بانک‌ها» برای متن واریز/برداشت با مانده/حساب/کارت. */
    fun parse(text: String, sender: String? = null, banks: List<SmsBankProfile> = SmsBankCatalog.banks): ParsedSms? {
        val bank = identify(text, sender, banks)
        if (bank != null) return result(text, extract(text, null), bank.name, "builtin-" + bank.id, false)
        val body = normalize(text)
        if (Regex("واریز|برداشت").containsMatchIn(body) && Regex("مانده|موجودی|حساب|کارت").containsMatchIn(body)) {
            return result(text, extract(text, null), "سایر بانک‌ها", "builtin-generic", false)
        }
        return null
    }

    /**
     * `parseCustom(text, template)`. N31: الگوی ساخته‌شده در فرم تازه (چیدمان `smsLayout` در `extraJson`) اول با چیدمان سطرهایش
     * ([SmsPatternLayout.parse]) خوانده می‌شود؛ الگوی بی چیدمان یا سطری که نخواند ⇒ همان `extract` پیشین.
     */
    fun parseCustom(text: String, template: SmsPattern): ParsedSms? =
        SmsPatternLayout.parse(text, template) ?: result(text, extract(text, template), template.bankName.orEmpty(), template.id, true)

    /**
     * `T1(text, patterns, sender)`: کمتر از ۵ نویسه ⇒ null؛ نخستین الگو با `bankName` رشته‌ای که بانک شناخته‌شده‌اش (پس از حذف
     * «بانک/قرض الحسنه/کارگران/ایران» و فاصله) یکی است یا کلمهٔ کلیدی‌اش در متن است همان الگو را به کار می‌برد (حتی اگر نتیجه
     * null باشد)؛ وگرنه کتابخانه.
     */
    fun analyze(
        text: String,
        patterns: List<SmsPattern>,
        sender: String? = null,
        banks: List<SmsBankProfile> = SmsBankCatalog.banks,
    ): ParsedSms? {
        if (jsTrim(text).length < 5) return null
        val bank = identify(text, sender, banks)
        fun canonical(v: String) = normalize(v).replace(canonicalDrop, "")
        for (pattern in patterns) {
            val name = pattern.bankName ?: continue
            val keyword = pattern.bankKeyword
            if ((bank != null && canonical(name) == canonical(bank.name)) ||
                (!keyword.isNullOrEmpty() && normalize(text).contains(normalize(keyword)))
            ) return parseCustom(text, pattern)
        }
        return parse(text, sender, banks)
    }

    /**
     * پیامک رمز یکبارمصرف/کد تأیید (همان صافی `extract`). دریافت با برنامهٔ بسته (B179) آن را «نامفهوم» نمی‌شمارد. [banks] در
     * [analyze]/[parse] فقط برای شمارهٔ فرستنده‌ای است که کاربر برای بانکش گذاشته (پیش‌فرض همان کتابخانه، بی تغییر رفتار).
     */
    fun isOtp(text: String?): Boolean = otp.containsMatchIn(normalize(text))
}
