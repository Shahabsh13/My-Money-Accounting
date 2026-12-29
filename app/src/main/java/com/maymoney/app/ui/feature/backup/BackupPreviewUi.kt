package com.maymoney.app.ui.feature.backup

import com.maymoney.app.domain.model.BackupFilePreview
import com.maymoney.app.domain.model.BackupRestoreMode

/**
 * پنل «سپر سلامت فایل: ساختار فایل سالم و معتبر است ✓» پس از تحلیل: [preview] نتیجه، [text] متن فایل، [mode] (`W`)، [create] (`ae`)،
 * [map] (`ne`)، [groups] (`H`) و [samplesOpen] (`Q`).
 */
data class BackupPreviewUi(
    val preview: BackupFilePreview,
    val text: String,
    val mode: BackupRestoreMode,
    val create: Set<String>,
    val map: Map<String, String> = emptyMap(),
    val groups: Map<String, String> = emptyMap(),
    val samplesOpen: Boolean = false,
    /** لوگوی بانک هر حساب تازهٔ «بانک …» (`hesabno-bank-mark` 069). */
    val logos: Map<String, ByteArray> = emptyMap(),
    /** «بازه زمانی اسناد»: برچسب تاریخ لایهٔ 105 («جمعه، ۱ آبان ۱۴۰۵»؛ خالی ⇒ «—»). */
    val dateFromLabel: String = "",
    val dateToLabel: String = "",
) {
    companion object {
        /**
         * مبلغ نمونه `Ot(String(amount))` و تاریخ `te(date)`: ارقام فارسی با جداکنندهٔ هزارگان «,» (B154، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۷:۱۴؛
         * WebView بی تنظیم «،» می‌کشید). [s] = عنوان، حساب، دسته، مبلغ خام، تاریخ.
         */
        fun sampleAmount(s: List<String?>): String {
            // `Ot`: ارقام (فارسی/لاتین) نگه داشته و سه‌تایی گروه می‌شوند؛ منفی در WebView «» می‌شود، Native «-» (همان B143).
            val raw = com.maymoney.app.core.format.Numbers.normalizeDigits(s.getOrNull(3).orEmpty())
            val digits = raw.filter { it in '0'..'9' }
            val amount = if (digits.isEmpty()) "" else {
                (if (raw.contains('-') || raw.contains('−')) "-" else "") + com.maymoney.app.core.format.NumberFormatPreference.group(digits, ",")
            }
            return com.maymoney.app.core.format.Numbers.toPersianDigits("$amount (${s.getOrNull(4).orEmpty()})")
        }
    }
}
