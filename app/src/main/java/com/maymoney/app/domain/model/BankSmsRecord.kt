package com.maymoney.app.domain.model

/**
 * قلم `hesabno:payambank:inbox` همان‌طور که صفحهٔ «پیامبانک هوشمند» (`zq`، ۵l) آن را می‌خواند.
 *
 * @property key کلید React و تطبیق (`id || rawText`).
 * @property amountText `String(amount)` در JS؛ null یعنی کلید نبود (`String(undefined)`).
 * @property hasBalance `balance !== undefined` (null صریح هم «دارد» حساب می‌شود و «مانده:» خالی نشان می‌دهد).
 * @property balanceText `String(balance)` وقتی [hasBalance].
 * @property registered درستی JS مقدار `isRegistered` (truthy).
 */
data class BankSmsRecord(
    val position: Int,
    val key: String,
    val bankName: String?,
    val rawText: String?,
    val type: String?,
    val amountText: String?,
    val hasBalance: Boolean,
    val balanceText: String?,
    val description: String?,
    val receivedAt: String?,
    val registered: Boolean,
)
