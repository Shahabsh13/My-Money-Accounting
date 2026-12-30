package com.maymoney.app.domain.model

/**
 * پیامک خوانده‌شده از گوشی (صندوق ورودی یا رسیدهٔ زنده)، همان شیء JSON که `MainActivity` به WebView می‌داد:
 * `{id: "native-sms-<_id یا زمان>", address, body, date}` (`queryBankSmsFromDevice`/`deliverIncomingSmsToWeb`).
 * [body] null یعنی متن رشته‌ای نبود (`typeof it.body !== "string"` ⇒ کنار می‌رود)؛ [date] null یا ۰ یعنی بی زمان.
 */
data class DeviceSms(
    val id: String?,
    val address: String?,
    val body: String?,
    val date: Long?,
)
