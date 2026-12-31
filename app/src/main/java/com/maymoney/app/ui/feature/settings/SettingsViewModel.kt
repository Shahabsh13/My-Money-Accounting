package com.maymoney.app.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.NotificationDraft
import com.maymoney.app.domain.model.SecurityDraft
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.settings.EditPermissionsUseCase
import com.maymoney.app.domain.usecase.settings.EditSettingsUseCase
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.domain.usecase.settings.NotificationSettingsRules
import com.maymoney.app.domain.usecase.settings.NumberFormatRules
import com.maymoney.app.domain.usecase.settings.SecuritySettingsRules
import com.maymoney.app.domain.usecase.lock.AutoLockRules
import com.maymoney.app.domain.usecase.lock.AutoLockUseCase
import com.maymoney.app.domain.usecase.settings.SettingsPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.state.DeviceRequestUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ «تنظیمات پایه» (بند ۵، `Rq`) و پنجره‌های نوشتنی آن (فاز C، برش C-8): «قفل امنیتی برنامه»، «اعلان‌ها» (+ زبانهٔ «چک وام و
 * قسط») و «جداسازی ارقام». نمای ردیف‌ها با [GetSettingsPageUseCase] و تم از `hesabno:theme`؛ نوشتن فقط با [edit] در `stored_values`
 * پایگاه پیش‌نمایش (هرگز `kv_store`، هرگز `hesabno:currency`). بی [edit] (آزمون‌های بند ۵) صفحه فقط‌خواندنی است و ردیف‌ها کاری
 * نمی‌کنند. پس از هر نوشتن ردیف‌ها از ذخیره دوباره خوانده می‌شوند (B114: نشان «قفل امنیتی» هرگز از وضعیت ذخیره‌نشده).
 * فاز C (C-8c): با [permissions]، «ذخیره اعلان‌ها» با یادآوری روشن مجوز اعلان اندروید را می‌خواهد ([SettingsUiState.deviceRequest]؛
 * نتیجه با [deviceRequestDone] در `hesabno:permissions` مثل `__hesabnoOnNativePermissionResult`).
 */
