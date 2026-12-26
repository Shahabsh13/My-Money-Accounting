package com.maymoney.app.ui.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.ProjectFamilyFormDraft
import com.maymoney.app.domain.model.ProjectFamilyPageSource
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.model.ProjectFamilyWriteResult
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.projects.EditProjectFamilyUseCase
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.domain.usecase.projects.ProjectFamilyPageRules
import com.maymoney.app.domain.usecase.projects.ProjectFamilyWriteRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ «مدیریت پروژه و خانواده» (بند ۴، اسکریپت 077). دادهٔ صفحه را با [GetProjectFamilyPageUseCase] می‌خواند و نمای هر زبانه را
 * با [ProjectFamilyPageRules] می‌سازد. فاز C (C-7b): «افزودن …»، «ویرایش» و «حذف» با [edit] فقط در پایگاه پیش‌نمایش Native
 * (`catalog_items`/`catalog_meta`) می‌نویسند؛ بی [edit] (آزمون‌های قدیمی) هیچ نوشتنی نیست.
 *
 * رفتار 077: زبانه پنجره و پیام صفحه را پاک می‌کند؛ باز کردن پنجره پیام صفحه را نگه می‌دارد؛ لمس آیکون خطای پنجره را نگه می‌دارد؛
 * ذخیرهٔ ناموفق خطا را در پنجره و حذف ناموفق پیام را در صفحه نشان می‌دهد؛ پس از نوشتن صفحه از نو خوانده می‌شود.
 * **B113:** نام و توضیح تایپ‌شده در پنجره می‌مانند (WebView با لمس آیکون یا ذخیرهٔ ناموفق پنجره را با مقدار آغازین از نو می‌کشد و
 * متن تایپ‌شده پاک می‌شود).
 */
class ProjectFamilyViewModel(
    private val getPage: GetProjectFamilyPageUseCase,
    private val storedValues: StoredValueRepository,
    private val edit: EditProjectFamilyUseCase? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(
        ProjectFamilyUiState(
            pageTitle = ProjectFamilyPageRules.PAGE_TITLE,
            tabLabels = listOf(ProjectFamilyPageRules.PROJECTS_TAB, ProjectFamilyPageRules.MEMBERS_TAB),
            usedBadge = ProjectFamilyPageRules.USED_BADGE,
            editLabel = ProjectFamilyPageRules.EDIT,
            deleteLabel = ProjectFamilyPageRules.DELETE,
        ),
    )
    val state: StateFlow<ProjectFamilyUiState> = _state.asStateFlow()

    private var source: ProjectFamilyPageSource? = null
    private var draft: ProjectFamilyFormDraft? = null
    private var busy = false

    init {
        refresh()
    }

    /** باز کردن صفحه مثل `open` در 077: همیشه روی زبانهٔ «پروژه‌ها»، بی پنجره و پیام، با دادهٔ تازه. */
    fun open() {
        draft = null
        _state.value = _state.value.copy(tab = ProjectFamilyTab.PROJECTS, form = null, status = "")
        refresh()
    }

    /** خواندن دوباره از پایگاه داده؛ زبانهٔ فعلی می‌ماند. */
    fun refresh() {
        viewModelScope.launch { reload() }
    }

    private suspend fun reload() {
        val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
        source = getPage()
        render(_state.value.copy(loaded = true, themeRaw = theme))
    }

    /** زبانه‌های «پروژه‌ها / اعضای خانواده»: مثل `data-hpf-type` در 077 پنجره و پیام صفحه پاک می‌شوند. */
    fun selectTab(tab: ProjectFamilyTab) {
        draft = null
        render(_state.value.copy(tab = tab, form = null, status = ""))
    }

    /** «＋ افزودن …»، «ویرایش» و «حذف». */
    fun onAction(action: ProjectFamilyAction) {
        val useCase = edit ?: return
        if (busy) return
        val tab = _state.value.tab
        when (action) {
            ProjectFamilyAction.Add -> openForm(useCase, tab, -1)
            is ProjectFamilyAction.Edit -> openForm(useCase, tab, action.index)
            is ProjectFamilyAction.Delete -> write { useCase.delete(tab, action.index) }
        }
    }

    private fun openForm(useCase: EditProjectFamilyUseCase, tab: ProjectFamilyTab, index: Int) {
        viewModelScope.launch {
            val d = useCase.openForm(tab, index)
            draft = d
            _state.value = _state.value.copy(form = formUi(tab, d, d.name, d.icon, d.description, ""))
        }
    }

    fun formName(text: String) = updateForm { it.copy(name = text) }

    fun formDescription(text: String) = updateForm { it.copy(description = text) }

    /** لمس آیکون (`data-hpf-icon`): خطای پنجره می‌ماند؛ نام/توضیح تایپ‌شده هم (B113). */
    fun formIcon(icon: String) = updateForm { it.copy(icon = icon) }

    /** «×» (`close-modal`): بستن بی نوشتن؛ پیام صفحه می‌ماند. */
    fun closeForm() {
        draft = null
        _state.value = _state.value.copy(form = null)
    }

    /** «افزودن …» / «ذخیره تغییرات» (`save-modal`؛ Enter در کادر نام هم همین). */
    fun saveForm() {
        val useCase = edit ?: return
        val d = draft ?: return
        val form = _state.value.form ?: return
        if (busy) return
        val tab = _state.value.tab
        write(onRefused = { msg -> _state.value = _state.value.copy(form = _state.value.form?.copy(error = msg)) }) {
            useCase.save(tab, d.copy(icon = form.icon), form.name, form.description)
        }
    }

    private fun write(
        onRefused: (String) -> Unit = { msg -> _state.value = _state.value.copy(status = msg) },
        block: suspend () -> ProjectFamilyWriteResult,
    ) {
        busy = true
        viewModelScope.launch {
            try {
                when (val r = block()) {
                    is ProjectFamilyWriteResult.Refused -> if (r.message.isNotEmpty()) onRefused(r.message)
                    is ProjectFamilyWriteResult.Saved -> {
                        draft = null
                        _state.value = _state.value.copy(form = null, status = r.status)
                        reload()
                    }
                }
            } finally {
                busy = false
            }
        }
    }

    private fun updateForm(change: (ProjectFamilyFormUi) -> ProjectFamilyFormUi) {
        val form = _state.value.form ?: return
        _state.value = _state.value.copy(form = change(form))
    }

    private fun formUi(tab: ProjectFamilyTab, d: ProjectFamilyFormDraft, name: String, icon: String, description: String, error: String) =
        ProjectFamilyFormUi(
            title = ProjectFamilyWriteRules.title(tab, d.isEdit),
            nameLabel = ProjectFamilyWriteRules.nameLabel(tab),
            name = name,
            namePlaceholder = ProjectFamilyWriteRules.NAME_PLACEHOLDER,
            iconLabel = ProjectFamilyWriteRules.ICON_LABEL,
            icons = ProjectFamilyPageRules.icons(tab),
            icon = icon,
            descriptionLabel = ProjectFamilyWriteRules.DESCRIPTION_LABEL,
            description = description,
            descriptionPlaceholder = ProjectFamilyWriteRules.DESCRIPTION_PLACEHOLDER,
            error = error,
            submit = ProjectFamilyWriteRules.submit(tab, d.isEdit),
            close = ProjectFamilyWriteRules.CLOSE,
        )

    private fun render(base: ProjectFamilyUiState) {
        val src = source ?: run { _state.value = base; return }
        _state.value = base.copy(view = ProjectFamilyPageRules.view(src, base.tab))
    }
}
