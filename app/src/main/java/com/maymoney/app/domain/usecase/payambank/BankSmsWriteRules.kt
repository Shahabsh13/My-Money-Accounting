package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.BankSmsBankAccount
import com.maymoney.app.domain.model.BankSmsRecord
import com.maymoney.app.domain.model.BankSmsRegistration
import com.maymoney.app.domain.model.BankSmsWrite
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.ParsedSms
import com.maymoney.app.domain.model.SmsPattern
import com.maymoney.app.domain.model.SmsPatternDraft
import com.maymoney.app.domain.model.SmsPatternWrite
import com.maymoney.app.domain.model.TransactionTemplate
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * قواعد خالص نوشتن‌های «پیامبانک هوشمند» (دست‌گیره‌های `zq` در `067-inline.js`): `ne` نوع، `F` وضعیت، `le` حذف، `Pe` پاک‌سازی،
 * «بارگذاری پیامک‌های تستی شتاب» (`ou`)، `xe` ثبت (فرم با `J(type, {amount, from: حساب})`، `isRegistered` پس از ثبت در `Fe`)،
 * `Ce` افزودن پیامک تحلیل‌شده، `ge`/`Ae` الگوی سفارشی و `A` ساخت الگو از پیامک ناشناخته. متن پیام‌ها همان WebView است.
 * صندوق همیشه با ترتیب تازهٔ `position` (۰…n−۱) برگردانده می‌شود.
 *
 * اصلاح‌های فقط Native (WebView دست نخورده؛ ممیزی «فاز C — C-4b»):
 * - **B87:** WebView «بارگذاری پیامک‌های تستی شتاب» را با `ae(ou())` اجرا می‌کند، ولی 009 صندوق را همیشه ذخیره‌شده نگه می‌دارد،
 *   پس `ou()` همان صندوق فعلی را برمی‌گرداند: هیچ نمونه‌ای افزوده نمی‌شود و پیام «… با موفقیت بازنشانی شدند» دروغ است. Native سه
 *   نمونهٔ `ou()` را که در صندوق نیستند (نه شناسه نه متن) به ابتدای صندوق می‌افزاید و پیامک‌های کاربر را نگه می‌دارد.
 * - **B88:** `ne`/`F` همهٔ پیامک‌های هم‌شناسه یا هم‌متن را تغییر می‌دهند (پیامک‌های بی‌شناسه همه با هم، چون `undefined ===
 *   undefined`) و `le` پیامک بی‌شناسه را اصلاً حذف نمی‌کند؛ Native فقط پیامک لمس‌شده (جایگاه آن) را تغییر/حذف می‌کند (`Fe` هم
 *   فقط همان پیامک ثبت‌شده را علامت می‌زند؛ حذف الگو هم فقط الگوی لمس‌شده).
 * - **B89:** `ge` پیامک نمونهٔ الگو را بی بررسی تکرار به صندوق می‌افزاید (`Ce` تکرار هم‌متن را رد می‌کند)؛ Native هم‌متن موجود را
 *   دوباره نمی‌افزاید.
 * - حساب منطبق ثبت با تصمیم صاحب پروژه (سؤال ۱۰): [BankSmsPageRules.matchAccount] (`bankName` برابر ترجیح دارد، تساوی ⇒ هیچ).
 * - مبلغ غیرعددی (قاعدهٔ مالک) فرم را با مبلغ خالی (۰) باز می‌کند؛ مبلغ اعشاری گرد می‌شود (WebView `String(amount)` را می‌گذاشت).
 */
object BankSmsWriteRules {
    const val TOAST_INCOME = "نوع تراکنش پیامک به «واریز» تغییر یافت."
    const val TOAST_EXPENSE = "نوع تراکنش پیامک به «پرداخت» تغییر یافت."
    const val TOAST_PENDING = "وضعیت پیامک به «در انتظار ثبت» تغییر کرد."
    const val TOAST_REGISTERED = "پیامک به عنوان «ثبت شده» علامت‌گذاری شد."
    const val TOAST_DELETED = "پیامک از صندوق حذف شد."
    const val TOAST_CLEARED = "صندوق پیامبانک خالی شد."
    const val TOAST_SAMPLES = "پیامک‌های نمونه بانکی با موفقیت بازنشانی شدند."
    const val TOAST_NO_ACCOUNT = "حساب مرتبط و یکتا پیدا نشد؛ ابتدا حساب بانکی درست را در بخش حساب‌ها تعریف کنید."
    const val TOAST_ADDED = "پیامک به صندوق پیامبانک اضافه شد."
    const val TOAST_DUPLICATE = "این پیامک قبلاً در صندوق پیامبانک ذخیره شده است."
    const val TOAST_PATTERN_MISSING = "لطفاً نام بانک و کلمه کلیدی را وارد کنید."
    const val TOAST_PATTERN_DELETED = "الگوی سفارشی حذف شد."
    const val TOAST_PATTERN_FROM_SMS = "متن پیامک در فرم الگوی جدید بارگذاری شد. لطفاً نام بانک و کلمات کلیدی را مشخص کنید."
    const val CLEAR_CONFIRM = "آیا از پاک‌سازی تمام پیامک‌های صندوق پیامبانک اطمینان دارید؟"

