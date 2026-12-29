package com.maymoney.app.fiscal

import com.maymoney.app.data.local.entity.FiscalYearEntity
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.FiscalYearPageMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.fiscal.EditFiscalYearsUseCase
import com.maymoney.app.ui.feature.fiscal.FiscalYearsTestData
import com.maymoney.app.ui.feature.fiscal.FiscalYearsViewModel
import kotlinx.serialization.json.JsonArray

/**
 * «سال مالی و دوره‌ها» روی جدول‌های درون‌حافظه (فاز C، C-9): همهٔ جدول‌ها، مخزن و use case از [FiscalCloseTestStore] (بخش ۲: سرفصل‌ها و
 * اسناد هم)، به‌علاوهٔ ViewModel واقعی. منبع صفحه همان دادهٔ مرجع بند ۶ ([FiscalYearsTestData.source]) با دوره‌ها، سال فعال، سرفصل‌ها و
 * مانده‌های همین جدول‌ها (پس از هر نوشتن دوباره خوانده می‌شود). [now] = `Date.now()`/`__hesabnoNextId()`؛ `hesabno:currency = toman` هست تا
 * ثابت شود خوانده نمی‌شود.
 */
class FiscalYearsWriteTestStore(
    yearsJson: String?,
    activeId: String?,
    theme: String? = null,
    scenario: String = "main",
    now: Long = 1767000000000L,
    withEdit: Boolean = true,
) {
    val tables = FiscalCloseTestStore(yearsJson, activeId, scenario, now, theme)
    val rows: MutableList<FiscalYearEntity> get() = tables.years
    val values: MutableMap<String, String> get() = tables.values
    val writes: Int get() = tables.writes
    val repository = tables.repository
    val useCase: EditFiscalYearsUseCase = tables.useCase

    private val stored = object : StoredValueRepository {
        override suspend fun get(storageKey: String): StoredValue? {
            check(storageKey != "hesabno:currency")
            return values[storageKey]?.let { StoredValue(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValue> = error("not used")
        override suspend fun save(value: StoredValue) = error("the page never saves through StoredValueRepository")
    }

    private val base = FiscalYearsTestData.source(scenario)
    private val today = FiscalYearsTestData.today(scenario)

    val vm = FiscalYearsViewModel(
        getFiscalYearPage = { day ->
            check(day == today)
            val accounts = tables.accountList()
            base.copy(
                periods = rows.sortedBy { it.position }.map { FiscalYearPageMapper.record(it.toDomain()) },
                activeIdRaw = values["hesabno:active_fiscal_year_id"],
                accounts = accounts,
                balances = tables.balances(),
                explicitRootPositions = accounts.indices.filter { AccountExtraFields.isExplicitRoot(accounts[it]) }.toSet(),
                documentCount = tables.transactions.size,
            )
        },
        storedValues = stored,
        today = { today },
        edit = if (withEdit) useCase else null,
    )

    /** `hesabno:fiscal_years` بازسازی‌شده از جدول (مثل پشتیبان/مهاجرت). */
    fun yearsJson(): JsonArray = tables.yearsJson()
}
