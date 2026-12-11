package com.maymoney.app.ui.feature.projects

/**
 * دکمه‌های نوشتن صفحهٔ «مدیریت پروژه و خانواده» که هنوز وصل نیستند (فقط ظاهر؛ ممیزی بند ۴-۲): «افزودن پروژه/عضو خانواده»
 * (پنجرهٔ `renderModal`)، «ویرایش» (همان پنجره) و «حذف». لمس فقط این رویداد را می‌دهد و هیچ نوشتنی نیست.
 */
enum class ProjectFamilyUnwiredAction { ADD, EDIT, DELETE }
