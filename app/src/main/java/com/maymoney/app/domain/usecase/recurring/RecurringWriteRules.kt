package com.maymoney.app.domain.usecase.recurring

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.RecurringFormDraft
import com.maymoney.app.domain.model.RecurringFormErrors
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.RecurringTemplate
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * قواعد خالص نوشتن «تراکنش‌های دوره‌ای» (فاز C، C-7)، خط‌به‌خط از `067-inline.js`:
 * - فرم `Eq`: پیش‌فرض‌های `useEffect` ([newDraft]/[editDraft])، الگوهای `Cq`/`Ce` ([applyTemplate])، اعتبارسنجی و رکورد `ge`
 *   ([validate]/[record])؛
 * - صفحهٔ `Aq`: ذخیره `T` (جایگزینی یا افزودن به ابتدا)، توقف/فعال‌سازی `P` ([toggled])، حذف `I`، «ثبت نوبت جاری» `U`
 *   ([document]/[afterRegister])؛
 * - تاریخ `xk`/`lr`/`ns` ([nextDue]).
 *
 * اصلاح‌های فقط Native (ممیزی «فاز C — C-7»): B98 سند «ثبت نوبت» شمارهٔ سند بعدی (`ie`) می‌گیرد؛ B99 تاریخ بیرون سال مالی ⇒ هیچ
 * نوشتن (WebView قاعده را جلو می‌برد)؛ B100 `totalExecutions` گم‌شده صفر است (WebView «NaN»)؛ B101 قاعدهٔ بی مبلغ معتبر سند نمی‌سازد؛
 * B102 قاعدهٔ بی‌وضعیت (فعال) با توقف متوقف می‌شود؛ B103 فقط همان قلم (لایهٔ use case)؛ B104 کلیدهای ناشناخته (لایهٔ داده)؛ B105 فرم
 * ویرایش قاعدهٔ ناقص پیش‌فرض می‌گیرد؛ B107 انتقال بی مقصد/با مقصد برابر مبدأ نامعتبر است؛ B108 تغییر نوع سرفصل نامتناسب را عوض می‌کند.
 */
object RecurringWriteRules {
    /** `Cq` به همان ترتیب. */
    val TEMPLATES: List<RecurringTemplate> = listOf(
        RecurringTemplate("اجاره‌بها", "🏠", "expense", "اجاره‌بها", "monthly", 1, "اجاره‌بها منزل مسکونی"),
        RecurringTemplate("شارژ ساختمان", "🏢", "expense", "شارژ ساختمان و مجتمع", "monthly", 5, "شارژ و نگهداری مجتمع"),
        RecurringTemplate("حقوق ماهانه", "💰", "income", "حقوق و دستمزد", "monthly", 28, "حقوق و دستمزد ماهانه"),
        RecurringTemplate("اینترنت / موبایل", "📶", "expense", "تلفن همراه و ثابت", "monthly", 15, "بسته اینترنت و تلفن همراه"),
        RecurringTemplate("اشتراک آنلاین", "🎬", "expense", "نرم‌افزار و اشتراک‌های آنلاین", "monthly", 10, "اشتراک فیلیمو / اسپاتیفای"),
        RecurringTemplate("پس‌انداز منظم", "🪙", "transfer", "انتقال دوره‌ای", "weekly", null, "پس‌انداز هفتگی طلا / صندوق"),
    )

    /** گزینه‌های `<select>` «دوره تکرار». */
    val FREQUENCIES: List<Pair<String, String>> = listOf(
        "daily" to "روزانه", "weekly" to "هفتگی", "biweekly" to "دو هفته یک‌بار", "monthly" to "ماهانه",
        "quarterly" to "سه ماهه (فصلی)", "semiannual" to "شش ماهه", "yearly" to "سالانه",
    )

    /** گزینه‌های `<select>` «یادآوری قبل از سررسید». */
    val REMINDERS: List<Pair<Long, String>> = listOf(0L to "همان روز", 1L to "۱ روز قبل", 2L to "۲ روز قبل", 3L to "۳ روز قبل", 7L to "۱ هفته قبل")

