package com.maymoney.app.ui.feature.reports

/**
 * وضعیت «اعضای خانواده و پروژه‌ها» (لایهٔ 109، بند 9-6): زبانه، نمای کلی (KPIها و «مقایسه گردش»)، فهرست موردها و «جزئیات «X»»
 * موردِ انتخاب‌شده. همه در حافظه؛ هیچ نوشتنی. مبالغ با قاعدهٔ همهٔ گزارش‌ها (تصمیم ۴).
 */
data class FamilyProjectUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val project: Boolean = true,
    val title: String = "",
    val overviewTitle: String = "",
    val badgeCount: String = "",
    val kpis: List<FamilyKpiUi> = emptyList(),
    val chart: List<FamilyChartRowUi> = emptyList(),
    val listTitle: String = "",
    val listCount: String = "",
    val icon: String = "📁",
    val items: List<FamilyItemUi> = emptyList(),
    val detail: FamilyDetailUi? = null,
)

/** KPI: [tone] `income` | `expense` | `net` | `docs`؛ [digits] عدد (fa-IR)، [unit] «ریال» یا خالی؛ [negative] خط bidi بلندتر وب. */
data class FamilyKpiUi(val tone: String, val label: String, val digits: String, val unit: String, val negative: Boolean, val invalidAmount: Boolean = false)

/** ردیف نمودار: سهم‌ها به درصد (یک رقم اعشار)؛ سهم ≤ ۰ رسم نمی‌شود (تصمیم ۷). */
data class FamilyChartRowUi(val name: String, val digits: String, val totalShare: Float, val incomeShare: Float, val expenseShare: Float)

data class FamilyItemUi(
    val name: String,
    val count: String,
    val incomeDigits: String,
    val expenseDigits: String,
    val selected: Boolean,
    val invalidAmount: Boolean,
)

data class FamilyDetailUi(val title: String, val count: String, val kpis: List<FamilyKpiUi>, val rows: List<FamilyDetailRowUi>, val emptyText: String?)

/** ردیف جزئیات: تاریخ نسبی (105)، عنوان، علامت `+`/`−`/`⇄`، عدد و پرچم مبلغ نامعتبر (⚠ کهربایی). */
data class FamilyDetailRowUi(val position: Int, val date: String, val title: String, val sign: String, val digits: String, val invalidAmount: Boolean)
