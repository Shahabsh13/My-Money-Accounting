package com.maymoney.app.ui.feature.loans

import com.maymoney.app.domain.JalaliDate

/**
 * پنجرهٔ «پرداخت و تسویه قسط» (`Sq` + لایهٔ `wrapPaymentJsx`): خلاصهٔ قسط، ردیف تاریخ `B0` (سقف امروز، روز قبل/بعد)، حساب
 * پرداخت‌کننده (`Oo`)، «شرح / توضیحات» و «تصویر فیش / سند پیوست» (C-5: انتخاب تصویر فقط ظاهر).
 */
data class LoanPayUi(
    val installmentPosition: Int,
    val loanName: String,
    val numberText: String,
    val amountText: String,
    val date: JalaliDate,
    val dateLabel: String,
    val canNext: Boolean,
    val account: LoanAccountUi,
    val notes: String,
)

/** «ثبت دریافت وجه قرعه‌کشی» (`zt`): مبلغ کل، تاریخ (B91: با انتخابگر تقویمی)، حساب واریز (`Oo` کهربایی). */
data class LoanLotteryUi(
    val loanPosition: Int,
    val amountText: String,
    val dateText: String,
    val account: LoanAccountUi,
)

/** جعبهٔ انتخاب حساب `Oo`: نام یا null (متن راهنما)، تصویر/شکلک حساب. */
data class LoanAccountUi(val name: String?, val picture: String?, val placeholder: String)

/** پنجرهٔ تأیید وسط صفحه: «لغو وضعیت پرداخت قسط» یا «حذف …». */
data class LoanConfirmUi(val kind: Kind, val position: Int, val title: String, val message: String) {
    enum class Kind { CANCEL_PAYMENT, DELETE }
}

/** انتخابگر تقویمی پنجرهٔ پرداخت (سقف امروز) یا قرعه (بی سقف). */
data class LoanDatePickerUi(
    val value: JalaliDate,
    val today: JalaliDate,
    val max: JalaliDate?,
    val forPay: Boolean,
    /** C-5b: تاریخ فرم وام («receive»، «lottery»، «firstDue») یا null برای پنجره‌های C-5. */
    val formTarget: String? = null,
)
