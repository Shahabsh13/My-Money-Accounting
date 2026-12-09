package com.maymoney.app.domain.model

/**
 * یک گزینهٔ فهرست صفحهٔ «بیشتر» (کامپوننت `Wr` یا کارت «پروژه‌ها و اعضای خانواده» اسکریپت 077).
 *
 * @property id شناسهٔ پایدار مقصد (مثلاً `accounts`)؛ میزبان تصمیم می‌گیرد کدام مقصد Native است.
 * @property title عنوان.
 * @property description زیرنویس (برای پشتیبان‌گیری ممکن است «آخرین پشتیبان: …» باشد).
 */
data class MorePageItem(
    val id: String,
    val title: String,
    val description: String,
)
