package com.maymoney.app.domain.usecase.cheques

import com.maymoney.app.domain.model.ChequeCard
import com.maymoney.app.domain.model.ChequePageSource
import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment
import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeStatusKey
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.domain.model.ChequesPageView
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.ledger.LedgerStep

/**
 * قواعد خالص صفحهٔ «مدیریت چک‌ها» (`B9` در `067-inline.js`) همراه با لایه‌های DOM که ظاهر نهایی را می‌سازند:
 * 115 (اصلاح متن پایین کارت و انتقال «خوابیده در بانک» به ردیف بالا)، 138 (رنگ کارت از روی متن)، 140 (جعبه‌های
 * مبلغ/شماره، «وضعیت چک»، یادداشت‌های حساب جایگزین و اصلاحیه)، 143 (بنر قفل حساب جایگزین) و 069 (لوگوی «بانک X»).
 * هیچ قاعدهٔ حسابداری را تغییر نمی‌دهد و چیزی نمی‌نویسد.
 */
object ChequePageRules {
    const val CONFIRM_INCOME = "تایید وصول به حساب"
    const val CONFIRM_EXPENSE = "تایید پاس‌شدن و کسر از حساب"
    const val BOUNCE_BUTTON = "برگشت چک"
    const val CHANGE_STATUS = "تغییر وضعیت"
    const val RESOLUTION_BUTTON = "تسویه یا لغو مانده"
    const val BANNER_BUTTON = "لغو ثبت پرداخت با حساب دیگر"
    private const val BOUNCED_FOOTER = "چک برگشت خورده است"
    /** جداکنندهٔ `toLocaleString("fa-IR")`. */
    private const val FA_SEPARATOR = "٬"

    private val PENDING = setOf("received", "issued", "in_progress", "in_bank")

    /**
     * نمای صفحه برای یک انتخاب؛ [query] همان متن خام کادر جست‌وجو (بدون trim، مثل `B9`). فاز C (C-8b2، B122): [separator]
     * جداکنندهٔ مبالغ یادداشت 140 (`toLocaleString("fa-IR")`)؛ لایهٔ رابط تنظیم «جداسازی ارقام» را می‌دهد، پیش‌فرض «٬».
     */
    fun view(source: ChequePageSource, type: ChequeTypeFilter, status: ChequeStatusFilter, query: String, separator: String = FA_SEPARATOR): ChequesPageView {
        val all = source.records
        val pendingCount = all.count { it.method == "check" && pending(it) }
        val list = all.filter { matches(it, type, status, query) }.sortedWith(Comparator { a, b -> compare(a, b) })
        return ChequesPageView(type, status, query, pendingCount, list.map { card(it, source, separator) })
    }

    private fun matches(t: ChequeRecord, type: ChequeTypeFilter, status: ChequeStatusFilter, query: String): Boolean {
        if (t.method != "check") return false
        when (type) {
            ChequeTypeFilter.ALL -> Unit
            ChequeTypeFilter.INCOME -> if (t.type != "income") return false
            ChequeTypeFilter.EXPENSE -> if (t.type != "expense") return false
        }
        val s = t.check.status
        when (status) {
            ChequeStatusFilter.ALL -> Unit
            ChequeStatusFilter.PENDING -> if (!pending(t)) return false
            ChequeStatusFilter.CLEARED -> if (s != "cleared") return false
            ChequeStatusFilter.BOUNCED -> if (!canceled(t)) return false
        }
        if (query.isEmpty()) return true
        val q = query.lowercase()
        return t.title.orEmpty().lowercase().contains(q) ||
            t.check.number.orEmpty().contains(q) ||
            (!t.check.sayadiId.isNullOrEmpty() && t.check.sayadiId.contains(q)) ||
            (!t.check.bank.isNullOrEmpty() && t.check.bank.lowercase().contains(q))
    }

    /**
     * «برگشتی» Native = قاعدهٔ `Cs` هسته ([LedgerStep.isCanceledCheck]: `debtCanceled`، `bounced`/`refunded`/`returned`/…
     * یا متن «برگشت/مسترد»). تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۰ (سؤال ۱)؛ WebView `B9` فقط `status === "bounced"` را می‌گرفت.
     */
    fun canceled(t: ChequeRecord): Boolean = LedgerStep.isCanceledCheck(true, t.check.status, t.check.debtCanceled)

    /** «در جریان»: وضعیت‌های `B9` به‌جز چکی که طبق `Cs` لغو شده (`debtCanceled`) تا در دو فیلتر نیاید. */
    fun pending(t: ChequeRecord): Boolean = t.check.status in PENDING && !canceled(t)

