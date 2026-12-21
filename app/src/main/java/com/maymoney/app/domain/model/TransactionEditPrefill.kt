package com.maymoney.app.domain.model

/**
 * مقدارهای اولیهٔ فرم ویرایش سند ساده (اثر `useEffect` فرم `Vq` در `067-inline.js` وقتی `editingTransaction` دارد).
 *
 * @property documentKey `f.documentNumber || f.id` (متن «سند #» و شمارهٔ سند ذخیره‌شده).
 * @property description شرح پیش‌پر با قاعدهٔ `hasManualDescription`/`notes`/`title` همان فرم.
 * @property date `f.date` (خام؛ null یعنی نبود و فرم حد تاریخ سند را می‌گیرد).
 */
data class TransactionEditPrefill(
    val type: String,
    val documentKey: LegacyId?,
    val party: Account?,
    val wallet: Account?,
    val amount: Long?,
    val description: String,
    val feeEnabled: Boolean,
    val feeAmount: Long?,
    val date: String?,
)
