package com.maymoney.app.domain.model

/**
 * یک مقدار فایل پشتیبان با همان معناهایی که `gq` در WebView از آن می‌گیرد: [kind]، [text] (فقط وقتی رشتهٔ JSON است، برای
 * مقایسهٔ `===`)، [jsString] (`String(value)` جاوااسکریپت) و [jsNumber] (`Number(value)`؛ NaN برای نامعتبر). لایهٔ داده این
 * مقادیر را از JSON می‌سازد تا دامنه بی‌نیاز از serialization بماند.
 */
data class BackupField(
    val kind: BackupFieldKind,
    val text: String? = null,
    val jsString: String = "undefined",
    val jsNumber: Double = Double.NaN,
) {
    /** truthy بودن JS. */
    val truthy: Boolean
        get() = when (kind) {
            BackupFieldKind.ABSENT, BackupFieldKind.NULL -> false
            BackupFieldKind.BOOLEAN -> jsString == "true"
            BackupFieldKind.NUMBER -> jsNumber != 0.0 && !jsNumber.isNaN()
            BackupFieldKind.STRING -> !text.isNullOrEmpty()
            BackupFieldKind.ARRAY, BackupFieldKind.OBJECT -> true
        }

    companion object {
        val ABSENT = BackupField(BackupFieldKind.ABSENT)
    }
}