    /** فیلتر «برگشتی» خود `B9` (فقط سند): فقط `bounced`. */
    fun webViewBounced(t: ChequeRecord): Boolean = t.check.status == "bounced"

    /** مقایسه‌گر `B9`: سررسید (یا تاریخ) نزولی، سپس `(documentNumber || id || 0)` نزولی. */
    private fun compare(a: ChequeRecord, b: ChequeRecord): Int {
        val ka = (a.check.dueDate?.takeIf(String::isNotEmpty) ?: a.date.orEmpty()).replace('-', '/')
        val kb = (b.check.dueDate?.takeIf(String::isNotEmpty) ?: b.date.orEmpty()).replace('-', '/')
        if (ka != kb) return kb.compareTo(ka)
        val diff = docValue(b) - docValue(a)
        return if (diff.isNaN() || diff == 0.0) 0 else if (diff > 0) 1 else -1
    }

    private fun docValue(t: ChequeRecord): Double {
        val id = listOf(t.documentNumber, t.id).firstOrNull { truthy(it) } ?: return 0.0
        return jsNumber(id)
    }

    private fun truthy(id: LegacyId?): Boolean = when {
        id == null -> false
        id.isNumber -> id.text.toDoubleOrNull()?.let { it != 0.0 && !it.isNaN() } ?: false
        else -> id.text.isNotEmpty()
    }

    private fun jsNumber(id: LegacyId): Double {
        val s = id.text.trim()
        if (s.isEmpty()) return 0.0
        return s.toDoubleOrNull() ?: Double.NaN
    }

    private fun card(t: ChequeRecord, source: ChequePageSource, separator: String): ChequeCard {
        fun fa(value: Double) = this@ChequePageRules.fa(value, separator)
        val c = t.check
        val income = t.type == "income"
        val pending = c.status == "received" || c.status == "issued"
        val cleared = c.status == "cleared"
        val badge = badgeLabel(c.status)
        val numberText = clean(te(c.number)).split("·")[0].trim()
        val wanted = digits(numberText)
        val record = source.records.firstOrNull { digits(it.check.number) == wanted }
        val resolutionAccount = if (wanted.isEmpty()) "" else record?.resolutionAccount.orEmpty()
        val payments = replacementsFor(record, source.replacements)
        val paid = payments.sumOf { it.amount }
        val remaining = if (record != null) maxOf(0.0, kotlin.math.abs((record.amount ?: 0L).toDouble()) - paid) else 0.0
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): همیشه ریال و بدون ÷۱۰ (WebView 140 در حالت تومان ÷۱۰؛ [webViewNoteAmount]).
        val unit = " ریال"
        val debtCanceled = record?.check?.debtCanceled == true
        var displayKey = keyFromText(badge) ?: ChequeStatusKey.IN_PROGRESS
        if (resolutionAccount.isNotEmpty()) displayKey = ChequeStatusKey.BOUNCED

        var resolutionText: String? = null
        var resolutionButton = false
        if (resolutionAccount.isNotEmpty() || payments.isNotEmpty() || debtCanceled) {
            resolutionText = when {
                debtCanceled -> if (paid != 0.0) "ماندهٔ بدهی لغو شد؛ پرداخت واقعی ثبت‌شده: " + fa(paid) + unit
                else "معامله لغو شد؛ چک در سابقهٔ برگشتی باقی است."
                resolutionAccount.isNotEmpty() && payments.isEmpty() -> "حساب جایگزین قدیمی: $resolutionAccount"
                else -> "پرداخت جایگزین: " + fa(paid) + " از " +
                    fa(kotlin.math.abs((record?.amount ?: 0L).toDouble())) + unit + " · مانده: " + fa(remaining)
            }
            resolutionButton = record != null && !debtCanceled && resolutionAccount.isEmpty() && !record.returnedWithCorrection &&
                !truthy(record.reversedByDocNumber) && remaining > 0 &&
                Regex("boun|return|برگشت|مسترد", RegexOption.IGNORE_CASE).containsMatchIn(record.check.status.orEmpty())
        }
        val correctionText = correctionText(record, paid)
        val bannerText = if (resolutionAccount.isNotEmpty()) {
            "تغییر وضعیت این چک انجام نشد. پیوست: پرداخت ثبت‌شده با حساب جایگزین «$resolutionAccount» (بدون سند جداگانه). ابتدا پیوست را لغو کنید."
        } else null

