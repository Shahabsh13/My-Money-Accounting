package com.maymoney.app.domain.model

/**
 * ردیف یک پروژه/عضو خانواده (`.hpf-item` در 077).
 *
 * @property name نام برای نمایش (فاصله‌های پشت‌سرهم یکی، مثل `white-space: nowrap` در CSS).
 * @property icon آیکون فراداده یا آیکون پیش‌فرض چرخشی.
 * @property description توضیح فراداده (null یعنی سطر توضیح نیست).
 * @property used نشان «استفاده‌شده در سند»؛ دکمهٔ «حذف» آن غیرفعال است.
 */
data class ProjectFamilyRow(
    val name: String,
    val icon: String,
    val description: String?,
    val used: Boolean,
) {
    /** دکمهٔ «حذف» مثل `disabled` در 077 فقط برای قلم استفاده‌نشده فعال است (در Native فقط ظاهر). */
    val deleteEnabled: Boolean get() = !used
}
