package com.maymoney.app.ui.feature.nativemigration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.migration.LegacyDataMigrator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel صفحهٔ آزمایشی مهاجرت. هنگام ساخت فقط گزارش قبلی را می‌خواند؛ مهاجرت فقط با درخواست صریح کاربر اجرا می‌شود.
 * هم‌زمان فقط یک عمل اجرا می‌شود.
 */
class NativeMigrationViewModel(private val migrator: LegacyDataMigrator) : ViewModel() {
    private val _state = MutableStateFlow(NativeMigrationUiState())

    /** وضعیت فعلی صفحه. */
    val state: StateFlow<NativeMigrationUiState> = _state.asStateFlow()

    init {
        run(markLoading = true) { _state.update { it.copy(report = migrator.lastReport()) } }
    }

    /** اجرای مهاجرت؛ با [force] دادهٔ Native پاک و از نو منتقل می‌شود. */
    fun migrate(force: Boolean = false) = run {
        val report = migrator.migrate(force)
        _state.update { it.copy(report = report, cleared = false) }
    }

    /** برگرداندن مهاجرت: پاک کردن دادهٔ Native؛ دادهٔ WebView دست نمی‌خورد. */
    fun clearNativeData() = run {
        migrator.clearNativeData()
        _state.update { it.copy(report = null, cleared = true) }
    }

    private fun run(markLoading: Boolean = false, action: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                _state.update { it.copy(errorMessage = error.message ?: error::class.java.simpleName) }
            } finally {
                _state.update { it.copy(busy = false, loading = if (markLoading) false else it.loading) }
            }
        }
    }
}
