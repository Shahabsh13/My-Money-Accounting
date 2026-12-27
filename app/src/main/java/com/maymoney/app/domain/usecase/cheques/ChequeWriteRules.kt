package com.maymoney.app.domain.usecase.cheques

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CheckPatch
import com.maymoney.app.domain.model.ChequeConfirmTarget
import com.maymoney.app.domain.model.ChequePaymentForm
import com.maymoney.app.domain.model.ChequeReplacementDraft
import com.maymoney.app.domain.model.ChequeReturnDialog
import com.maymoney.app.domain.model.ChequeWriteItem
import com.maymoney.app.domain.model.ChequeWriteOutcome
import com.maymoney.app.domain.model.ChequeWritePlan
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules

/**
 * قواعد خالص دکمه‌های نوشتن «مدیریت چک‌ها» و دکمه‌های چک کارت بازشدهٔ تراکنش (فاز C، برش C-4)، پورت دقیق WebView:
 * - `De` سطح App در `067-inline.js` ([changeStatus]): وضعیت، حساب، `linkedBank`، شرط «ابتدا حساب بانکی …» و پیام‌های کوتاه؛
 * - `142-hesabno-check-settlement-date.js`: «تاریخ واقعی وصول / پاس‌شدن» ([normalizeDate]، [settlementDefault]) که فقط برای چک
 *   وصول‌شده در `check.settlementDate` می‌ماند؛
 * - `143-hesabno-check-status-lock.js`: قفل تغییر وضعیت ([lockMessage])، «لغو ثبت پرداخت با حساب دیگر» ([cancelResolution]) و
 *   بازگرداندن چک لغو معامله‌شده به «در جریان» ([resumeDebtCanceled])؛
 * - `134-hesabno-check-return-resolution.js`: «معامله / ماندهٔ بدهی لغو شده» ([cancelDebt]) و «ثبت پرداخت جایگزین»
 *   ([replacementPayment])؛ `144-hesabno-check-return-confirm.js`: پنجرهٔ «پیگیری برگشت چک» ([returnDialog]، [paymentForm]).
 *
 * اصلاح‌های فقط Native (ممیزی «فاز C — C-4»): **B80** دکمهٔ «تایید و کسر از حساب» حساب سیستمی «اسناد پرداختنی» را به‌جای بانک
 * نمی‌فرستد (شرط حساب بانکی اجرا می‌شود)؛ **B81** قفل 143 کلیدهای مرجع را با `refKey` اسکریپت 201 می‌شناسد (نه هر کلیدی که
 * «refund/attachment/…» دارد)؛ **B82** چک دریافتی «برگشت خورده»/«مسترد شده» را مستقیم با `De` می‌گیرد ([directReturn]).
 * چیزی نمی‌نویسد؛ نتیجه [ChequeWriteOutcome] است.
 */
object ChequeWriteRules {
    const val RECEIVABLE = "اسناد دریافتنی"
    const val PAYABLE = "اسناد پرداختنی"
    const val NO_BANK = "برای پاس شدن چک، ابتدا حساب بانکی آن را مشخص کنید."
    const val RESUME_CONFIRM = "آیا وضعیت این چک به «در جریان» برگردد؟"
    const val RESUME_DEBT_CONFIRM =
        "با بازگرداندن چک به وضعیت «در جریان»، لغو معامله هم برمی‌گردد و مبلغ دوباره در جمع روزانه حساب می‌شود. ادامه می‌دهید؟"
    const val CANCEL_RESOLUTION_CONFIRM =
        "ثبت پرداخت با حساب دیگر لغو شود؟ چک در وضعیت برگشت‌خورده می‌ماند و پس از لغو، تغییر وضعیت دوباره فعال می‌شود."
    const val PAYMENT_AMOUNT_ERROR = "مبلغ باید بیشتر از صفر و حداکثر برابر ماندهٔ بدهی باشد."
    const val PAYMENT_SAVE_ERROR = "ثبت انجام نشد؛ تاریخ یا ماندهٔ بدهی را بررسی کنید."
    const val SETTLED_NOTE = "این بدهی قبلاً کامل تسویه شده است؛ چک در سابقهٔ برگشتی می‌ماند."
    const val RETURN_NOTE = "چک برگشتی از جمع هزینه خارج می‌شود؛ پرداخت‌های واقعی جداگانه و حداکثر تا مبلغ بدهی ثبت می‌شوند."

