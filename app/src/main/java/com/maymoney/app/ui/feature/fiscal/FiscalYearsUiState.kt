package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.domain.model.FiscalYearPageView
import com.maymoney.app.ui.feature.reports.ReportRangePickerUi
import com.maymoney.app.ui.feature.transactions.TransactionToastUi

/**
 * وضعیت صفحهٔ فقط-خواندنی «سال مالی و دوره‌ها» (بند ۶-۲). [selected] جای کارت باز در [cards] (پنجرهٔ جزئیات)، [overlay] لایهٔ
 * روی آن؛ زبانهٔ تراز ([trialTab]) مثل حالت React میان باز و بسته شدن پنجره می‌ماند. فاز C (C-9 بخش ۱): پنجره‌های نوشتنی
 * [newPeriod] (با انتخابگر بازهٔ [picker])، [autoClose] و [reopen]، و پیام کوتاه سراسری [toast] (میزبان رسم می‌کند). بخش ۲: پنجرهٔ
 * چهارمرحله‌ای [manual] «بستن دستی سال مالی».
 */
data class FiscalYearsUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val view: FiscalYearPageView? = null,
    val cards: List<FiscalCardUi> = emptyList(),
    val selected: Int? = null,
    val detail: FiscalDetailUi? = null,
    val overlay: FiscalOverlay = FiscalOverlay.NONE,
    val trialTab: FiscalTrialTab = FiscalTrialTab.TEMPORARY,
    val trialQuery: String = "",
    val trialRows: List<FiscalTrialRowUi> = emptyList(),
    val trialEmptyText: String = "",
    val closing: FiscalClosingUi? = null,
    val archiveTitle: String = "",
    val archiveQuery: String = "",
    val archiveRows: List<FiscalArchiveRowUi> = emptyList(),
    val archiveEmptyText: String = "",
    val newPeriod: FiscalNewPeriodUi? = null,
    val picker: ReportRangePickerUi? = null,
    val autoClose: FiscalAutoCloseUi? = null,
    val reopen: FiscalReopenUi? = null,
    val manual: FiscalManualCloseUi? = null,
    val toast: TransactionToastUi? = null,
)
