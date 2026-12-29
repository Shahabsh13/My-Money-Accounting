package com.maymoney.app.domain.usecase.exports

import com.maymoney.app.domain.model.ExportFile
import com.maymoney.app.domain.model.ExportedFileSavePlan
import com.maymoney.app.domain.repository.ExportedFilesWriteRepository

/**
 * کنش‌های نوشتنی خروجی‌ها (فاز C، C-9b): ثبت رکورد یک خروجی تازهٔ گزارش در بایگانی (`Vo`)، حذف یک قلم (`N`/`V$`)، «حذف همه»
 * (`y`/`H$`) و آماده‌سازی «ذخیره» (`j`). فقط پایگاه پیش‌نمایش؛ ذخیرهٔ خود فایل در دستگاه کار میزبان است.
 */
class EditExportedFilesUseCase(private val repository: ExportedFilesWriteRepository) {
    /** رکورد [file] را در بایگانی می‌گذارد. */
    suspend fun record(file: ExportFile) = repository.prepend(file.record)

    /** حذف قلم جای [position]؛ پیام `N` یا null اگر قلم نبود. */
    suspend fun delete(position: Int, title: String?): String? =
        if (repository.delete(position)) ExportFileRules.deleted(title) else null

    /** «حذف همه»؛ پیام `y`. */
    suspend fun clear(): String {
        repository.clear()
        return ExportFileRules.CLEARED
    }

    /** طرح «ذخیره» قلم جای [position] یا null اگر قلم نبود. */
    suspend fun savePlan(position: Int): ExportedFileSavePlan? = repository.saveSource(position)?.let(ExportFileRules::savePlan)
}
