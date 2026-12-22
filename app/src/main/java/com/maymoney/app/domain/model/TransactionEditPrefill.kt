package com.maymoney.app.domain.model

/**
 * مقدارهای اولیهٔ فرم ویرایش سند ساده (اثر `useEffect` فرم `Vq` در `067-inline.js` وقتی `editingTransaction` دارد).
 *
 * @property documentKey `f.documentNumber || f.id` (متن «سند #» و شمارهٔ سند ذخیره‌شده).
 * @property description شرح پیش‌پر با قاعدهٔ `hasManualDescription`/`notes`/`title` همان فرم.
 * @property date `f.date` (خام؛ null یعنی نبود و فرم حد تاریخ سند را می‌گیرد).
 * @property compound C-2: سند مرکب غیرانتقال (`fe`) با ردیف‌های [sources]/[destinations].
 * @property project/familyMember C-2: `f.project || ""`، `f.familyMember || ""`.
 * @property attachment C-2: `f.attachment || ""` (مرجع `attref:`، data URL یا نام).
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
    val compound: Boolean = false,
    val sources: List<CompoundLegDraft> = emptyList(),
    val destinations: List<CompoundLegDraft> = emptyList(),
    val project: String = "",
    val familyMember: String = "",
    val attachment: String = "",
)
