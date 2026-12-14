package com.maymoney.app.ui.feature.exported

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.core.format.Numbers
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ExportedFileRecord
import com.maymoney.app.domain.model.ExportedFileTab
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.backup.ExportedFilesRules
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.home.RelativeDateLabel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «فایل‌های خروجی و بایگانی گزارش‌ها» (بند ۷-۲، `yq`). قلم‌های `hesabno:exported_files` را با [getFiles]
 * می‌خواند (لوگوهای 069 مقدارهای «بانک X» با [getLogos]) و زبانه/جست‌وجو/نمایشگر را با [ExportedFilesRules] در حافظه می‌سازد.
 * هیچ چیز نمی‌نویسد: «ذخیره»، حذف یک قلم و «حذف همه» فقط ظاهرند. [today] امروز تهران برای برچسب تاریخ سلول‌های جدول.
 */
class ExportedFilesViewModel(
    private val getFiles: suspend () -> List<ExportedFileRecord>,
    private val getLogos: suspend (List<ExportedFileRecord>) -> Map<String, ByteArray>,
    private val storedValues: StoredValueRepository,
    private val today: () -> JalaliDate,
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
            r.copy(meta = r.meta.map { (k, v) -> k to cell(v, todayDate) }, rows = r.rows.map { row -> row.map { cell(it, todayDate) } })
        },
    )

    /** سلول جدول: تاریخ کامل با برچسب 105 («یکشنبه، ۱ آذر ۱۴۰۵»)، بقیه همان متن (مثل WebView). */
    private fun cell(value: String, todayDate: JalaliDate): String =
        if (DATE.matches(Numbers.normalizeDigits(value).trim())) RelativeDateLabel.label(value, todayDate) else value

    private fun fa(n: Int) = Numbers.toPersianDigits(n.toString())

    private companion object {
        val DATE = Regex("^\\d{4}[/-]\\d{1,2}[/-]\\d{1,2}$")
    }
}
