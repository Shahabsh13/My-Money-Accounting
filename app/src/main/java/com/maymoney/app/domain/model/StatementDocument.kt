package com.maymoney.app.domain.model

/**
 * سند «صورتحساب و گردش» (`mS`): سند دفترکل با کلید مرتب‌سازی ([report]) و فیلدهای نمایشی ردیف (پروژه، عضو خانواده، توضیحات
 * دستی، شمارهٔ چک، شمارهٔ سند اصلاحی‌اش).
 */
data class StatementDocument(
    val report: ReportDocument,
    val project: String? = null,
    val familyMember: String? = null,
    val notes: String? = null,
    val checkNumber: String? = null,
    val reversedByDocNumber: String? = null,
)
