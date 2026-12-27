package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SimpleReportSettings

/**
 * ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، برش C-8b3) **فقط** در جدول `stored_values` پایگاه پیش‌نمایش Native
 * (`maymoney_native.db`) با همان کلیدهای WebView: `hesabno:reportsMode`، `hesabno:reports_dateFilter` و `hesabno:simpleReports_*`.
 * هرگز `kv_store`؛ `hesabno:currency` نه خوانده و نه نوشته می‌شود.
 */
interface ReportsPreferencesWriteRepository {
    /** مقدار خام یک کلید (فقط کلیدهای بالا). */
    suspend fun get(key: String): String?

    /** نوشتن یک کلید (فقط کلیدهای بالا). */
    suspend fun save(key: String, value: String)

    /**
     * هشت کلید `hesabno:simpleReports_*` مثل `useEffect` ذخیرهٔ `rq`؛ فقط کلیدهایی که مقدارشان فرق دارد، در یک `upsertAll`.
     * بازهٔ دلخواهِ بی‌تغییر شیء ذخیره‌شده را (با کلیدهای اضافه‌اش) فشرده دوباره می‌نویسد، مثل `JSON.stringify(JSON.parse(...))`.
     */
    suspend fun saveSimpleReports(settings: SimpleReportSettings)
}
