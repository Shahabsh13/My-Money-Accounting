package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsAccountMatch
import com.maymoney.app.domain.model.SmsIgnoreState
import com.maymoney.app.domain.model.SmsLearnedAccount

/**
 * N29 — یادگیری حساب پیامک (تأیید مالک ۲۰۲۶-۱۲-۳۱؛ رفتار تازه، بیرون از هم‌ارزی WebView). قاعده‌های خالص:
 *
 * - **پسوند** ([suffix]): ارقام شمارهٔ حساب/کارت که در خود پیامک دیده می‌شود («حساب:45004» ⇒ `45004`، «کارت 6037****1234» ⇒ `1234`،
 *   «سپرده: ۸۰۸۰»، «واریز به:700814110204»، یا سطر تنهای شماره مثل «30101540968603» / «838/000115456» / «232.800.1442198.1»). کارت
 *   پوشانده‌شده (`*`) ⇒ آخرین گروه رقم؛ وگرنه همهٔ ارقام. بیش از [MAX_SUFFIX] رقم ⇒ همان تعداد رقم آخر. کمتر از [MIN_SUFFIX] ⇒ null.
 *   تاریخ/ساعت هرگز پسوند نیست.
 * - **تطبیق** ([match]) به ترتیب: بانک یا «بانک#پسوند» نادیده ⇒ [SmsAccountMatch.Ignored]؛ پسوند آموخته‌شده؛ حساب به خاطر سپردهٔ B177
 *   برای چهار رقم آخر (سازگاری با پیش)؛ تنها حساب همان بانک که شمارهٔ کارت/حسابش به پسوند ختم می‌شود؛ تنها حساب آن بانک؛ بی پسوند:
 *   حساب به خاطر سپردهٔ بانک، سپس قاعدهٔ ۱۰ ([BankSmsPageRules.matchAccount])؛ وگرنه بیش از یک حساب ⇒ [SmsAccountMatch.Ambiguous]
 *   (تراشهٔ «کدوم حساب؟»). این قاعده برای بانک‌های چندحسابی جای قاعدهٔ ۱۰ را می‌گیرد (دستور مالک: «وقتی بانک پیامک با بیش از یک
 *   حساب می‌خورد بپرس»).
 */
object SmsAccountLearning {
    const val MIN_SUFFIX = 3
    const val MAX_SUFFIX = 6
    const val CHIP_PREFIX = "کدوم حساب؟"
    const val TOAST_LEARNED = "از این به بعد پیامک‌های …%s همین حساب ثبت می‌شوند ✓"
    const val TOAST_IGNORED_SUFFIX = "پیامک‌های …%s دیگر نشان داده نمی‌شوند."
    const val TOAST_IGNORED_BANK = "همهٔ پیامک‌های %s دیگر نشان داده نمی‌شوند."
    const val TOAST_FORGOT = "حساب آموخته‌شدهٔ …%s فراموش شد."

    private const val WS = "[\\s\u00A0\u200C]"
    private val labelRule = Regex(
        "(?:سپرده|کارت|حساب|واریز$WS*به|انتقال$WS*به|برداشت$WS*از)$WS*[:：]?$WS*([\\d*][\\d*./-]*)",
    )
    private val accountLine = Regex("^[\\d*./ -]{8,}$")
    private val dateShape = Regex("^\\d{2,4}[/.\\-]\\d{1,2}[/.\\-]\\d{1,4}$")

    /** «کدوم حساب؟ (…45004)» یا بی پسوند «کدوم حساب؟». */
    fun chipLabel(suffix: String?): String = if (suffix.isNullOrEmpty()) CHIP_PREFIX else "$CHIP_PREFIX (…${fa(suffix)})"

    /** «…۴۵۰۰۴» برای متن‌ها. */
    fun suffixLabel(suffix: String): String = "…" + fa(suffix)

    private fun fa(v: String): String = buildString { v.forEach { c -> append(if (c in '0'..'9') '۰' + (c - '0') else c) } }

    fun ignoreKey(bankKey: String, suffix: String): String = "$bankKey#$suffix"

