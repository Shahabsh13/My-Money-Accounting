package com.maymoney.app.domain.model

/**
 * یک ردیف «تراکنش‌ها به تفکیک روز» (`V9` + لایه‌های 166/190): برای سند مرکب یک ردیف به ازای هر قلم مقصد و هر قلم مبدأ درآمدی
 * ([leg])، وگرنه یک ردیف برای سند. [icon] شکلک حساب ردیف (تصویر سرفصل یا 💸/💰/🔄/↩️)، [iconLabel] توضیح دسترسی آن، [title]
 * عنوان (نام حساب قلم برای سند مرکب)، [line] خط «از: …/به: …»، [amount] مبلغ نمایشی (همیشه نامنفی)، [sign] علامت، [reversed]
 * سندی که سند اصلاحی دارد (خط‌خورده با «برگشت‌خورده») و [invalidAmount] مبلغ غیرعددی (۰ با نشان ⚠، تصمیم ۷).
 */
data class ExpenseIncomeDayRow(
    val position: Int,
    val icon: String,
    val iconLabel: String,
    val title: String,
    val line: String,
    val amount: Long,
    val sign: ExpenseIncomeRowSign,
    val reversed: Boolean,
    val invalidAmount: Boolean,
    val leg: Boolean,
)
