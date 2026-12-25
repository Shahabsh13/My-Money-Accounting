package com.maymoney.app.ui.feature.payambank

/**
 * زبانهٔ «پردازش و تست پیامک»: متن (`y`)، پیام وضعیت چسباندن (`pasteStatus`)، نتیجه (`k`) و کادر کهربایی «این پیامک با الگوهای
 * فعلی … شناسایی نشد» ([unknown] = بی‌نتیجه و `y.trim().length > 5`).
 */
data class SmsAnalyzerUi(
    val text: String = "",
    val status: String = "",
    val result: SmsAnalysisUi? = null,
    val unknown: Boolean = false,
)
