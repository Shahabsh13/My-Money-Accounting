package com.maymoney.app.ui.feature.projects

import com.maymoney.app.domain.model.ProjectFamilyPageView
import com.maymoney.app.domain.model.ProjectFamilyTab

/**
 * وضعیت صفحهٔ فقط-خواندنی «مدیریت پروژه و خانواده» (بند ۴). زبانه فقط در حافظه است (مثل `state.type` در 077) و هیچ نوشتنی
 * ندارد. متن‌های ثابت از قواعد دامنه پر می‌شوند تا Composable منطق نداشته باشد.
 */
data class ProjectFamilyUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val tab: ProjectFamilyTab = ProjectFamilyTab.PROJECTS,
    val view: ProjectFamilyPageView? = null,
    val pageTitle: String = "",
    val tabLabels: List<String> = emptyList(),
    val usedBadge: String = "",
    val editLabel: String = "",
    val deleteLabel: String = "",
)