    private const val SETTLEMENT_KEY = "settlementDate"
    private val DEBT_KEYS = listOf("debtCanceledDate", "debtCanceledDescription")
    private val RESOLUTION_KEYS = listOf("resolutionAccount", "returnedWithCorrection", "resolutionOriginalAccount", "resolutionOriginalStatus")

    fun systemAccount(type: String?): String = if (type == "income") RECEIVABLE else PAYABLE

    // ── تاریخ‌ها (142/134) ───────────────────────────────────────────────────────────────────────────────────────────────

    /** `normalizeDate` اسکریپت 142: ارقام فارسی → لاتین، «.»/«-» → «/»، سال ۱۲۰۰..۱۷۰۰ و روز معتبر ⇒ «yyyy/MM/dd»، وگرنه "". */
    fun normalizeDate(value: String?): String {
        val raw = JalaliCalendar.normalizeDigits(value.orEmpty()).replace('.', '/').replace('-', '/').replace(Regex("\\s+"), "")
        val m = Regex("^(\\d{4})/(\\d{1,2})/(\\d{1,2})$").find(raw) ?: return ""
        val year = m.groupValues[1].toInt()
        val month = m.groupValues[2].toInt()
        val day = m.groupValues[3].toInt()
        if (year < 1200 || year > 1700 || month < 1 || month > 12 || day < 1 || day > JalaliCalendar.daysInMonth(year, month)) return ""
        return "$year/" + month.toString().padStart(2, '0') + "/" + day.toString().padStart(2, '0')
    }

    /** `clampSettlementDate`: تاریخ نامعتبر ⇒ امروز؛ پیش از سررسید ⇒ سررسید. */
    fun settlementDefault(value: String?, minimum: String?, today: String): String {
        val normalized = normalizeDate(value).ifEmpty { normalizeDate(today) }
        val min = minimum.orEmpty()
        return if (min.isNotEmpty() && normalized < min) min else normalized
    }

    /** `dateParts` اسکریپت 134 (ارقام فارسی/عربی، جداکنندهٔ «/» «.» «-»، اسفند با طول واقعی سال). */
    private fun parts134(value: String?): Triple<Int, Int, Int>? {
        val m = Regex("(\\d{4})\\s*[/.-]\\s*(\\d{1,2})\\s*[/.-]\\s*(\\d{1,2})").find(LinkedDocumentRules.latin(value)) ?: return null
        val year = m.groupValues[1].toInt()
        val month = m.groupValues[2].toInt()
        val day = m.groupValues[3].toInt()
        if (month < 1 || month > 12 || day < 1 || day > JalaliCalendar.daysInMonth(year, month)) return null
        return Triple(year, month, day)
    }

    private fun dateKey134(value: String?): Int = parts134(value)?.let { (y, m, d) -> y * 10000 + m * 100 + d } ?: 0

    /** `normalizedDate` اسکریپت 134: «۱۴۰۵/۰۹/۲۰» با ارقام فارسی یا "" برای نامعتبر. */
    fun normalizedPersianDate(value: String?): String {
        val (y, m, d) = parts134(value) ?: return ""
        return JalaliCalendar.toPersianDigits(y.toString().padStart(4, '0') + "/" + m.toString().padStart(2, '0') + "/" + d.toString().padStart(2, '0'))
    }

    // ── قفل 143 ─────────────────────────────────────────────────────────────────────────────────────────────────────