        val accountLabel = if (cleared) (if (income) "واریز شده به" else "کسر شده از") else "حساب واسط"
        val accountValue = if (cleared) {
            t.account?.takeIf(String::isNotEmpty) ?: c.linkedBank?.takeIf(String::isNotEmpty) ?: if (income) "بانک واریزی" else "بانک دسته‌چک"
        } else if (income) "اسناد دریافتنی" else "اسناد پرداختنی"
        val sayadiText = c.sayadiId?.takeIf(String::isNotEmpty)?.let { "شناسه صیاد: " + te(it) }
        val metaChip = if (badge == "خوابیده در بانک") badge else null
        val confirm = if (pending) (if (income) CONFIRM_INCOME else CONFIRM_EXPENSE) else null

        // متن کارت (textContent) و برچسب span‌ها برای 115 و 138؛ مبلغ‌ها کلیدواژه‌ای ندارند و حذف شده‌اند.
        val bankName = c.bank?.takeIf(String::isNotEmpty)
        val head = buildList {
            if (bannerText != null) { add(bannerText); add(BANNER_BUTTON) }
            add(t.title.orEmpty()); add(badge)
            add("شماره چک: " + te(c.number) + (if (bankName != null) " · بانک $bankName" else ""))
            sayadiText?.let { add(it) }
            add(if (income) "دریافتنی" else "پرداختنی")
            metaChip?.let { add(it) }
            add("تاریخ سررسید"); add(te(c.dueDate)); add(accountLabel); add(accountValue)
            add("مبلغ چک"); add("شماره چک"); add(numberText)
            resolutionText?.let { add(it) }; if (resolutionButton) add(RESOLUTION_BUTTON)
            correctionText?.let { add(it) }
        }
        val footer: List<String> = when {
            pending -> listOf(confirm!!, BOUNCE_BUTTON)
            cleared -> {
                val target = t.account?.takeIf(String::isNotEmpty) ?: c.linkedBank.orEmpty()
                listOf(if (income) "به موجودی «$target» اضافه شد" else "از موجودی «$target» کسر شد", CHANGE_STATUS)
            }
            else -> {
                val before = clean((head + listOf(BOUNCED_FOOTER, CHANGE_STATUS)).joinToString(""))
                val fixed = when {
                    before.contains("در جریان") -> "چک در جریان است"
                    before.contains("خوابیده در بانک") -> "چک در بانک است"
                    before.contains("مسترد شده") -> "چک مسترد شده است"
                    else -> BOUNCED_FOOTER
                }
                listOf(fixed, CHANGE_STATUS)
            }
        }
        val text = clean((head + footer).joinToString(""))
        val labels = buildSet {
            addAll(listOfNotNull(badge, te(c.number), if (income) "دریافتنی" else "پرداختنی", metaChip, "تاریخ سررسید", te(c.dueDate),
                accountLabel, accountValue, "مبلغ چک", "شماره چک", numberText, bannerText))
            addAll(footer)
        }.map { clean(it) }.toSet()

