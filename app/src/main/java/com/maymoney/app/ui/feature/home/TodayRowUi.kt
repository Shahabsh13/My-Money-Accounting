package com.maymoney.app.ui.feature.home

/** یک ردیف آمادهٔ نمایش فهرست امروز (متن‌ها همان رشته‌های WebView). */
data class TodayRowUi(
    val position: Int,
    val title: String,
    /** حساب، بدون پیشوند «از »/«به » (پیشوند را صفحه می‌گذارد، مثل `::before` در CSS 149). */
    val account: String,
    /** شکلک سرفصل (اسکریپت 150) یا null برای آیکون پیکان. */
    val picture: String?,
    val amountText: String,
    /** «+ X کارمزد» یا null. */
    val feeText: String?,
    /** شمارهٔ فارسی «عطف به #…» یا null. */
    val reversalNumber: String?,
    val corrected: Boolean,
    /** خط جداکنندهٔ پایین (`divide-y`): همهٔ ردیف‌ها جز آخرین ردیف DOM، حتی اگر آخری پنهان باشد. */
    val divider: Boolean,
)
