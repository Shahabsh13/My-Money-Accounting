package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ReportDocument

/**
 * خواندن فقط-خواندنی دادهٔ «ریز سرفصل»، انتخابگر بازه و گزارش‌های پیشرفته (بند ۹). هیچ متد نوشتنی ندارد (فاز A؛ WebView
 * هنگام باز شدن `reports_dateFilter`، `simpleReports_*` و با جابه‌جایی `reportsMode` را می‌نویسد، B1). اسناد فقط در یک بازهٔ
 * محدود (`BETWEEN`) خوانده می‌شوند، هرگز کل جدول؛ `hesabno:currency` هرگز خوانده نمی‌شود.
 */
interface ReportsAdvancedRepository {
    /** اسناد با `date BETWEEN fromDate AND toDate` به ترتیب اصلی، همراه کلید مرتب‌سازی `Qr`. */
    suspend fun documentsBetween(fromDate: String, toDate: String): List<ReportDocument>

    /** دستهٔ سند اصلی رسید برگشت وجه (شمارهٔ متنی سند) یا null. */
    suspend fun refundSourceCategory(documentNumber: String): String?

    /** مقدار خام یک کلید `stored_values` (فقط `hesabno:reportsMode` و `hesabno:simpleReports_*`). */
    suspend fun storedValue(key: String): String?
}
