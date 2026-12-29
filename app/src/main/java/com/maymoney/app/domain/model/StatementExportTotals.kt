package com.maymoney.app.domain.model

/**
 * جمع‌های خروجی PDF و خلاصهٔ کپی‌شدهٔ «گزارش صورتحساب» (`{totalDebit, totalCredit, finalBalance}`). null یعنی `undefined`: WebView این
 * سه را از فیلدهای ناموجود `_e.totalDebits`/`_e.totalCredits`/`_e.balance` می‌گیرد (B144)؛ Native جمع گردش بدهکار/بستانکار بازه و
 * ماندهٔ پایان بازه را می‌دهد.
 */
data class StatementExportTotals(
    val totalDebit: Long?,
    val totalCredit: Long?,
    val finalBalance: Long?,
)
