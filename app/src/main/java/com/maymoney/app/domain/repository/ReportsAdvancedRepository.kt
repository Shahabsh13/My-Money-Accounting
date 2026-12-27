package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.StatementDocument

/**
 * خواندن فقط-خواندنی دادهٔ «ریز سرفصل»، انتخابگر بازه و گزارش‌های پیشرفته (بند ۹). هیچ متد نوشتنی ندارد (نوشتن ترجیح‌ها از فاز C، C-8b3، در `ReportsPreferencesWriteRepository`؛ WebView
 * هنگام باز شدن `reports_dateFilter`، `simpleReports_*` و با جابه‌جایی `reportsMode` را می‌نویسد، B1). اسناد فقط در یک بازهٔ
 * محدود (`BETWEEN`) خوانده می‌شوند، هرگز کل جدول؛ `hesabno:currency` هرگز خوانده نمی‌شود.
 */
interface ReportsAdvancedRepository {
    /** اسناد با `date BETWEEN fromDate AND toDate` به ترتیب اصلی، همراه کلید مرتب‌سازی `Qr`. */
    suspend fun documentsBetween(fromDate: String, toDate: String): List<ReportDocument>

    /**
     * اسناد «صورتحساب و گردش» (بند 9-5) با فیلدهای نمایشی ردیف (پروژه، عضو، توضیحات، شمارهٔ چک) و همان بازهٔ محدود. پیش‌فرض بی
     * فیلدهای نمایشی (برای پیاده‌سازی‌های قدیمی/آزمایشی).
     */
    suspend fun statementDocumentsBetween(fromDate: String, toDate: String): List<StatementDocument> =
        documentsBetween(fromDate, toDate).map { StatementDocument(it) }

    /** دستهٔ سند اصلی رسید برگشت وجه (شمارهٔ متنی سند) یا null. */
    suspend fun refundSourceCategory(documentNumber: String): String?

    /** مقدار خام یک کلید `stored_values` (فقط `hesabno:reportsMode` و `hesabno:simpleReports_*`). */
    suspend fun storedValue(key: String): String?
}
