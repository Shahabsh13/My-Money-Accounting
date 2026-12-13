package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.domain.model.FiscalTrialTab
import com.maymoney.app.domain.model.FiscalYearPageView

/**
 * وضعیت صفحهٔ فقط-خواندنی «سال مالی و دوره‌ها» (بند ۶-۲). [selected] جای کارت باز در [cards] (پنجرهٔ جزئیات)، [overlay] لایهٔ
 * روی آن؛ زبانهٔ تراز ([trialTab]) مثل حالت React میان باز و بسته شدن پنجره می‌ماند.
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
)
