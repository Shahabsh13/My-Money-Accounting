package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.HomeWidgetDraft

/**
 * ترجیح‌های نمایشی ذخیره‌شدهٔ خانه (فاز C، برش C-8b) **فقط** در جدول `stored_values` پایگاه پیش‌نمایش Native
 * (`maymoney_native.db`) با همان کلیدهای WebView: `hesabno:homeWidgets` و `hesabno:theme`. هرگز `kv_store`؛ `hesabno:currency`
 * نه خوانده و نه نوشته می‌شود.
 */
interface HomeDisplayWriteRepository {
    /** `hesabno:homeWidgets` خوانده‌شده؛ null وقتی نیست، JSON نامعتبر است یا شیء نیست (مثل `try/catch` WebView). */
    suspend fun getHomeWidgets(): HomeWidgetDraft?

    /** `hesabno:homeWidgets` = `JSON.stringify(draft)`. */
    suspend fun saveHomeWidgets(draft: HomeWidgetDraft)

    /** `hesabno:theme` خام. */
    suspend fun getTheme(): String?

    /** `hesabno:theme` = "light"/"dark". */
    suspend fun saveTheme(theme: String)
}