    /**
     * `linkedCheck` + `lockLabel` اسکریپت 143: پیام «تغییر وضعیت این چک انجام نشد. پیوست: … ابتدا پیوست را لغو کنید.» وقتی چک
     * `resolutionAccount`، `returnedWithCorrection === true` یا `reversedByDocNumber` دارد یا سندی به آن ارجاع می‌دهد؛ وگرنه null.
     * B81: سند ارجاع‌دهنده با `refKey` اسکریپت 201 ([LinkedDocumentRules.linkedDocuments]) شناخته می‌شود.
     */
    fun lockMessage(target: ChequeWriteItem, items: List<ChequeWriteItem>): String? {
        val t = target.transaction
        if (t.check == null) return null
        val fieldsOf = fieldsLookup(items)
        val all = items.map { it.transaction }
        val linked = LinkedDocumentRules.linkedDocuments(t, all, fieldsOf)
        val resolution = target.record?.resolutionAccount ?: target.fields.resolutionAccount?.takeIf { it.isNotEmpty() }
        val returned = target.record?.returnedWithCorrection == true || target.fields.checkReturnedWithCorrection
        val reversed = LinkedDocumentRules.truthyText(t.reversedByDocNumber) != null
        if (resolution == null && !returned && !reversed && linked.isEmpty()) return null
        return "تغییر وضعیت این چک انجام نشد. پیوست: " + attachmentLabel(t, resolution, linked, all, fieldsOf) + ". ابتدا پیوست را لغو کنید."
    }

    private fun attachmentLabel(
        t: Transaction,
        resolution: String?,
        linkedDocs: List<Transaction>,
        all: List<Transaction>,
        fieldsOf: (Transaction) -> com.maymoney.app.domain.model.TransactionReferenceFields,
    ): String {
        if (resolution != null) return "پرداخت ثبت‌شده با حساب جایگزین «" + LinkedDocumentRules.clean(resolution) + "» (بدون سند جداگانه)"
        var documents = linkedDocs
        if (documents.isEmpty() && t.reversedByDocNumber != null) {
            documents = all.filter { c ->
                val number = LinkedDocumentRules.documentNumber(c)
                number != null && LinkedDocumentRules.latin(number.text) == LinkedDocumentRules.latin(t.reversedByDocNumber.text)
            }
        }
        if (documents.isNotEmpty()) {
            val d = documents.first()
            val f = fieldsOf(d)
            val kind = when {
                f.isCheckReplacementPayment -> "پرداخت جایگزین"
                d.isRefundReceipt == true || f.hasRefundOfDocNumber -> "رسید برگشت وجه"
                d.isReversal == true || d.reversalOfDocNumber != null -> "سند اصلاحی"
                else -> "سند پیوست"
            }
            val title = LinkedDocumentRules.clean(d.title?.ifEmpty { null } ?: d.category)
            return kind + " شماره #" + (LinkedDocumentRules.documentNumber(d)?.text ?: "undefined") + (if (title.isNotEmpty()) " «$title»" else "")
        }
        return "سند اصلاحی پیوست به سند #" + (LinkedDocumentRules.documentNumber(t)?.text ?: "undefined")
    }

    private fun fieldsLookup(items: List<ChequeWriteItem>): (Transaction) -> com.maymoney.app.domain.model.TransactionReferenceFields {
        val byPosition = items.associate { it.transaction.position to it.fields }
        return { t -> byPosition[t.position] ?: com.maymoney.app.domain.model.TransactionReferenceFields.NONE }
    }

    // ── `De` (تغییر وضعیت) ───────────────────────────────────────────────────────────────────────────────────────────

