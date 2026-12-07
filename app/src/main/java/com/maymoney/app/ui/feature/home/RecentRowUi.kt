package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.model.RecentIcon
import com.maymoney.app.domain.model.RecentKind

/** یک ردیف آمادهٔ «آخرین تراکنش‌ها» (متن‌ها همان رشته‌های WebView). */
data class RecentRowUi(
    val position: Int,
    val title: String,
    val kind: RecentKind,
    val account: String,
    /** «sign مبلغ»، مثل «− ۳۵۰،۰۰۰ ریال» یا «+ ••••». */
    val amountText: String,
    val dateText: String,
    /** شمارهٔ فارسی «عطف به #…» یا null. */
    val reversalNumber: String?,
    val corrected: Boolean,
    val icon: RecentIcon,
)
