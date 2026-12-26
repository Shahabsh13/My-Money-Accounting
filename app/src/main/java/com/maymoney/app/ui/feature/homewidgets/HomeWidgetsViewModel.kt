package com.maymoney.app.ui.feature.homewidgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.HomeWidgetDraft
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.home.EditHomeDisplayUseCase
import com.maymoney.app.domain.usecase.home.HomeWidgetSettingsRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.HomeToastUi
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * پنجرهٔ «تنظیمات صفحه اول» (فاز C، برش C-8b؛ `jk` در 067) از هر دو ورودی: ردیف «تنظیمات پایه» و «مدیریت» منوی «…» ویجت خانه.
 * هر بار از ذخیره باز می‌شود؛ جابه‌جایی/افزودن/حذف/«پیش‌فرض» فقط پیش‌نویس را عوض می‌کنند و «تأیید و ذخیره تنظیمات» آن را در
 * `hesabno:homeWidgets` (فقط `stored_values` پایگاه پیش‌نمایش) می‌نویسد؛ «×»/Back بی ذخیره می‌بندد. قواعد: [HomeWidgetSettingsRules].
 */
class HomeWidgetsViewModel(
    private val edit: EditHomeDisplayUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeWidgetsUiState())
    val state: StateFlow<HomeWidgetsUiState> = _state.asStateFlow()

    private var draft: HomeWidgetDraft? = null
    private var dragging: String? = null
    private var target: String? = null

    val open: Boolean get() = _state.value.dialog != null

    fun open(origin: HomeWidgetsOrigin) {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            draft = edit.openWidgets()
            dragging = null
            target = null
            _state.value = _state.value.copy(origin = origin, themeRaw = theme)
            publish()
        }
    }

    fun close() {
        draft = null
        dragging = null
        target = null
        _state.value = _state.value.copy(dialog = null)
    }

    fun up(key: String) = moveBy(key, -1)

    fun down(key: String) = moveBy(key, 1)

    private fun moveBy(key: String, delta: Int) {
        val d = draft ?: return
        val i = HomeWidgetSettingsRules.active(d).indexOf(key)
        if (i == -1) return
        draft = HomeWidgetSettingsRules.move(d, i, i + delta)
        publish()
    }

    fun remove(key: String) {
        draft = HomeWidgetSettingsRules.remove(draft ?: return, key)
        publish()
    }

    fun add(key: String) {
        draft = HomeWidgetSettingsRules.add(draft ?: return, key)
        publish()
    }

    /** شروع کشیدن دستگیرهٔ ردیف [key] (`onDragStart`/`onTouchStart`). */
    fun dragStart(key: String) {
        if (draft == null) return
        dragging = key
        target = null
        publish()
    }

    /** ردیف فعال زیر انگشت (`onDragOver`/`onTouchMove`)؛ فقط ردیف دیگری از فعال‌ها. */
    fun dragOver(key: String?) {
        val from = dragging ?: return
        val d = draft ?: return
        val next = key?.takeIf { it != from && it in HomeWidgetSettingsRules.active(d) }
        if (next == target) return
        target = next
        publish()
    }

    /** رها کردن (`onDrop`/`onTouchEnd`): جابه‌جایی به جای ردیف زیر انگشت. */
    fun dragEnd() {
        val from = dragging
        val to = target
        dragging = null
        target = null
        val d = draft ?: return
        if (from != null && to != null) draft = HomeWidgetSettingsRules.drop(d, from, to)
        publish()
    }

    /** «پیش‌فرض» (`V`). */
    fun reset() {
        if (draft == null) return
        draft = HomeWidgetSettingsRules.defaults()
        publish()
        message(HomeWidgetSettingsRules.TOAST_RESET)
    }

    /** «تأیید و ذخیره تنظیمات» (`X`). */
    fun save() {
        val d = draft ?: return
        viewModelScope.launch {
            edit.saveWidgets(d)
            close()
            _state.value = _state.value.copy(saved = _state.value.saved + 1)
            message(HomeWidgetSettingsRules.TOAST_SAVED)
        }
    }

    fun consumeToast() {
        _state.value = _state.value.copy(toast = null, homeToast = null)
    }

    private fun message(text: String) {
        _state.value = when (_state.value.origin) {
            HomeWidgetsOrigin.SETTINGS -> _state.value.copy(toast = TransactionToastUi(TransactionToastUi.nextId(), TransactionToastUi.clean(text)))
            HomeWidgetsOrigin.HOME -> _state.value.copy(homeToast = HomeToastUi.of(text))
        }
    }

    private fun publish() {
        val d = draft ?: return
        _state.value = _state.value.copy(dialog = HomeWidgetsDialogUi(HomeWidgetSettingsRules.view(d), dragging, target))
    }
}
