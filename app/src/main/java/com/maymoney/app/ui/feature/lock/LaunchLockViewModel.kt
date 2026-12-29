package com.maymoney.app.ui.feature.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.lock.LaunchLockRules
import com.maymoney.app.domain.usecase.lock.LaunchLockUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * قفل شروع نسخهٔ نصبی (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ `hnLockOpen` در 067 WebView، [LaunchLockRules]): هنگام باز شدن برنامه
 * با `hesabno:lock = "true"` و PIN معتبر، صفحهٔ PIN روی همه‌چیز؛ رقم چهارم درست ⇒ باز، نادرست ⇒ خطا. دکمهٔ اثر انگشت فقط با
 * `hesabno:biometric = "true"`؛ پنجرهٔ BiometricPrompt را میزبان باز می‌کند و نتیجه را با [biometricResult] می‌دهد (فقط callback
 * موفق اندروید باز می‌کند، مثل مدرک یک‌بارمصرف `consumeBiometricUnlockProof`).
 *
 * [launchOnce] فقط یک بار در عمر ViewModel قفل را بررسی می‌کند: چرخش گوشی قفل را دوباره نشان نمی‌دهد ولی شروع تازهٔ فرایند
 * (مثل بارگذاری دوبارهٔ WebView) دوباره قفل می‌کند. رقم‌های واردشده هرگز در وضعیت صفحه نیستند.
 */
class LaunchLockViewModel(
    private val lock: LaunchLockUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(LaunchLockUiState())
    val state: StateFlow<LaunchLockUiState> = _state.asStateFlow()

    private val mutex = Mutex()
    private var entered = ""
    private var launched = false

    /** نسخهٔ نصبی: باز شدن برنامه. */
    fun launchOnce() {
        if (launched) return
        launched = true
        open()
    }

    /** پیش‌نمایش debug: همان قاعدهٔ باز شدن (فقط اگر قفل در «تنظیمات پایه» روشن و PIN معتبر باشد). */
    fun previewLaunch() = open()

    private fun open() = act {
        val start = lock.start()
        entered = ""
        _state.value = LaunchLockUiState(
            visible = start.locked,
            biometric = start.biometric,
            isLight = storedValues.get(HomeSettings.KEY_THEME)?.rawValue == "light",
        )
    }

    /** یک کلید صفحه‌کلید (شناسهٔ [LaunchLockRules.KEYS]). */
    fun press(key: String) = act {
        if (!_state.value.visible || key.isEmpty()) return@act
        val r = lock.press(entered, key)
        entered = r.entered
        _state.value = _state.value.copy(
            visible = !r.unlocked,
            enteredCount = r.entered.length,
            error = r.error,
            pristine = false,
        )
    }

    /** «بازگشایی با اثر انگشت». */
    fun requestBiometric() {
        val s = _state.value
        if (!s.visible || !s.biometric) return
        _state.value = s.copy(biometricRequest = s.biometricRequest + 1, pristine = false)
    }

    /** نتیجهٔ BiometricPrompt: موفق ⇒ باز؛ ناموفق/لغو/خطا ⇒ خطا (ورودی دست نمی‌خورد). */
    fun biometricResult(success: Boolean) = act {
        val s = _state.value
        if (!s.visible) return@act
        if (success) {
            entered = ""
            _state.value = s.copy(visible = false, enteredCount = 0, error = false)
        } else {
            _state.value = s.copy(error = true)
        }
    }

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch { mutex.withLock { block() } }
    }

    companion object {
        val TEXTS = LaunchLockTexts(
            title = LaunchLockRules.TITLE,
            subtitle = LaunchLockRules.SUBTITLE,
            error = LaunchLockRules.ERROR,
            biometricButton = LaunchLockRules.BIOMETRIC_BUTTON,
            promptTitle = LaunchLockRules.PROMPT_TITLE,
            promptSubtitle = LaunchLockRules.PROMPT_SUBTITLE,
            promptNegative = LaunchLockRules.PROMPT_NEGATIVE,
            keys = LaunchLockRules.KEYS,
            backKey = LaunchLockRules.BACK,
        )
    }
}