class SettingsViewModel(
    private val getSettingsPage: GetSettingsPageUseCase,
    private val storedValues: StoredValueRepository,
    private val edit: EditSettingsUseCase? = null,
    private val permissions: EditPermissionsUseCase? = null,
    /** B212: «قفل خودکار» در `device_preferences`؛ null ⇒ بخش در پنجرهٔ قفل نیست (آزمون‌های پیشین). */
    private val autoLock: AutoLockUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState(title = SettingsPageRules.PAGE_TITLE))
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    private var security: SecurityDraft? = null
    private var securityFullPage = false
    private var notifications: NotificationDraft? = null
    private var notificationsFullPage = false
    private var numberFormat: String? = null
    private var requestSeq = 0L

    init {
        refresh()
    }

    /** خواندن دوباره از پایگاه داده (هر بار باز کردن صفحه، مثل mount شدن `Rq`). */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = getSettingsPage()
            _state.value = _state.value.copy(loaded = true, themeRaw = theme, view = view)
        }
    }

    /** لمس ردیف. «تنظیمات صفحه اول» تا C-8b کاری نمی‌کند. */
    fun onAction(action: SettingsAction) {
        val e = edit ?: return
        viewModelScope.launch {
            when (action) {
                SettingsAction.SECURITY -> {
                    security = e.openSecurity()
                    securityFullPage = false
                    publishSecurity()
                }
                SettingsAction.NOTIFICATIONS -> {
                    notifications = e.openNotifications()
                    notificationsFullPage = false
                    publishNotifications()
                }
                // B154: ردیف «جداسازی ارقام» حذف شد؛ پنجره هرگز باز نمی‌شود.
                SettingsAction.NUMBER_FORMAT -> Unit
                SettingsAction.HOME_WIDGETS -> Unit
            }
        }
    }

    /** پنجرهٔ باز (برای Back سیستم). */
    val dialogOpen: Boolean get() = _state.value.let { it.security != null || it.notifications != null || it.numberFormat != null }

    /** Back سیستم یا «×»: پنجرهٔ باز بی ذخیره بسته می‌شود (B114: چیزی از آن در صفحه نمی‌ماند). */
    fun closeDialog() {
        security = null
        notifications = null
        numberFormat = null
        _state.value = _state.value.copy(security = null, notifications = null, numberFormat = null)
    }

    fun consumeToast() {
        _state.value = _state.value.copy(toast = null)
    }

    // ---- «قفل امنیتی برنامه» ----

    fun securityLock(enabled: Boolean) {
        val d = security ?: return
        val (next, toast) = SecuritySettingsRules.toggleLock(d, enabled)
        security = next
        publishSecurity(toast)
    }

    fun securityPin(input: String) {
        security = SecuritySettingsRules.typePin(security ?: return, input)
        publishSecurity()
    }

    fun securityConfirm(input: String) {
        security = SecuritySettingsRules.typeConfirm(security ?: return, input)
        publishSecurity()
    }

    fun securityPinEye() {
        val d = security ?: return
        security = d.copy(pinVisible = !d.pinVisible)
        publishSecurity()
    }

    fun securityConfirmEye() {
        val d = security ?: return
        security = d.copy(confirmVisible = !d.confirmVisible)
        publishSecurity()
    }

    fun securityBiometric(checked: Boolean) {
        security = SecuritySettingsRules.toggleBiometric(security ?: return, checked)
        publishSecurity()
    }

    fun securitySave() {
        val d = security ?: return
        val e = edit ?: return
        viewModelScope.launch {
            val result = e.saveSecurity(d)
            if (result.saved) {
                security = null
                _state.value = _state.value.copy(security = null)
                toast(result.toast)
                reloadRows()
            } else {
                security = SecuritySettingsRules.markInvalid(d, result)
                publishSecurity(result.toast)
            }
        }
    }

    /** B212: گزینهٔ «قفل خودکار» همان لحظه ذخیره می‌شود (مستقل از «ذخیره تنظیمات» PIN). */
    fun securityAutoLock(id: String) {
        val a = autoLock ?: return
        if (security == null) return
        if (a.set(id)) publishSecurity()
    }

    private fun publishSecurity(toast: String? = null) {
        val d = security ?: return
        if (d.lock) securityFullPage = true
        val ready = SecuritySettingsRules.pinReady(d)
        val ui = SecurityDialogUi(
            title = SecuritySettingsRules.TITLE,
            lockTitle = SecuritySettingsRules.LOCK_TITLE,
            lockSubtitle = SecuritySettingsRules.LOCK_SUBTITLE,
            lock = d.lock,
            pinLabel = SecuritySettingsRules.PIN_LABEL,
            pin = d.pin,
            pinVisible = d.pinVisible,
            confirmLabel = SecuritySettingsRules.CONFIRM_LABEL,
            confirmHint = SecuritySettingsRules.CONFIRM_HINT,
            confirm = d.confirm,
            confirmVisible = d.confirmVisible,
            message = SecuritySettingsRules.confirmMessage(d),
            biometricTitle = SecuritySettingsRules.BIOMETRIC_TITLE,
            biometricSubtitle = SecuritySettingsRules.biometricSubtitle(d),
            biometric = d.biometric,
            biometricEnabled = !SecuritySettingsRules.biometricDisabled(d),
            ready = ready,
            save = SecuritySettingsRules.SAVE,
            showPin = SecuritySettingsRules.SHOW_PIN,
            hidePin = SecuritySettingsRules.HIDE_PIN,
            pinInvalid = d.pinInvalid,
            confirmInvalid = d.confirmInvalid,
            fullPage = securityFullPage,
        ).let { base ->
            val a = autoLock
            if (a == null || !d.lock) base else base.copy(
                autoLockTitle = AutoLockRules.TITLE,
                autoLockSubtitle = AutoLockRules.SUBTITLE,
                autoLockOptions = AutoLockRules.CHOICES.map { it.id to it.label },
                autoLockSelected = a.choice().id,
            )
        }
        _state.value = _state.value.copy(security = ui)
        if (toast != null) toast(toast)
    }

    // ---- «اعلان‌ها» ----

    /** کلید «یادآوری ثبت روزانه هزینه‌ها»: همان لحظه نوشته می‌شود (مثل WebView). */
    fun reminder(on: Boolean) {
        val d = notifications ?: return
        val e = edit ?: return
        notifications = d.copy(reminderOn = on)
        publishNotifications()
        viewModelScope.launch {
            e.setReminder(on)
            reloadRows()
        }
    }

    /** ساعت انتخاب‌شده (HH:mm)؛ همان لحظه نوشته می‌شود. */
    fun reminderTime(hour: Int, minute: Int) {
        val d = notifications ?: return
        val e = edit ?: return
        val time = NotificationSettingsRules.timeText(hour, minute)
        notifications = d.copy(time = time)
        publishNotifications()
        viewModelScope.launch {
            e.setReminderTime(time)
            reloadRows()
        }
    }

    /** [hour, minute] برای انتخابگر ساعت. */
    fun reminderTimeParts(): Pair<Int, Int> = NotificationSettingsRules.parseTime(notifications?.time ?: "")

    fun notificationsTab(checks: Boolean) {
        val d = notifications ?: return
        notifications = d.copy(checksTab = checks)
        publishNotifications()
    }

    fun pickDays(value: String) {
        val d = notifications ?: return
        notifications = d.copy(selectedDays = value)
        publishNotifications()
    }

    /**
     * «ذخیره اعلان‌ها»: با یادآوری روشن درخواست مجوز اعلان (`__hesabnoRequestNotificationPermission`، فاز C، C-8c)، سپس بستن و پیام.
     * زمان‌بندی اعلان اندروید (`HnBridge.saveDailyReminderConfig`) وصل نیست (گام ۷ نقشهٔ راه / فاز D).
     */
    fun saveNotifications() {
        val d = notifications ?: return
        notifications = null
        val request = if (d.reminderOn) permissions?.notificationRequest() else null
        _state.value = _state.value.copy(
            notifications = null,
            deviceRequest = request?.let { DeviceRequestUi(++requestSeq, it) } ?: _state.value.deviceRequest,
        )
        toast(NotificationSettingsRules.TOAST_SAVED)
    }

    /** میزبان پنجرهٔ مجوز اعلان را بست (یا تنظیمات را باز کرد): نتیجه از وضعیت واقعی گوشی نوشته می‌شود (پیام اندرویدی ندارد). */
    fun deviceRequestDone() {
        val pending = _state.value.deviceRequest ?: return
        _state.value = _state.value.copy(deviceRequest = null)
        val p = permissions ?: return
        viewModelScope.launch { p.deviceResult(pending.request.keys) }
    }

    /** «تأیید» زبانهٔ «چک وام و قسط». */
    fun confirmDays() {
        val d = notifications ?: return
        val e = edit ?: return
        viewModelScope.launch {
            e.saveCheckAlertDays(d.selectedDays)
            notifications = null
            _state.value = _state.value.copy(notifications = null)
            toast(NotificationSettingsRules.TOAST_CHECK_SAVED)
            reloadRows()
        }
    }

    private fun publishNotifications() {
        val d = notifications ?: return
        if (d.checksTab) notificationsFullPage = true
        _state.value = _state.value.copy(
            notifications = NotificationsDialogUi(
                title = NotificationSettingsRules.TITLE,
                tabDaily = NotificationSettingsRules.TAB_DAILY,
                tabChecks = NotificationSettingsRules.TAB_CHECKS,
                checksTab = d.checksTab,
                reminderTitle = NotificationSettingsRules.REMINDER_TITLE,
                reminderSubtitle = NotificationSettingsRules.REMINDER_SUBTITLE,
                reminderOn = d.reminderOn,
                timeLabel = NotificationSettingsRules.TIME_LABEL,
                time = NotificationSettingsRules.timeLabel(d.time),
                save = NotificationSettingsRules.SAVE,
                checksTitle = NotificationSettingsRules.CHECKS_TITLE,
                checksText = NotificationSettingsRules.CHECKS_TEXT,
                choices = NotificationSettingsRules.OPTIONS.map { CheckAlertChoiceUi(it.value, it.label, it.value == d.selectedDays) },
                confirm = NotificationSettingsRules.CONFIRM,
                fullPage = notificationsFullPage,
            ),
        )
    }

    // ---- «جداسازی ارقام» ----

    fun pickNumberFormat(id: String) {
        if (numberFormat == null) return
        numberFormat = id
        publishNumberFormat()
    }

    /** B154: قالب ارقام دیگر ذخیره نمی‌شود؛ فقط پنجره (اگر باز بود) بی نوشتن بسته می‌شود. */
    fun saveNumberFormat() {
        if (numberFormat == null) return
        closeDialog()
    }

    private fun publishNumberFormat() {
        val id = numberFormat ?: return
        _state.value = _state.value.copy(
            numberFormat = NumberFormatDialogUi(
                title = NumberFormatRules.TITLE,
                subtitle = NumberFormatRules.SUBTITLE,
                previewLabel = NumberFormatRules.PREVIEW_LABEL,
                preview = NumberFormatRules.preview(id),
                section = NumberFormatRules.SECTION,
                choices = NumberFormatRules.OPTIONS.map { NumberFormatChoiceUi(it.id, it.label, NumberFormatRules.sample(it), it.id == id) },
                cancel = NumberFormatRules.CANCEL,
                save = NumberFormatRules.SAVE,
            ),
        )
    }

    private fun toast(text: String) {
        _state.value = _state.value.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(text)))
    }

    private suspend fun reloadRows() {
        _state.value = _state.value.copy(view = getSettingsPage())
    }
}
