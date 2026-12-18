package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color

/**
 * وضعیت صفحهٔ «گزارش هزینه و درآمد» (`V9`، بند 9-4) برای رسم: سربرگ، زبانه‌ها، ماه، و محتوای زبانهٔ فعال. همهٔ متن‌ها و عددها در
 * [ExpenseIncomeViewModel] ساخته می‌شوند (رابط هیچ قاعدهٔ دامنه‌ای نمی‌داند).
 */
data class ExpenseIncomeUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    /** `stats` | `categories` | `sources`. */
    val tab: String = "stats",
    val monthText: String = "",
    val daysText: String = "",
    // آمار و روند
    val kpis: List<ExpenseIncomeKpiUi> = emptyList(),
    val columns: List<ExpenseIncomeColumnUi> = emptyList(),
    val bubble: ExpenseIncomeBubbleUi? = null,
    val dayCountText: String = "",
    val days: List<ExpenseIncomeDayUi> = emptyList(),
    val daysEmptyText: String? = null,
    // دسته‌بندی‌ها
    val expenseSide: Boolean = true,
    val expenseChip: String = "",
    val incomeChip: String = "",
    val drillName: String? = null,
    val donutTitle: String = "",
    val donutCount: String = "",
    val donutCenter: String = "",
    val slices: List<ExpenseIncomeSliceUi> = emptyList(),
    val legend: List<ExpenseIncomeCategoryUi> = emptyList(),
    val categoriesEmptyText: String? = null,
    val listTitle: String = "",
    val categories: List<ExpenseIncomeCategoryUi> = emptyList(),
    // منابع مالی
    val banksActive: Boolean = true,
    val banksChip: String = "",
    val cashChip: String = "",
    val summary: List<ExpenseIncomeKpiUi> = emptyList(),
    val sources: List<ExpenseIncomeSourceUi> = emptyList(),
    val sourcesEmptyText: String? = null,
    // برگهٔ «انتخاب ماه و سال گزارش»
    val monthSheet: ExpenseIncomeMonthSheetUi? = null,
)

/** کارت عدد (`تراز خالص`، `هزینه‌ها`، `درآمدها` یا خلاصهٔ منابع مالی): [tone] `emerald`/`rose`/`sky` رنگ برچسب و [valueTone] رنگ عدد. */
data class ExpenseIncomeKpiUi(
    val label: String,
    val tone: String,
    val value: String,
    val valueTone: String,
    val caption: String,
    val invalidAmount: Boolean = false,
)

/** ستون یک ماه در «نمودار مقایسه…»: ارتفاع درصد ستون‌های درآمد/هزینه، [center] ماه انتخابی، [caption] «ماه قبل/بعد» یا null. */
data class ExpenseIncomeColumnUi(
    val label: String,
    val caption: String?,
    val incomeHeight: Int,
    val expenseHeight: Int,
    val center: Boolean,
    val selectedIncome: Boolean,
    val selectedExpense: Boolean,
)

/** حباب ستون لمس‌شده (`_` در `V9`): [income] ستون درآمد (راست) یا هزینه (چپ). */
data class ExpenseIncomeBubbleUi(
    val title: String,
    val income: Boolean,
    val incomeText: String,
    val expenseText: String,
    val netText: String,
    val netPositive: Boolean,
)

data class ExpenseIncomeDayUi(
    val date: String,
    val dateText: String,
    val countText: String,
    val sumText: String,
    /** `rose` | `emerald` | `plain`. */
    val sumTone: String,
    val expanded: Boolean,
    val rows: List<ExpenseIncomeRowUi>,
)

/**
 * ردیف روز: [tone] `rose` | `emerald` | `amber` | `neutral`؛ [kind] `plain` | `reversal` | `reversed`؛ [transfer] انتقال میان حساب‌های
 * خود (B30: خاکستری، بی علامت، آیکن Lucide انتقال به‌جای شکلک).
 */
data class ExpenseIncomeRowUi(
    val position: Int,
    val icon: String,
    val iconLabel: String,
    val title: String,
    val line: String,
    val amountText: String,
    val tone: String,
    val kind: String,
    val invalidAmount: Boolean,
    val transfer: Boolean = false,
)

data class ExpenseIncomeSliceUi(val color: Color, val start: Float, val sweep: Float, val label: String?, val name: String)

data class ExpenseIncomeCategoryUi(
    val rank: String,
    val name: String,
    val picture: String?,
    val countText: String,
    val amountText: String,
    val percentText: String?,
    val width: Float,
    val color: Color,
)

data class ExpenseIncomeSourceUi(
    val heading: String,
    val line: String,
    val logo: ByteArray?,
    val cash: Boolean,
    val balanceText: String,
    val balancePositive: Boolean,
    val inflowText: String,
    val outflowText: String,
    val invalidAmount: Boolean,
)

data class ExpenseIncomeMonthSheetUi(val yearText: String, val months: List<Pair<String, Boolean>>)
