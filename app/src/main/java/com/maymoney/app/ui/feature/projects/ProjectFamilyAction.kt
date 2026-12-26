package com.maymoney.app.ui.feature.projects

/**
 * دکمه‌های نوشتن صفحهٔ «مدیریت پروژه و خانواده» (فاز C، C-7b؛ `data-hpf-action` در 077): «＋ افزودن …» (`open-add`)، «ویرایش»
 * (`edit`) و «حذف» (`delete`) با اندیس قلم در آرایه.
 */
sealed interface ProjectFamilyAction {
    data object Add : ProjectFamilyAction

    data class Edit(val index: Int) : ProjectFamilyAction

    data class Delete(val index: Int) : ProjectFamilyAction
}
