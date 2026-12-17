package com.maymoney.app.ui.feature.reports

import androidx.compose.ui.graphics.Color
import com.maymoney.app.domain.model.FinancialSummaryChart
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
import com.maymoney.app.ui.components.Lucide

/**
 * وضعیت صفحهٔ فقط-خواندنی «خلاصه گزارش مالی» (`U9`، بند 9-3). همهٔ متن‌ها و عددها را ViewModel می‌سازد؛ Composable منطق مالی
 * ندارد. [selected] false یعنی حالت خالی («حسابی برای گزارش انتخاب نشده است»).
 */
data class FinancialSummaryUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val selected: Boolean = false,
    /** متن دکمهٔ «انتخاب حساب» (نام انتخاب یا «انتخاب حساب»). */
    val selectionName: String = "انتخاب حساب",
    val periodKind: FinancialSummaryPeriodKind = FinancialSummaryPeriodKind.THIS_MONTH,
    val periodLabel: String = "",
    /** زیرعنوان بازه («آذر ۱۴۰۵»، «سال ۱۴۰۵»، «امروز، ۱۹ آذر ۱۴۰۵»، «از … تا امروز»)؛ سال چهاررقمی آخر `font-mono` است. */
    val periodSub: String = "",
    val daysText: String = "",
    /** ردیف بنفش «از … تا …/تغییر بازه» فقط در «بازه دلخواه». */
    val customRangeText: String? = null,
    val balanceText: String = "",
    val countText: String = "",
    val rows: List<FinancialSummaryRowUi> = emptyList(),
    val statementEmptyText: String = "تراکنشی برای این حساب در بازه انتخابی ثبت نشده است.",
    /** «مشاهده بیشتر اسناد ↓» / «بستن ریز اسناد ↑»؛ null وقتی ۵ ردیف یا کمتر. */
    val moreText: String? = null,
    val overallName: String = "",
    val overallAmount: String = "",
    /** «بازگشت به کل هزینه/درآمد» در معین. */
    val backText: String? = null,
    /** راهنمای تفکیک: `top` («تفکیک سرفصل‌ها» + راهنما)، `parent` («تفکیک سرفصل X به حساب‌های تفصیلی») یا null. */
    val hintKind: String? = null,
    val hintName: String = "",
    val chart: FinancialSummaryChart = FinancialSummaryChart.EMPTY,
    val chartMessage: String = "",
    val slices: List<FinancialSummarySliceUi> = emptyList(),
    /** ردیف‌های راهنمای دونات (حداکثر ۶) و اینکه «← تفصیلی» دارند. */
    val legend: List<FinancialSummarySliceUi> = emptyList(),
    val drillable: Boolean = false,
    val horizontal: Boolean = false,
    val bars: List<FinancialSummaryBarUi> = emptyList(),
    /** محور «مقایسه جزیی» از بالا به پایین (چهار مقدار + «۰»). */
    val axis: List<String> = emptyList(),
    val detailEmptyText: String? = null,
    val compareTitle: String = "",
    val previousText: String = "",
    val previousLabel: String = "",
    val currentText: String = "",
    val currentLabel: String = "",
    val changeText: String = "",
    /** `rose` (افزایش)، `emerald` (کاهش) یا `neutral`. */
    val changeRole: String = "neutral",
    val changePercentText: String = "",
    val averageTitle: String = "",
    val averageText: String = "",
    val averageDaysText: String = "",
    val periodSheetOpen: Boolean = false,
    val periodOptions: List<FinancialSummaryPeriodKind> = FinancialSummaryPeriodKind.entries,
    val picker: FinancialSummaryPickerUi? = null,
    /** انتخابگر «بازه دلخواه» (همان برگهٔ 9-2). */
    val rangePicker: ReportRangePickerUi? = null,
)

/**
 * یک ردیف «صورتحساب»: [mark] شکلک لایهٔ 188 (یا [markImage] برای `data:image`)، [title]، [dateText]، [amountText] با پیشوند
 * «+ »/«- »، [tone] `plain`/`emerald`/`amber`، [invalidAmount] نشان ⚠ «مبلغ نامعتبر» (مبلغ ۰)، نشان «اصلاحیه #N» و «برگشت‌خورده».
 */
data class FinancialSummaryRowUi(
    val position: Int,
    val mark: String,
    val markImage: ByteArray? = null,
    val title: String,
    val dateText: String,
    val amountText: String,
    val tone: String,
    val invalidAmount: Boolean,
    val reversalBadge: String?,
    val reversed: Boolean,
)

/** برش دونات / ردیف راهنما: کسر آغاز و طول ([start]، [sweep] از ۱)، برچسب درصد روی برش (null زیر ۵٪) و متن‌های راهنما. */
data class FinancialSummarySliceUi(
    val name: String,
    val color: Color,
    val start: Float,
    val sweep: Float,
    val label: String?,
    val percentText: String,
    val amountText: String,
)

/** ستون/نوار «مقایسه جزیی»: ارتفاع یا پهنا به درصد (کمینه ۴)، رنگ و متن‌ها. */
data class FinancialSummaryBarUi(
    val name: String,
    val heightPercent: Float,
    val color: Color,
    val amountText: String,
    val percentText: String,
)

/** برگهٔ «انتخاب حساب از ساختار کدینگ». */
data class FinancialSummaryPickerUi(
    val title: String,
    val subtitle: String,
    val query: String,
    val tabs: List<FinancialSummaryPickerTabUi>,
    val topTitle: String,
    val topSelected: Boolean,
    val heading: String,
    val side: Boolean,
    val rows: List<FinancialSummaryPickerRowUi>,
    val emptyText: String?,
    val footerName: String,
    val canConfirm: Boolean,
)

data class FinancialSummaryPickerTabUi(val id: String, val label: String, val icon: Lucide, val active: Boolean, val activeColor: Color)

/** ردیف برگه: [key] شناسهٔ لمس (اندیس حساب در فهرست ViewModel)، زیرحساب‌ها فقط وقتی [expanded]. */
data class FinancialSummaryPickerRowUi(
    val key: Int,
    val picture: String,
    val name: String,
    val subtitle: String,
    val moeinBadge: Boolean,
    val selected: Boolean,
    val expandable: Boolean,
    val expanded: Boolean,
    val children: List<FinancialSummaryPickerRowUi>,
)
