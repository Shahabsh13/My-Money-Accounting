package com.maymoney.app.data.backup

/**
 * کلید/مقدارهای ذخیره‌ای یک فایل پشتیبان، بی‌اتلاف و به ترتیب فایل ([values]، فقط رشته‌ها؛ [deletes] کلیدهای null که
 * بازیابی WebView پاک می‌کند). [source] از کدام بخش خوانده شد؛ [notRestored] فیلدهای سطح بالایی که WebView هنگام بازیابی
 * نمی‌نویسد ولی در فایل هست؛ [invalidKeys] مقدارهای غیررشته/غیرnull `storageData`؛ [envelopeCurrency] فیلد `currency`
 * پاکت، دست‌نخورده (Native هرگز با آن چیزی را تبدیل نمی‌کند و `hesabno:currency` نمی‌نویسد).
 */
data class BackupStorageSnapshot(
    val source: Source,
    val values: LinkedHashMap<String, String>,
    val deletes: List<String>,
    val notRestored: List<String>,
    val invalidKeys: List<String>,
    val envelopeCurrency: String?,
) {
    enum class Source { STORAGE_DATA, ENTRIES, ARRAYS, ENCRYPTED_ENTRIES }
}
