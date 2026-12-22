package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.domain.model.TransactionDeleteUndo

/**
 * پیام کوتاه `.hn-toast` (078 + 235) پس از ثبت/ویرایش/حذف سند: [text] بی «✓»/«🗑️» پایانی؛ [undo] غیر null یعنی دکمهٔ
 * «برگرداندن» و ۶ ثانیه (حذف، `__hesabnoUndoTransaction`)، وگرنه ۳ ثانیه. [id] هر پیام تازه را از قبلی جدا می‌کند.
 */
data class TransactionToastUi(
    val id: Long,
    val text: String,
    val undo: TransactionDeleteUndo? = null,
    /** فاز C (C-3): «برگرداندن» که صاحب پیام خودش اجرا می‌کند (حذف سرفصل، `__hesabnoUndoAccount`). */
    val undoKey: Long? = null,
) {
    /** دکمهٔ «برگرداندن» دیده می‌شود. */
    val hasUndo: Boolean get() = undo != null || undoKey != null

    val durationMs: Long get() = if (hasUndo) UNDO_MS else PLAIN_MS

    companion object {
        const val PLAIN_MS = 3000L
        const val UNDO_MS = 6000L

        private val counter = java.util.concurrent.atomic.AtomicLong()

        /** شناسهٔ یکتای پیام تازه در کل برنامه (پیام فرم ثبت و پیام فهرست هم‌شناسه نمی‌شوند). */
        fun nextId(): Long = counter.incrementAndGet()

        /** `String(label).replace(/\s*[✓🗑️]+\s*$/u, "")`. */
        fun clean(label: String): String = label.replace(Regex("\\s*[✓\\x{1F5D1}\\x{FE0F}]+\\s*$"), "")
    }
}
