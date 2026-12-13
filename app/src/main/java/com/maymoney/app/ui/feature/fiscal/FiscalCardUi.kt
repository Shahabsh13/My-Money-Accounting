package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.domain.model.FiscalPeriodCard

/** کارت یک دوره با متن آمادهٔ مبلغ پایین کارت («۱۵۵،۰۲۳،۰۰۰ ریال»؛ برای «سود قطعی» علامت‌دار، اصلاح ۱). */
data class FiscalCardUi(
    val card: FiscalPeriodCard,
    val footerAmountText: String,
)
