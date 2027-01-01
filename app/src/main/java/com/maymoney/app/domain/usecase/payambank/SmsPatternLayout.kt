package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsBankProfile
import com.maymoney.app.domain.model.SmsField
import com.maymoney.app.domain.model.SmsFieldSpan
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.domain.model.SmsPatternFields

/**
 * N31 (تأیید مالک ۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۲۵): فرم تازهٔ «ارسال الگوی جدید» — پیامک را بچسبانید، برنامه بخش‌ها را خودکار پیدا می‌کند
 * ([detect])، کاربر هر کدام را اصلاح می‌کند و الگو **از جای همان بخش‌ها** ساخته می‌شود ([build]) تا پیامک‌های بعدی همان قالب را بخواند.
 *
 * **سازگاری:** الگو همان [SmsPattern] (کلید `hesabno:payambank:custom_patterns`، همان اولویت و همان پشتیبان)؛ چیدمان سطرها در کلید
 * تازهٔ `smsLayout` درون `extraJson` (کلیدهای ناشناخته بی‌اتلاف نگه داشته می‌شوند) به شکل متن `v1;amount=1,مبلغ;balance=3,مانده;…`.
 * الگوی بی `smsLayout` دقیقاً مثل پیش با `BankSmsParser.extract` خوانده می‌شود؛ الگوی دارای آن اول با [parse] و اگر نخواند، باز با همان.
 * همیشه ریال (فقط قاعدهٔ «تومان» خود متن پیامک، مثل کتابخانه).
 */
object SmsPatternLayout {
    const val LAYOUT_KEY = "smsLayout"
    private const val VERSION = "v1"

    private val incomeWords = Regex("واریز|بستانکار|حقوق|نشست|سود")
    private val expenseWords = Regex("برداشت|خرید|بدهکار|کسر|پرید|پرداخت")
    private val otp = Regex("رمز|کد ورود|یکبار مصرف|یک بار مصرف|کد تایید|کد تائید|کد فعالسازی|کد فعال سازی|کد اعتبارسنجی")
    private val persianWord = Regex("[\u0621-\u063A\u0641-\u064A\u067E\u0686\u0698\u06A9\u06AF\u06CC]{2,}")

    // ── نرمال‌سازی هم‌طول (جای نویسه‌ها در متن اصلی می‌ماند) ───────────────────────────────────────────────────────────────

    /** ارقام فارسی/عربی ⇒ لاتین و «٬،» ⇒ «,»، ی/ک عربی ⇒ فارسی؛ طول متن عوض نمی‌شود. */
    fun sameLength(text: String): String = buildString(text.length) {
        for (c in text) {
            append(
                when (c) {
                    in '۰'..'۹' -> '0' + (c - '۰')
                    in '٠'..'٩' -> '0' + (c - '٠')
                    '٬', '،' -> ','
                    'ي' -> 'ی'
                    'ك' -> 'ک'
                    else -> c
                },
            )
        }
    }

    private data class Line(val index: Int, val start: Int, val text: String)

    private fun lines(n: String): List<Line> {
        val out = mutableListOf<Line>()
        var start = 0
        var index = 0
        while (start <= n.length) {
            val end = n.indexOf('\n', start).let { if (it < 0) n.length else it }
            out += Line(index++, start, n.substring(start, end).removeSuffix("\r"))
            start = end + 1
        }
        return out
    }