    /**
     * `De(id, status, chosen)` سطح App + تاریخ وصول 142. [settlementDate] فقط برای `cleared` (از [settlementDefault])؛ وضعیت
     * دیگر `check.settlementDate` را برمی‌دارد. همان وضعیت ⇒ بی پیام؛ برای `cleared` فقط تاریخ وصول تازه نوشته می‌شود (142
     * `remember` پیش از `De`). B80: [chosen] برابر حساب سیستمی = بی انتخاب.
     */
    fun changeStatus(item: ChequeWriteItem, status: String, chosen: String?, settlementDate: String?): ChequeWriteOutcome {
        val t = item.transaction
        val check = t.check ?: return ChequeWriteOutcome.Unchanged
        val system = systemAccount(t.type)
        val number = check.number.orEmpty()
        if (check.status == status) {
            if (status == "cleared" && !settlementDate.isNullOrEmpty() && item.settlementDate != settlementDate) {
                return ChequeWriteOutcome.Saved(ChequeWritePlan(t.position, t, CheckPatch(set = mapOf(SETTLEMENT_KEY to settlementDate))))
            }
            return ChequeWriteOutcome.Unchanged
        }
        val pick = chosen?.takeIf { it.isNotEmpty() && !(status == "cleared" && it == system) }
        val linked = check.linkedBank?.takeIf(String::isNotEmpty)
        if (status == "cleared" && pick == null && linked == null && t.account == system) return ChequeWriteOutcome.Blocked(NO_BANK)
        val bank = pick ?: linked ?: t.account?.takeIf { it.isNotEmpty() && it != system }
        val account = if (status == "cleared") (bank ?: t.account) else system
        val updated = t.copy(account = account, check = check.copy(status = status, linkedBank = bank ?: check.linkedBank))
        val patch = if (status == "cleared" && !settlementDate.isNullOrEmpty()) {
            CheckPatch(set = mapOf(SETTLEMENT_KEY to settlementDate))
        } else if (status != "cleared") {
            CheckPatch(remove = listOf(SETTLEMENT_KEY))
        } else {
            CheckPatch.NONE
        }
        return ChequeWriteOutcome.Saved(ChequeWritePlan(t.position, updated, patch, toast = statusToast(t.type, status, number)))
    }

    /** پیام‌های `Pe` شاخهٔ `De` (شمارهٔ چک خام، بی تبدیل رقم). */
    fun statusToast(type: String?, status: String, number: String): String = when (status) {
        "cleared" -> if (type == "income") "چک شماره $number وصول شد ✓" else "چک شماره $number پاس شد ✓"
        "bounced" -> "وضعیت چک شماره $number به برگشت‌خورده تغییر یافت."
        "in_bank" -> "وضعیت چک شماره $number به خوابیده در بانک تغییر یافت."
        "refunded" -> "وضعیت چک شماره $number به مسترد شده تغییر یافت."
        else -> "وضعیت چک شماره $number به در جریان تغییر یافت."
    }

    /** چک «برگشت خورده»/«مسترد شده» با `De` مستقیم (B82): چک دریافتی؛ پرداختی پنجرهٔ «پیگیری برگشت چک» 144 را باز می‌کند. */
    fun directReturn(t: Transaction): Boolean = t.type != "expense"

    /** چک لغو معامله‌شده (`check.debtCanceled === true`): «در جریان» شاخهٔ 143 را می‌رود. */
    fun debtCanceled(t: Transaction): Boolean = t.check?.debtCanceled == true

    /**
     * شاخهٔ `debtCanceled` شنوندهٔ کلیک 143: `status = "in_progress"`، حذف `debtCanceled`/`debtCanceledDate`/`debtCanceledDescription`،
     * حساب = حساب سیستمی. بی پیام (WebView صفحه را دوباره بار می‌کند).
     */
    fun resumeDebtCanceled(item: ChequeWriteItem): ChequeWriteOutcome {
        val t = item.transaction
        val check = t.check ?: return ChequeWriteOutcome.Unchanged
        if (check.debtCanceled != true) return ChequeWriteOutcome.Blocked("وضعیت چک تغییر نکرد؛ اطلاعات آن به‌روز نیست.", lock = true)
        val updated = t.copy(account = systemAccount(t.type), check = check.copy(status = "in_progress", debtCanceled = null))
        return ChequeWriteOutcome.Saved(ChequeWritePlan(t.position, updated, CheckPatch(remove = DEBT_KEYS)))
    }

