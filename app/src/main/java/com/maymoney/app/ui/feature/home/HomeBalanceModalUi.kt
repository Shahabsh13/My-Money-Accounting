package com.maymoney.app.ui.feature.home

/**
 * پنجرهٔ «موجودی نقد و بانک» (`T9` در 067) که لمس «موجودی کل» کارت hero بازش می‌کند: زبانهٔ [tab] (`bank` | `cash`، هر بار
 * باز شدن «bank»)، کلید «محاسبه داشبورد» ([includeCash] = `hesabno:includeCashInDashboard`)، «موجودی داشبورد»، شمار بانک‌ها و
 * صندوق‌ها، جمع زبانه و ردیف‌ها (لمس ⇒ صورتحساب تمام‌صفحهٔ همان حساب).
 */
data class HomeBalanceModalUi(
    val tab: String,
    val includeCash: Boolean,
    val dashboardText: String,
    val dashboardNegative: Boolean,
    val bankCount: String,
    val cashCount: String,
    val totalText: String,
    val totalNegative: Boolean,
    val rows: List<HomeLiquidityRowUi>,
)
