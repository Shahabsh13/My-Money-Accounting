package com.maymoney.app.ui.feature.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.maymoney.app.core.format.NumberFormatPreference
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.LinkedCancelOpen
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportRangePickerState
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.domain.model.LinkedCancelResult
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.model.TransactionDeleteUndo
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.CorrectionDocumentUseCase
import com.maymoney.app.domain.model.RefundSaveResult
import com.maymoney.app.ui.feature.addtransaction.AddTransactionFormatter
import com.maymoney.app.domain.usecase.transactions.GetTransactionCardUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import com.maymoney.app.domain.usecase.reports.ReportRangePickerRules
import com.maymoney.app.domain.usecase.transactions.LinkedDocumentRules
import com.maymoney.app.domain.usecase.transactions.TransactionFilterRules
import com.maymoney.app.ui.feature.home.HomeFormatter
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import com.maymoney.app.ui.state.AmountsVisibility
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
import kotlinx.coroutines.flow.flowOn
import com.maymoney.app.ui.state.BackgroundWork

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
    /** فاز C (C-2): پنجرهٔ «ویرایش مبلغ برگشت وجه» (132) برای رسید برگشت وجه. */
    private val correctionDocument: CorrectionDocumentUseCase? = null,
    /** فاز C (C-8b2): چشم سربرگ خانه (`hidden:x` در `R9`)؛ فقط حافظه، مشترک با [com.maymoney.app.ui.feature.home.HomeViewModel]. */
    private val visibility: AmountsVisibility = AmountsVisibility(),
) : ViewModel() {
    /** آخرین وضعیت چشم که ردیف‌ها و کارت با آن ساخته شده‌اند. */
    private var hidden = visibility.hidden.value
    /** ترتیب رسید برگشت وجهی که پنجرهٔ 132 برای آن باز است. */
    private var receiptPosition = -1
    /** ردیف‌های تخت آخرین نمایه (برای نمایان کردن کارت با `H`). */
    private var entries: List<TransactionListEntry> = emptyList()
    private var settings = HomeSettings(numberFormatRaw = com.maymoney.app.core.format.NumberFormatPreference.STANDARD, themeRaw = null)
    private val _state = MutableStateFlow(TransactionsUiState())
    /** فاز C (C-1c): فیلتر اعمال‌شده (`W`) و انتخابگر بازهٔ باز (`ul`)؛ فقط در حافظه. */
    private var applied = TransactionAdvancedFilter.DEFAULT
    private var picker: ReportRangePickerState? = null
    private var lastPicker: ReportRangePickerState? = null
    /** زبانه، جست‌وجو و نسل بارگذاری (برای [refresh] پس از تغییر داده). */
    private val request = MutableStateFlow(Triple(TransactionListFilter.All, "", 0))

    /** وضعیت سرصفحه. */
    val state: StateFlow<TransactionsUiState> = _state.asStateFlow()

    /** مبلغ (با کارمزد) پنجرهٔ حذف باز، برای بازنویسی آن با تغییر چشم. */
    private var deleteAmount: Long? = null

    init {
        // فاز C (C-8b2): تغییر چشم در خانه ⇒ ردیف‌ها، کارت بازشده و پنجرهٔ حذف با همان وضعیت دوباره ساخته می‌شوند.
        viewModelScope.launch {
            visibility.hidden.collect { value ->
                if (value == hidden) return@collect
                hidden = value
                refresh()
                _state.value.expanded?.let { position ->
                    val details = getCard?.let { load -> runCatching { load(position) }.getOrNull() }
                    _state.update { s -> if (s.expanded == position) s.copy(card = details?.let { TransactionsFormatter.card(it, settings, value) }) else s }
                }
                _state.update { s ->
                    val dialog = s.deleteDialog ?: return@update s
                    s.copy(deleteDialog = dialog.copy(amountText = if (value) TransactionsFormatter.HIDDEN_AMOUNT else HomeFormatter.money(deleteAmount, settings)))
                }
            }
        }
    }

    /** ردیف‌های صفحه‌بندی‌شده برای زبانه و جست‌وجوی فعلی. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val rows: Flow<PagingData<TransactionListRowUi>> = request
        .flatMapLatest { (filter, query, _) -> pages(filter, query) }
        .cachedIn(viewModelScope)

    private fun pages(filter: TransactionListFilter, query: String): Flow<PagingData<TransactionListRowUi>> = flow {
        val settings = HomeSettings(
            numberFormatRaw = HomeSettings.numberFormat(storedValues),
            themeRaw = raw(HomeSettings.KEY_THEME),
        )
        val index = getTransactionList.index(filter, query, applied)
        this@TransactionsViewModel.settings = settings
        entries = index.entries
        val today = localToday()
        val hidden = visibility.hidden.value
        this@TransactionsViewModel.hidden = hidden
        _state.update {
            it.copy(
                countText = TransactionsFormatter.countText(index.count),
                reversalCount = TransactionsFormatter.reversalBadge(index.reversalCount),
                errorMessage = null,
                themeRaw = settings.themeRaw,
            )
        }
        // B232: برگشت از فرم ویرایش/صفحهٔ زیرین ⇒ بارگذاری نخست دست‌کم تا ژرفای پیمایش پیشین، تا فهرست همان‌جا بماند (Paging از ابتدا می‌خواند).
        val initial = maxOf(pageSize, keptDepth + pageSize)
        val pager = Pager(PagingConfig(pageSize = pageSize, initialLoadSize = initial, enablePlaceholders = false)) {
            TransactionListPagingSource(index.entries, { positions -> getTransactionList.page(positions) }) { entry, item ->
                when (entry) {
                    is TransactionListEntry.Header -> TransactionsFormatter.day(entry.day, today, settings, hidden)
                    is TransactionListEntry.Item -> item?.let { TransactionsFormatter.item(it, settings, hidden) }
                }
            }
        }
        emitAll(pager.flow)
    }.catch { error ->
        if (error is CancellationException) throw error
        _state.update { it.copy(errorMessage = error.message ?: error::class.java.simpleName) }
        emit(PagingData.empty())
    }
        // N25 (B204): نمایه (مرتب‌سازی/گروه‌بندی همهٔ اسناد) و بارگذاری صفحه‌ها در پس‌زمینه، نه روی رشتهٔ اصلی هنگام حرکت ورود صفحه.
        .flowOn(BackgroundWork.context)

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

    /** B232: ژرفای پیمایش فهرست هنگام ترک صفحه (ردیف‌ها، بی سرصفحه). */
    @Volatile
    private var keptDepth: Int = 0

    /** B232: فهرست هنگام ترک صفحه تا ردیف [rows] دیده شده بود (بارگذاری بعدی تا همان‌جا). */
    fun keepDepth(rows: Int) {
        keptDepth = rows.coerceIn(0, MAX_KEPT_DEPTH)
    }

    /**
     * B231 (۲۰۲۷-۰۱-۰۱): ترک/ورود زبانهٔ «تراکنش‌ها» با زبانه‌های پایین ⇒ کارت باز بسته، درخواست پیمایش به کارت کهنه و ژرفای نگه‌داشته
     * پاک (زبانه مثل پیش از بالا). برگشت از فرم/صفحهٔ زیرین این را صدا نمی‌زند (کارت باز و جای پیمایش می‌مانند).
     */
    fun collapse() {
        keptDepth = 0
        _state.update { it.copy(expanded = null, card = null, scrollIndex = null) }
    }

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
            _state.update { s -> if (s.expanded == position) s.copy(card = details?.let { TransactionsFormatter.card(it, settings, hidden) }) else s }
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
            deleteAmount = details.amountWithFee
            _state.update {
                it.copy(
                    deleteDialog = TransactionListDeleteUi(
                        position = position,
                        title = "حذف سند شماره #$key",
                        subtitle = details.title,
                        amountText = if (hidden) TransactionsFormatter.HIDDEN_AMOUNT else HomeFormatter.money(details.amountWithFee, settings),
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
                        toast = TransactionToastUi(TransactionToastUi.nextId(), deletedText(result.documentKey?.let(LinkedDocumentRules::truthyText)), undo),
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
            when (val open = edit.cancelOpen(position, NumberFormatPreference.localeSeparator(settings.numberFormatRaw))) {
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

    /**
     * «ویرایش» کارت رسید برگشت وجه (`data-hesabno-refund-edit`، 132): پنجرهٔ «ویرایش مبلغ برگشت وجه» با مبلغ رسید و ماندهٔ قابل
     * برگشت بی همین رسید؛ رسیدی که سند اصلی‌اش پیدا نشود کاری نمی‌کند.
     */
    fun openReceipt(position: Int) {
        val use = correctionDocument ?: return
        viewModelScope.launch {
            val (receipt, context) = runCatching { use.openReceipt(position) }.getOrNull() ?: return@launch
            receiptPosition = position
            _state.update {
                it.copy(
                    receiptDialog = RefundReceiptDialogUi(
                        title = "ویرایش مبلغ برگشت وجه",
                        reference = "مرتبط با سند پرداختی #" + LinkedDocumentRules.truthyText(context.documentKey).orEmpty(),
                        account = context.accountName.ifEmpty { "حساب پرداختی مشخص نشده" },
                        remaining = AddTransactionFormatter.faLocale(context.remaining, settings.numberFormatRaw) + " ریال",
                        amountText = (receipt.amount ?: 0).toString(),
                    ),
                )
            }
        }
    }

    /** ورودی «مبلغ برگشتی» پنجرهٔ 132 (متن خام؛ ارقام هنگام ثبت خوانده می‌شوند). */
    fun setReceiptAmount(text: String) = _state.update { s -> s.copy(receiptDialog = s.receiptDialog?.copy(amountText = text, error = null)) }

    /** × یا لمس پس‌زمینه. */
    fun closeReceipt() {
        receiptPosition = -1
        _state.update { it.copy(receiptDialog = null) }
    }

    /** «ثبت واریزی برگشت وجه»: فقط پایگاه دادهٔ Native؛ خطا در پنجره، موفق ⇒ بستن و تازه کردن فهرست. */
    fun saveReceipt() {
        val use = correctionDocument ?: return
        val dialog = _state.value.receiptDialog ?: return
        if (_state.value.busy || receiptPosition < 0) return
        val value = AddTransactionFormatter.digits(dialog.amountText).toLongOrNull() ?: 0
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = runCatching { use.saveReceipt(receiptPosition, value) }
            result.fold(
                onSuccess = { r ->
                    when (r) {
                        is RefundSaveResult.Saved -> {
                            receiptPosition = -1
                            _state.update { it.copy(receiptDialog = null, busy = false) }
                            refresh()
                        }
                        is RefundSaveResult.Invalid -> _state.update { s -> s.copy(receiptDialog = s.receiptDialog?.copy(error = r.message), busy = false) }
                    }
                },
                onFailure = { e -> _state.update { s -> s.copy(receiptDialog = s.receiptDialog?.copy(error = e.message ?: e::class.java.simpleName), busy = false) } },
            )
        }
    }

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

    // ---- فاز C (C-1c): «فیلتر تراکنش» (فقط حافظه، هیچ نوشتن) ----

    /** دکمهٔ سرصفحه (`C(!0)`): برگهٔ پایین با پیش‌نویس = فیلتر اعمال‌شده (`useEffect` در `F9`) و گزینه‌های پروژه/عضو. */
    fun openFilter() {
        picker = null
        _state.update { it.copy(filterPanel = TransactionFilterPanelUi(draft = applied)) }
        viewModelScope.launch {
            val options = runCatching { getTransactionList.filterOptions() }.getOrNull() ?: return@launch
            _state.update { s -> s.copy(filterPanel = s.filterPanel?.copy(projects = options.projects, members = options.members)) }
        }
    }

    /** ✕ برگه (`s`): پیش‌نویس دور ریخته می‌شود. */
    fun closeFilter() {
        picker = null
        _state.update { it.copy(filterPanel = null) }
    }

    /** Back: انتخابگر بازه ⇒ بستن آن؛ نمای پیشرفته ⇒ برگه («بازگشت»)؛ وگرنه بستن برگه. */
    fun filterBack() {
        val panel = _state.value.filterPanel ?: return
        when {
            panel.picker != null -> rangeCancel()
            panel.advanced -> filterMode(false)
            else -> closeFilter()
        }
    }

    /** «فیلتر پیشرفته» (`u("advanced")`) و «بازگشت» (`u("basic")`)؛ پیش‌نویس می‌ماند. */
    fun filterMode(advanced: Boolean) = _state.update { s -> s.copy(filterPanel = s.filterPanel?.copy(advanced = advanced)) }

    private fun updateDraft(change: (TransactionAdvancedFilter) -> TransactionAdvancedFilter) =
        _state.update { s -> s.copy(filterPanel = s.filterPanel?.let { it.copy(draft = change(it.draft)) }) }

    /** کادرهای `z` (`j`/`k`) و «پیوست». */
    fun toggleFilter(key: String) = updateDraft { d ->
        when (key) {
            TransactionFilterActions.INCOME -> d.copy(income = !d.income)
            TransactionFilterActions.EXPENSE -> d.copy(expense = !d.expense)
            TransactionFilterActions.TRANSFER -> d.copy(transfer = !d.transfer)
            TransactionFilterActions.CASH -> d.copy(cash = !d.cash)
            TransactionFilterActions.BANK -> d.copy(bank = !d.bank)
            TransactionFilterActions.CHECK -> d.copy(check = !d.check)
            TransactionFilterActions.ATTACHMENT -> d.copy(hasAttachmentOnly = !d.hasAttachmentOnly)
            else -> d
        }
    }

    /** کادرهای متن نمای پیشرفته؛ مبلغ‌ها مثل `Ot` قالب‌بندی می‌شوند (منفی/بی‌رقم ⇒ خالی، جداکنندهٔ `hesabno:numFormat`). */
    fun filterText(key: String, value: String) = updateDraft { d ->
        when (key) {
            TransactionFilterActions.RECEIVED_FROM -> d.copy(receivedFrom = value)
            TransactionFilterActions.PAID_TO -> d.copy(paidTo = value)
            TransactionFilterActions.DESCRIPTION -> d.copy(description = value)
            TransactionFilterActions.MIN_AMOUNT -> d.copy(minAmount = Numbers.parseAmountInput(value, settings.numberFormatRaw))
            TransactionFilterActions.MAX_AMOUNT -> d.copy(maxAmount = Numbers.parseAmountInput(value, settings.numberFormatRaw))
            else -> d
        }
    }

    /** «انتخاب پروژه» (خالی = «همه پروژه‌ها»). */
    fun filterProject(project: String) = updateDraft { it.copy(project = project) }

    /** «انتخاب اعضا» (خالی = «همه اعضا»). */
    fun filterMember(member: String) = updateDraft { it.copy(member = member) }

    /** «ریست» نمای پیشرفته (`f(yb)`): فقط پیش‌نویس. */
    fun resetFilter() = updateDraft { TransactionAdvancedFilter.DEFAULT }

    /** «اعمال فیلتر» (`a(x), s()`): پیش‌نویس روی فهرست می‌نشیند و برگه بسته می‌شود. */
    fun applyFilter() {
        val panel = _state.value.filterPanel ?: return
        picker = null
        setApplied(panel.draft)
    }

    /** «پاک کردن فیلترها» نوار بنفش (`ce(yb)`). */
    fun clearFilters() = setApplied(TransactionAdvancedFilter.DEFAULT)

    private fun setApplied(filter: TransactionAdvancedFilter) {
        applied = filter
        val count = TransactionFilterRules.activeCount(filter)
        _state.update { it.copy(filterCount = count, filterBanner = bannerText(count), filterPanel = null) }
        refresh()
    }

    private fun todayKey(): String = localToday().toStorageString()

    private fun renderPicker() {
        val p = picker
        _state.update { s -> s.copy(filterPanel = s.filterPanel?.copy(picker = p?.let { ReportsViewModel.pickerState(it, todayKey(), localToday()) })) }
    }

    /** لمس «از تاریخ»/«تا تاریخ» (`p(...)`): انتخابگر بازه همیشه از مرحلهٔ ۱ با تاریخ‌های پیش‌نویس (یا امروز) باز می‌شود. */
    fun openRange() {
        val panel = _state.value.filterPanel ?: return
        picker = ReportRangePickerRules.open(panel.draft.startDate, panel.draft.endDate, todayKey(), lastPicker)
        renderPicker()
    }

    private fun updatePicker(change: (ReportRangePickerState) -> ReportRangePickerState) {
        val p = picker ?: return
        picker = change(p)
        renderPicker()
    }

    fun rangeStep(step: ReportRangeStep) = updatePicker { ReportRangePickerRules.selectStep(it, step) }

    fun rangePrevious() = updatePicker(ReportRangePickerRules::previousMonth)

    fun rangeNext() = updatePicker(ReportRangePickerRules::nextMonth)

    fun rangeToday() = updatePicker { ReportRangePickerRules.chipToday(it, todayKey()) }

    fun rangeMonthStart() = updatePicker { ReportRangePickerRules.chipMonthStart(it, todayKey()) }

    fun rangeYearStart() = updatePicker { ReportRangePickerRules.chipYearStart(it, todayKey()) }

    /** روز مرحلهٔ ۱ ⇒ مرحلهٔ ۲؛ روز مرحلهٔ ۲ ⇒ بازه در پیش‌نویس و بستن (`onConfirm`). */
    fun rangeDay(day: Int) {
        val p = picker ?: return
        val (next, range) = ReportRangePickerRules.tapDay(p, day)
        if (range != null) applyRange(next, range) else updatePicker { next }
    }

    /** «تأیید و اعمال بازه». */
    fun rangeConfirm() {
        val p = picker ?: return
        applyRange(p, ReportRangePickerRules.confirm(p))
    }

    /** «انصراف»، ✕، پس‌زمینه یا Back: پیش‌نویس بی‌تغییر. */
    fun rangeCancel() {
        lastPicker = picker ?: lastPicker
        picker = null
        renderPicker()
    }

    private fun applyRange(state: ReportRangePickerState, range: ReportDateRange) {
        lastPicker = state
        picker = null
        updateDraft { it.copy(startDate = range.start, endDate = range.end) }
        renderPicker()
    }

    /** چیپ پانویس کارت بسته: «عطف به #N» ⇒ سند اصلی؛ «اصلاح در # N ↗» ⇒ سند اصلاحی (بی هدف: کارت خودش باز/بسته می‌شود). */
    fun focusLinked(position: Int, parent: Boolean) {
        val load = getCard ?: return
        viewModelScope.launch {
            val details = runCatching { load(position) }.getOrNull() ?: return@launch
            val target = if (parent) details.reversalParentPosition else details.correctedPosition
            if (target != null) focus(target) else if (!parent) toggle(position)
        }
    }

    companion object {
        const val PAGE_SIZE = 30

        /** `${te(he)} فیلتر روی لیست اسناد اعمال شده است`؛ صفر ⇒ بی‌نوار. */
        fun bannerText(count: Int): String? = if (count > 0) Numbers.toPersianDigits(count.toString()) + " فیلتر روی لیست اسناد اعمال شده است" else null

        /** ردیف‌های ثابت پیش از فهرست در `LazyColumn` (سرصفحه، جست‌وجو). */
        const val LIST_HEADER_ITEMS = 2
        /** B232: سقف ژرفای بارگذاری نخست پس از برگشت. */
        const val MAX_KEPT_DEPTH = 2_000

        /** `Pe(\`سند شماره #${te(Le)} حذف شد 🗑️\`)` پس از حذف ایموجی پایانی (`__hesabnoToast`). */
        fun deletedText(key: String?): String = TransactionToastUi.clean("سند شماره #" + Numbers.toPersianDigits(key.orEmpty()) + " حذف شد 🗑️")
    }
}
