package com.maymoney.app.ui.feature.permissions

/**
 * وضعیت صفحهٔ «آموزش پیامک بانک» (B179، ۲۰۲۶-۱۲-۳۰؛ رفتار تازه). با پیامک نامفهوم ([body] نه null): انتخاب مبلغ از عددهای متن
 * ([choices]، رقم فارسی و «,»)، نوع ([type]: `expense`/`income`)، بانک و شمارهٔ فرستنده؛ بی پیامک فقط بانک و شمارهٔ فرستنده.
 */
data class SmsSampleUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val body: String? = null,
    val sender: String = "",
    val choices: List<String> = emptyList(),
    val selectedChoice: Int? = null,
    val type: String? = null,
    val banks: List<SmsSampleBankUi> = emptyList(),
    val selectedBank: String? = null,
    val message: String? = null,
    val busy: Boolean = false,
    /** ذخیره یا کنار گذاشتن انجام شد: پیام کوتاه و بستن صفحه (میزبان مصرف می‌کند). */
    val done: String? = null,
    val added: Int = 0,
)
