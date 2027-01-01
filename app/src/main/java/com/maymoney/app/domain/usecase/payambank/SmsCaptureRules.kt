package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.SmsAmountChoice
import com.maymoney.app.domain.model.SmsBankProfile
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.domain.model.SmsSampleBank
import com.maymoney.app.domain.model.TransactionTemplate
import com.maymoney.app.domain.usecase.home.BankCatalog
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * قاعده‌های خالص «دریافت پیامک بانکی با برنامهٔ بسته» (تأیید مالک ۲۰۲۶-۱۲-۳۰ ساعت ۱۲:۳۶–۱۲:۴۳؛ **رفتار تازه، بیرون از هم‌ارزی
 * WebView** — WebView پیامک برنامهٔ بسته را فقط با «دریافت از گوشی» می‌خواند):
 * - **B176** فقط بانکی که کاربر برایش حساب بانکی (گروه `bank`، فعال) تعریف کرده پذیرفته می‌شود ([definedAccounts])؛ تطبیق نام با
 *   [bankKey] (نام کوتاه `BankCatalog.find`: «بانک ملی ایران»/«ملی» ⇒ «ملی»، «بلو»/«بلوبانک» ⇒ «بلوبانک»؛ «سایر بانک‌ها» هیچ).
 * - **B177** حساب پیامک ([resolveAccount]): حسابِ به خاطر سپردهٔ بانک + چهار رقم آخر کارت/حساب پیامک، سپس حساب همان بانک با همان
 *   چهار رقم آخر، سپس حساب به خاطر سپردهٔ بانک، سپس تنها حساب آن بانک؛ وگرنه هیچ (کاربر در فرم انتخاب می‌کند و پس از ثبت سند
 *   همان انتخاب به خاطر سپرده می‌شود).
 * - **B178** اعلان «بانک — برداشت/واریز مبلغ ریال» ([noticeTitle]؛ رقم فارسی و «,» مثل همهٔ مبالغ برنامه، B154) و فرم پیش‌پر
 *   ([prefill]: حساب، مبلغ، نوع، تاریخ و ساعت پیامک و شرح پیامک؛ سرفصل را کاربر انتخاب می‌کند).
 * - **B179** پیامک «نامفهوم» ([looksLikeTransaction]) و آموزش نمونه ([amountChoices]، [teach]) با همان کتابخانهٔ الگوی سفارشی
 *   (`SmsPattern`، `BankSmsParser.parseCustom`).
 */
object SmsCaptureRules {
    const val GENERIC_BANK = "سایر بانک‌ها"
    const val SUSPICIOUS_MAX = 5
    const val SAMPLE_TARGET_PREFIX = "sms-sample:"
    const val INCOME_LABEL = "واریز"
    const val EXPENSE_LABEL = "برداشت"
    const val NOTICE_BODY_PICK = "برای ثبت سند لمس کنید؛ حساب را یک بار انتخاب کنید."
    const val SUSPICIOUS_BODY = "شاید قالب پیامک بانک عوض شده است. یک نمونه را تأیید کنید یا شمارهٔ فرستنده را بگذارید."
    const val ACTION_REGISTER = "ثبت"
    const val ACTION_LATER = "بعداً"
    const val TEACH_PICK = "مبلغ و نوع تراکنش را انتخاب کنید."
    const val TEACH_FAILED = "این نمونه با الگوی ساده خوانده نشد؛ از «الگوهای پیامک» در پیام‌بانک الگو بسازید."
    const val TEACH_SAVED = "الگوی پیامک ذخیره شد ✓"
    const val TEACH_SAVED_ADDED = "الگوی پیامک ذخیره شد و پیامک به پیام‌بانک افزوده شد ✓"
    const val SENDER_SAVED = "شمارهٔ فرستندهٔ بانک ذخیره شد ✓"
    const val SENDER_PICK = "بانک و شمارهٔ فرستنده را وارد کنید."
    private const val MIN_EPOCH_MS = 1_000_000_000_000L
    private const val RECEIVED_ID_PREFIX = "native-sms-"
    private val spaces = Regex("[\\s\u200C]+")
    private val numberToken = Regex("(?<![\\d/:.])\\d{4,15}(?![\\d/:.])")
    private val persianWord = Regex("[\u0621-\u063A\u0641-\u064A\u067E\u0686\u0698\u06A9\u06AF\u06CC]{2,}")
    private val stopWords = setOf(
        "ریال", "تومان", "مبلغ", "مانده", "موجودی", "حساب", "کارت", "بانک", "شماره", "تاریخ", "ساعت", "به", "از", "در", "شما", "عزیز",
        "کاربر", "مشتری", "گرامی", "شد", "است", "با", "را", "که", "این",
    )