    fun registerToast(bankName: String?) = "مبلغ پیامک ${bankName.orEmpty()} در فرم ثبت سند آماده شد."

    /** N31: الگو از بخش‌های فرم ساخته نشد (بانک انتخاب نشده یا مبلغ در متن پیامک نیست). */
    const val TOAST_PATTERN_UNREADABLE = "الگو ساخته نشد؛ بانک را انتخاب کنید و مبلغ را همان‌طور که در پیامک آمده وارد کنید."

    fun patternSavedToast(bankName: String) = "الگوی پیامک «$bankName» با موفقیت ذخیره شد."

    /** شناسهٔ پیام برای تطبیق (`id || rawText`)، مثل `BankSmsPageMapper.record`. */
    fun key(sms: BankSms): String =
        sms.id?.takeIf { it.text.isNotEmpty() && !(it.isNumber && it.text.toDoubleOrNull() == 0.0) }?.text ?: sms.rawText.orEmpty()

    private fun renumber(list: List<BankSms>): List<BankSms> = list.mapIndexed { i, s -> if (s.position == i) s else s.copy(position = i) }

    /** `ne(R, type)` فقط روی پیامک [position] (B88). */
    fun setType(inbox: List<BankSms>, position: Int, type: String): BankSmsWrite {
        if (position !in inbox.indices) return BankSmsWrite(null, null)
        val out = inbox.toMutableList().also { it[position] = it[position].copy(type = type) }
        return BankSmsWrite(renumber(out), if (type == "income") TOAST_INCOME else TOAST_EXPENSE)
    }

    /** `F(R)`: وارونه کردن `isRegistered` فقط پیامک [position] (B88)؛ پیام از وضعیت پیشین. */
    fun toggleStatus(inbox: List<BankSms>, position: Int, registered: Boolean): BankSmsWrite {
        if (position !in inbox.indices) return BankSmsWrite(null, null)
        val out = inbox.toMutableList().also { it[position] = it[position].copy(isRegistered = !registered) }
        return BankSmsWrite(renumber(out), if (registered) TOAST_PENDING else TOAST_REGISTERED)
    }

    /** `le(id)`: حذف فقط پیامک [position]، با یا بی شناسه (B88). */
    fun delete(inbox: List<BankSms>, position: Int): BankSmsWrite {
        if (position !in inbox.indices) return BankSmsWrite(null, null)
        return BankSmsWrite(renumber(inbox.filterIndexed { i, _ -> i != position }), TOAST_DELETED)
    }

    /** `Pe` پس از «بله» پنجرهٔ تأیید 004. */
    fun clear(): BankSmsWrite = BankSmsWrite(emptyList(), TOAST_CLEARED)

    /** سه پیامک نمونهٔ `ou()` وقتی صندوق ذخیره نشده بود. */
    val samples: List<BankSms> = listOf(
        sample(0, "sms-sample-1", "بانک ملت\nبرداشت از حساب: ۴۹۲۱\nمبلغ: ۱,۴۵۰,۰۰۰ ریال\nمانده: ۲۵,۸۰۰,۰۰۰ ریال\nبابت: خرید هایپرمارکت",
            "expense", 1_450_000, "بانک ملت", 25_800_000, "۴۹۲۱", "خرید هایپرمارکت", "امروز ۱۰:۲۵", false, null),
        sample(1, "sms-sample-2", "بانک ملی ایران\nواریز به حساب: ۶۰۳۷\nمبلغ: ۶۵,۰۰۰,۰۰۰ ریال\nمانده: ۸۴,۰۰۰,۰۰۰ ریال\nبابت: تسویه پروژه طراحی",
            "income", 65_000_000, "بانک ملی", 84_000_000, "۶۰۳۷", "تسویه پروژه طراحی", "دیروز ۱۷:۴۰", false, null),
        sample(2, "sms-sample-3", "بلوبانک سامان\nانتقال کارت به کارت\nمبلغ: ۳,۲۰۰,۰۰۰ ریال\nمانده: ۱۵,۱۰۰,۰۰۰ ریال",
            "expense", 3_200_000, "بلوبانک", 15_100_000, null, "انتقال کارت به کارت بلوبانک", "۳ روز پیش ۱۲:۱۵", true, LegacyId("104", true)),
    )

