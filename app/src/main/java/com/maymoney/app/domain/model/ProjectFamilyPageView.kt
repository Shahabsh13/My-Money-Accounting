package com.maymoney.app.domain.model

/**
 * نمای یک زبانهٔ صفحهٔ «مدیریت پروژه و خانواده» (بند ۴).
 *
 * @property title عنوان پنل («پروژه‌ها» / «اعضای خانواده»).
 * @property countText «N مورد» با ارقام فارسی.
 * @property addLabel متن دکمهٔ افزودن بدون «＋» («افزودن پروژه» / «افزودن عضو خانواده»).
 * @property emptyText متن جعبهٔ خالی (087) وقتی [rows] خالی است، وگرنه null.
 */
data class ProjectFamilyPageView(
    val tab: ProjectFamilyTab,
    val title: String,
    val countText: String,
    val addLabel: String,
    val emptyText: String?,
    val rows: List<ProjectFamilyRow>,
)