    const val TRANSFER_CATEGORY = "انتقال دوره‌ای"
    const val DEFAULT_CATEGORY = "اجاره‌بها"
    const val DEFAULT_FROM = "بانک پاسارگاد"
    const val DEFAULT_TO = "بانک ملی"
    const val FALLBACK_CATEGORY = "سایر"
    const val FALLBACK_WALLET = "بانک"

    /** `Ee`: حساب‌های بانک/صندوق فعال. */
    fun wallets(accounts: List<Account>): List<Account> =
        accounts.filter { (it.group == "bank" || it.group == "cash") && it.active == true }

    /** `xe`: سرفصل‌های فعال نوع [type] (درآمد ⇒ گروه درآمد، بقیه ⇒ هزینه). */
    fun categories(accounts: List<Account>, type: String): List<Account> =
        accounts.filter { (if (type == "income") it.group == "income" else it.group == "expense") && it.active == true }

    /** فرم تازه (`c("expense"), …, b(xe[0]?.name || "اجاره‌بها"), N(Ee[0]?.name || …), j(Ee[1]?.name || …), …, K(2)`). */
    fun newDraft(accounts: List<Account>, today: String): RecurringFormDraft {
        val wallets = wallets(accounts)
        return RecurringFormDraft(
            type = "expense",
            title = "",
            amountDigits = "",
            category = categories(accounts, "expense").firstOrNull()?.name?.takeIf { it.isNotEmpty() } ?: DEFAULT_CATEGORY,
            fromAccount = wallets.getOrNull(0)?.name?.takeIf { it.isNotEmpty() } ?: DEFAULT_FROM,
            toAccount = wallets.getOrNull(1)?.name?.takeIf { it.isNotEmpty() } ?: DEFAULT_TO,
            frequency = "monthly",
            intervalValue = 1,
            dayOfMonth = 1,
            startDate = today,
            endDateEnabled = false,
            endDate = "",
            maxExecutions = "",
            autoCreate = false,
            remindDaysBefore = 2,
            description = "",
        )
    }

    /**
     * فرم ویرایش از [rule]. B105: WebView `te(o.amount.toLocaleString())` قاعدهٔ بی مبلغ را از کار می‌اندازد و کلیدهای گم‌شده
     * `undefined` می‌مانند؛ Native مبلغ گم‌شده را خالی، دورهٔ ناشناخته را ماهانه، ضریب/روز را ۱، تاریخ شروع را امروز و یادآوری را
     * ۲ روز می‌گیرد (پیش‌فرض‌های فرم تازه). مبلغ با ارقام لاتین (قالب `Ot` و جداکنندهٔ تنظیمات را رابط می‌زند).
     */
    fun editDraft(rule: RecurringRule, today: String): RecurringFormDraft = RecurringFormDraft(
        type = rule.type?.takeIf { it == "expense" || it == "income" || it == "transfer" } ?: "expense",
        title = rule.title.orEmpty(),
        amountDigits = rule.amount?.takeIf { it > 0 }?.toString().orEmpty(),
        category = rule.category.orEmpty(),
        fromAccount = rule.fromAccount.orEmpty(),
        toAccount = rule.toAccount.orEmpty(),
        frequency = rule.frequency?.takeIf { f -> FREQUENCIES.any { it.first == f } } ?: "monthly",
        intervalValue = rule.intervalValue?.takeIf { it != 0L } ?: 1,
        dayOfMonth = rule.dayOfMonth?.takeIf { it != 0L } ?: 1,
        startDate = rule.startDate ?: today,
        endDateEnabled = !rule.endDate.isNullOrEmpty(),
        endDate = rule.endDate.orEmpty(),
        maxExecutions = rule.maxExecutions?.takeIf { it != 0L }?.toString().orEmpty(),
        autoCreate = rule.autoCreate == true,
        remindDaysBefore = rule.remindDaysBefore ?: 2,
        description = rule.description.orEmpty(),
    )

