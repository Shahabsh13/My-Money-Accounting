package com.maymoney.app.ui.feature.projects

import com.maymoney.app.domain.model.ProjectFamilyPageView
import com.maymoney.app.domain.model.ProjectFamilyTab

/**
 * وضعیت صفحهٔ «مدیریت پروژه و خانواده» (بند ۴؛ نوشتن‌ها از C-7b). زبانه فقط در حافظه است (مثل `state.type` در 077). [form]
 * پنجرهٔ افزودن/ویرایش (`state.modal`) و [status] پیام صفحه (`state.status`، `.hpf-status`). متن‌های ثابت از قواعد دامنه پر
 * می‌شوند تا Composable منطق نداشته باشد.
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
    val status: String = "",
    val form: ProjectFamilyFormUi? = null,
)
