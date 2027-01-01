package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.SmsIgnoreState
import com.maymoney.app.domain.model.SmsQuickProfile
import com.maymoney.app.domain.model.SmsSkipReason

/**
 * B233 (۲۰۲۷-۰۱-۰۱؛ رفتار تازه): تصمیم «اعلان اول» گیرندهٔ پیامک **فقط از حافظه** — متن پیامک (بخش‌های PDU)، کتابخانهٔ بانک‌ها و
 * [SmsQuickProfile] (فایل کوچک، بی Room/شبکه/ابر). همان ترتیب قاعده‌های `SmsCaptureUseCase.receive`: «پیامک‌ها» روشن، بانک شناخته، حساب
 * تعریف‌شده، نه «نادیده»، شبیه تراکنش، «اعلان‌ها» روشن. مبلغ/نوع با کتابخانهٔ پردازشگر (بی الگوهای سفارشی) برای عنوان اعلان اول؛ اعلان
 * کامل پس از پردازش پایگاه همان اعلان را بی‌صدا جایگزین می‌کند.
 */
object SmsQuickRules {
    sealed interface Decision {
        val bank: String?
        val parsed: Boolean

        /** اعلان اول همین حالا. */
        data class Notify(override val bank: String, val title: String, override val parsed: Boolean) : Decision

        /** خلاصه می‌گوید اعلان نمی‌گیرد ([reason])؛ پردازش پایگاه همچنان انجام می‌شود (ذخیره/نامفهوم/خلاصهٔ کهنه). */
        data class Silent(override val bank: String?, override val parsed: Boolean, val reason: SmsSkipReason) : Decision

        /** خلاصه هنوز نیست (پیش از نخستین باز شدن برنامهٔ تازه): فقط [bank] از کتابخانه برای اعلان سادهٔ مهلت (B218). */
        data class Unknown(override val bank: String?, override val parsed: Boolean, val transactionLike: Boolean) : Decision
    }

    fun decide(sender: String?, body: String, profile: SmsQuickProfile?): Decision {
        val banks = SmsBankCatalog.withSenders(profile?.senders.orEmpty())
        val parsed = runCatching { BankSmsParser.analyze(body, emptyList(), sender, banks) }.getOrNull()
        val identified = runCatching { BankSmsParser.identify(body, sender, banks) }.getOrNull()
        val bankName = parsed?.bankName?.takeIf { SmsCaptureRules.bankKey(it) != null } ?: identified?.name
        val key = SmsCaptureRules.bankKey(bankName)
        val amountOk = parsed != null && parsed.amount != 0L
        val known = bankName?.takeIf { key != null }
        val transactionLike = amountOk || SmsCaptureRules.looksLikeTransaction(body)
        if (profile == null) return Decision.Unknown(known, amountOk, transactionLike)
        if (!profile.smsOn) return Decision.Silent(known, amountOk, SmsSkipReason.SETTING_OFF)
        if (key == null || known == null) return Decision.Silent(null, amountOk, SmsSkipReason.NOT_BANK)
        if (key !in profile.banks) return Decision.Silent(known, amountOk, SmsSkipReason.NO_ACCOUNT)
        val ignore = SmsIgnoreState(profile.ignoredSuffixes, profile.ignoredBanks)
        if (SmsAccountLearning.isIgnored(key, SmsAccountLearning.suffix(body, parsed), ignore)) return Decision.Silent(known, amountOk, SmsSkipReason.IGNORED)
        if (!transactionLike) return Decision.Silent(known, amountOk, SmsSkipReason.NOT_TRANSACTION)
        if (!profile.notificationsOn) return Decision.Silent(known, amountOk, SmsSkipReason.NOTIFICATIONS_OFF)
        val title = if (amountOk && parsed != null) SmsCaptureRules.noticeTitle(known, parsed.type, parsed.amount) else SmsInboxScanRules.fallbackTitle(known)
        return Decision.Notify(known, title, amountOk)
    }

    // ── فایل خلاصه: چند سطر `نام=مقدار`؛ فهرست‌ها با TAB، جفت‌های فرستنده با U+001F ─────────────────────────────────────────

    private const val VERSION = "1"
    private const val LIST = '\t'
    private const val PAIR = '\u001F'

    private fun clean(v: String): String = v.replace('\n', ' ').replace('\r', ' ').replace(LIST, ' ').replace(PAIR, ' ')

    fun encode(p: SmsQuickProfile): String = buildString {
        append("v=").append(VERSION).append('\n')
        append("at=").append(p.savedAt).append('\n')
        append("sms=").append(if (p.smsOn) 1 else 0).append('\n')
        append("notif=").append(if (p.notificationsOn) 1 else 0).append('\n')
        append("banks=").append(p.banks.sorted().joinToString(LIST.toString()) { clean(it) }).append('\n')
        append("ignoredBanks=").append(p.ignoredBanks.sorted().joinToString(LIST.toString()) { clean(it) }).append('\n')
        append("ignoredSuffixes=").append(p.ignoredSuffixes.sorted().joinToString(LIST.toString()) { clean(it) }).append('\n')
        append("senders=").append(p.senders.entries.sortedBy { it.key }.joinToString(LIST.toString()) { clean(it.key) + PAIR + clean(it.value) }).append('\n')
    }

    /** متن نامعتبر/نسخهٔ دیگر ⇒ null (گیرنده مثل «خلاصه نیست» رفتار می‌کند). */
    fun decode(text: String?): SmsQuickProfile? {
        if (text.isNullOrBlank()) return null
        val map = text.split('\n').mapNotNull { line ->
            val i = line.indexOf('=')
            if (i <= 0) null else line.substring(0, i) to line.substring(i + 1)
        }.toMap()
        if (map["v"] != VERSION) return null
        val sms = map["sms"] ?: return null
        val notif = map["notif"] ?: return null
        fun list(k: String): Set<String> = map[k].orEmpty().split(LIST).filter { it.isNotEmpty() }.toSet()
        val senders = map["senders"].orEmpty().split(LIST).mapNotNull { e ->
            val j = e.indexOf(PAIR)
            if (j <= 0) null else e.substring(0, j) to e.substring(j + 1)
        }.toMap()
        return SmsQuickProfile(
            smsOn = sms == "1",
            notificationsOn = notif == "1",
            banks = list("banks"),
            ignoredBanks = list("ignoredBanks"),
            ignoredSuffixes = list("ignoredSuffixes"),
            senders = senders,
            savedAt = map["at"]?.toLongOrNull() ?: 0L,
        )
    }
}