    private fun sample(
        position: Int, id: String, raw: String, type: String, amount: Long, bank: String, balance: Long, account: String?,
        description: String, received: String, registered: Boolean, doc: LegacyId?,
    ) = BankSms(position, LegacyId(id, false), raw, type, amount, bank, balance, account, description, received, null, registered, doc, null)

    /** «بارگذاری پیامک‌های تستی شتاب» (B87): نمونه‌های غایب (نه شناسه نه متن تکراری) به ابتدای صندوق. */
    fun loadSamples(inbox: List<BankSms>): BankSmsWrite {
        val ids = inbox.mapNotNull { it.id?.text }.toSet()
        val texts = inbox.mapNotNull { it.rawText }.toSet()
        val missing = samples.filter { it.id?.text !in ids && it.rawText !in texts }
        if (missing.isEmpty()) return BankSmsWrite(null, TOAST_SAMPLES)
        return BankSmsWrite(renumber(missing + inbox), TOAST_SAMPLES)
    }

    /** مبلغ پیش‌پر فرم (`se.amount ? String(se.amount) : ""`)؛ غیرعددی ⇒ خالی (قاعدهٔ مالک)، اعشاری گرد، قدرمطلق. */
    fun prefillAmount(amountText: String?): String {
        val clean = amountText?.trim().orEmpty()
        val number = runCatching { BigDecimal(clean) }.getOrNull() ?: return ""
        val whole = number.abs().setScale(0, RoundingMode.HALF_UP)
        return if (whole.signum() == 0) "" else whole.toPlainString()
    }

    /**
     * `xe(R)`: حساب منطبق یکتا (قاعدهٔ ۱۰) ⇒ فرم نوع پیامک (بی‌نوع ⇒ `expense` مثل پیش‌فرض `J`) با مبلغ و ردیف دوم = آن حساب؛
     * وگرنه پیام و بی‌فرم.
     */
    fun register(
        record: BankSmsRecord,
        accounts: List<BankSmsBankAccount>,
        position: Int = record.position,
        /** N29: حساب از تطبیق پیامک (آموخته/انتخاب برگهٔ «کدوم حساب؟»)؛ null ⇒ قاعدهٔ ۱۰. */
        chosen: BankSmsBankAccount? = null,
    ): BankSmsRegistration {
        val account = chosen ?: BankSmsPageRules.matchAccount(record.bankName, accounts)
            ?: return BankSmsRegistration.NoAccount(TOAST_NO_ACCOUNT)
        val type = record.type ?: "expense"
        val template = TransactionTemplate(
            type = type, amount = prefillAmount(record.amountText), to = "", from = account.name.orEmpty(), description = "", name = "",
            fromId = account.id,
        )
        return BankSmsRegistration.Open(type, template, record.key, position, registerToast(record.bankName))
    }

    /** `Fe` پس از ثبت موفق سند تازه: فقط پیامک [position] اگر کلیدش [key] است، وگرنه نخستین پیامک با آن کلید (B88). */
    fun markRegistered(inbox: List<BankSms>, position: Int, key: String): List<BankSms>? {
        val index = if (position in inbox.indices && key(inbox[position]) == key) position else inbox.indexOfFirst { key(it) == key }
        if (index < 0 || inbox[index].isRegistered == true) return null
        return renumber(inbox.toMutableList().also { it[index] = it[index].copy(isRegistered = true) })
    }

    /** پیامک تحلیل‌شده به‌صورت قلم صندوق (`result`: شناسهٔ `sms-<زمان>-<۶ نویسه>`، «امروز»، ثبت‌نشده). */
    fun toSms(parsed: ParsedSms, id: String): BankSms {
        val extra = buildString {
            append("{\"isCustomPattern\":").append(parsed.isCustomPattern)
            parsed.matchedPatternId?.let { append(",\"matchedPatternId\":").append(jsonString(it)) }
            parsed.cardNumber?.let { append(",\"cardNumber\":").append(jsonString(it)) }
            append('}')
        }
        return BankSms(
            position = 0, id = LegacyId(id, false), rawText = parsed.rawText, type = parsed.type, amount = parsed.amount,
            bankName = parsed.bankName, balance = parsed.balance, accountNumber = parsed.accountNumber, description = parsed.description,
            receivedAt = "امروز", date = null, isRegistered = false, registeredDocNumber = null, extraJson = extra,
        )
    }

