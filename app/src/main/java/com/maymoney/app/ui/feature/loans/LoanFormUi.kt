package com.maymoney.app.ui.feature.loans

/**
 * فرم تمام‌صفحهٔ افزودن/ویرایش وام یا خرید اقساطی (فاز C، C-5b؛ `_q` در `067-inline.js`): متن‌ها به نوع وابسته‌اند و مبالغ آماده
 * (قالب ارقام صفحه). «الگوهای پرکاربرد سریع» (پنهان با 193) و «نام فروشگاه / ارائه‌دهنده» (پنهان با CSS
 * `data-hesabno-optional-store-provider-field`) کشیده نمی‌شوند.
 */
data class LoanFormUi(
    val title: String,
    val icon: String,
    val submitLabel: String,
    val error: String?,
    // مشخصات
    val detailsTitle: String,
    val nameLabel: String,
    val namePlaceholder: String,
    val name: String,
    val nameInvalid: Boolean,
    val iconsOpen: Boolean,
    val icons: List<LoanFormIconUi>,
    val principalLabel: String,
    val principalText: String,
    val principalSummary: String?,
    val principalInvalid: Boolean,
    val receiveLabel: String,
    val receiveDate: LoanFormDateUi,
    // پیش‌پرداخت (خرید اقساطی / سایر اقساط)
    val down: LoanFormDownUi?,
    // قرعه‌کشی
    val lottery: LoanFormLotteryUi?,
    // حساب بانکی و وضعیت واریز (دامنهٔ وام‌ها)
    val bank: LoanFormBankUi?,
    // اقساط
    val installmentsTitle: String,
    val countLabel: String,
    val countText: String,
    val countInvalid: Boolean,
    val installmentLabel: String,
    val installmentPlaceholder: String,
    val installmentText: String,
    val installmentSummary: String?,
    val installmentInvalid: Boolean,
    val preview: List<LoanFormPreviewUi>,
    val firstDueLabel: String,
    val firstDue: LoanFormDateUi,
    val periodText: String,
    val periodOpen: Boolean,
    val periods: List<String>,
    val description: String,
    val spentDialog: Boolean,
    val currency: String,
)

/** شکلک شبکهٔ «تغییر آیکون» (`Nq`). */
data class LoanFormIconUi(val icon: String, val label: String, val selected: Boolean)

/** جعبهٔ تاریخ `B0`: برچسب («(امروز) …»)، روز بعد فعال (تاریخ‌های بی سقف همیشه). */
data class LoanFormDateUi(val label: String, val canNext: Boolean)

data class LoanFormDownUi(
    val on: Boolean,
    val text: String,
    val summary: String?,
    val invalid: Boolean,
    val account: LoanAccountUi,
    /** «مانده قابل تقسیط:» یا null. */
    val financed: String?,
)

data class LoanFormLotteryUi(val note: String, val on: Boolean, val account: LoanAccountUi, val date: LoanFormDateUi)

data class LoanFormBankUi(
    val spent: Boolean,
    /** حساب واریز (null وقتی «قبلاً خرج شده» روشن است). */
    val destination: LoanAccountUi?,
    /** کلید کارمزد (فقط وام بانکی و «قبلاً خرج شده» خاموش). */
    val feeToggle: Boolean,
    val feeOn: Boolean,
    val feeText: String,
    val feeSummary: String?,
    val feeInvalid: Boolean,
    val feeAccount: LoanAccountUi,
)

/** ردیف کارت خلاصه: برچسب، مقدار (مبلغ قالب‌دار یا متن) و رنگ. */
data class LoanFormPreviewUi(val label: String, val value: String, val tone: Tone) {
    enum class Tone { INSTALLMENT, TOTAL, DOWN, PROFIT, ZERO, LESS }
}