    /** پسوند پیامک [raw]؛ [parsed] (اگر هست) اول شمارهٔ حساب و سپس کارتِ خواندهٔ پردازشگر را می‌دهد. */
    fun suffix(raw: String?, parsed: ParsedSms? = null): String? {
        listOfNotNull(parsed?.accountNumber, parsed?.cardNumber).forEach { token -> suffixOf(token)?.let { return it } }
        val body = BankSmsParser.normalize(raw)
        if (body.isEmpty()) return null
        labelRule.findAll(body).forEach { m ->
            // «مانده حساب: …» شمارهٔ حساب نیست.
            val before = body.substring(0, m.range.first).trimEnd()
            if (before.endsWith("مانده") || before.endsWith("موجودی")) return@forEach
            suffixOf(m.groupValues[1])?.let { return it }
        }
        body.split(Regex("\\r?\\n")).map { it.trim().trim('*').trim() }.forEach { line ->
            if (line.isEmpty() || !accountLine.matches(line) || dateShape.matches(line.replace(" ", ""))) return@forEach
            if (line.count { it in '0'..'9' } < 8) return@forEach
            if (line.startsWith("+") || line.startsWith("-") || line.endsWith("+") || line.endsWith("-")) return@forEach
            suffixOf(line)?.let { return it }
        }
        return null
    }

    /** ارقام قابل نمایش یک شمارهٔ حساب/کارت (بالا). */
    fun suffixOf(token: String?): String? {
        val t = BankSmsParser.normalize(token)
        if (t.isEmpty()) return null
        val digits = if (t.contains('*')) Regex("\\d+").findAll(t).lastOrNull()?.value.orEmpty() else t.filter { it in '0'..'9' }
        if (digits.length < MIN_SUFFIX) return null
        if (dateShape.matches(t)) return null
        return digits.takeLast(MAX_SUFFIX)
    }

    private fun digits(v: String?): String = BankSmsParser.normalize(v).filter { it in '0'..'9' }

    /** حساب‌هایی از [candidates] که شمارهٔ کارت یا حسابشان به [suffix] ختم می‌شود. */
    fun byNumber(suffix: String, candidates: List<BankSmsBankAccount>): List<BankSmsBankAccount> =
        candidates.filter { digits(it.cardNumber).endsWith(suffix) || digits(it.accountNumber).endsWith(suffix) }

    fun isIgnored(bankKey: String?, suffix: String?, ignore: SmsIgnoreState): Boolean {
        if (bankKey == null) return false
        if (bankKey in ignore.banks) return true
        return suffix != null && ignoreKey(bankKey, suffix) in ignore.suffixes
    }

    /** ترتیب تطبیق (بالا). [legacyTail] چهار رقم آخر قدیمی B177 (`SmsCaptureRules.tail`). */
    fun match(
        bankName: String?,
        suffix: String?,
        legacyTail: String?,
        accounts: List<BankSmsBankAccount>,
        learned: List<SmsLearnedAccount>,
        ignore: SmsIgnoreState,
        remembered: (String) -> String?,
    ): SmsAccountMatch {
        val key = SmsCaptureRules.bankKey(bankName)
            ?: return BankSmsPageRules.matchAccount(bankName, accounts)?.let { SmsAccountMatch.Resolved(it) } ?: SmsAccountMatch.None
        if (isIgnored(key, suffix, ignore)) return SmsAccountMatch.Ignored
        if (suffix != null) {
            learned.firstOrNull { it.bankKey == key && it.suffix == suffix }?.let { l ->
                SmsCaptureRules.findRef(l.ref, accounts)?.let { return SmsAccountMatch.Resolved(it, learned = true) }
            }
        }
        if (legacyTail != null) {
            SmsCaptureRules.findRef(remembered(SmsCaptureRules.tailMemoryKey(key, legacyTail)), accounts)?.let { return SmsAccountMatch.Resolved(it) }
        }
        val defined = SmsCaptureRules.definedAccounts(key, accounts)
        if (suffix != null) byNumber(suffix, defined).singleOrNull()?.let { return SmsAccountMatch.Resolved(it) }
        if (defined.size == 1) return SmsAccountMatch.Resolved(defined[0])
        if (defined.isEmpty()) {
            return BankSmsPageRules.matchAccount(bankName, accounts)?.let { SmsAccountMatch.Resolved(it) } ?: SmsAccountMatch.None
        }
        if (suffix == null) {
            SmsCaptureRules.findRef(remembered(SmsCaptureRules.bankMemoryKey(key)), accounts)?.let { return SmsAccountMatch.Resolved(it) }
        }
        return SmsAccountMatch.Ambiguous(key, suffix, defined)
    }

    /** آموخته‌ها با «بانک#پسوند» یکتا؛ آموختهٔ تازه جای پیشین همان جفت را می‌گیرد. */
    fun learn(list: List<SmsLearnedAccount>, item: SmsLearnedAccount): List<SmsLearnedAccount> =
        listOf(item) + list.filterNot { it.bankKey == item.bankKey && it.suffix == item.suffix }
}
