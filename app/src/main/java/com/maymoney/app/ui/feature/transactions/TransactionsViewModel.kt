package com.maymoney.app.ui.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.LinkedCancelOpen
import com.maymoney.app.domain.model.LinkedCancelResult
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.model.TransactionDeleteUndo
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionCardUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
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
import kotlinx.coroutines.launch

/**
 * ViewModel صفحهٔ «دفتر تراکنش‌ها و اسناد» (مرحلهٔ ۵ج). هر تغییر زبانه یا جست‌وجو نمایهٔ تازه
 * ([GetTransactionListUseCase.index]) می‌سازد و ردیف‌ها با Paging 3 صفحه‌به‌صفحه از [GetTransactionListUseCase.page]
 * خوانده می‌شوند. فاز C (C-1b): کارت بازشده ([toggle]، [focus])، «حذف» با پنجره و «برگرداندن» ([undo])، لغو سند وابسته
 * ([requestCancel]/[confirmCancel]) و قفل 201؛ نوشتن فقط در پایگاه دادهٔ Native با [editTransaction]، هرگز `stored_values`.
 */
class TransactionsViewModel(
    private val getTransactionList: GetTransactionListUseCase,
    private val storedValues: StoredValueRepository,
    /** «امروز» شمسی دستگاه برای برچسب «امروز/دیروز» (اسکریپت 105). */
    private val localToday: () -> JalaliDate,
    private val pageSize: Int = PAGE_SIZE,
    /** فاز C (C-1b): جزئیات کارت بازشده؛ null یعنی کارت باز نمی‌شود. */
    private val getCard: GetTransactionCardUseCase? = null,
    /** فاز C (C-1b): حذف، «برگرداندن» و لغو سند وابسته. */
    private val editTransaction: EditTransactionUseCase? = null,
) : ViewModel() {
    /** ردیف‌های تخت آخرین نمایه (برای نمایان کردن کارت با `H`). */
    private var entries: List<TransactionListEntry> = emptyList()
    private var settings = HomeSettings(numberFormatRaw = null, themeRaw = null)
    private var toastId = 0L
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
            numberFormatRaw = raw(HomeSettings.KEY_NUM_FORMAT) ?: raw(HomeSettings.KEY_NUMBER_FORMAT),
            themeRaw = raw(HomeSettings.KEY_THEME),
        )
        val index = getTransactionList.index(filter, query)
        this@TransactionsViewModel.settings = settings
        entries = index.entries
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

    // ---- فاز C (C-1b): کارت بازشده ----

    /** لمس سرِ کارت (`xe`): همان کارت بسته، کارت دیگر باز می‌شود. */
    fun toggle(position: Int) {
        if (_state.value.expanded == position) {
            _state.update { it.copy(expanded = null, card = null) }
            return
        }
        expand(position)
    }

    /** `H(id)`: کارت [position] باز و نمایان می‌شود (دکمه‌های «مشاهده … ↗»، «عطف به #»، «سند اصلاحی #N»). */
    fun focus(position: Int) {
        expand(position)
        val index = entries.indexOfFirst { it is TransactionListEntry.Item && it.position == position }
        if (index >= 0) _state.update { it.copy(scrollIndex = index + LIST_HEADER_ITEMS, scrollRequest = it.scrollRequest + 1) }
    }

    private fun expand(position: Int) {
        val load = getCard ?: return
        _state.update { it.copy(expanded = position, card = if (it.card?.position == position) it.card else null) }
        viewModelScope.launch {
            val details = runCatching { load(position) }.getOrNull()
            _state.update { s -> if (s.expanded == position) s.copy(card = details?.let { TransactionsFormatter.card(it, settings) }) else s }
        }
    }

    /** «ویرایش»/«حذف» قفل (201): فقط پنجرهٔ «این سند، سند پیوست دارد». true یعنی قفل بود. */
    private suspend fun lockedNotice(position: Int): Boolean {
        val notice = editTransaction?.lockNotice(position) ?: return false
        _state.update { it.copy(notice = notice) }
        return true
    }

    /** «حذف» کارت: سند وابسته ⇒ لغو ([requestCancel])، قفل ⇒ پنجرهٔ 201، وگرنه پنجرهٔ «حذف سند شماره #N» (`P(A)`). */
    fun requestDelete(position: Int) {
        val card = _state.value.card ?: return
        if (card.cancel) {
            requestCancel(position)
            return
        }
        viewModelScope.launch {
            if (lockedNotice(position)) return@launch
            val details = getCard?.invoke(position) ?: return@launch
            val key = Numbers.toPersianDigits(LinkedDocumentRules.truthyText(details.documentKey).orEmpty())
            _state.update {
                it.copy(
                    deleteDialog = TransactionListDeleteUi(
                        position = position,
                        title = "حذف سند شماره #$key",
                        subtitle = details.title,
                        amountText = HomeFormatter.money(details.amountWithFee, settings),
                        dateText = details.date?.let { d -> RelativeDateLabel.label(d, localToday()) }.orEmpty(),
                    ),
                )
            }
        }
    }

    /** «انصراف»، × یا لمس پس‌زمینهٔ پنجرهٔ حذف. */
    fun closeDelete() = _state.update { it.copy(deleteDialog = null) }

    /**
     * «بله، حذف شود» (`a(T.id)` = `oe`): سند فقط از پایگاه دادهٔ Native حذف و پیام «سند شماره #N حذف شد» با «برگرداندن» نشان
     * داده می‌شود (`__hesabnoUndoTransaction`).
     */
    fun confirmDelete() {
        val dialog = _state.value.deleteDialog ?: return
        val edit = editTransaction ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val undo = runCatching { edit.snapshot(dialog.position) }.getOrNull()
            val result = runCatching { edit.delete(dialog.position) }.getOrNull()
            _state.update { s ->
                when (result) {
                    is TransactionDeleteResult.Deleted -> s.copy(
                        deleteDialog = null, expanded = null, card = null, busy = false,
                        toast = TransactionToastUi(++toastId, deletedText(result.documentKey?.let(LinkedDocumentRules::truthyText)), undo),
                    )
                    is TransactionDeleteResult.Locked -> s.copy(deleteDialog = null, notice = result.notice, busy = false)
                    else -> s.copy(deleteDialog = null, busy = false)
                }
            }
            if (result is TransactionDeleteResult.Deleted) refresh()
        }
    }

    /** «لغو اصلاحی / لغو برگشت وجه / لغو سند پیوست» (رهگیری 201): پنجرهٔ تأیید، یا پنجرهٔ قفل وقتی خودش سند پیوست دارد. */
    fun requestCancel(position: Int) {
        val edit = editTransaction ?: return
        viewModelScope.launch {
            when (val open = edit.cancelOpen(position)) {
                is LinkedCancelOpen.Dialog -> _state.update { it.copy(cancelDialog = open.dialog, cancelPosition = position, cancelError = null) }
                is LinkedCancelOpen.Locked -> _state.update { it.copy(notice = open.notice) }
                LinkedCancelOpen.NotDependent, LinkedCancelOpen.Missing -> Unit
            }
        }
    }

    /** «انصراف» یا لمس پس‌زمینهٔ پنجرهٔ لغو. */
    fun closeCancel() = _state.update { it.copy(cancelDialog = null, cancelPosition = null, cancelError = null) }

    /**
     * «تأیید لغو …» (`cancelLinkedDocument`): سند وابسته برداشته و اسناد اصلی پاک‌سازی می‌شوند؛ مثل `__hesabnoSoftReload` فهرست تازه
     * و کارت بسته می‌شود (WebView پیام کوتاه نمی‌دهد). لغو ناموفق پیام خطای زیر پنجره را نشان می‌دهد.
     */
    fun confirmCancel() {
        val position = _state.value.cancelPosition ?: return
        val edit = editTransaction ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runCatching { edit.cancel(position) }.getOrElse { LinkedCancelResult.Blocked(it.message ?: EditTransactionUseCase.CANCEL_FAILED) }
            when (result) {
                is LinkedCancelResult.Cancelled -> {
                    _state.update { it.copy(cancelDialog = null, cancelPosition = null, cancelError = null, expanded = null, card = null, busy = false, toast = null) }
                    refresh()
                }
                is LinkedCancelResult.Blocked -> _state.update { it.copy(cancelError = result.message, busy = false) }
            }
        }
    }

    /** «متوجه شدم» یا لمس پس‌زمینهٔ پنجرهٔ قفل. */
    fun closeNotice() = _state.update { it.copy(notice = null) }

    /** دکمه‌ای که تا برش خودش وصل نیست ([action]: `correction`، `attachment`، `check-status`…). */
    fun unwired(action: String) = _state.update { it.copy(unwired = it.unwired + action) }

    /** پیش‌نمایش پیام کوتاه را برداشت. */
    fun consumeToast() = _state.update { it.copy(toast = null) }

    /** «برگرداندن»: سند حذف‌شده در همان ترتیب پیشین برمی‌گردد (B41) و [onDone] صفحهٔ فعلی را تازه می‌کند. */
    fun undo(undo: TransactionDeleteUndo, onDone: () -> Unit = {}) {
        val edit = editTransaction ?: return
        viewModelScope.launch {
            runCatching { edit.restore(undo) }
            refresh()
            onDone()
        }
    }

    companion object {
        const val PAGE_SIZE = 30

        /** ردیف‌های ثابت پیش از فهرست در `LazyColumn` (سرصفحه، جست‌وجو). */
        const val LIST_HEADER_ITEMS = 2

        /** `Pe(\`سند شماره #${te(Le)} حذف شد 🗑️\`)` پس از حذف ایموجی پایانی (`__hesabnoToast`). */
        fun deletedText(key: String?): String = TransactionToastUi.clean("سند شماره #" + Numbers.toPersianDigits(key.orEmpty()) + " حذف شد 🗑️")
    }
}
