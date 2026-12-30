package com.maymoney.app.ui.feature.permissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.SmsSampleSource
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.payambank.SmsCaptureUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * صفحهٔ «آموزش پیامک بانک» (B179، ۲۰۲۶-۱۲-۳۰؛ رفتار تازه): از اعلان کم‌صدای «پیامک … خوانده نشد» (مقصد `sms-sample:<id>`) یا از
 * راهنمای HyperOS کارت «پیامک‌ها» (بی نمونه، فقط شمارهٔ فرستنده). ذخیره با [SmsCaptureUseCase.teach] (الگوی سفارشی پیام‌بانک و
 * شمارهٔ فرستندهٔ همین دستگاه).
 */
class SmsSampleViewModel(
    private val capture: SmsCaptureUseCase,
    private val storedValues: StoredValueRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SmsSampleUiState())
    val state: StateFlow<SmsSampleUiState> = _state.asStateFlow()

    private var source: SmsSampleSource? = null
    private var sampleId: String? = null

    private val _visible = MutableStateFlow(false)

    /** صفحه (لایهٔ تمام‌صفحه روی صفحهٔ فعلی) باز است. */
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    /** «‹»/Back یا پایان ذخیره. */
    fun close() {
        _visible.value = false
    }

    /** باز کردن برای نمونهٔ [id] (`sms-sample:<id>` یا شناسه؛ null ⇒ فقط فرستنده). */
    fun open(id: String?) {
        _visible.value = true
        sampleId = id?.removePrefix(SmsCaptureRules.SAMPLE_TARGET_PREFIX)?.ifEmpty { null }
        _state.value = SmsSampleUiState()
        viewModelScope.launch {
            val src = capture.sample(sampleId)
            source = src
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            _state.value = SmsSampleUiState(
                loaded = true,
                themeRaw = theme,
                body = src.item?.body,
                sender = src.item?.sender.orEmpty(),
                choices = src.choices.map { SmsCaptureRules.money(it.value).removeSuffix(" ریال") },
                banks = src.banks.map { SmsSampleBankUi(it.key, it.name) },
                selectedBank = src.bankKey,
            )
        }
    }

    fun selectAmount(index: Int) = _state.update { it.copy(selectedChoice = index, message = null) }

    fun selectType(type: String) = _state.update { it.copy(type = type, message = null) }

    fun selectBank(key: String) = _state.update { it.copy(selectedBank = key, message = null) }

    fun setSender(text: String) = _state.update { it.copy(sender = text.take(32), message = null) }

    /** «ذخیره». */
    fun save() {
        val s = _state.value
        if (s.busy || !s.loaded) return
        val choice = s.selectedChoice?.let { source?.choices?.getOrNull(it) }
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val r = runCatching { capture.teach(sampleId, s.selectedBank, choice, s.type, s.sender) }.getOrNull()
            _state.update {
                when {
                    r == null -> it.copy(busy = false, message = SmsCaptureRules.TEACH_FAILED)
                    r.ok -> it.copy(busy = false, done = r.message, added = r.added)
                    else -> it.copy(busy = false, message = r.message)
                }
            }
        }
    }

    /** «کنار گذاشتن نمونه». */
    fun dismissSample() {
        val id = sampleId ?: return
        capture.dismiss(id)
        _state.update { it.copy(done = DISMISSED) }
    }

    fun consumeDone() = _state.update { it.copy(done = null) }

    companion object {
        const val DISMISSED = "نمونهٔ پیامک کنار گذاشته شد."
    }
}
