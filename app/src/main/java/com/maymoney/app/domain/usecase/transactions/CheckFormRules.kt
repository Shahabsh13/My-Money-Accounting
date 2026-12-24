package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CheckDraft
import com.maymoney.app.domain.model.EmbeddedCheck
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionDraftError

/**
 * روش «چک صیادی» فرم سند (فاز C، برش C-4b) مثل شاخهٔ `zt` در `Vq` (`067-inline.js`) با لایه‌های 094/096/110/115/136:
 * - `zt = _ === "check" && k !== "transfer"` ([applies])؛ حساب سیستمی `Kt` «اسناد دریافتنی/پرداختنی» (094، [systemAccount]).
 * - خطاهای `nt` شاخهٔ چک ([validate]) و رکورد `Xs` با شیء `check` ([build]): در جریان ⇒ حساب سند = حساب سیستمی و `linkedBank` =
 *   بانک دسته‌چک (پرداختی) یا بی آن (دریافتی)؛ «وصول شده» ⇒ حساب سند و `linkedBank` = بانک دسته‌چک (پرداختی) یا حساب واریز (دریافتی).
 * - 136: بخش کارمزد در فرم چک پنهان و خاموش است ⇒ سند چک کارمزد ندارد. 110: کادر وضعیت پنهان است ⇒ سند تازه «در جریان».
 * - `lr(Rt(), n)` دکمه‌های «+۱/۲/۳/۶ ماه» ([quickDue]) و برچسب وضعیت `$q` ([statusLabel]).
 *
 * **اصلاح فقط Native (B85):** 110 «بانک و شعبه صادرکننده چک» چک دریافتی را `required` می‌کند؛ WebView فقط حباب اعتبارسنجی مرورگر را
 * نشان می‌دهد (بی پیام درون‌فرم و بی نشان دادن خطاهای دیگر). Native آن را خطای `checkIssuerBank` فهرست `nt` با پیام درون‌فیلد می‌کند
 * (مثل `required` فقط رشتهٔ خالی، نه فاصله).
 */
object CheckFormRules {
    const val METHOD = "check"
    const val RECEIVABLE = "اسناد دریافتنی"
    const val PAYABLE = "اسناد پرداختنی"
    const val IN_PROGRESS = "in_progress"
    const val CLEARED = "cleared"

    /** `Pq`: وضعیت‌های برگهٔ «وضعیت چک». */
    val STATUSES: List<Pair<String, String>> = listOf(
        "in_progress" to "در جریان",
        "in_bank" to "خوابیده در بانک",
        "cleared" to "وصول شده",
        "refunded" to "مسترد شده",
        "bounced" to "برگشت خورده",
    )

    /** `$q`. */
    fun statusLabel(status: String?): String = when (status) {
        "in_bank" -> "خوابیده در بانک"
        "cleared" -> "وصول شده"
        "refunded" -> "مسترد شده"
        "bounced" -> "برگشت خورده"
        else -> "در جریان"
    }

    /** `zt`. */
    fun applies(draft: TransactionDraft): Boolean = applies(draft.method, draft.type)

    fun applies(method: String, type: String): Boolean = method == METHOD && type != "transfer"

    fun systemName(type: String): String = if (type == "income") RECEIVABLE else PAYABLE

    /** `Kt`: اولین حساب `system` با نام «اسناد دریافتنی» (دریافت) یا «اسناد پرداختنی». */
    fun systemAccount(type: String, accounts: List<Account>): Account? =
        accounts.firstOrNull { it.system == true && it.name == systemName(type) }

    /** `lr(Rt(), months)`: سررسید دکمه‌های «+N ماه» از امروز (روز با طول ماه مقصد بریده می‌شود). */
    fun quickDue(today: String, months: Int): String {
        val date = JalaliCalendar.parse(today) ?: return today
        return JalaliCalendar.addMonths(date, months).toStorageString()
    }

    /** نشان سررسید (`pe ? "سررسید: " + te(pe) : "انتخاب نشده"`). */
    fun dueBadge(due: String): String =
        if (due.isEmpty()) "انتخاب نشده" else "سررسید: " + JalaliCalendar.toPersianDigits(due)

