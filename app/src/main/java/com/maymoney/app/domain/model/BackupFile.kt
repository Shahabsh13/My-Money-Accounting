package com.maymoney.app.domain.model

/**
 * تصویر خواندنی یک فایل انتخاب‌شده برای بازیابی (بند ۷)، همان چیزی که `U4` + `gq` در WebView از آن می‌خوانند. [validJson]
 * false یعنی متن JSON نیست. [root] نوع ریشه؛ [fields] فیلدهای سطح بالا (`format`، `version`، `currency`، `storageData` و
 * آرایه‌ها)؛ [accounts]/[transactions] قلم‌ها وقتی آرایه‌اند؛ [storageData] کلید/مقدار وقتی شیء است (به ترتیب فایل)؛
 * [invalidJsonStorageKeys] کلیدهای `storageData` که رشتهٔ ناخالی ولی JSON نامعتبرند؛ [parmisLike] تشخیص JSON پارمیس `U4`.
 */
data class BackupFile(
    val validJson: Boolean,
    val root: BackupFieldKind,
    val fields: Map<String, BackupField>,
    val accounts: List<BackupAccountFacts>?,
    val transactions: List<BackupDocumentFacts>?,
    val storageData: Map<String, BackupField>?,
    val invalidJsonStorageKeys: Set<String>,
    val parmisLike: Boolean,
) {
    /** فیلد سطح بالا یا [BackupField.ABSENT]. */
    fun field(name: String): BackupField = fields[name] ?: BackupField.ABSENT
}