    /**
     * `cancelAccount` اسکریپت 143 («لغو ثبت پرداخت با حساب دیگر»، پس از تأیید): حساب = `resolutionOriginalAccount` اگر رشته است،
     * وضعیت = `resolutionOriginalStatus || "bounced"`، حذف `resolutionAccount`، `linkedBank`، `returnedWithCorrection` و دو کلید
     * `resolutionOriginal…`. بی `resolutionAccount` ⇒ هیچ.
     */
    fun cancelResolution(item: ChequeWriteItem): ChequeWriteOutcome {
        val t = item.transaction
        val check = t.check ?: return ChequeWriteOutcome.Unchanged
        if (item.record?.resolutionAccount == null && item.fields.resolutionAccount.isNullOrEmpty()) return ChequeWriteOutcome.Unchanged
        val updated = t.copy(
            account = item.resolutionOriginalAccount ?: t.account,
            check = check.copy(status = item.resolutionOriginalStatus ?: "bounced", linkedBank = null),
        )
        return ChequeWriteOutcome.Saved(ChequeWritePlan(t.position, updated, CheckPatch(remove = RESOLUTION_KEYS)))
    }

    // ── 134/144 ─────────────────────────────────────────────────────────────────────────────────────────────────────

    /** `documentNumber || id` چک (متن و نوع). */
    private fun docRef(t: Transaction): LegacyId? = LinkedDocumentRules.documentNumber(t)

    /** پرداخت‌های جایگزین این چک (`relatedCheckDocNumber == doc` یا `relatedCheckId == id`، مقایسهٔ `String(...)`). */
    fun replacementPayments(target: Transaction, items: List<ChequeWriteItem>, except: Int? = null): List<ChequeWriteItem> {
        val doc = docRef(target)?.text ?: "undefined"
        val id = target.id?.text ?: "undefined"
        return items.filter { item ->
            val r = item.replacement ?: return@filter false
            item.transaction.position != except && ((r.relatedCheckDocNumber ?: "undefined") == doc || (r.relatedCheckId ?: "undefined") == id)
        }
    }

    /** `paidToDate`: جمع `Number(amount) || 0` پرداخت‌های جایگزین. */
    fun paid(target: Transaction, items: List<ChequeWriteItem>): Long = replacementPayments(target, items).sumOf { it.transaction.amount ?: 0L }

    /** `remainingToPay`/`stillDue` = `max(0, |amount| − paid)`. */
    fun remaining(target: Transaction, items: List<ChequeWriteItem>): Long =
        maxOf(0L, kotlin.math.abs(target.amount ?: 0L) - paid(target, items))

    /** پنجرهٔ «پیگیری برگشت چک» (`open` اسکریپت 144). */
    fun returnDialog(target: Transaction, items: List<ChequeWriteItem>, separator: String = FA_SEPARATOR): ChequeReturnDialog {
        val settled = remaining(target, items) <= 0
        return ChequeReturnDialog(
            position = target.position,
            amountText = faGroup(target.amount ?: 0L, separator) + " ریال",
            numberText = LinkedDocumentRules.clean(target.check?.number).let { if (it.isEmpty()) "—" else ChequePageRules.te(it) },
            settled = settled,
            note = if (settled) SETTLED_NOTE else RETURN_NOTE,
        )
    }

    /** «معامله / ماندهٔ بدهی لغو شده» (`resolve(id, "cancelDebt", "", today)`). */
    fun cancelDebt(item: ChequeWriteItem, items: List<ChequeWriteItem>, today: String): ChequeWriteOutcome {
        val t = item.transaction
        val check = t.check ?: return ChequeWriteOutcome.Unchanged
        if (blockedByCorrection(item)) return ChequeWriteOutcome.Unchanged
        val date = normalizedPersianDate(today)
        if (date.isEmpty() || check.debtCanceled == true || t.type != "expense" || remaining(t, items) <= 0) return ChequeWriteOutcome.Unchanged
        val updated = t.copy(check = check.copy(status = "bounced", debtCanceled = true))
        return ChequeWriteOutcome.Saved(
            ChequeWritePlan(t.position, updated, CheckPatch(set = mapOf("debtCanceledDate" to date, "debtCanceledDescription" to ""))),
        )
    }

