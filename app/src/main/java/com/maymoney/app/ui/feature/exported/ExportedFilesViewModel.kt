package com.maymoney.app.ui.feature.exported

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.model.ExportedFileSavePlan
import com.maymoney.app.domain.model.ExportedFileTab
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.backup.ExportedFilesRules
import com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «فایل‌های خروجی و بایگانی گزارش‌ها» (بند ۷-۲، `yq`). قلم‌های `hesabno:exported_files` را با [getFiles]
 * می‌خواند (لوگوهای 069 مقدارهای «بانک X» با [getLogos]) و زبانه/جست‌وجو/نمایشگر را با [ExportedFilesRules] در حافظه می‌سازد.
 * [today] امروز تهران برای برچسب تاریخ سلول‌های جدول. فاز C (C-9b، با [edit]): حذف یک قلم ([delete]، فقط همان قلم B141)، «حذف همه»
 * ([clearAll]) فقط در `hesabno:exported_files` پایگاه پیش‌نمایش با پیام‌های `yq`، و «ذخیره» ([save]): طرح `j` در
 * [ExportedFilesUiState.saveRequest] برای میزبان (ذخیرهٔ دستگاه) و پیام فقط پس از ذخیرهٔ موفق ([saveDone]، B138).
 */
class ExportedFilesViewModel(
    private val getFiles: suspend () -> List<ExportedFileRecord>,
    private val getLogos: suspend (List<ExportedFileRecord>) -> Map<String, ByteArray>,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
    private val edit: EditExportedFilesUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(ExportedFilesUiState())
    val state: StateFlow<ExportedFilesUiState> = _state.asStateFlow()

    private var files: List<ExportedFileRecord> = emptyList()
    private var logos: Map<String, ByteArray> = emptyMap()

    init {
        refresh()
    }

    /** باز شدن صفحه: زبانهٔ «همه»، جست‌وجوی خالی، بی‌نمایشگر. */
    fun open() {
        _state.value = _state.value.copy(tab = ExportedFileTab.ALL, query = "", viewer = null, clearOpen = false)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            files = getFiles()
            logos = getLogos(files)
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    fun selectTab(tab: ExportedFileTab) = render(_state.value.copy(tab = tab))

    fun setQuery(query: String) = render(_state.value.copy(query = query))

    /** لمس کارت یا «مشاهده»: نمایشگر همان قلم. */
    fun openViewer(index: Int) {
        val item = _state.value.items.firstOrNull { it.index == index } ?: return
        _state.value = _state.value.copy(viewer = item)
    }

    fun closeViewer() {
        _state.value = _state.value.copy(viewer = null)
    }

    fun openClear() {
        if (_state.value.hasAny) _state.value = _state.value.copy(clearOpen = true)
    }

    fun closeClear() {
        _state.value = _state.value.copy(clearOpen = false)
    }

    private fun position(index: Int): Int? = files.getOrNull(index)?.position?.takeIf { it >= 0 }

    /** «ذخیره»/«ذخیره فایل» (`j`): بی محتوا ⇒ فقط پیام WebView؛ وگرنه درخواست ذخیره برای میزبان. */
    fun save(index: Int) {
        val use = edit ?: return
        val pos = position(index) ?: return
        viewModelScope.launch {
            val plan = use.savePlan(pos) ?: return@launch
            _state.value = if (plan.bytes == null) _state.value.copy(toast = toast(plan.toast)) else _state.value.copy(saveRequest = plan)
        }
    }

    /** میزبان درخواست ذخیره را تمام کرد: [saved] ⇒ پیام `j`؛ لغو/شکست ⇒ بی پیام. */
    fun saveDone(saved: Boolean) {
        val plan: ExportedFileSavePlan = _state.value.saveRequest ?: return
        _state.value = _state.value.copy(saveRequest = null, toast = if (saved) toast(plan.toast) else _state.value.toast)
    }

    /** حذف یک قلم (`N`): بستن نمایشگر همان قلم، خواندن دوباره و پیام. */
    fun delete(index: Int) {
        val use = edit ?: return
        val pos = position(index) ?: return
        val title = files.getOrNull(index)?.title
        viewModelScope.launch {
            val message = use.delete(pos, title) ?: return@launch
            val viewer = _state.value.viewer?.takeUnless { it.index == index }
            files = getFiles()
            logos = getLogos(files)
            render(_state.value.copy(viewer = viewer, toast = toast(message)))
        }
    }

    /** «حذف همه» (`y`). */
    fun clearAll() {
        val use = edit ?: return
        viewModelScope.launch {
            val message = use.clear()
            files = getFiles()
            logos = getLogos(files)
            render(_state.value.copy(clearOpen = false, viewer = null, toast = toast(message)))
        }
    }

    fun consumeToast() {
        _state.value = _state.value.copy(toast = null)
    }

    private fun toast(label: String) = TransactionToastUi(TransactionToastUi.nextId(), label)

    private fun render(base: ExportedFilesUiState) {
        val view = ExportedFilesRules.view(files, base.tab, base.query)
        val todayDate = today()
        val items = view.visible.map { f -> ui(f, files.indexOfFirst { it === f }, todayDate) }
        _state.value = base.copy(
            allLabel = "همه (${fa(view.allCount)})",
            excelLabel = "اکسل (${fa(view.excelCount)})",
            pdfLabel = "PDF (${fa(view.pdfCount)})",
            savedLabel = "${fa(view.visible.size)} فایل ذخیره‌شده",
            items = items,
            hasAny = view.hasAny,
            viewer = base.viewer?.let { v -> items.firstOrNull { it.index == v.index } ?: v },
        )
    }

    private fun ui(f: ExportedFileRecord, index: Int, todayDate: JalaliDate) = ExportedFileUi(
        index = index,
        title = f.title.orEmpty(),
        filename = f.filename.orEmpty(),
        excel = f.fileType == "excel",
        badge = ExportedFilesRules.badge(f),
        createdAt = Numbers.toPersianDigits(f.createdAt.orEmpty()),
        size = Numbers.toPersianDigits(f.sizeFormatted.orEmpty()),
        rows = f.itemCount?.let { Numbers.toPersianDigits(it) + " ردیف" },
        summary = f.summaryStats.map { (k, v) -> Triple(k, v, logos[v]) },
        headers = f.tableHeaders,
        tableRows = f.tableRows.map { row -> row.map { cell(it, todayDate) } },
        hasHtml = f.hasContentHtml,
        report = f.report?.let { r ->
            r.copy(
                subtitle = inlineDates(r.subtitle, todayDate),
                meta = r.meta.map { it.copy(value = cell(it.value, todayDate)) },
                rows = r.rows.map { row -> row.map { it.copy(text = cell(it.text, todayDate)) } },
            )
        },
        reportDates = f.report?.let { r ->
            (DATE_IN.findAll(r.subtitle).map { it.value } + r.meta.map { it.value }.filter { DATE.matches(Numbers.normalizeDigits(it).trim()) })
                .map { RelativeDateLabel.label(it, todayDate) }.toSet()
        } ?: emptySet(),
    )

    /** تاریخ‌های درون متن (زیرعنوان `K$`/`Y$`: «تاریخ: ۱۴۰۵/۰۹/۲۲ · …») با برچسب 105، مثل لایهٔ تاریخ WebView. */
    private fun inlineDates(value: String, todayDate: JalaliDate): String = DATE_IN.replace(value) { RelativeDateLabel.label(it.value, todayDate) }

    /** سلول جدول: تاریخ کامل با برچسب 105 («یکشنبه، ۱ آذر ۱۴۰۵»)، بقیه همان متن (مثل WebView). */
    private fun cell(value: String, todayDate: JalaliDate): String =
        if (DATE.matches(Numbers.normalizeDigits(value).trim())) RelativeDateLabel.label(value, todayDate) else value

    private fun fa(n: Int) = Numbers.toPersianDigits(n.toString())

    private companion object {
        val DATE = Regex("^\\d{4}[/-]\\d{1,2}[/-]\\d{1,2}$")
        val DATE_IN = Regex("[0-9۰-۹]{4}/[0-9۰-۹]{1,2}/[0-9۰-۹]{1,2}")
    }
}