        return ChequeCard(
            position = t.position,
            title = t.title.orEmpty(),
            income = income,
            cardKey = cardKey(text, labels),
            displayKey = displayKey,
            amount = t.amount,
            amountSign = if (income) "+ " else "",
            numberText = numberText,
            dueText = te(c.dueDate),
            accountLabel = accountLabel,
            accountValue = accountValue,
            bankLogoKey = bankLogoKey(accountValue),
            sayadiText = sayadiText,
            metaChip = metaChip,
            resolutionText = resolutionText,
            resolutionButton = resolutionButton,
            correctionText = correctionText,
            bannerText = bannerText,
            pendingConfirmLabel = confirm,
        )
    }

    /**
     * فقط سند رفتار WebView (اسکریپت 140): مبلغ یادداشت در حالت تومان بر ۱۰ تقسیم و با « تومان» نوشته می‌شد. Native آن را
     * صدا نمی‌زند (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۱: همیشه مقدار ذخیره‌شده با « ریال»).
     */
    fun webViewNoteAmount(value: Double, toman: Boolean): String = fa(if (toman) value / 10.0 else value) + if (toman) " تومان" else " ریال"

    /** `correctionFor` در 140: فقط چک پرداختی برگشتی/مسترد (یادداشت فقط وقتی `canceled`). */
    private fun correctionText(record: ChequeRecord?, paid: Double): String? {
        if (record == null) return null
        val canceled = record.type == "expense" && (record.check.status == "bounced" || record.check.status == "refunded")
        if (!canceled) return null
        val debtCanceled = record.check.debtCanceled == true
        val date = clean(record.debtCanceledDate ?: record.correctionDate)
        val description = clean(record.debtCanceledDescription ?: record.correctionDescription)
        var text = if (debtCanceled) (if (paid > 0) "ماندهٔ بدهی لغو شد" else "معامله لغو شد") else "چک برگشتی از جمع هزینه خارج شد"
        if (date.isNotEmpty()) text += " · " + (if (debtCanceled) "تاریخ لغو " else "اصلاحیهٔ قدیمی ") + date
        if (description.isNotEmpty()) text += " · $description"
        return text
    }

    /** `replacementPaymentsFor` در 140. */
    private fun replacementsFor(record: ChequeRecord?, all: List<ChequeReplacementPayment>): List<ChequeReplacementPayment> {
        if (record == null) return emptyList()
        val doc = (listOf(record.documentNumber, record.id).firstOrNull { truthy(it) })?.text
        val docDigits = digits(doc)
        val idDigits = digits(record.id?.text)
        return all.filter { digits(it.relatedCheckDocNumber) == docDigits || digits(it.relatedCheckId) == idDigits }
    }

    /** برچسب نشان وضعیت `cN` در `B9` (وضعیت ناشناخته = «در جریان»). */
    fun badgeLabel(status: String?): String = when (status) {
        "in_bank" -> "خوابیده در بانک"
        "cleared" -> "وصول شده"
        "refunded" -> "مسترد شده"
        "bounced" -> "برگشت خورده"
        else -> "در جریان"
    }

    /** `statusKeyFromText` در 140. */
    private fun keyFromText(value: String): ChequeStatusKey? {
        val text = clean(value)
        return when {
            text.contains("برگشتی") || text.contains("برگشت خورده") -> ChequeStatusKey.BOUNCED
            text.contains("مسترد") -> ChequeStatusKey.REFUNDED
            text.contains("خوابیده در بانک") || text.contains("چک در بانک است") -> ChequeStatusKey.BANK_HOLD
            text.contains("پاس‌شده") || text.contains("پاس شده") || text.contains("وصول‌شده") || text.contains("وصول شده") ||
                text.contains("پاس شد") -> ChequeStatusKey.PASSED
            text.contains("در جریان") -> ChequeStatusKey.IN_PROGRESS
            else -> null
        }
    }

    /** `statusKey` در 138 (رنگ کارت). */
    private fun cardKey(text: String, labels: Set<String>): ChequeStatusKey? = when {
        "برگشتی" in labels || text.contains("چک برگشتی") || text.contains("برگشت خورده") -> ChequeStatusKey.BOUNCED
        "مسترد" in labels || "مسترد شده" in labels || text.contains("چک مسترد") -> ChequeStatusKey.REFUNDED
        "خوابیده در بانک" in labels || text.contains("خوابیده در بانک") || text.contains("چک در بانک است") -> ChequeStatusKey.BANK_HOLD
        listOf("پاس‌شده", "پاس شده", "وصول‌شده", "وصول شده").any { it in labels } || text.contains("پاس‌شده") ||
            text.contains("وصول‌شده") || text.contains("پاس شد") -> ChequeStatusKey.PASSED
        "در جریان" in labels || text.contains("در جریان") -> ChequeStatusKey.IN_PROGRESS
        else -> null
    }

    /** `resolveBank` در 069: متن دقیقاً «بانک X» (پس از حذف «• » و «از »)؛ X نام کوتاه نامزد لوگو است. */
    fun bankLogoKey(value: String): String? {
        val text = clean(value).replace(Regex("^•\\s*"), "").replace(Regex("^از\\s+"), "")
        return if (text.startsWith("بانک ") && text.length > 5) text.substring(5) else null
    }

    /** `te`: ارقام لاتین → فارسی. */
    fun te(value: String?): String {
        if (value == null) return ""
        val sb = StringBuilder(value.length)
        for (ch in value) sb.append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        return sb.toString()
    }

    /** `digits` در 140: ارقام فارسی → لاتین و حذف هر چیز غیررقمی. */
    private fun digits(value: String?): String {
        if (value.isNullOrEmpty()) return ""
        val sb = StringBuilder()
        for (ch in value) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
            }
        }
        return sb.toString()
    }

    private fun clean(value: String?): String = value.orEmpty().replace(Regex("\\s+"), " ").trim()

    /** `Math.round(x).toLocaleString("fa-IR")`: ارقام فارسی با جداکنندهٔ «٬». */
    private fun fa(value: Double, separator: String = FA_SEPARATOR): String {
        val rounded = kotlin.math.floor(value + 0.5).toLong()
        val negative = rounded < 0
        val grouped = kotlin.math.abs(rounded).toString().reversed().chunked(3).joinToString(separator).reversed()
        return (if (negative) "-" else "") + te(grouped)
    }
}