    /** الگوی آماده (`Ce`): نوع، عنوان، سرفصل، دوره و روز ماه (اگر دارد). */
    fun applyTemplate(draft: RecurringFormDraft, template: RecurringTemplate): RecurringFormDraft = draft.copy(
        type = template.type,
        title = template.defaultTitle,
        category = template.category,
        frequency = template.frequency,
        dayOfMonth = template.dayOfMonth ?: draft.dayOfMonth,
    )

    /**
     * دکمه‌های نوع (`c(...)`). B108: WebView سرفصل را نگه می‌دارد (قاعدهٔ درآمد با سرفصل هزینه)؛ Native وقتی سرفصل فعلی حساب گروه نوع
     * تازه نیست، نخستین سرفصل فعال آن گروه (یا خالی ⇒ «سایر» هنگام ثبت) را می‌گذارد. انتقال سرفصل را عوض نمی‌کند (ثبت «انتقال دوره‌ای» می‌نویسد).
     */
    fun withType(draft: RecurringFormDraft, type: String, accounts: List<Account>): RecurringFormDraft {
        if (type == draft.type) return draft
        if (type == "transfer") return draft.copy(type = type)
        val group = categories(accounts, type)
        val fits = group.any { it.name == draft.category }
        return draft.copy(type = type, category = if (fits) draft.category else group.firstOrNull()?.name.orEmpty())
    }

    /** `Number(St(f).replace(/\D/g, ""))`: ارقام فارسی به لاتین و حذف هر غیررقم. */
    fun digits(text: String): String = buildString {
        for (c in text) {
            when (c) {
                in '0'..'9' -> append(c)
                in '\u06F0'..'\u06F9' -> append('0' + (c - '\u06F0'))
                in '\u0660'..'\u0669' -> append('0' + (c - '\u0660'))
            }
        }
    }

    /** مقدار مبلغ؛ خالی/صفر ⇒ ۰؛ بیش از Long ⇒ ۰ (نامعتبر). */
    fun amountValue(text: String): Long = digits(text).trimStart('0').let { if (it.isEmpty()) 0L else it.toLongOrNull() ?: 0L }

    /** حساب مبدأ مؤثر (`g || (Ee[0]?.name ?? "بانک")`). */
    fun effectiveFrom(draft: RecurringFormDraft, accounts: List<Account>): String =
        draft.fromAccount.ifEmpty { wallets(accounts).firstOrNull()?.let { it.name ?: "" } ?: FALLBACK_WALLET }

    /** `!(u || "").trim() || le <= 0`؛ B107 مقصد انتقال. */
    fun validate(draft: RecurringFormDraft, accounts: List<Account>): RecurringFormErrors = RecurringFormErrors(
        title = draft.title.trim().isEmpty(),
        amount = amountValue(draft.amountDigits) <= 0L,
        toAccount = draft.type == "transfer" && (draft.toAccount.trim().isEmpty() || draft.toAccount == effectiveFrom(draft, accounts)),
    )

    /** کلیدهایی که فرم ویرایش از قاعدهٔ قبلی برمی‌دارد (`o ? o.x : …`). */
    val CARRIED_KEYS: Set<String> = setOf("id", "nextDueDate", "lastExecutionDate", "totalExecutions", "status", "createdAt")

    /** کلیدهای رکورد `A` فرم به ترتیب WebView. */
    val FORM_KEYS: List<String> = listOf(
        "id", "title", "type", "amount", "category", "fromAccount", "toAccount", "frequency", "intervalValue", "dayOfMonth", "startDate",
        "endDate", "nextDueDate", "lastExecutionDate", "totalExecutions", "maxExecutions", "autoCreate", "remindDaysBefore", "status",
        "description", "createdAt",
    )