    /** کلید تطبیق بانک: نام کوتاه کاتالوگ بانک‌ها یا نام نرمال‌شده؛ خالی، «شتاب» و «سایر بانک‌ها» ⇒ null. */
    fun bankKey(name: String?): String? {
        val trimmed = name?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed == GENERIC_BANK) return null
        // «ویپاد» (کتابخانهٔ پیامک) در کاتالوگ بانک‌ها نیست و جست‌وجوی «شامل» آن را «پاد» می‌خواند.
        BankCatalog.find(trimmed)?.takeIf { !(it.shortName == "پاد" && trimmed.contains("ویپاد")) }
            ?.let { if (it.shortName != "سایر") return norm(it.shortName) }
        val n = norm(trimmed)
        return if (n.isEmpty() || n == "شتاب") null else n
    }

    private fun norm(v: String): String = v.replace('\u064A', '\u06CC').replace('\u0643', '\u06A9').replace(spaces, "")
        .replace("بانک", "").lowercase(Locale.ROOT)

    /** نام نمایشی کوتاه بانک برای اعلان («بلوبانک»، «ملت»). */
    fun displayBank(name: String?): String {
        val trimmed = name?.trim().orEmpty()
        return BankCatalog.find(trimmed)?.shortName?.takeIf { it != "سایر" } ?: trimmed.ifEmpty { BankSmsIngestRules.DEFAULT_BANK }
    }

    /** B176: حساب‌های بانکی فعال کاربر برای بانک [key] (نام بانک حساب، یا اگر نیست نام خود حساب). */
    fun definedAccounts(key: String, accounts: List<BankSmsBankAccount>): List<BankSmsBankAccount> =
        accounts.filter { it.group == "bank" && it.active != false && bankKey(it.bankName ?: it.name) == key }

    /** بانک‌های کاربر که کتابخانهٔ پیامک می‌شناسد (برای گذاشتن شمارهٔ فرستنده). */
    fun sampleBanks(accounts: List<BankSmsBankAccount>, catalog: List<SmsBankProfile> = SmsBankCatalog.banks): List<SmsSampleBank> {
        val keys = accounts.filter { it.group == "bank" && it.active != false }.mapNotNull { bankKey(it.bankName ?: it.name) }.toSet()
        return catalog.mapNotNull { b -> bankKey(b.name)?.takeIf { it in keys }?.let { SmsSampleBank(it, b.name, b.id) } }
            .distinctBy { it.key }
    }

    private fun digits(v: String?): String = BankSmsParser.normalize(v).filter { it in '0'..'9' }

    /** چهار رقم آخر کارت (یا اگر نیست، حساب) پیامک؛ کمتر از چهار رقم ⇒ null. */
    fun tail(cardNumber: String?, accountNumber: String?): String? {
        val card = digits(cardNumber)
        if (card.length >= 4) return card.takeLast(4)
        val account = digits(accountNumber)
        return if (account.length >= 4) account.takeLast(4) else null
    }

    fun bankMemoryKey(bankKey: String): String = "bank:$bankKey"

    fun tailMemoryKey(bankKey: String, tail: String): String = "bank:$bankKey#$tail"

    fun rememberKeys(bankKey: String, tail: String?): List<String> =
        listOfNotNull(bankMemoryKey(bankKey), tail?.let { tailMemoryKey(bankKey, it) })

    /** مرجع پایدار حساب: شناسه (B155: پیوند با شناسه) یا اگر نیست نام. */
    fun ref(id: String?, name: String?): String? = when {
        !id.isNullOrEmpty() -> "id:$id"
        !name.isNullOrEmpty() -> "name:$name"
        else -> null
    }

    /** حساب بانکی فعال با مرجع [ref] (تغییر نام حساب مرجع شناسه را نمی‌شکند). */
    fun findRef(ref: String?, accounts: List<BankSmsBankAccount>): BankSmsBankAccount? {
        if (ref.isNullOrEmpty()) return null
        val banks = accounts.filter { it.group == "bank" && it.active != false }
        return when {
            ref.startsWith("id:") -> banks.firstOrNull { it.id == ref.removePrefix("id:") }
            ref.startsWith("name:") -> banks.filter { it.name == ref.removePrefix("name:") }.singleOrNull()
            else -> null
        }
    }

    /** B177: ترتیب پیدا کردن حساب پیامک (بالا). */
    fun resolveAccount(
        bankKey: String,
        tail: String?,
        accounts: List<BankSmsBankAccount>,
        remembered: (String) -> String?,
    ): BankSmsBankAccount? {
        if (tail != null) {
            findRef(remembered(tailMemoryKey(bankKey, tail)), accounts)?.let { return it }
        }
        val defined = definedAccounts(bankKey, accounts)
        if (tail != null) {
            defined.filter { digits(it.cardNumber).endsWith(tail) || digits(it.accountNumber).endsWith(tail) }.singleOrNull()?.let { return it }
        }
        findRef(remembered(bankMemoryKey(bankKey)), accounts)?.let { return it }
        return defined.singleOrNull()
    }

    /** مبلغ با «,» و رقم فارسی + « ریال» (همان `Numbers.formatMoney(…, "standard")` صفحه‌ها؛ B154). */
    fun money(amount: Long): String {
        val abs = kotlin.math.abs(amount).toString()
        val grouped = abs.reversed().chunked(3).joinToString(",").reversed()
        return JalaliCalendar.toPersianDigits((if (amount < 0) "-" else "") + grouped) + " ریال"
    }

    fun typeLabel(type: String?): String = if (type == "income") INCOME_LABEL else EXPENSE_LABEL

    /** B178: «بلوبانک — برداشت ۱,۲۰۰,۰۰۰ ریال». */
    fun noticeTitle(bankName: String?, type: String?, amount: Long?): String =
        "${displayBank(bankName)} — ${typeLabel(type)} ${money(amount ?: 0L)}"

    fun noticeBody(account: BankSmsBankAccount?): String = account?.name?.takeIf { it.isNotEmpty() }?.let { "حساب: $it" } ?: NOTICE_BODY_PICK

    fun suspiciousTitle(bankName: String?): String = "پیامک ${displayBank(bankName)} خوانده نشد"

    fun sampleTarget(id: String): String = SAMPLE_TARGET_PREFIX + id

    /** B179: متنی که شبیه تراکنش است (دست‌کم ۱۰ نویسه، یک رقم، رمز یکبارمصرف نیست). */
    fun looksLikeTransaction(body: String?): Boolean {
        if (body == null || BankSmsParser.jsTrim(body).length < 10) return false
        if (BankSmsParser.isOtp(body)) return false
        return body.any { it in '0'..'9' || it in '۰'..'۹' || it in '٠'..'٩' }
    }

    /** N31: زمان میلی‌ثانیهٔ پیامک رسیده از شناسهٔ `native-sms-<زمان>` (شناسهٔ صندوق/کهنه ⇒ null). */
    fun receivedMillis(id: String?): Long? {
        val ms = id?.takeIf { it.startsWith(RECEIVED_ID_PREFIX) }?.removePrefix(RECEIVED_ID_PREFIX)?.toLongOrNull() ?: return null
        return ms.takeIf { it >= MIN_EPOCH_MS }
    }

    /**
     * N31 (اصلاح تأییدشدهٔ مالک ۲۰۲۷-۰۱-۰۱): الگوهای کنونی [patterns] (سفارشی دیدنی + داخلی) متن [body] را می‌خوانند و مبلغ ناصفر
     * می‌دهند — همان معیار «پیامک شناخته‌شده» گیرنده (`SmsCaptureUseCase.receive`).
     */
    fun recognized(body: String, sender: String?, patterns: List<SmsPattern>, banks: List<SmsBankProfile>): Boolean {
        if (body.isBlank()) return false
        val parsed = runCatching { BankSmsParser.analyze(body, patterns, sender, banks) }.getOrNull() ?: return false
        return parsed.amount != 0L
    }

    /** N31: برچسب «۱۴۰۵/۱۰/۱۰ · ۲۱:۴۷» آخرین پیامک بانک (رقم فارسی، منطقهٔ زمانی گوشی). */
    fun latestLabel(timestamp: Long?, receivedAt: String?, zone: ZoneId): String {
        if (timestamp == null || timestamp < MIN_EPOCH_MS) return receivedAt.orEmpty()
        val t = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalTime()
        val time = com.maymoney.app.domain.JalaliCalendar.toPersianDigits("%02d:%02d".format(Locale.ROOT, t.hour, t.minute))
        val date = BankSmsIngestRules.receivedAt(timestamp, zone).split('/').let { p ->
            if (p.size == 3) p[0] + "/" + p[1].padStart(2, '۰') + "/" + p[2].padStart(2, '۰') else p.joinToString("/")
        }
        return "$date · $time"
    }

    /** ساعت «HH:mm:ss» پیامک رسیده از شناسهٔ `native-sms-<زمان میلی‌ثانیه>`؛ شناسهٔ صندوق (`_id` کوچک) ⇒ null. */
    fun timeFromId(id: String?, zone: ZoneId): String? {
        val ms = id?.takeIf { it.startsWith(RECEIVED_ID_PREFIX) }?.removePrefix(RECEIVED_ID_PREFIX)?.toLongOrNull() ?: return null
        if (ms < MIN_EPOCH_MS) return null
        val t = Instant.ofEpochMilli(ms).atZone(zone).toLocalTime()
        return "%02d:%02d:%02d".format(Locale.ROOT, t.hour, t.minute, t.second)
    }

    /** تاریخ شمسی `yyyy/MM/dd` از «تاریخ دریافت» پیامک (`۱۴۰۵/۱۰/۹`)؛ «امروز» یا نامعتبر ⇒ null (تاریخ پیش‌فرض فرم). */
    fun dateFromReceived(receivedAt: String?): String? = JalaliCalendar.parse(receivedAt)?.toStorageString()

    /** B178: فرم سند تازهٔ پیامک [record] با حساب [account] (null ⇒ ردیف دوم خالی، مثل B174). */
    fun prefill(record: BankSmsRecord, account: BankSmsBankAccount?, zone: ZoneId): BankSmsRegistration.Open {
        val type = if (record.type == "income") "income" else "expense"
        val template = TransactionTemplate(
            type = type, amount = BankSmsWriteRules.prefillAmount(record.amountText), to = "", from = account?.name.orEmpty(),
            description = record.description?.trim().orEmpty(), name = "",
            date = dateFromReceived(record.receivedAt), time = timeFromId(record.key, zone), fromId = account?.id,
        )
        return BankSmsRegistration.Open(type, template, record.key, record.position, "")
    }

    /** شمارهٔ فرستنده بی فاصله و با حروف کوچک (مثل `identify`). */
    fun normalizeSender(sender: String?): String = BankSmsParser.normalize(sender).replace(spaces, "").lowercase(Locale.ROOT)

    /** B179: عددهای چهار رقمی به بالا در متن نرمال‌شده (نه بخشی از تاریخ/ساعت)، یکتا، به ترتیب متن. */
    fun amountChoices(body: String?): List<SmsAmountChoice> =
        numberToken.findAll(BankSmsParser.normalize(body)).mapNotNull { m -> m.value.toLongOrNull()?.takeIf { it > 0 }?.let { SmsAmountChoice(m.value, it) } }
            .distinctBy { it.value }.take(8).toList()

    private fun keywordList(text: String): List<String> = text.split(',').map { BankSmsParser.normalize(it) }.filter { it.isNotEmpty() }

    /**
     * B179: الگوی سفارشی از نمونهٔ تأییدشده: پیشوند مبلغ = واژهٔ پیش از عدد انتخابی در همان سطر (نبود ⇒ «مبلغ»)، نوع خودکار با
     * واژه‌های پیش‌فرض فرم الگو؛ اگر نوع نمونه درست درنیامد، یکی از واژه‌های خود نمونه به واژه‌های همان نوع افزوده می‌شود. الگو
     * فقط وقتی برگردانده می‌شود که `parseCustom` همان مبلغ و نوع را از نمونه بخواند؛ وگرنه null.
     */
    fun teach(
        body: String,
        bankName: String,
        choice: SmsAmountChoice,
        type: String,
        id: String,
        catalog: List<SmsBankProfile> = SmsBankCatalog.banks,
    ): SmsPattern? {
        val text = BankSmsParser.normalize(body)
        val line = text.split(Regex("\\r?\\n")).firstOrNull { Regex("(?<!\\d)${choice.raw}(?!\\d)").containsMatchIn(it) } ?: return null
        val before = line.substring(0, Regex("(?<!\\d)${choice.raw}(?!\\d)").find(line)!!.range.first)
            .trimEnd(' ', ':', '：', '\t', '+', '-')
        val prefix = before.split(spaces).lastOrNull()?.takeIf { w -> w.length >= 2 && w.none { it in '0'..'9' } } ?: "مبلغ"
        val defaults = SmsPatternDraft()
        val key = bankKey(bankName)
        val keyword = catalog.firstOrNull { bankKey(it.name) == key }?.keywords?.firstOrNull { text.contains(BankSmsParser.normalize(it)) }
            ?: displayBank(bankName)
        val base = SmsPattern(
            id = id, bankName = bankName, bankKeyword = keyword, typeRule = "auto", incomeKeywords = defaults.incomeKeywords,
            expenseKeywords = defaults.expenseKeywords, amountPrefix = prefix, sampleSms = body, createdAt = "امروز",
        )
        fun ok(p: SmsPattern): Boolean {
            val r = BankSmsParser.parseCustom(body, p) ?: return false
            return r.type == type && (r.amount == choice.value || r.amount == choice.value * 10)
        }
        if (ok(base)) return base
        val income = type == "income"
        val chosen = keywordList(if (income) defaults.incomeKeywords else defaults.expenseKeywords)
        val other = keywordList(if (income) defaults.expenseKeywords else defaults.incomeKeywords).filterNot { text.contains(it) }
        // واژه‌های نامزد: اول پس از عدد در همان سطر، سپس پیش از آن، سپس بقیهٔ متن؛ بی واژه‌های عمومی و نام/کلمهٔ بانک.
        val bankWords = catalog.firstOrNull { bankKey(it.name) == key }?.keywords.orEmpty().map { BankSmsParser.normalize(it) }.toSet() +
            displayBank(bankName)
        val at = Regex("(?<!\\d)${choice.raw}(?!\\d)").find(line)!!.range
        val ordered = listOf(line.substring(at.last + 1), line.substring(0, at.first), text)
        val words = ordered.flatMap { part -> persianWord.findAll(part).map { it.value }.toList() }
            .filter { it != prefix && it !in stopWords && it !in bankWords }.distinct()
        for (word in listOf<String?>(null) + words) {
            val mine = (chosen + listOfNotNull(word)).distinct().joinToString(", ")
            val theirs = other.joinToString(", ")
            val p = base.copy(
                incomeKeywords = if (income) mine else theirs,
                expenseKeywords = if (income) theirs else mine,
            )
            if (ok(p)) return p
        }
        return null
    }
}
