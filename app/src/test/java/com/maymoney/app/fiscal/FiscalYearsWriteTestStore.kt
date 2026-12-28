package com.maymoney.app.fiscal

import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.FiscalYearJsonMapper
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.FiscalYearWriteRepositoryImpl
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.fiscal.EditFiscalYearsUseCase
import com.maymoney.app.ui.feature.fiscal.FiscalYearsTestData
import com.maymoney.app.ui.feature.fiscal.FiscalYearsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonObject

/**
 * «سال مالی و دوره‌ها» روی جدول `fiscal_years` و `stored_values` درون‌حافظه (فاز C، C-9): `FiscalYearDao`/`StoredValueDao` جعلی، مخزن
 * و use case و ViewModel واقعی. منبع صفحه همان دادهٔ مرجع بند ۶ ([FiscalYearsTestData.source]) با دوره‌ها و سال فعال همین جدول‌ها
 * (پس از هر نوشتن دوباره خوانده می‌شود). [now] = `Date.now()`؛ `hesabno:currency = toman` هست تا ثابت شود خوانده نمی‌شود.
 */
class FiscalYearsWriteTestStore(
    yearsJson: String?,
    activeId: String?,
    theme: String? = null,
    scenario: String = "main",
    now: Long = 1767000000000L,
    withEdit: Boolean = true,
) {
    val rows = mutableListOf<FiscalYearEntity>()
    val values = linkedMapOf<String, String>()
    var writes = 0

    init {
        yearsJson?.let { raw ->
            (LegacyJson.parseToJsonElement(raw) as JsonArray).forEachIndexed { i, o -> rows += FiscalYearJsonMapper.fromJson(o.jsonObject, i).toEntity() }
        }
        activeId?.let { values["hesabno:active_fiscal_year_id"] = it }
        values["hesabno:currency"] = "toman"
        theme?.let { values["hesabno:theme"] = it }
    }

    private val dao = object : FiscalYearDao {
        override suspend fun insertAll(items: List<FiscalYearEntity>) { rows += items }
        override suspend fun getAll(): List<FiscalYearEntity> = rows.sortedBy { it.position }
        override suspend fun count(): Int = rows.size
        override suspend fun deleteAll() { rows.clear() }
    }

    private val storedDao = object : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) {
            check(value.storageKey != "hesabno:currency")
            writes++
            values[value.storageKey] = value.rawValue
        }
        override suspend fun upsertAll(values: List<StoredValueEntity>) = values.forEach { upsert(it) }
        override suspend fun get(storageKey: String): StoredValueEntity? = values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        override suspend fun getAll(): List<StoredValueEntity> = values.map { StoredValueEntity(it.key, it.value) }
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() = error("never")
    }

    private val runner = object : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) {
            val snapshot = rows.toList()
            val snapshotValues = LinkedHashMap(values)
            try {
                block()
            } catch (e: Throwable) {
                rows.clear(); rows += snapshot
                values.clear(); values.putAll(snapshotValues)
                throw e
            }
        }
    }

    private val stored = object : StoredValueRepository {
        override suspend fun get(storageKey: String): StoredValue? {
            check(storageKey != "hesabno:currency")
            return values[storageKey]?.let { StoredValue(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValue> = error("not used")
        override suspend fun save(value: StoredValue) = error("the page never saves through StoredValueRepository")
    }

    val repository = FiscalYearWriteRepositoryImpl(dao, storedDao, runner, Dispatchers.Unconfined)
    val useCase = EditFiscalYearsUseCase(repository) { now }

    private val base = FiscalYearsTestData.source(scenario)
    private val today = FiscalYearsTestData.today(scenario)

    val vm = FiscalYearsViewModel(
        getFiscalYearPage = { day ->
            check(day == today)
            base.copy(periods = dao.getAll().map { FiscalYearPageMapper.record(it.toDomain()) }, activeIdRaw = values["hesabno:active_fiscal_year_id"])
        },
        storedValues = stored,
        today = { today },
        edit = if (withEdit) useCase else null,
    )

    /** `hesabno:fiscal_years` بازسازی‌شده از جدول (مثل پشتیبان/مهاجرت). */
    fun yearsJson(): JsonArray = JsonArray(rows.sortedBy { it.position }.map { FiscalYearJsonMapper.toJson(it.toDomain()) })
}