    private fun blockedByCorrection(item: ChequeWriteItem): Boolean =
        item.record?.returnedWithCorrection == true || item.fields.checkReturnedWithCorrection ||
            LinkedDocumentRules.truthyText(item.transaction.reversedByDocNumber) != null

    /** فرم «ثبت پرداخت جایگزین» (`showAccounts`). */
    fun paymentForm(target: Transaction, items: List<ChequeWriteItem>, accounts: List<Account>, separator: String = FA_SEPARATOR): ChequePaymentForm {
        val list = accounts.filter { (it.group == "bank" || it.group == "cash") && it.active != false }
        val paid = paid(target, items)
        val remaining = remaining(target, items)
        val remainingText = if (remaining <= 0) {
            "این بدهی قبلاً کامل تسویه شده است."
        } else {
            "پرداخت‌شده: " + faGroup(paid, separator) + " · مانده: " + faGroup(remaining, separator) + " ریال"
        }
        return ChequePaymentForm(
            position = target.position,
            accounts = list,
            defaultAccount = (list.firstOrNull { it.group == "bank" } ?: list.firstOrNull())?.name,
            amountDigits = if (remaining > 0) remaining.toString() else "",
            remaining = remaining,
            remainingText = remainingText,
            intro = if (list.isEmpty()) "حساب بانکی یا صندوق فعال برای انتخاب پیدا نشد." else
                "فقط مبلغ واقعاً پرداخت‌شده را وارد کنید. این پرداخت به همین چک برگشتی پیوست می‌شود.",
            canSave = list.isNotEmpty() && remaining > 0,
            minDate = normalizeDate(target.date).ifEmpty { null },
        )
    }

    /**
     * `nextDocumentNumber` اسکریپت 134 روی جفت‌های (`id`، `documentNumber`) همهٔ اسناد (شناسهٔ زمانی بزرگ‌تر از ۱e12 که با شماره
     * برابر است حساب نمی‌شود).
     */
    fun nextDocumentNumber(keys: List<Pair<String?, String?>>): Long = keys.fold(0L) { max, (idText, docText) ->
        var id = digitsValue(idText)
        val doc = digitsValue(docText)
        if (id > 1_000_000_000_000L && doc == id) id = 0
        maxOf(max, if (doc != 0L) doc else id)
    } + 1

    private fun digitsValue(value: String?): Long =
        LinkedDocumentRules.latin(value).filter { it in '0'..'9' }.take(18).toLongOrNull() ?: 0L

