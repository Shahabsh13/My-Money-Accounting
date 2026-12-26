package com.maymoney.app.domain.model

/**
 * پنجرهٔ افزودن/ویرایش پروژه یا عضو خانواده (`state.modal` در 077).
 *
 * @property index اندیس قلم در آرایه؛ ۱- یعنی «افزودن».
 * @property name نام پیش‌پر (`items[index]`؛ تازه: خالی).
 * @property icon آیکون انتخاب‌شده (تازه: آیکون اول فهرست؛ ویرایش: آیکون فراداده یا آیکون چرخشی).
 * @property description توضیح پیش‌پر.
 */
data class ProjectFamilyFormDraft(
    val index: Int,
    val name: String,
    val icon: String,
    val description: String,
) {
    val isEdit: Boolean get() = index != -1
}
