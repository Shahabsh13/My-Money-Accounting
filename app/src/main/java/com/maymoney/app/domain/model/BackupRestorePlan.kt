package com.maymoney.app.domain.model

/**
 * نقشهٔ خشک (dry-run) بازیابی بخش `storageData` (همان `planRestore` در `src/domain/backup.js`): کلیدهای نوشتنی، حذفی و
 * دست‌نخورده. [skipped] کلیدهایی است که Native هرگز نمی‌نویسد (`hesabno:currency`؛ تصمیم مالک: کاملاً ریالی). هیچ چیزی اجرا
 * نمی‌شود؛ اجرای واقعی فاز ج است.
 */
data class BackupRestorePlan(
    val ok: Boolean,
    val legacy: Boolean,
    val writes: List<String>,
    val deletes: List<String>,
    val untouched: List<String>,
    val skipped: List<String>,
)