    private const val NUM = "[+-]?\\d[\\d,]*(?:\\.\\d+)?[+-]?"
    private val dateRule = Regex("\\d{2,4}/\\d{1,2}/\\d{1,2}(?:[\\s_-]*\\d{1,2}:\\d{2}(?::\\d{2})?)?|(?<![\\d/])\\d{1,2}:\\d{2}(?::\\d{2})?(?![\\d/])")
    private val balanceRule = Regex("(?:مانده|موجودی)(?:\\s+(?:کارت|حساب))?\\s*[:：]?\\s*($NUM)")
    private val labeledAmount = Regex("(?:مبلغ|واریز|برداشت|انتقال|خرید|پرداخت|پایا|ساتنا|کسر)(?:\\s+(?:حقوق|مبلغ))?\\s*[:：]?\\s*($NUM)")
    private val rialAmount = Regex("($NUM)\\s*(?:ریال|تومان)")
    private val signedLine = Regex("^\\s*([+-]\\d[\\d,]*|\\d[\\d,]*[+-])\\s*$")
    private val accountLabeled = Regex("(?:حساب|کارت|سپرده)\\s*[:：]?\\s*(?:شماره\\s*)?([\\d*][\\d*./-]*\\d)")
    private val bareAccount = Regex("^\\s*(\\d{6,}|\\d*\\*+\\d{3,})\\s*$")

    private fun digits(v: String): String = sameLength(v).filter { it in '0'..'9' }

    private fun overlaps(a: IntRange, taken: List<IntRange>) = taken.any { it.first <= a.last && a.first <= it.last }

    /**
     * «تشخیص خودکار»: فرستنده ([sender] داده‌شده یا از همان متن در صندوق گوشی، [inboxSender])، بانک (اول از فرستنده، سپس از متن)، مبلغ و
     * علامتش/واژهٔ نوع، مانده، شماره/پسوند حساب یا کارت و تاریخ/ساعت، هر کدام با جایش در متن.
     */
    fun detect(
        text: String,
        sender: String? = null,
        banks: List<SmsBankProfile> = SmsBankCatalog.banks,
        inboxSender: ((String) -> String?)? = null,
    ): SmsPatternFields {
        val n = sameLength(text)
        val all = lines(n)
        val spans = mutableMapOf<SmsField, SmsFieldSpan>()
        val taken = mutableListOf<IntRange>()
        fun take(field: SmsField, start: Int, end: Int) {
            spans[field] = SmsFieldSpan(start, end)
            taken += start until end
        }
        var date = ""
        for (l in all) {
            val m = dateRule.find(l.text) ?: continue
            take(SmsField.DATE, l.start + m.range.first, l.start + m.range.last + 1)
            date = m.value
            break
        }
        var balance = ""
        for (l in all) {
            val m = balanceRule.find(l.text) ?: continue
            val g = m.groups[1]!!
            val range = (l.start + g.range.first)..(l.start + g.range.last)
            if (overlaps(range, taken)) continue
            take(SmsField.BALANCE, range.first, range.last + 1)
            balance = g.value.trim('+', '-')
            break
        }
        // مبلغ: برچسب‌دار، سپس «… ریال»، سپس سطر عدد علامت‌دار.
        var amountRaw: String? = null
        var amountLine: Line? = null
        var amountStart = 0
        val balanceLine = spans[SmsField.BALANCE]?.let { s -> all.firstOrNull { s.start >= it.start && s.start <= it.start + it.text.length } }
        rules@ for (rule in listOf(labeledAmount, rialAmount, signedLine)) {
            for (l in all) {
                if (l == balanceLine && rule != labeledAmount) continue
                for (m in rule.findAll(l.text)) {
                    val g = m.groups[1]!!
                    val range = (l.start + g.range.first)..(l.start + g.range.last)
                    if (overlaps(range, taken) || digits(g.value).isEmpty()) continue
                    amountRaw = g.value
                    amountLine = l
                    amountStart = range.first
                    break@rules
                }
            }
        }
        var type: String? = null
        var amount = ""
        if (amountRaw != null) {
            val raw = amountRaw
            val lead = raw.takeWhile { it == '+' || it == '-' }.length
            val trail = raw.takeLastWhile { it == '+' || it == '-' }.length
            val sign = raw.firstOrNull { it == '+' || it == '-' }
            take(SmsField.AMOUNT, amountStart + lead, amountStart + raw.length - trail)
            amount = raw.substring(lead, raw.length - trail)
            if (sign != null) {
                val at = if (lead > 0) amountStart else amountStart + raw.length - 1
                take(SmsField.TYPE, at, at + 1)
                type = if (sign == '-') "expense" else "income"
            }
        }
        if (type == null) {
            // واژهٔ نوع: اول سطر مبلغ، سپس کل متن؛ فقط وقتی یک‌طرفه است.
            val scopes = listOfNotNull(amountLine, null) + all
            for (l in scopes.distinct()) {
                val inc = incomeWords.find(l.text)
                val exp = expenseWords.find(l.text)
                val m = when {
                    inc != null && exp == null -> inc
                    exp != null && inc == null -> exp
                    else -> null
                } ?: continue
                type = if (m == inc) "income" else "expense"
                take(SmsField.TYPE, l.start + m.range.first, l.start + m.range.last + 1)
                break
            }
        }
        var account = ""
        acct@ for (rule in listOf(accountLabeled, bareAccount)) {
            for (l in all) {
                val m = rule.find(l.text) ?: continue
                val g = m.groups[1]!!
                val range = (l.start + g.range.first)..(l.start + g.range.last)
                if (overlaps(range, taken)) continue
                take(SmsField.ACCOUNT, range.first, range.last + 1)
                account = g.value
                break@acct
            }
        }
        // فرستنده: داده‌شده، وگرنه همان متن در صندوق گوشی.
        var from = sender?.trim().orEmpty()
        var fromInbox = false
        if (from.isEmpty()) {
            inboxSender?.invoke(text)?.trim()?.takeIf { it.isNotEmpty() }?.let { from = it; fromInbox = true }
        }
        val bySender = senderBank(from, banks)
        val bank = bySender ?: BankSmsParser.identify(text, null, banks)
        val found = spans.keys.toMutableSet()
        if (from.isNotEmpty()) found += SmsField.SENDER
        return SmsPatternFields(
            text = text,
            bankName = bank?.name.orEmpty(),
            bankFromSender = bySender != null,
            sender = from,
            senderFromInbox = fromInbox,
            type = type,
            amount = amount,
            balance = balance,
            account = account,
            date = date,
            spans = spans,
            found = found,
        )
    }

