package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.domain.JalaliDate

/** پیام کهربایی 143 (`data-hesabno-check-status-lock-toast`). */
data class ChequeNoticeUi(val id: Long, val text: String)

/** پنجرهٔ «تایید پاس‌شدن چک و کسر از حساب» (`b` در `B9`/`E` در `R9`). */
data class ChequePassUi(val position: Int, val amountText: String, val numberText: String, val bankText: String)

/**
 * «تاریخ واقعی وصول / پاس‌شدن» (142): [label] تاریخ دوستانه («(امروز) پنجشنبه ۲۰ آذر ۱۴۰۵»)، [badge] «وصول: ۱۴۰۵/۰۹/۲۰»،
 * [canPrevious] false وقتی به سررسید رسیده است.
 */
data class ChequeSettlementUi(val label: String, val badge: String, val canPrevious: Boolean)

/** پنجرهٔ «وضعیت چک N»: [current] وضعیت ذخیره‌شده (برای ردیف برجسته). */
data class ChequeStatusSheetUi(val position: Int, val numberText: String, val current: String?)

/**
 * «پیگیری برگشت چک» (144): نمای گزینه‌ها یا فرم «ثبت پرداخت جایگزین» ([payment] غیر null).
 */
data class ChequeReturnUi(
    val position: Int,
    val amountText: String,
    val numberText: String,
    val settled: Boolean,
    val note: String,
    /** پانویس خاکستری پنجره («چک برگشتی از جمع هزینه خارج می‌شود؛ …»). */
    val footer: String,
    val payment: ChequePaymentUi? = null,
)

/**
 * فرم «ثبت پرداخت جایگزین»: [accountName] نام حساب انتخاب‌شده یا «انتخاب حساب بانکی یا صندوق...»، [amountText] مبلغ با
 * جداکنندهٔ فارسی، [dateLabel] تاریخ دوستانه، [error] پیام خطای قرمز.
 */
data class ChequePaymentUi(
    val intro: String,
    val remainingText: String,
    val accountName: String,
    val accountPicture: String,
    val amountText: String,
    val dateLabel: String,
    val canPrevious: Boolean,
    val canNext: Boolean,
    val notes: String,
    val error: String?,
    val canSave: Boolean,
)

/** پنجرهٔ تأیید `window.confirm` (004): [message] و کنشی که «بله» اجرا می‌کند. */
data class ChequeConfirmUi(val message: String, val kind: ChequeConfirmKind, val position: Int)

/** کنش «بله» پنجرهٔ تأیید. */
enum class ChequeConfirmKind { RESUME, CANCEL_RESOLUTION }

/** انتخابگر تقویم: [forPayment] تاریخ پرداخت جایگزین، وگرنه تاریخ وصول. */
data class ChequeDatePickerUi(val value: JalaliDate, val today: JalaliDate, val min: JalaliDate?, val max: JalaliDate?, val forPayment: Boolean)
