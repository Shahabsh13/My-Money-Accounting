package com.maymoney.app.domain.model

/**
 * فرم «تعریف تراکنش دوره‌ای جدید» / «ویرایش تراکنش دوره‌ای» (`Eq` در `067-inline.js`، فاز C، C-7). همان state های React:
 * `l` نوع، `u` عنوان، `f` مبلغ (ارقام لاتین؛ قالب `Ot` را رابط می‌زند)، `p` سرفصل، `g` حساب مبدأ، `y` حساب مقصد، `k` دوره،
 * `_` ضریب تکرار، `T` روز ماه، `I` تاریخ شروع، `E`/`X` تاریخ پایان (فقط از قاعدهٔ قبلی؛ فرم کادری برای آن ندارد)، `ee` حداکثر
 * دفعات (متن)، `W` ثبت خودکار، `re` روزهای یادآوری، `Q` توضیحات.
 */
data class RecurringFormDraft(
    val type: String,
    val title: String,
    val amountDigits: String,
    val category: String,
    val fromAccount: String,
    val toAccount: String,
    val frequency: String,
    val intervalValue: Long,
    val dayOfMonth: Long,
    val startDate: String,
    val endDateEnabled: Boolean,
    val endDate: String,
    val maxExecutions: String,
    val autoCreate: Boolean,
    val remindDaysBefore: Long,
    val description: String,
)