    /** بانکی که [sender] یکی از شماره‌های فرستنده‌اش است (کتابخانه + شماره‌های کاربر). */
    fun senderBank(sender: String?, banks: List<SmsBankProfile> = SmsBankCatalog.banks): SmsBankProfile? {
        val s = SmsCaptureRules.normalizeSender(sender)
        if (s.isEmpty()) return null
        return banks.firstOrNull { b -> b.senders.any { SmsCaptureRules.normalizeSender(it) == s } }
    }

    /**
     * جای مقدار (شاید اصلاح‌شدهٔ) [value] در متن: برای عددها همان رقم‌ها با «,» اختیاری میان‌شان و بی رقم پیش/پس؛ برای تاریخ همان متن.
     * نبود ⇒ [fallback] (جای تشخیص خودکار) اگر هنوز همان مقدار را دارد، وگرنه null.
     */
    fun locate(text: String, field: SmsField, value: String, fallback: SmsFieldSpan?): SmsFieldSpan? {
        val n = sameLength(text)
        val v = sameLength(value).trim()
        if (v.isEmpty()) return null
        if (fallback != null && fallback.end <= n.length) {
            val at = n.substring(fallback.start, fallback.end)
            if (field == SmsField.DATE && at == v) return fallback
            if (field != SmsField.DATE && digits(at) == digits(v) && digits(v).isNotEmpty()) return fallback
        }
        val regex = if (field == SmsField.DATE) {
            Regex(Regex.escape(v))
        } else {
            val d = v.filter { it in '0'..'9' || it == '*' }
            if (d.none { it in '0'..'9' }) return null
            Regex("(?<![\\d*])" + d.map { if (it == '*') "\\*" else it.toString() }.joinToString(",?") + "(?![\\d*])")
        }
        return regex.find(n)?.let { SmsFieldSpan(it.range.first, it.range.last + 1) }
    }

