package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.ReportsPreferencesMapper
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.repository.ReportsPreferencesWriteRepository
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.ReportsPreferenceRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، C-8b3) در `stored_values` پایگاه پیش‌نمایش Native. هرگز `kv_store` و هرگز
 * `hesabno:currency`.
 */
class ReportsPreferencesWriteRepositoryImpl(
    private val dao: StoredValueDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ReportsPreferencesWriteRepository {
    override suspend fun get(key: String): String? = withContext(io) { dao.get(checked(key))?.rawValue }

    override suspend fun save(key: String, value: String) = withContext(io) { dao.upsert(StoredValueEntity(checked(key), value)) }

    override suspend fun saveSimpleReports(settings: SimpleReportSettings) = withContext(io) {
        val current = ReportPeriodRules.KEYS.associateWith { dao.get(it)?.rawValue }
        val json = ReportsPreferencesMapper.customRange(settings.custom, current[ReportPeriodRules.KEY_CUSTOM_RANGE])
        val changed = ReportsPreferenceRules.simpleValues(settings, json)
            .filter { current[it.key] != it.value }
            .map { StoredValueEntity(it.key, it.value) }
        if (changed.isNotEmpty()) dao.upsertAll(changed)
    }

    private fun checked(key: String): String {
        require(key in ALLOWED) { "reports preferences never touch $key" }
        return key
    }

    companion object {
        private val ALLOWED = ReportPeriodRules.KEYS.toSet() +
            setOf(ReportsPreferenceRules.KEY_DATE_FILTER, com.maymoney.app.domain.usecase.reports.advanced.ReportsModeRules.KEY_REPORTS_MODE)
    }
}
