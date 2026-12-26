package com.maymoney.app.ui.feature.homewidgets

import com.maymoney.app.domain.model.HomeWidgetsView

/** نمای پنجرهٔ «تنظیمات صفحه اول»: [view] ردیف‌ها؛ [dragging] ردیف در حال کشیدن و [dropTarget] ردیف زیر انگشت (`f`/`p` در `jk`). */
data class HomeWidgetsDialogUi(
    val view: HomeWidgetsView,
    val dragging: String? = null,
    val dropTarget: String? = null,
)
