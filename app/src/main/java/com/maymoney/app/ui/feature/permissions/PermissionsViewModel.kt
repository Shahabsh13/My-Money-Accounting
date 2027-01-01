package com.maymoney.app.ui.feature.permissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.PermissionsOutcome
import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceiveResult
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules
import com.maymoney.app.domain.usecase.settings.EditPermissionsUseCase
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.domain.usecase.settings.PermissionsPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.DeviceRequestUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId

/**
 * صفحهٔ «مدیریت دسترسی‌ها» (بند ۵، `oq`). وضعیت هر دسترسی را با [GetPermissionsPageUseCase] (مقدارهای ذخیره‌شده +
 * `checkSelfPermission`) می‌خواند. فاز C (C-8c): با [edit] کلید هر دسترسی، «بازنشانی پیش‌فرض» و «اعطای همه» فقط در
 * `stored_values` پایگاه پیش‌نمایش می‌نویسند (هرگز `kv_store`/`hesabno:currency`)، پیام کوتاه سراسری می‌دهند و پنجرهٔ مجوز اندروید
 * را با [PermissionsUiState.deviceRequest] به میزبان می‌سپارند؛ پاسخ با [deviceRequestDone]. بی [edit] (آزمون‌های بند ۵) صفحه
 * فقط‌خواندنی است. کنش‌ها به ترتیب زیر یک قفل اجرا می‌شوند.
 */
class PermissionsViewModel(
    private val getPermissionsPage: GetPermissionsPageUseCase,
    private val storedValues: StoredValueRepository,
    private val edit: EditPermissionsUseCase? = null,
    /**
     * گام ۷ (پیامک گوشی): «پیامک‌ها» پس از یک کنش این صفحه تازه مجاز شد (کد ۱۰۰۳ ⇒ `deliverSmsBatchToWeb` در WebView)؛ میزبان
     * صندوق پیامک گوشی را بی‌صدا به «پیامبانک» می‌افزاید.
     */
    private val onSmsGranted: (() -> Unit)? = null,
    /** B233: «گزارش دریافت پیامک» همین گوشی (فایل محلی؛ null ⇒ ردیف نیست). */
    private val smsLog: (() -> List<SmsReceiveLogEntry>)? = null,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : ViewModel() {
    private val _state = MutableStateFlow(
        PermissionsUiState(
            title = PermissionsPageRules.PAGE_TITLE,
            grantedLabel = PermissionsPageRules.GRANTED,
            deniedLabel = PermissionsPageRules.DENIED,
            detailsLabel = PermissionsPageRules.DETAILS,
            whyLabel = PermissionsPageRules.WHY_LABEL,
            privacyNoteLabel = PermissionsPageRules.PRIVACY_NOTE_LABEL,
            resetLabel = PermissionsPageRules.RESET,
            grantAllLabel = PermissionsPageRules.GRANT_ALL,
            confirmLabel = PermissionsPageRules.CONFIRM,
        ),
    )
    val state: StateFlow<PermissionsUiState> = _state.asStateFlow()

    private val lock = Mutex()
    private var requestSeq = 0L

    init {
        refresh()
    }

    /** باز کردن صفحه مثل `useEffect` در `oq`: همهٔ جعبه‌های توضیح بسته و وضعیت تازه (`B4()`). */
    fun open() {
        _state.value = _state.value.copy(expanded = null, smsLog = _state.value.smsLog?.copy(open = false))
        refresh()
    }

    /** خواندن دوباره (باز شدن، بازگشت به برنامه مثل `__hesabnoRefreshPermissionsState` در `onResume`). هیچ نوشتن. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = getPermissionsPage()
            val log = smsLog?.let { read -> com.maymoney.app.ui.state.BackgroundWork.run { runCatching { read() }.getOrDefault(emptyList()) } }
            _state.value = _state.value.copy(
                loaded = true, themeRaw = theme, view = view,
                smsLog = log?.let { smsLogUi(it, _state.value.smsLog?.open == true) },
            )
        }
    }

    private fun smsLogUi(entries: List<SmsReceiveLogEntry>, open: Boolean) = SmsReceiveLogUi(
        title = SmsReceiveLogRules.TITLE,
        note = SmsReceiveLogRules.NOTE,
        empty = SmsReceiveLogRules.EMPTY,
        rows = entries.map { e ->
            SmsReceiveLogRowUi(
                time = SmsReceiveLogRules.timeLabel(e.time, zone()),
                result = SmsReceiveLogRules.resultLabel(e.result),
                tone = when (e.result) {
                    SmsReceiveResult.NOTIFIED -> 1
                    SmsReceiveResult.TIMEOUT, SmsReceiveResult.ERROR -> -1
                    else -> 0
                },
                detail = SmsReceiveLogRules.detail(e),
            )
        },
        open = open,
    )

    /** B233: باز/بستن «گزارش دریافت پیامک»؛ باز کردن، گزارش را دوباره می‌خواند. */
    fun toggleSmsLog() {
        val log = _state.value.smsLog ?: return
        _state.value = _state.value.copy(smsLog = log.copy(open = !log.open))
        if (!log.open) refresh()
    }

    /** «توضیحات و دلیل نیاز به این دسترسی»: `c(y ? null : key)`؛ فقط یک کارت باز. */
    fun toggleDetails(key: PermissionKey) {
        _state.value = _state.value.copy(expanded = if (_state.value.expanded == key) null else key)
    }

    /** کلید یک دسترسی (`m`). */
    fun toggle(key: PermissionKey) = act { it.toggle(key) }

    fun onAction(action: PermissionsAction) = when (action) {
        PermissionsAction.RESET -> act { it.reset() }
        PermissionsAction.GRANT_ALL -> act { it.grantAll() }
    }

    /**
     * میزبان پنجرهٔ مجوز را بست (یا تنظیمات را باز کرد): نتیجهٔ کلیدهای درخواست از وضعیت واقعی گوشی نوشته می‌شود و پیام رویداد
     * (`hn-permissions-updated`) نشان داده می‌شود.
     */
    fun deviceRequestDone() {
        val pending = _state.value.deviceRequest ?: return
        _state.value = _state.value.copy(deviceRequest = null)
        act { it.deviceResult(pending.request.keys) }
    }

    fun consumeToast() {
        _state.value = _state.value.copy(toast = null)
    }

    private fun act(block: suspend (EditPermissionsUseCase) -> PermissionsOutcome) {
        val e = edit ?: return
        viewModelScope.launch {
            lock.withLock {
                val smsBefore = _state.value.view?.cards?.firstOrNull { it.key == PermissionKey.SMS }?.granted == true
                val outcome = block(e)
                val view = e.view()
                if (!smsBefore && view.cards.firstOrNull { it.key == PermissionKey.SMS }?.granted == true) onSmsGranted?.invoke()
                var next = _state.value.copy(view = view)
                outcome.toast?.let { next = next.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(it))) }
                outcome.request?.let { next = next.copy(deviceRequest = DeviceRequestUi(++requestSeq, it)) }
                _state.value = next
            }
        }
    }
}