    private fun jsonString(v: String): String = buildString {
        append('"')
        v.forEach { c ->
            when {
                c == '"' -> append("\\\"")
                c == '\\' -> append("\\\\")
                c < ' ' -> append(String.format("\\u%04x", c.code))
                else -> append(c)
            }
        }
        append('"')
    }

    /** `Ce`: پیامک تحلیل‌شده به ابتدای صندوق مگر هم‌متن آن باشد. */
    fun add(inbox: List<BankSms>, sms: BankSms): BankSmsWrite {
        if (inbox.any { it.rawText == sms.rawText }) return BankSmsWrite(null, TOAST_DUPLICATE)
        return BankSmsWrite(renumber(listOf(sms) + inbox), TOAST_ADDED)
    }

    /** `vk()`: الگوهای ذخیره‌شده بی دو الگوی نمونهٔ قدیمی (`pat-1` آینده و `pat-2` رفاه با همان متن نمونه). */
    fun visiblePatterns(patterns: List<SmsPattern>): List<SmsPattern> = patterns.filterNot { p ->
        (p.id == "pat-1" && p.bankName == "بانک آینده" && p.sampleSms == LEGACY_AYANDEH) ||
            (p.id == "pat-2" && p.bankName == "بانک رفاه کارگران" && p.sampleSms == LEGACY_REFAH)
    }

    private const val LEGACY_AYANDEH = "بانک آینده\nبرداشت از حساب: ۰۲۰۴...\nمبلغ: ۲,۵۰۰,۰۰۰ ریال\nمانده: ۱۲,۴۰۰,۰۰۰ ریال"
    private const val LEGACY_REFAH = "بانک رفاه\nواریز حقوق\nمبلغ: ۸۵,۰۰۰,۰۰۰ ریال\nمانده: ۹۲,۰۰۰,۰۰۰ ریال"

    /** خطای درون‌فیلد کلمهٔ کلیدی پس از تلاش ذخیره (`_ps && !I.trim()`). */
    fun keywordInvalid(draft: SmsPatternDraft): Boolean = BankSmsParser.jsTrim(draft.bankKeyword).isEmpty()

    /**
     * `ge`: نام بانک یا کلمهٔ کلیدی خالی ⇒ پیام و بی‌نوشتن؛ وگرنه الگوی `pat-<زمان>` در ابتدای فهرست؛ اگر متن نمونه دارد و با
     * الگوهای تازه شناخته شد، به ابتدای صندوق (B89: مگر هم‌متن موجود باشد).
     */
    fun savePattern(
        draft: SmsPatternDraft,
        patterns: List<SmsPattern>,
        inbox: List<BankSms>,
        now: Long,
        smsId: String,
    ): SmsPatternWrite {
        val t = BankSmsParser::jsTrim
        if (t(draft.bankName).isEmpty() || t(draft.bankKeyword).isEmpty()) return SmsPatternWrite(null, null, TOAST_PATTERN_MISSING)
        val pattern = SmsPattern(
            id = "pat-$now", bankName = t(draft.bankName), bankKeyword = t(draft.bankKeyword), typeRule = draft.typeRule,
            incomeKeywords = t(draft.incomeKeywords), expenseKeywords = t(draft.expenseKeywords),
            amountPrefix = t(draft.amountPrefix).ifEmpty { null }, sampleSms = t(draft.sampleSms), createdAt = "امروز",
        )
        val next = listOf(pattern) + patterns
        var newInbox: List<BankSms>? = null
        val sample = pattern.sampleSms.orEmpty()
        if (sample.isNotEmpty()) {
            val parsed = BankSmsParser.analyze(sample, next)
            if (parsed != null && inbox.none { it.rawText == parsed.rawText }) newInbox = renumber(listOf(toSms(parsed, smsId)) + inbox)
        }
        return SmsPatternWrite(next, newInbox, patternSavedToast(pattern.bankName.orEmpty()))
    }

    /** `Ae`: حذف فقط الگوی [index] (B88). */
    fun deletePattern(patterns: List<SmsPattern>, index: Int): SmsPatternWrite? {
        if (index !in patterns.indices) return null
        return SmsPatternWrite(patterns.filterIndexed { i, _ -> i != index }, null, TOAST_PATTERN_DELETED)
    }
}