    /**
     * رکورد `A` فرم برای فرم معتبر: شناسهٔ [editing] یا [newId]؛ سررسید بعدی = قاعدهٔ ویرایشی یا `xk(شروع, دوره, ضریب)`؛
     * `dayOfMonth` فقط ماهانه، `toAccount` فقط انتقال، پایان/حداکثر/توضیحات فقط اگر پر. `project` در رکورد فرم نیست (B104 را
     * لایهٔ داده برای ویرایش نگه می‌دارد).
     */
    fun record(draft: RecurringFormDraft, editing: RecurringRule?, newId: Long, today: String, accounts: List<Account>): RecurringRule {
        val transfer = draft.type == "transfer"
        return RecurringRule(
            position = editing?.position ?: 0,
            id = if (editing != null) editing.id else LegacyId(newId.toString(), true),
            title = draft.title.trim(),
            type = draft.type,
            amount = amountValue(draft.amountDigits),
            category = if (transfer) TRANSFER_CATEGORY else draft.category.ifEmpty { FALLBACK_CATEGORY },
            fromAccount = effectiveFrom(draft, accounts),
            toAccount = if (transfer) draft.toAccount else null,
            project = null,
            frequency = draft.frequency,
            intervalValue = draft.intervalValue,
            dayOfMonth = if (draft.frequency == "monthly") draft.dayOfMonth else null,
            startDate = draft.startDate,
            endDate = if (draft.endDateEnabled && draft.endDate.isNotEmpty()) draft.endDate else null,
            nextDueDate = if (editing != null) editing.nextDueDate else nextDue(draft.startDate, draft.frequency, draft.intervalValue, today),
            lastExecutionDate = editing?.lastExecutionDate,
            totalExecutions = if (editing != null) editing.totalExecutions else 0,
            maxExecutions = draft.maxExecutions.takeIf { it.isNotEmpty() }?.let { ReportCalendar.parseInt(ReportCalendar.latin(it))?.toLong() },
            autoCreate = draft.autoCreate,
            remindDaysBefore = draft.remindDaysBefore,
            status = if (editing != null) editing.status else "active",
            description = draft.description.trim().ifEmpty { null },
            createdAt = if (editing != null) editing.createdAt else today,
            extraJson = null,
        )
    }

    // ── تاریخ (`xk`، `lr`، `ns`) ─────────────────────────────────────────────────────────────────────────────────────

    /** `xk(t, s, n)`: روزانه/هفتگی/دوهفته با `ns`، بقیه با `lr`؛ دورهٔ ناشناخته یک ماه (بی ضریب). */
    fun nextDue(date: String?, frequency: String?, interval: Long, today: String): String {
        val n = interval.toInt()
        return when (frequency) {
            "daily" -> ReportCalendar.shift(date, n, today)
            "weekly" -> ReportCalendar.shift(date, 7 * n, today)
            "biweekly" -> ReportCalendar.shift(date, 14 * n, today)
            "monthly" -> addMonths(date, n, today)
            "quarterly" -> addMonths(date, 3 * n, today)
            "semiannual" -> addMonths(date, 6 * n, today)
            "yearly" -> addMonths(date, 12 * n, today)
            else -> addMonths(date, 1, today)
        }
    }

    /** `lr(t, s)`: [today] برای ورودی خالی؛ ورودی ناقص/نامعتبر همان‌طور؛ روز به طول ماه مقصد بریده می‌شود. */
    fun addMonths(date: String?, months: Int, today: String): String {
        if (date.isNullOrEmpty()) return today
        val parts = ReportCalendar.latin(date).replace('-', '/').split('/')
        if (parts.size < 3) return date
        val year = ReportCalendar.parseInt(parts[0]) ?: return date
        val month = ReportCalendar.parseInt(parts[1]) ?: return date
        val day = ReportCalendar.parseInt(parts[2]) ?: return date
        val total = year.toLong() * 12 + (month - 1) + months
        val nextYear = Math.floorDiv(total, 12L).toInt()
        val nextMonth = (total % 12).toInt() + 1
        var d = day
        if (nextMonth > 6 && d == 31) d = 30
        val limit = ReportCalendar.daysInMonth(nextYear, nextMonth)
        if (d > limit) d = limit
        return "$nextYear/${nextMonth.toString().padStart(2, '0')}/${d.toString().padStart(2, '0')}"
    }

    // ── صفحهٔ `Aq` ───────────────────────────────────────────────────────────────────────────────────────────────────

    fun saveToast(edited: Boolean): String =
        if (edited) "تراکنش دوره‌ای با موفقیت بروزرسانی شد" else "تراکنش دوره‌ای جدید با موفقیت فعال شد ✨"

