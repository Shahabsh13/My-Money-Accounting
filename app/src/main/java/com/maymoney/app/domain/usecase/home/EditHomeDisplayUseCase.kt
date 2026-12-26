package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.HomeWidgetDraft
import com.maymoney.app.domain.repository.HomeDisplayWriteRepository

/**
 * کنش‌های نوشتنی ترجیح‌های نمایشی خانه (فاز C، برش C-8b): پنجرهٔ «تنظیمات صفحه اول» (`jk`، از «تنظیمات پایه» یا منوی «…» خانه)،
 * «حذف» منوی «…» ویجت (`ce`) و دکمهٔ تم سربرگ (`N`). فقط `stored_values` پایگاه پیش‌نمایش. پنجره هر بار از ذخیره باز می‌شود.
 */
class EditHomeDisplayUseCase(private val repository: HomeDisplayWriteRepository) {
    suspend fun openWidgets(): HomeWidgetDraft = HomeWidgetSettingsRules.merge(repository.getHomeWidgets())

    suspend fun saveWidgets(draft: HomeWidgetDraft) = repository.saveHomeWidgets(draft)

    /** «حذف» منوی «…»: نوشتن و پیام «ویجت با موفقیت از صفحه اصلی حذف شد». */
    suspend fun removeWidget(key: String): String {
        repository.saveHomeWidgets(HomeWidgetSettingsRules.removeFromHome(repository.getHomeWidgets(), key))
        return HomeWidgetSettingsRules.TOAST_REMOVED
    }

    /** دکمهٔ تم: تم تازه و پیامش. */
    suspend fun toggleTheme(): Pair<String, String> {
        val next = HomeWidgetSettingsRules.nextTheme(repository.getTheme())
        repository.saveTheme(next)
        return next to HomeWidgetSettingsRules.themeToast(next)
    }
}
