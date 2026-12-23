package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ «مدیریت چک‌ها» (۵i) و پنجره‌های کنش‌های نوشتن آن (فاز C، برش C-4). همین پنجره‌ها روی کارت بازشدهٔ فهرست تراکنش‌ها هم
 * نشان داده می‌شوند (دکمه‌های چک کارت `R9`).
 *
 * @property toast پیام کوتاه `.hn-toast` (`Pe`).
 * @property notice پیام کهربایی قفل/خطای 143 (`data-hesabno-check-status-lock-toast`، ۳٫۵ ثانیه).
 * @property pass پنجرهٔ «تایید پاس‌شدن چک و کسر از حساب» (چک پرداختی).
 * @property picker انتخابگر حساب: «تایید وصول چک به حساب» (`Mr`) یا «انتخاب حساب پرداخت» (144).
 * @property settlement ردیف «تاریخ واقعی وصول / پاس‌شدن» (142) پنجرهٔ پاس یا انتخابگر وصول.
 * @property statusSheet پنجرهٔ «وضعیت چک N».
 * @property returnFlow پنجرهٔ تمام‌صفحهٔ «پیگیری برگشت چک» (144).
 * @property confirm پنجرهٔ تأیید `window.confirm` (004).
 * @property datePicker انتخابگر تقویم تاریخ وصول یا تاریخ پرداخت.
 * @property writeCount هر نوشتن موفق یکی زیاد می‌شود (میزبان فهرست تراکنش‌ها را دوباره می‌خواند).
 */
data class ChequesUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val type: ChequeTypeFilter = ChequeTypeFilter.ALL,
    val status: ChequeStatusFilter = ChequeStatusFilter.ALL,
    /** متن خام کادر جست‌وجو (فیلتر محلی، چیزی ذخیره نمی‌شود). */
    val query: String = "",
    /** ارقام فارسی شمارندهٔ «در جریان وصول (N)». */
    val pendingCountText: String = "۰",
    val cards: List<ChequeCardUi> = emptyList(),
    val toast: TransactionToastUi? = null,
    val notice: ChequeNoticeUi? = null,
    val pass: ChequePassUi? = null,
    val picker: AccountPickerUiState? = null,
    val pickerSubtitle: String? = null,
    val settlement: ChequeSettlementUi? = null,
    val statusSheet: ChequeStatusSheetUi? = null,
    val returnFlow: ChequeReturnUi? = null,
    val confirm: ChequeConfirmUi? = null,
    val datePicker: ChequeDatePickerUi? = null,
    val writeCount: Int = 0,
)