    /** شمارهٔ سطر و برچسب پیش از بخش (آخرین واژهٔ فارسی پیش از آن در همان سطر، یا خالی). */
    private fun anchor(text: String, span: SmsFieldSpan): Pair<Int, String> {
        val n = sameLength(text)
        val line = lines(n).last { it.start <= span.start }
        val before = n.substring(line.start, span.start.coerceAtMost(line.start + line.text.length))
        val label = persianWord.findAll(before).lastOrNull()?.value.orEmpty()
        return line.index to label
    }

    private fun clean(v: String) = v.replace(Regex("[;=,\\s]"), "")

    /**
     * «ثبت و فعال‌سازی الگو»: الگوی تازه از جای بخش‌ها ([fields] با مقدارهای شاید اصلاح‌شده). بی بانک یا بی مبلغ پیداشدنی در متن ⇒ null.
     * نوع: علامت مبلغ اگر با نوع انتخاب‌شده می‌خواند، وگرنه واژه‌های نوع اگر می‌خوانند، وگرنه نوع ثابت انتخاب‌شده.
     */
    fun build(fields: SmsPatternFields, id: String, banks: List<SmsBankProfile> = SmsBankCatalog.banks): SmsPattern? {
        val text = fields.text
        if (BankSmsParser.jsTrim(text).length < 5 || fields.bankName.isBlank()) return null
        val amountSpan = locate(text, SmsField.AMOUNT, fields.amount, fields.spans[SmsField.AMOUNT]) ?: return null
        val n = sameLength(text)
        val (amountLine, amountLabel) = anchor(text, amountSpan)
        val parts = mutableListOf(VERSION, "amount=$amountLine,${clean(amountLabel)}")
        locate(text, SmsField.BALANCE, fields.balance, fields.spans[SmsField.BALANCE])?.let { s ->
            val (l, label) = anchor(text, s)
            parts += "balance=$l,${clean(label)}"
        }
        locate(text, SmsField.ACCOUNT, fields.account, fields.spans[SmsField.ACCOUNT])?.let { s ->
            val (l, label) = anchor(text, s)
            val card = label.contains("کارت") || n.substring(s.start, s.end).contains('*')
            parts += "account=$l,${clean(label)},${if (card) "card" else "account"}"
        }
        locate(text, SmsField.DATE, fields.date, fields.spans[SmsField.DATE])?.let { s -> parts += "date=${anchor(text, s).first}" }
        val chosen = fields.type?.takeIf { it == "income" || it == "expense" }
        val near = n.getOrNull(amountSpan.start - 1)?.takeIf { it == '+' || it == '-' } ?: n.getOrNull(amountSpan.end)?.takeIf { it == '+' || it == '-' }
        val signType = near?.let { if (it == '-') "expense" else "income" }
        val lineText = lines(n)[amountLine].text
        val keywordType = keywordType(lineText) ?: keywordType(n)
        val mode = when {
            signType != null && (chosen == null || chosen == signType) -> "sign"
            keywordType != null && (chosen == null || chosen == keywordType) -> "keyword"
            chosen != null -> "fixed"
            else -> return null
        }
        parts += "type=$mode,${chosen ?: signType ?: keywordType}"
        fields.description.trim().takeIf { it.isNotEmpty() }?.let { parts += "desc=" + it.replace(Regex("[;=]"), " ") }
        val layout = parts.joinToString(";")
        val key = SmsCaptureRules.bankKey(fields.bankName)
        val profile = banks.firstOrNull { SmsCaptureRules.bankKey(it.name) == key }
        val normalized = BankSmsParser.normalize(text)
        val keyword = profile?.keywords?.firstOrNull { normalized.contains(BankSmsParser.normalize(it)) } ?: SmsCaptureRules.displayBank(fields.bankName)
        val defaults = SmsPatternDraft()
        val pattern = SmsPattern(
            id = id, bankName = fields.bankName.trim(), bankKeyword = keyword, typeRule = "auto",
            incomeKeywords = defaults.incomeKeywords, expenseKeywords = defaults.expenseKeywords,
            amountPrefix = amountLabel.ifEmpty { null }, sampleSms = text, createdAt = "امروز",
            extraJson = "{\"$LAYOUT_KEY\":\"" + jsonEscape(layout) + "\"}",
        )
        // الگو باید همان نمونه را با همان مبلغ و نوع بخواند.
        val check = parse(text, pattern) ?: return null
        val expected = digits(fields.amount).toLongOrNull() ?: return null
        if (check.amount != expected && check.amount != expected * 10) return null
        if (chosen != null && check.type != chosen) return null
        return pattern
    }

