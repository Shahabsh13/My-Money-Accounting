package com.maymoney.app.domain.model

/**
 * یک دورهٔ مالی صفحهٔ «سال مالی و دوره‌ها» (بند ۶): سطر خام [year] به‌همراه فیلدهایی که صفحه از `extraJson`، `summary` و
 * `archivedTransactions` می‌خواند (نگاشت در لایهٔ داده؛ هیچ نوشتنی نیست).
 *
 * @property isClosed `fe.isClosed` با truthy جاوااسکریپت (بولی، یا مقدار غیربولی که در `extraJson` مانده).
 * @property closedAt `closedAt` (مثلاً «1404/12/29 23:59»)؛ null یعنی falsy.
 * @property openingDocNumber `openingDocNumber`؛ null یعنی نبود.
 * @property summary شیء `summary` یا null اگر شیء نبود (`m.summary` falsy).
 * @property archivedDocuments `archivedTransactions` اگر آرایه بود، وگرنه null.
 * @property isSample سال نمونهٔ «سال مالی 1404» که اسکریپت 059 هنگام بارگذاری حذف می‌کند (Native فقط نشانش نمی‌دهد).
 */
data class FiscalPeriodRecord(
    val year: FiscalYear,
    val isClosed: Boolean,
    val closedAt: String?,
    val openingDocNumber: LegacyId?,
    val summary: FiscalYearSummary?,
    val archivedDocuments: List<FiscalArchivedDocument>?,
    val isSample: Boolean,
)
