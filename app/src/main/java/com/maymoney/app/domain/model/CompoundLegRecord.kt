package com.maymoney.app.domain.model

/**
 * یک قلم ذخیره‌شدهٔ `compoundSources`/`compoundDestinations` سند مرکب (`Bt` در `Vq`، `067-inline.js`):
 * `{id, account, amount, description?}`. [id] شناسهٔ ردیف (`src-1`، `dst-…`) با نوع JS آن؛ [description] null یعنی کلید نبود.
 */
data class CompoundLegRecord(
    val id: LegacyId?,
    val account: String?,
    val amount: Long?,
    val description: String? = null,
)