    /**
     * «ثبت پرداخت جایگزین» (`resolve(id, "account", account, date, amount, "", details)`): تاریخ معتبر، نه پیش از تاریخ چک و نه پس از
     * [today]؛ چک پرداختی، بی لغو معامله و بی `resolutionAccount`؛ ۰ < مبلغ ≤ مانده. سند تازه به انتهای آرایه و وضعیت چک `bounced`.
     * [id] شناسهٔ زمانی (`Date.now()`)، [time] ساعت «HH:mm:ss» (با ارقام فارسی نوشته می‌شود مثل `currentTime`)، [documentNumber]
     * از [nextDocumentNumber].
     */
    fun replacementPayment(
        item: ChequeWriteItem,
        items: List<ChequeWriteItem>,
        account: String,
        date: String,
        amountDigits: String,
        notes: String,
        attachment: String?,
        attachmentName: String?,
        today: String,
        id: Long,
        time: String,
        documentNumber: Long,
    ): ChequeWriteOutcome {
        val t = item.transaction
        val check = t.check ?: return ChequeWriteOutcome.Unchanged
        if (blockedByCorrection(item)) return ChequeWriteOutcome.Unchanged
        val name = LinkedDocumentRules.clean(account)
        if (name.isEmpty()) return ChequeWriteOutcome.Unchanged
        val paymentDate = normalizedPersianDate(date)
        if (paymentDate.isEmpty()) return ChequeWriteOutcome.Unchanged
        val key = dateKey134(paymentDate)
        val originalKey = dateKey134(t.date)
        val todayKey = dateKey134(today)
        if ((originalKey != 0 && key < originalKey) || (todayKey != 0 && key > todayKey)) return ChequeWriteOutcome.Unchanged
        if (t.type != "expense" || check.debtCanceled == true || item.record?.resolutionAccount != null) return ChequeWriteOutcome.Unchanged
        val amount = digitsValue(amountDigits)
        if (amount <= 0 || amount > remaining(t, items)) return ChequeWriteOutcome.Unchanged
        val original = docRef(t)
        val originalText = original?.text ?: "undefined"
        val title = LinkedDocumentRules.clean(
            t.title?.ifEmpty { null } ?: t.description?.ifEmpty { null } ?: t.category?.ifEmpty { null } ?: "هزینه",
        )
        val cleanNotes = notes.trim()
        val payment = Transaction(
            position = items.size,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            title = "هزینه جایگزین سند #$originalText: $title",
            category = t.category?.ifEmpty { null } ?: "سایر هزینه‌ها",
            amount = amount,
            date = LinkedDocumentRules.latin(paymentDate),
            time = JalaliCalendar.toPersianDigits(time),
            type = "expense",
            method = "normal",
            account = name,
            destinationAccount = null,
            project = t.project?.ifEmpty { null },
            familyMember = t.familyMember?.ifEmpty { null },
            notes = cleanNotes.ifEmpty { null },
            description = "پرداخت از حساب «$name» بابت چک برگشتی #$originalText · $title",
            hasManualDescription = cleanNotes.isNotEmpty(),
            attachment = attachment?.ifEmpty { null },
            isCompound = null,
            compoundSourcesJson = null,
            compoundDestinationsJson = null,
            isReversal = null,
            reversalOfDocNumber = null,
            reversedByDocNumber = null,
            feeAmount = 0L,
            feeAccount = null,
            isRefundReceipt = null,
            refundCategoryGroup = null,
            check = null,
            extraJson = null,
        )
        val updated = t.copy(check = check.copy(status = "bounced"))
        return ChequeWriteOutcome.Saved(
            ChequeWritePlan(t.position, updated, payment = ChequeReplacementDraft(payment, original, t.id, attachmentName?.ifEmpty { null })),
        )
    }

    // ── تأیید وصول/پاس (`S(he)` در `B9`/`R9`) ─────────────────────────────────────────────────────────────────────────

    /** داده‌های انتخابگر «تایید وصول چک به حساب» یا پنجرهٔ «تایید پاس‌شدن چک و کسر از حساب». */
    fun confirmTarget(t: Transaction, today: String): ChequeConfirmTarget {
        val check = t.check
        val minDate = normalizeDate(check?.dueDate).ifEmpty { null }
        return ChequeConfirmTarget(
            position = t.position,
            income = t.type == "income",
            amount = t.amount,
            numberText = ChequePageRules.te(check?.number.orEmpty()),
            bankText = check?.linkedBank?.ifEmpty { null } ?: t.account?.ifEmpty { null } ?: "حساب بانکی مرتبط",
            chosen = check?.linkedBank?.ifEmpty { null } ?: t.account?.ifEmpty { null },
            minDate = minDate,
            defaultDate = settlementDefault(today, minDate, today),
        )
    }

    /** جداکنندهٔ `toLocaleString("fa-IR")`. */
    const val FA_SEPARATOR = "٬"

    /**
     * `Math.round(x).toLocaleString("fa-IR")`: ارقام فارسی با «٬». فاز C (C-8b2، B122): [separator] تنظیم «جداسازی ارقام» وقتی
     * ذخیره شده (لایهٔ رابط می‌دهد)، پیش‌فرض «٬».
     */
    fun faGroup(value: Long, separator: String = FA_SEPARATOR): String {
        val grouped = kotlin.math.abs(value).toString().reversed().chunked(3).joinToString(separator).reversed()
        return (if (value < 0) "-" else "") + JalaliCalendar.toPersianDigits(grouped)
    }
}
