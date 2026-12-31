package com.maymoney.app.ui.feature.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.UpdateDownload
import com.maymoney.app.domain.model.UpdateRelease
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.UpdateGateway
import com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase
import com.maymoney.app.domain.usecase.update.UpdateRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * N30 — به‌روزرسان درون برنامه (تأیید مالک ۲۰۲۶-۱۲-۳۱؛ فقط نسخهٔ نصبی، [gateway] null ⇒ هیچ). هنگام باز شدن (با فاصلهٔ کمینه) نسخهٔ تازه‌تر
 * ⇒ کارت با یادداشت‌های فارسی و «دانلود و نصب»/«بعداً». «بعداً» ⇒ پیام در «مرکز اعلان‌ها» (زنگوله، مقصد `update:<کد>`) و کارت تا نسخهٔ بعد
 * خودکار باز نمی‌شود. دانلود درون برنامه با نوار پیشرفت، لغو (فایل نیمه برای ادامه می‌ماند)، بررسی اندازه، سپس نصب با PackageInstaller؛
 * بار اول اجازهٔ «نصب برنامه‌های ناشناس». خطاها نرم.
 */
class UpdateViewModel(
    private val gateway: UpdateGateway?,
    private val center: NotificationCenterUseCase?,
    private val storedValues: StoredValueRepository?,
    private val now: () -> Long = System::currentTimeMillis,
) : ViewModel() {
    private val _state = MutableStateFlow(UpdateUiState())
    val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    private var release: UpdateRelease? = null
    private var job: Job? = null
    private var downloaded: String? = null

    /** باز شدن برنامه: بررسی با فاصلهٔ کمینه؛ نسخهٔ تازه‌ای که «بعداً» نخورده ⇒ کارت. */
    fun onAppOpen() {
        val g = gateway ?: return
        viewModelScope.launch {
            val r = runCatching { g.newer(force = false) }.getOrNull() ?: return@launch
            release = r
            if (!g.postponed(r)) show(r)
        }
    }

    /** لمس اعلان سیستمی یا ردیف زنگوله با مقصد `update:…` ⇒ کارت همان نسخه (اگر هنوز تازه‌تر است). */
    fun openFromTarget(target: String) {
        val g = gateway ?: return
        if (!target.startsWith(UpdateRules.TARGET_PREFIX)) return
        viewModelScope.launch {
            val r = release ?: runCatching { g.newer(force = false) }.getOrNull() ?: runCatching { g.newer(force = true) }.getOrNull() ?: return@launch
            release = r
            show(r)
        }
    }

    private suspend fun show(r: UpdateRelease) {
        val theme = runCatching { storedValues?.get(HomeSettings.KEY_THEME)?.rawValue }.getOrNull()
        _state.update {
            it.copy(
                visible = true, themeRaw = theme, title = UpdateRules.title(r.versionName), notes = r.notes,
                message = null, primaryLabel = if (downloaded != null) INSTALL else it.primaryLabel,
            )
        }
    }

    /** «بعداً» (و Back/لمس پرده): پیام در زنگوله و بستن کارت؛ دانلود در جریان متوقف می‌شود (فایل نیمه می‌ماند). */
    fun later() {
        val r = release
        job?.cancel()
        _state.update { it.copy(visible = false, phase = UpdatePhase.IDLE) }
        if (r == null) return
        viewModelScope.launch {
            runCatching { gateway?.postpone(r) }
            val c = center ?: return@launch
            val target = UpdateRules.target(r)
            runCatching { if (c.list().none { it.target == target }) c.add(UpdateRules.title(r.versionName), UpdateRules.BODY, target, now()) }
        }
    }

    /** «دانلود و نصب» / «ادامهٔ دانلود» / «نصب». */
    fun primary() {
        val g = gateway ?: return
        val r = release ?: return
        if (_state.value.phase != UpdatePhase.IDLE) return
        downloaded?.let { install(g, it); return }
        job = viewModelScope.launch {
            _state.update { it.copy(phase = UpdatePhase.DOWNLOADING, message = null, progress = 0f, progressText = UpdateRules.progressText(0, r.apkSize)) }
            val result = try {
                g.download(r) { done, total ->
                    val t = if (total > 0) total else r.apkSize
                    _state.update { s -> s.copy(progress = if (t > 0) (done.toFloat() / t).coerceIn(0f, 1f) else 0f, progressText = UpdateRules.progressText(done, t)) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                UpdateDownload.Failed(UpdateRules.ERROR_NETWORK)
            }
            when (result) {
                is UpdateDownload.Done -> {
                    downloaded = result.path
                    _state.update { it.copy(phase = UpdatePhase.IDLE, progress = 1f) }
                    install(g, result.path)
                }
                is UpdateDownload.Failed -> _state.update { it.copy(phase = UpdatePhase.IDLE, message = result.message, primaryLabel = RESUME) }
            }
        }
    }

    /** «لغو» هنگام دانلود: فایل نیمه برای ادامه می‌ماند. */
    fun cancel() {
        job?.cancel()
        job = null
        _state.update { it.copy(phase = UpdatePhase.IDLE, message = CANCELLED, primaryLabel = RESUME) }
    }

    private fun install(g: UpdateGateway, path: String) {
        if (!g.canInstall()) {
            g.requestInstallPermission()
            _state.update { it.copy(message = UpdateRules.NEEDS_PERMISSION, primaryLabel = INSTALL) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(phase = UpdatePhase.INSTALLING, message = null, primaryLabel = INSTALL) }
            val error = runCatching { g.install(path) }.getOrElse { it.message ?: UpdateRules.ERROR_NETWORK }
            _state.update { it.copy(phase = UpdatePhase.IDLE, message = error) }
        }
    }

    companion object {
        const val DOWNLOAD = "دانلود و نصب"
        const val RESUME = "ادامهٔ دانلود"
        const val INSTALL = "نصب"
        const val LATER = "بعداً"
        const val CANCEL = "لغو"
        const val CANCELLED = "دانلود متوقف شد؛ «ادامهٔ دانلود» از همان‌جا ادامه می‌دهد."
    }
}
