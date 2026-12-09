package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeTypeFilter

/** وضعیت صفحهٔ فقط-خواندنی «مدیریت چک‌ها» (۵i). */
data class ChequesUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val type: ChequeTypeFilter = ChequeTypeFilter.ALL,
    val status: ChequeStatusFilter = ChequeStatusFilter.ALL,
    /** متن خام کادر جست‌وجو (فیلتر محلی، چیزی ذخیره نمی‌شود). */
    val query: String = "",
    /** ارقام فارسی شمارندهٔ «در جریان وصول (N)». */
    val pendingCountText: String = "۰",
    val cards: List<ChequeCardUi> = emptyList(),
)