    private fun keywordType(line: String): String? {
        val inc = incomeWords.containsMatchIn(line)
        val exp = expenseWords.containsMatchIn(line)
        return if (inc == exp) null else if (inc) "income" else "expense"
    }

    // ── خواندن با چیدمان ──────────────────────────────────────────────────────────────────────────────────────────────────

    private class Layout(
        val amount: Pair<Int, String>,
        val balance: Pair<Int, String>?,
        val account: Triple<Int, String, Boolean>?,
        val typeMode: String,
        val type: String?,
        val description: String?,
    )

    private fun jsonEscape(v: String): String = buildString {
        for (c in v) when (c) {
            '"' -> append("\\\"")
            '\\' -> append("\\\\")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
        }
    }

    private val layoutValue = Regex("\"$LAYOUT_KEY\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    /** متن `smsLayout` درون `extraJson` الگو (یا null). */
    fun layoutText(pattern: SmsPattern): String? {
        val m = layoutValue.find(pattern.extraJson ?: return null) ?: return null
        val raw = m.groupValues[1]
        return buildString {
            var i = 0
            while (i < raw.length) {
                val c = raw[i]
                if (c == '\\' && i + 1 < raw.length) {
                    when (val e = raw[i + 1]) {
                        'n' -> append('\n')
                        'r' -> append('\r')
                        't' -> append('\t')
                        'u' -> if (i + 5 < raw.length) { append(raw.substring(i + 2, i + 6).toInt(16).toChar()); i += 4 }
                        else -> append(e)
                    }
                    i += 2
                } else {
                    append(c)
                    i++
                }
            }
        }
    }

    private fun layout(pattern: SmsPattern): Layout? {
        val text = layoutText(pattern) ?: return null
        val parts = text.split(';')
        if (parts.firstOrNull() != VERSION) return null
        val map = parts.drop(1).mapNotNull { p -> p.indexOf('=').takeIf { it > 0 }?.let { p.substring(0, it) to p.substring(it + 1) } }.toMap()
        val amount = map["amount"]?.split(',')?.let { it[0].toIntOrNull()?.let { l -> l to it.getOrElse(1) { "" } } } ?: return null
        val balance = map["balance"]?.split(',')?.let { it[0].toIntOrNull()?.let { l -> l to it.getOrElse(1) { "" } } }
        val account = map["account"]?.split(',')?.let { it[0].toIntOrNull()?.let { l -> Triple(l, it.getOrElse(1) { "" }, it.getOrElse(2) { "" } == "card") } }
        val type = map["type"]?.split(',')
        return Layout(amount, balance, account, type?.getOrNull(0) ?: "sign", type?.getOrNull(1), map["desc"]?.takeIf { it.isNotBlank() })
    }

    private val numberToken = Regex("(?<![\\d/.])([+-]?\\d+[+-]?)(?![\\d/.])")

    /** تاریخ/ساعت سطر با فاصله جایگزین می‌شود تا رقم‌هایش مبلغ شمرده نشوند. */
    private fun withoutDates(line: String): String = dateRule.replace(line) { " ".repeat(it.value.length) }

    private fun valueOn(lines: List<String>, anchor: Pair<Int, String>): String? {
        val (index, label) = anchor
        fun byLabel(line: String): String? =
            if (label.isEmpty()) null else Regex(Regex.escape(label) + "\\s*[:：]?\\s*([+-]?\\d+[+-]?)").find(line)?.groupValues?.get(1)
        val line = lines.getOrNull(index)
        if (line != null) {
            byLabel(line)?.let { return it }
            numberToken.find(withoutDates(line))?.let { return it.groupValues[1] }
        }
        if (label.isNotEmpty()) lines.forEach { l -> byLabel(l)?.let { return it } }
        return null
    }

    private fun readNumber(v: String): Long? {
        if (!Regex("^[+-]?\\d+[+-]?$").matches(v)) return null
        val d = v.trim('+', '-')
        if (d.length > 15) return null
        val n = d.toLongOrNull() ?: return null
        return if (v.startsWith("-") || v.endsWith("-")) -n else n
    }

    /**
     * پیامک [text] با الگوی دارای `smsLayout`؛ الگوی بی آن یا سطری که نخواند ⇒ null (خوانندهٔ پیشین به کار می‌رود).
     */
    fun parse(text: String, pattern: SmsPattern): ParsedSms? {
        val layout = layout(pattern) ?: return null
        val body = BankSmsParser.normalize(text)
        if (otp.containsMatchIn(body)) return null
        val lines = body.split(Regex("\\r?\\n")).map { BankSmsParser.jsTrim(it) }
        val raw = valueOn(lines, layout.amount) ?: return null
        val signed = readNumber(raw) ?: return null
        if (signed == 0L) return null
        val amountLine = lines.getOrNull(layout.amount.first).orEmpty()
        val sign = when {
            raw.startsWith("-") || raw.endsWith("-") -> "expense"
            raw.startsWith("+") || raw.endsWith("+") -> "income"
            else -> null
        }
        val type = when (layout.typeMode) {
            "fixed" -> layout.type
            "keyword" -> keywordType(amountLine) ?: keywordType(body) ?: sign ?: layout.type
            else -> sign ?: keywordType(amountLine) ?: keywordType(body) ?: layout.type
        } ?: return null
        var amount = kotlin.math.abs(signed)
        var balance = layout.balance?.let { valueOn(lines, it) }?.let(::readNumber)
        val unitText = if (Regex("ریال|تومان").containsMatchIn(amountLine)) amountLine else body
        if (unitText.contains("تومان") && !unitText.contains("ریال")) {
            amount *= 10
            if (balance != null) balance *= 10
        }
        var accountNumber: String? = null
        var cardNumber: String? = null
        layout.account?.let { (index, label, card) ->
            val line = lines.getOrNull(index).orEmpty()
            val token = (if (label.isNotEmpty()) Regex(Regex.escape(label) + "\\s*[:：]?\\s*(?:شماره\\s*)?([\\d*][\\d*./-]*\\d)").find(line)?.groupValues?.get(1) else null)
                ?: Regex("([\\d*][\\d*./-]*\\d)").findAll(line).map { it.groupValues[1] }.firstOrNull { t -> t.count { it in '0'..'9' } >= 3 && !t.contains('/') }
            if (token != null) { if (card) cardNumber = token else accountNumber = token }
        }
        val name = pattern.bankName.orEmpty()
        return ParsedSms(
            rawText = text,
            bankName = name,
            type = type,
            amount = amount,
            balance = balance,
            accountNumber = accountNumber,
            cardNumber = cardNumber,
            description = layout.description ?: (name + " - " + (if (type == "income") "واریز" else "برداشت")),
            isCustomPattern = true,
            matchedPatternId = pattern.id,
        )
    }
}
