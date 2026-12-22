package com.maymoney.app.ui.feature.addtransaction

/**
 * «گزینه‌ها و امکانات بیشتر» (فاز C، C-2): [open] بخش باز، [alwaysOpen] کلید «همیشه در حالت گزینه‌های بیشتر …» (یادآوری Native)،
 * [project]/[member] انتخاب‌شده (خالی ⇒ «بدون پروژه»/«بدون انتساب (مشترک)»)، [shortcutOn]/[shortcutName] میانبر، [sheet] برگهٔ انتخاب باز
 * (`project`/`member`/null) با گزینه‌های [projects]/[members].
 */
data class MoreOptionsUi(
    val open: Boolean = false,
    val alwaysOpen: Boolean = false,
    val project: String = "",
    val member: String = "",
    val shortcutOn: Boolean = false,
    val shortcutName: String = "",
    val sheet: String? = null,
    val projects: List<String> = emptyList(),
    val members: List<String> = emptyList(),
)
