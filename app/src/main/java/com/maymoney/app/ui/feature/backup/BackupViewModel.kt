package com.maymoney.app.ui.feature.backup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.DataHealthReport
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.backup.BackupPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * پنجرهٔ فقط-خواندنی «پشتیبان‌گیری و بازیابی داده‌ها» (بند ۷-۲، `vq`). داده را با [getPage] (همان `GetBackupPageUseCase.invoke`)
 * می‌خواند و «بررسی سلامت داده‌ها» را با [checkHealth] فقط روی لمس اجرا می‌کند. برخلاف WebView با باز شدن پنجره
 * `hesabno:local_snapshots` بازنویسی نمی‌شود و `hesabno:currency` خوانده نمی‌شود؛ هیچ چیز نوشته نمی‌شود. [today] امروز تهران
 * برای برچسب «امروز/دیروز» تاریخ همگام‌سازی درایو.
 */
class BackupViewModel(
    private val getPage: suspend () -> BackupPageSource,
    private val checkHealth: suspend () -> DataHealthReport,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState())
    val state: StateFlow<BackupUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** باز شدن پنجره (از «بیشتر» یا «فایل‌های خروجی»): زبانهٔ پشتیبان‌گیری، بی‌نتیجهٔ سلامت و بی‌لایهٔ ریست. */
    fun open() {
        _state.value = _state.value.copy(tab = BackupTab.BACKUP, health = null, resetOpen = false)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            val view = BackupPageRules.view(getPage())
            val sync = view.driveLastSync.trim()
            val datePart = sync.substringBefore(' ')
            val timePart = if (' ' in sync) sync.substringAfter(' ').trim() else ""
            _state.value = _state.value.copy(
                loaded = true,
                themeRaw = theme,
                lastBackupText = Numbers.toPersianDigits(view.lastBackupText),
                documentBadge = Numbers.toPersianDigits(view.documentCount.toString()) + " سند فعال",
                driveConnected = view.driveConnected,
                driveFileText = if (view.driveConnected) {
                    "فایل متصل: ${view.driveFileName}" + if (sync.isNotEmpty()) " • آخرین همگام‌سازی:" else ""
                } else {
                    DRIVE_DESCRIPTION
                },
                driveSyncDate = if (view.driveConnected && sync.isNotEmpty()) RelativeDateLabel.label(datePart, today()) else "",
                driveSyncTime = if (view.driveConnected && sync.isNotEmpty()) Numbers.toPersianDigits(timePart) else "",
            )
        }
    }

    fun selectTab(tab: BackupTab) {
        _state.value = _state.value.copy(tab = tab)
    }

    /** «بررسی سلامت داده‌ها» (078): فقط خواندن و شمارش. */
    fun runHealthCheck() {
        viewModelScope.launch { _state.value = _state.value.copy(health = checkHealth()) }
    }

    fun openReset() {
        _state.value = _state.value.copy(resetOpen = true)
    }

    fun closeReset() {
        _state.value = _state.value.copy(resetOpen = false)
    }

    companion object {
        const val DRIVE_DESCRIPTION =
            "ذخیره مستقیم در حساب جیمیل (گوگل درایو)؛ با تعویض گوشی یا نصب مجدد، تمام اطلاعات از فضای ابری برمی‌گردد."
    }
}
