package com.maymoney.app.ui.feature.projects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maymoney.app.domain.model.ProjectFamilyPageSource
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.domain.usecase.projects.ProjectFamilyPageRules
import com.maymoney.app.ui.feature.home.HomeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * صفحهٔ فقط-خواندنی «مدیریت پروژه و خانواده» (بند ۴، اسکریپت 077). دادهٔ صفحه را با [GetProjectFamilyPageUseCase] می‌خواند و نمای
 * هر زبانه را با [ProjectFamilyPageRules] می‌سازد. هیچ چیز نمی‌نویسد؛ زبانه فقط در حافظه است.
 */
class ProjectFamilyViewModel(
    private val getPage: GetProjectFamilyPageUseCase,
    private val storedValues: StoredValueRepository,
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

    init {
        refresh()
    }

    /** باز کردن صفحه مثل `open` در 077: همیشه روی زبانهٔ «پروژه‌ها» و با دادهٔ تازه. */
    fun open() {
        _state.value = _state.value.copy(tab = ProjectFamilyTab.PROJECTS)
        refresh()
    }

    /** خواندن دوباره از پایگاه داده؛ زبانهٔ فعلی می‌ماند. */
    fun refresh() {
        viewModelScope.launch {
            val theme = storedValues.get(HomeSettings.KEY_THEME)?.rawValue
            source = getPage()
            render(_state.value.copy(loaded = true, themeRaw = theme))
        }
    }

    /** زبانه‌های «پروژه‌ها / اعضای خانواده» (فقط نمایش). */
    fun selectTab(tab: ProjectFamilyTab) = render(_state.value.copy(tab = tab))

    private fun render(base: ProjectFamilyUiState) {
        val src = source ?: run { _state.value = base; return }
        _state.value = base.copy(view = ProjectFamilyPageRules.view(src, base.tab))
    }
}
