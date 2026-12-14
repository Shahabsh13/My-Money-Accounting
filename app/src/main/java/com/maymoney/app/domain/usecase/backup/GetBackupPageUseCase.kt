package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.DataHealthReport
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.repository.BackupPageRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.CloudDriveStatusRepository
import com.maymoney.app.domain.usecase.cheques.ChequePageRules

/**
 * دادهٔ فقط-خواندنی پنجرهٔ «پشتیبان‌گیری و بازیابی» و صفحهٔ «فایل‌های خروجی» (بند ۷). هیچ چیز نمی‌نویسد.
 *
 * @param logos لوگوهای رسمی بانک (069) برای مقدار «بانک X» خلاصهٔ نمایشگر خروجی؛ null ⇒ بی‌لوگو.
 */
class GetBackupPageUseCase(
    private val repository: BackupPageRepository,
    private val drive: CloudDriveStatusRepository,
    private val logos: BankLogoRepository? = null,
) {
    /** دادهٔ زبانهٔ پشتیبان‌گیری. */
    suspend operator fun invoke(): BackupPageSource =
        BackupPageSource(repository.getLastBackupDate(), repository.getDocumentCount(), drive.current())

    /** «بررسی سلامت داده‌ها» روی ۲۲ کلید 078. */
    suspend fun checkHealth(): DataHealthReport =
        DataHealthRules.check(repository.getDataHealthProbes(DataHealthRules.KEYS.map { it.first }))

    /** `hesabno:exported_files`. */
    suspend fun exportedFiles(): List<ExportedFileRecord> = repository.getExportedFiles()

    /** لوگوی 069 هر مقدار «بانک X» در `summaryStats` قلم‌ها، با کلید همان مقدار. */
    suspend fun summaryLogos(files: List<ExportedFileRecord>): Map<String, ByteArray> {
        val source = logos ?: return emptyMap()
        val values = files.flatMap { f -> f.summaryStats.map { it.second } }.toSet()
        return values.mapNotNull { v -> ChequePageRules.bankLogoKey(v)?.let { key -> source.logo(key)?.let { v to it } } }.toMap()
    }
}
