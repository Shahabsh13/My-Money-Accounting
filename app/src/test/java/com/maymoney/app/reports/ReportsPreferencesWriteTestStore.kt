package com.maymoney.app.reports

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.repository.ReportsPreferencesWriteRepositoryImpl
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.reports.EditReportsPreferencesUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetReportsModeUseCase
import com.maymoney.app.ui.feature.reports.ReportsTestData
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import kotlinx.coroutines.Dispatchers

/**
 * `stored_values` درون‌حافظه برای آزمون‌های ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، C-8b3): [ReportsPreferencesWriteRepositoryImpl]
 * **واقعی** روی یک `StoredValueDao` جعلی، [EditReportsPreferencesUseCase] و [ReportsViewModel] واقعی با دادهٔ مرجع ۵h. خواندن یا
 * نوشتن `hesabno:currency` آزمون را می‌شکند؛ `StoredValueRepository` صفحه فقط می‌خواند.
 */
class ReportsPreferencesWriteTestStore(seed: Map<String, String>) {
    val values: MutableMap<String, String> = LinkedHashMap(seed)
    var upserts = 0

    val dao = object : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) {
            check(value.storageKey != CURRENCY) { "Native must never write hesabno:currency" }
            upserts++
            values[value.storageKey] = value.rawValue
        }
        override suspend fun upsertAll(values: List<StoredValueEntity>) {
            values.forEach { upsert(it) }
        }
        override suspend fun get(storageKey: String): StoredValueEntity? {
            check(storageKey != CURRENCY) { "Native must never read hesabno:currency" }
            return values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValueEntity> = error("getAll must not be used")
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() = error("deleteAll must not be used")
        override suspend fun delete(storageKey: String) = error("delete must not be used")
    }

    /** خواندن صفحه (تم، قالب ارقام، وضعیت اولیه)؛ `save` فقط شمرده می‌شود و باید صفر بماند. */
    val stored = ReportsTestData.Stored(values)

    private val advanced = object : ReportsAdvancedRepository {
        override suspend fun documentsBetween(fromDate: String, toDate: String): List<ReportDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? = null
        override suspend fun storedValue(key: String): String? = values[key]
    }

    val repository = ReportsPreferencesWriteRepositoryImpl(dao, io = Dispatchers.Unconfined)
    val edit = EditReportsPreferencesUseCase(repository)

    fun viewModel(today: JalaliDate, withWrites: Boolean = true) = ReportsViewModel(
        getSimpleReport = ReportsTestData.useCase(ReportsTestData.Transactions(ReportsTestData.transactions), stored),
        storedValues = stored,
        today = { today },
        localToday = { today },
        getMode = GetReportsModeUseCase(advanced),
        editPreferences = if (withWrites) edit else null,
    )

    companion object {
        const val CURRENCY = "hesabno:currency"
    }
}
