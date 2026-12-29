package com.maymoney.app.domain.model

/**
 * انتخاب‌های پنل تحلیل پیش از «اعمال» (`Te` در 067): [mode] جایگزینی کامل/ادغام (`W`)، [create] نام سرفصل‌های تازه‌ای که ساخته می‌شوند
 * (`ae`؛ null = پیش‌فرض WebView: همه)، [map] معادل‌سازی نام فایل ⇒ سرفصل موجود (`ne`) و [groups] نوع سرفصل تازه (`H`). واحد پول انتخاب
 * نمی‌شود (B148: Native کاملاً ریالی؛ مبلغ‌ها همان مقدار فایل).
 */
data class BackupRestoreChoice(
    val mode: BackupRestoreMode,
    val create: Set<String>? = null,
    val map: Map<String, String> = emptyMap(),
    val groups: Map<String, String> = emptyMap(),
)