    const val DELETE_TOAST = "تراکنش دوره‌ای حذف شد"

    /** `P`: فعال (B102: تهی هم) ⇒ متوقف، وگرنه فعال. */
    fun toggled(rule: RecurringRule): RecurringRule =
        rule.copy(status = if (rule.status.isNullOrEmpty() || rule.status == "active") "paused" else "active")

    /** وضعیت WebView (فقط برای آزمون تفاضلی): `status === "active" ? "paused" : "active"`. */
    fun webViewToggledStatus(rule: RecurringRule): String = if (rule.status == "active") "paused" else "active"

    fun toggleToast(rule: RecurringRule, newStatus: String?): String =
        if (newStatus == "paused") "تراکنش دوره‌ای «${rule.title.orEmpty()}» موقتاً متوقف شد"
        else "تراکنش دوره‌ای «${rule.title.orEmpty()}» مجدداً فعال شد"

    /** دکمهٔ «ثبت نوبت جاری» فقط برای قاعدهٔ نه متوقف و نه تکمیل‌شده (اصلاح ۷ صفحه). */
    fun canRegister(rule: RecurringRule): Boolean = rule.status != "paused" && rule.status != "completed"

    /** B101: پیام وقتی قاعده مبلغ عددی مثبت ندارد (WebView سند بی مبلغ/نامعتبر می‌سازد). */
    fun invalidAmountMessage(rule: RecurringRule): String =
        "مبلغ تراکنش دوره‌ای «${rule.title.orEmpty()}» معتبر نیست؛ ابتدا آن را ویرایش کنید."

    /**
     * سند `X` «ثبت نوبت جاری»: `${title} (نوبت دوره‌ای ${te(total + 1)})`، سرفصل/مبلغ/نوع/پروژهٔ قاعده، تاریخ امروز، ساعت `lh`،
     * `account: fromAccount`، `destinationAccount: toAccount`. B98: [documentNumber] شمارهٔ سند بعدی (WebView بی شماره). B100: شمار
     * اجرای گم‌شده صفر.
     */
    fun document(rule: RecurringRule, id: Long, documentNumber: Long, today: String, time: String): Transaction {
        val total = rule.totalExecutions ?: 0L
        return Transaction(
            position = 0,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            title = "${rule.title.orEmpty()} (نوبت دوره‌ای ${ReportCalendar.fa(total + 1)})",
            category = rule.category,
            amount = rule.amount,
            date = today,
            time = time,
            type = rule.type,
            method = null,
            account = rule.fromAccount,
            destinationAccount = rule.toAccount,
            project = rule.project,
            familyMember = null,
            notes = null,
            description = null,
            hasManualDescription = null,
            attachment = null,
            isCompound = null,
            compoundSourcesJson = null,
            compoundDestinationsJson = null,
            isReversal = null,
            reversalOfDocNumber = null,
            reversedByDocNumber = null,
            feeAmount = null,
            feeAccount = null,
            isRefundReceipt = null,
            refundCategoryGroup = null,
            check = null,
            extraJson = null,
        )
    }

    /**
     * قاعده پس از ثبت (`{...C, lastExecutionDate: y, nextDueDate: xk(nextDueDate || y, frequency, intervalValue || 1),
     * totalExecutions: total + 1, status: maxExecutions && total + 1 >= maxExecutions ? "completed" : status}`).
     */
    fun afterRegister(rule: RecurringRule, today: String): RecurringRule {
        val total = (rule.totalExecutions ?: 0L) + 1
        val max = rule.maxExecutions
        return rule.copy(
            lastExecutionDate = today,
            nextDueDate = nextDue(rule.nextDueDate?.takeIf { it.isNotEmpty() } ?: today, rule.frequency, rule.intervalValue?.takeIf { it != 0L } ?: 1, today),
            totalExecutions = total,
            status = if (max != null && max != 0L && total >= max) "completed" else rule.status,
        )
    }

    fun registerToast(rule: RecurringRule): String = "نوبت جاری «${rule.title.orEmpty()}» با موفقیت در تراکنش‌ها ثبت شد 🎉"
}
