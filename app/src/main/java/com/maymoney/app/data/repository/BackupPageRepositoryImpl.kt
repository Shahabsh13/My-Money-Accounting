package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.DataHealthDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.mapper.ExportedFilesJsonMapper
import com.maymoney.app.domain.model.DataHealthProbe
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.repository.BackupPageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * خواندن فقط-خواندنی بند ۷ از Room: `stored_values` (`hesabno:last_backup_date`، `hesabno:exported_files` و مقدارهای خام
 * کارت سلامت) و شمارش‌های [DataHealthDao]. فقط `get`/`COUNT(*)`؛ هیچ نوشتنی (نه `hesabno:local_snapshots`، نه چیز دیگر) و
 * هیچ خواندن `hesabno:currency`.
 */
class BackupPageRepositoryImpl(
    private val storedValueDao: StoredValueDao,
    private val healthDao: DataHealthDao,
) : BackupPageRepository {
    override suspend fun getLastBackupDate(): String? = withContext(Dispatchers.IO) { storedValueDao.get(KEY_LAST_BACKUP)?.rawValue }

    override suspend fun getDocumentCount(): Int = withContext(Dispatchers.IO) { healthDao.countTransactions() }

    override suspend fun getDataHealthProbes(keys: List<String>): List<DataHealthProbe> = withContext(Dispatchers.IO) {
        keys.map { key ->
            val raw = storedValueDao.get(key)?.rawValue
            when {
                raw != null -> DataHealthProbe(key, present = true, validJson = isJson(raw))
                else -> DataHealthProbe(key, present = rows(key) > 0, validJson = true)
            }
        }
    }

    override suspend fun getExportedFiles(): List<ExportedFileRecord> = withContext(Dispatchers.IO) {
        ExportedFilesJsonMapper.fromJson(storedValueDao.get(KEY_EXPORTED_FILES)?.rawValue)
    }

    /** ردیف‌های جدول Native کلید [key] (کلید بی‌جدول ⇒ ۰؛ مقدار خامش در `stored_values` است). */
    private suspend fun rows(key: String): Int = when (key) {
        "hesabno:transactions" -> healthDao.countTransactions()
        "hesabno:accounts", "hesabno:accounts_v5" -> healthDao.countAccounts(key)
        "hesabno:checks" -> healthDao.countCheques()
        "hesabno:loans" -> healthDao.countLoans()
        "hesabno:installments" -> healthDao.countInstallments()
        "hesabno:recurring_rules" -> healthDao.countRecurringRules()
        "hesabno:budgets" -> healthDao.countBudgets()
        "hesabno:fiscal_years" -> healthDao.countFiscalYears()
        "hesabno:shortcuts" -> healthDao.countShortcuts()
        "hesabno:payambank:inbox" -> healthDao.countBankSms()
        "hesabno:user_profile" -> healthDao.countUserProfile()
        "hesabno:projects", "hesabno:familyMembers", "hesabno:family_members" -> healthDao.countCatalogItems(key)
        "hesabno:projectMeta", "hesabno:familyMemberMeta" -> healthDao.countCatalogMeta(key)
        else -> 0
    }

    companion object {
        const val KEY_LAST_BACKUP = "hesabno:last_backup_date"
        const val KEY_EXPORTED_FILES = "hesabno:exported_files"
        private val strict = Json

        /** همان پذیرش `JSON.parse` (سخت‌گیر؛ BOM یا متن خالی نامعتبر). */
        fun isJson(raw: String): Boolean = runCatching { strict.parseToJsonElement(raw) }.isSuccess
    }
}
