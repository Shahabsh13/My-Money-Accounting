package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.DataHealthReport
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.repository.BackupPageRepository
import com.maymoney.app.domain.repository.CloudDriveStatusRepository

/**
 * دادهٔ فقط-خواندنی پنجرهٔ «پشتیبان‌گیری و بازیابی» و صفحهٔ «فایل‌های خروجی» (بند ۷). هیچ چیز نمی‌نویسد.
 */
class GetBackupPageUseCase(
    private val repository: BackupPageRepository,
    private val drive: CloudDriveStatusRepository,
) {
    /** دادهٔ زبانهٔ پشتیبان‌گیری. */
    suspend operator fun invoke(): BackupPageSource =
        BackupPageSource(repository.getLastBackupDate(), repository.getDocumentCount(), drive.current())

    /** «بررسی سلامت داده‌ها» روی ۲۲ کلید 078. */
    suspend fun checkHealth(): DataHealthReport =
        DataHealthRules.check(repository.getDataHealthProbes(DataHealthRules.KEYS.map { it.first }))

    /** `hesabno:exported_files`. */
    suspend fun exportedFiles(): List<ExportedFileRecord> = repository.getExportedFiles()
}
