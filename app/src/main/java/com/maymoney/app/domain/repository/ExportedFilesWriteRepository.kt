package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.ExportedFileSaveSource

/**
 * نوشتن بایگانی «فایل‌های خروجی» (`hesabno:exported_files`) فقط در `stored_values` پایگاه پیش‌نمایش Native (هرگز `kv_store`؛ فاز C، C-9b).
 */
interface ExportedFilesWriteRepository {
    /** `Vo`: رکورد تازه در ابتدای آرایه با برش‌های WebView (جدول ≤ ۲۵ ردیف، HTML ≤ ۲۵۰۰۰ نویسه، هم‌شناسه‌ها حذف، حداکثر ۲۵ قلم). */
    suspend fun prepend(record: ExportedFileDraft)

    /** حذف فقط قلم جای [position] آرایهٔ ذخیره‌شده (B141)؛ false اگر چنین قلمی نیست. */
    suspend fun delete(position: Int): Boolean

    /** `H$`: حذف کامل کلید. */
    suspend fun clear()

    /** محتوای قلم جای [position] برای «ذخیره» یا null. */
    suspend fun saveSource(position: Int): ExportedFileSaveSource?
}
