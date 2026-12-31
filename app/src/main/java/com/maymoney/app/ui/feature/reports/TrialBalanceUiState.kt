package com.maymoney.app.ui.feature.reports

/**
 * وضعیت «ترازنامه آزمایشی» (`tq`، بند 9-6): ۲/۴ ستون، بازه، اختلاف/جمع تراز، جست‌وجو و «بدون صفر»، جدول سرفصل‌ها و جمع، برگهٔ
 * «فیلتر بازه زمانی»، پنجرهٔ سرفصل ([group]) و «ریز صورتحساب» یک حساب ([statement]). همه در حافظه؛ هیچ نوشتنی.
 */
data class TrialBalanceUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val fourColumns: Boolean = false,
    val periodKind: String = "all",
    val periodLabel: String = "",
    val balanced: Boolean = true,
    val differenceText: String = "",
    val totalText: String = "",
    val search: String = "",
    val noZero: Boolean = false,
    val rows: List<TrialLineUi> = emptyList(),
    val footer: List<TrialCellUi> = emptyList(),
    val emptyText: String? = null,
    val periodSheet: Boolean = false,
    val chips: List<Pair<String, String>> = emptyList(),
    val group: TrialGroupUi? = null,
    val statement: TrialStatementUi? = null,
    /** فاز C (C-9b): فایل خروجی تازه برای ذخیرهٔ میزبان. */
    val download: com.maymoney.app.domain.model.ExportFile? = null,
)

/**
 * خانهٔ عددی: [strong] مانده (`stone-100 semibold`) یا گردش (`stone-300 medium`) وقتی > ۰؛ صفر `stone-600 normal`.
 * [invalid]: خانهٔ ماندهٔ ردیفی که سند با مبلغ نامعتبر دارد (قاعدهٔ ثابت مالک: ⚠ کهربایی پیش از مبلغ با «مبلغ نامعتبر»).
 */
data class TrialCellUi(val text: String, val positive: Boolean, val strong: Boolean, val invalid: Boolean = false)

/**
 * سطر جدول: [kind] `group` (سرفصل جدول اصلی)، `row` (ردیف پنجره)، `child` (زیرحساب باز)، `childEmpty` و `end` («پایان زیرحساب‌های X»).
 * [count] شمار زیرحساب (ردیف بازشدنی)، [code] همیشه null (B197: کد حساب/ردیف هیچ‌جا نشان داده نمی‌شود؛ WebView کد ردیف بی حساب را در پرانتز می‌کشید)، [accountId] حساب پشت ردیف (ریز صورتحساب).
 */
data class TrialLineUi(
    val kind: String,
    val id: String,
    val name: String,
    val count: String?,
    val code: String?,
    val cells: List<TrialCellUi>,
    val expandable: Boolean,
    val expanded: Boolean,
    val accountId: String?,
    val invalidAmount: Boolean,
)

data class TrialGroupUi(
    val title: String,
    val subText: String,
    val search: String,
    val noZero: Boolean,
    val lines: List<TrialLineUi>,
    val emptyText: String?,
    val footTitle: String,
    val footParts: List<String>,
)

data class TrialStatementUi(val title: String, val picture: String, val subText: String, val rows: List<TrialStatementRowUi>, val emptyText: String?)

/**
 * ردیف «ریز صورتحساب»: [kind] `plain` | `reversal` (اصلاحی، کهربایی با «(تعدیل / خنثی‌ساز)») | `reversed` (برگشت‌خورده، خط‌خورده)؛
 * [typeLabel]/[tone] نشان نوع (`income` | `expense` | `transfer`).
 */
data class TrialStatementRowUi(
    val position: Int,
    val kind: String,
    val typeLabel: String,
    val tone: String,
    val title: String,
    val reversedByText: String?,
    val date: String,
    val numberText: String?,
    val reversalOfText: String?,
    val amountText: String,
    val invalidAmount: Boolean,
)
