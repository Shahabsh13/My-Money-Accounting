package com.maymoney.app.domain.model

/**
 * وضعیت فرم افزودن/ویرایش وام یا خرید اقساطی (فاز C، برش C-5b)؛ هم‌نام با state کامپوننت `_q` در `067-inline.js`. مبالغ متن خام
 * ورودی‌اند (مثل `y`/`W`/`Pe`/`oe`، شاید با جداکننده یا ارقام فارسی) و [countText] فقط رقم لاتین (`R`). [domain] «loans» یا «purchases»
 * (`m`)، [editingPosition] جایگاه وام در ویرایش (`a`) یا null برای «ثبت … جدید».
 */
data class LoanFormDraft(
    val domain: String,
    val editingPosition: Int?,
    /** `p`: bank_loan / org_loan / personal / purchase / lottery / other_installment (یا نوع ناشناختهٔ وام ویرایشی). */
    val type: String,
    val name: String,
    val principalText: String,
    val receiveDate: String,
    val icon: String,
    /** `T`: شبکهٔ آیکون‌ها باز است. */
    val iconsOpen: Boolean,
    /** `I`: «مبلغ وام قبلاً خرج شده است»؛ null = کلید در وام ویرایشی نبود (`undefined`، در ذخیره هم نوشته نمی‌شود). */
    val alreadySpent: Boolean?,
    /** `E`: پنجرهٔ «توجه حسابداری». */
    val spentDialog: Boolean,
    val destination: String,
    val hasDown: Boolean,
    val downText: String,
    val downAccount: String,
    /** `Q`: تاریخ پیش‌پرداخت (در فرم ورودی ندارد؛ امروزِ باز شدن یا مقدار وام ویرایشی). */
    val downDate: String,
    val seller: String,
    val lotteryReceived: Boolean,
    val lotteryAccount: String,
    val lotteryDate: String,
    val lotteryNote: String,
    val hasFee: Boolean,
    val feeText: String,
    val feeAccount: String,
    val countText: String,
    val installmentText: String,
    /** `Fe`: مبلغ قسط دستی وارد شده (قسط خودکار خاموش). */
    val installmentManual: Boolean,
    val firstDue: String,
    val period: Long,
    val description: String,
    /** `O`: پیام خطای بالای فرم. */
    val error: String?,
    /** `_ls`: یک بار ارسال شد (حلقه‌های نامعتبر). */
    val submitted: Boolean,
)
