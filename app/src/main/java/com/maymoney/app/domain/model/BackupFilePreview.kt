package com.maymoney.app.domain.model

/**
 * فایل انتخاب‌شده برای بازیابی پس از «سپر سلامت» (`A` + `gq`): [analysis] نتیجه؛ [newAccounts] نام/نوع سرفصل‌های تازه؛ [existingNames]
 * نام سرفصل‌های فعلی (گزینه‌های «معادل با»)؛ [samples] پنج سند نخست (عنوان، حساب، دسته، مبلغ خام، تاریخ)؛ [report] متن «کپی گزارش آنالیز».
 */
data class BackupFilePreview(
    val analysis: BackupAnalysis,
    val newAccounts: List<BackupNewAccount>,
    val existingNames: List<String>,
    val samples: List<List<String?>>,
    val report: String,
)