    /** خطاهای `nt` شاخهٔ غیرمرکب با `zt` (به همان ترتیب) + B85. */
    fun validate(draft: TransactionDraft, accounts: List<Account>): List<TransactionDraftError> {
        val check = draft.check ?: CheckDraft()
        val errors = ArrayList<TransactionDraftError>()
        if (draft.amount <= 0) errors += TransactionDraftError("amount", "مبلغ چک وارد نشده است.")
        val party = draft.party
        if (party == null) {
            errors += TransactionDraftError("party", "${AddTransactionRules.partyLabel(draft.type)} انتخاب نشده است.")
        } else if (!AddTransactionRules.isDetailed(party, accounts)) {
            errors += TransactionDraftError(
                "partyDetailed",
                "سرفصل «${party.name.orEmpty()}» سرفصل کلی است؛ لطفاً یکی از زیرمجموعه‌های دقیق آن را انتخاب کنید.",
            )
        }
        if (systemAccount(draft.type, accounts) == null) {
            errors += TransactionDraftError("systemCheckAccount", "حساب اسناد دریافتنی/پرداختنی در سیستم تعریف نشده است.")
        }
        if (check.number.trim().isEmpty()) errors += TransactionDraftError("checkNumber", "شماره سریال برگ چک وارد نشده است.")
        if (check.dueDate.isEmpty()) errors += TransactionDraftError("dueDate", "تاریخ سررسید چک مشخص نشده است.")
        if (draft.type == "expense" && check.checkBank == null) {
            errors += TransactionDraftError("checkBank", "حساب بانکی صاحب دسته‌چک انتخاب نشده است.")
        }
        if (draft.type == "income" && check.status == CLEARED && draft.wallet == null) {
            errors += TransactionDraftError("checkDepositBank", "حساب بانکی یا صندوق واریز چک انتخاب نشده است.")
        }
        // B85: `required` 110.
        if (draft.type == "income" && check.issuerBank.isEmpty()) {
            errors += TransactionDraftError("checkIssuerBank", "بانک و شعبه صادرکنندهٔ چک وارد نشده است.")
        }
        if (draft.date.isNullOrEmpty()) errors += TransactionDraftError("date", "تاریخ سند مشخص نشده است.")
        return errors
    }

    /**
     * حساب سند (`Gt`) و `linkedBank` (`es`) شاخهٔ `zt`. فرم معتبر لازم است (حساب سیستمی، بانک دسته‌چک یا حساب واریز).
     */
    fun accounts(draft: TransactionDraft, system: String): Pair<String?, String?> {
        val check = draft.check ?: CheckDraft()
        val expense = draft.type == "expense"
        return if (check.status == CLEARED) {
            val name = if (expense) check.checkBank?.name else draft.wallet?.name
            name to name
        } else {
            system to (if (expense) check.checkBank?.name else null)
        }
    }

    /** شیء `check` رکورد. */
    fun embedded(draft: TransactionDraft, linkedBank: String?): EmbeddedCheck {
        val check = draft.check ?: CheckDraft()
        return EmbeddedCheck(
            number = check.number.trim(),
            sayadiId = check.sayadiId.trim().ifEmpty { null },
            dueDate = check.dueDate,
            bank = if (draft.type == "expense") check.checkBank?.name else check.issuerBank.ifEmpty { null },
            linkedBank = linkedBank,
            status = check.status,
            debtCanceled = null,
            extraJson = null,
        )
    }

    /**
     * رکورد `Xs` سند چک برای فرم معتبر ([system] نام حساب سیستمی `Kt`). مثل سند ساده (عنوان، دسته، شرح، پروژه/عضو، پیوست) با
     * `method: "check"`، حساب `Gt`، بی کارمزد (136) و شیء `check`.
     */
    fun build(draft: TransactionDraft, system: String, id: Long, documentNumber: Long, time: String, today: String): Transaction {
        val party = requireNotNull(draft.party)
        val description = draft.description.trim()
        val (account, linked) = accounts(draft, system)
        val date = draft.date?.takeIf { it.contains('/') } ?: today
        return Transaction(
            position = 0,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            title = description.ifEmpty { party.name.orEmpty() },
            category = party.name,
            amount = draft.amount,
            date = date,
            time = time,
            type = draft.type,
            method = METHOD,
            account = account.orEmpty(),
            destinationAccount = null,
            project = draft.project?.takeIf { it.isNotEmpty() },
            familyMember = draft.familyMember?.takeIf { it.isNotEmpty() },
            notes = description.ifEmpty { null },
            description = null,
            hasManualDescription = description.isNotEmpty(),
            attachment = draft.attachment?.takeIf { it.isNotEmpty() },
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
            check = embedded(draft, linked),
            extraJson = null,
        )
    }
}
