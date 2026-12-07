package com.maymoney.app.ui.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update

/**
 * ViewModel صفحهٔ «دفتر تراکنش‌ها و اسناد» (مرحلهٔ ۵ج، فقط-خواندنی). هر تغییر زبانه یا جست‌وجو نمایهٔ تازه
 * ([GetTransactionListUseCase.index]) می‌سازد و ردیف‌ها با Paging 3 صفحه‌به‌صفحه از [GetTransactionListUseCase.page]
 * خوانده می‌شوند. هیچ نوشتنی انجام نمی‌شود.
 */
class TransactionsViewModel(
    private val getTransactionList: GetTransactionListUseCase,
    private val storedValues: StoredValueRepository,
    /** «امروز» شمسی دستگاه برای برچسب «امروز/دیروز» (اسکریپت 105). */
    private val localToday: () -> JalaliDate,
    private val pageSize: Int = PAGE_SIZE,
) : ViewModel() {
    private val _state = MutableStateFlow(TransactionsUiState())
    /** زبانه، جست‌وجو و نسل بارگذاری (برای [refresh] پس از تغییر داده). */
    private val request = MutableStateFlow(Triple(TransactionListFilter.All, "", 0))

    /** وضعیت سرصفحه. */
    val state: StateFlow<TransactionsUiState> = _state.asStateFlow()

    /** ردیف‌های صفحه‌بندی‌شده برای زبانه و جست‌وجوی فعلی. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val rows: Flow<PagingData<TransactionListRowUi>> = request
        .flatMapLatest { (filter, query, _) -> pages(filter, query) }
        .cachedIn(viewModelScope)

    private fun pages(filter: TransactionListFilter, query: String): Flow<PagingData<TransactionListRowUi>> = flow {
        val settings = HomeSettings(
            currencyRaw = raw(HomeSettings.KEY_CURRENCY),
            numberFormatRaw = raw(HomeSettings.KEY_NUM_FORMAT) ?: raw(HomeSettings.KEY_NUMBER_FORMAT),
            themeRaw = raw(HomeSettings.KEY_THEME),
        )
        val index = getTransactionList.index(filter, query)
        val today = localToday()
        _state.update {
            it.copy(
                countText = TransactionsFormatter.countText(index.count),
                reversalCount = TransactionsFormatter.reversalBadge(index.reversalCount),
                errorMessage = null,
                themeRaw = settings.themeRaw,
            )
        }
        val pager = Pager(PagingConfig(pageSize = pageSize, initialLoadSize = pageSize, enablePlaceholders = false)) {
            TransactionListPagingSource(index.entries, { positions -> getTransactionList.page(positions) }) { entry, item ->
                when (entry) {
                    is TransactionListEntry.Header -> TransactionsFormatter.day(entry.day, today, settings)
                    is TransactionListEntry.Item -> item?.let { TransactionsFormatter.item(it, settings) }
                }
            }
        }
        emitAll(pager.flow)
    }.catch { error ->
        if (error is CancellationException) throw error
        _state.update { it.copy(errorMessage = error.message ?: error::class.java.simpleName) }
        emit(PagingData.empty())
    }

    /** زبانهٔ بالای فهرست (مثل `useState` در WebView ذخیره نمی‌شود). */
    fun selectFilter(filter: TransactionListFilter) {
        _state.update { it.copy(filter = filter) }
        request.update { it.copy(first = filter) }
    }

    /** متن کادر جست‌وجو. */
    fun search(query: String) {
        _state.update { it.copy(query = query) }
        request.update { it.copy(second = query) }
    }

    /** بازخوانی نمایه (مثلاً پس از مهاجرت داده در پیش‌نمایش debug). */
    fun refresh() {
        request.update { it.copy(third = it.third + 1) }
    }

    private suspend fun raw(key: String): String? = storedValues.get(key)?.rawValue

    companion object {
        const val PAGE_SIZE = 30
    }
}
